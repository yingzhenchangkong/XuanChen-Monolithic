package com.xuanchen.ai.kb.rag;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xuanchen.ai.asr.MediaTranscribeService;
import com.xuanchen.ai.config.AiProperties;
import com.xuanchen.ai.kb.entity.AiDocument;
import com.xuanchen.ai.kb.service.IAiDocumentService;
import com.xuanchen.ai.ocr.XcOcrEngine;
import com.xuanchen.filemanage.entity.FileInfo;
import com.xuanchen.filemanage.service.IFileInfoService;
import com.xuanchen.filemanage.service.IFileMediaTranscriptService;
import com.xuanchen.filemanage.service.IFileOcrTextService;
import com.xuanchen.filemanage.storage.StorageService;
import dev.langchain4j.data.document.BlankDocumentException;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.parser.apache.tika.ApacheTikaDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.filter.MetadataFilterBuilder;
import dev.langchain4j.store.embedding.pgvector.PgVectorEmbeddingStore;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;

/**
 * 知识入库服务-->Tika 抽文本 → 递归分块 → bge-m3 向量化 → pgvector 落库。
 * <p>全链路在独立线程池异步执行，文档状态机：pending → parsing → ready/failed。</p>
 *
 * @author XuanChen
 * @date 2026-10-29
 */
@Slf4j
@Service
public class AiIngestService {

    /**
     * 解析线程池（单实例 Tika 解析器非线程安全，池内同步执行恰好匹配）
     */
    private final ThreadPoolTaskExecutor ingestExecutor;
    private final AiProperties aiProperties;
    private final EmbeddingModel embeddingModel;
    private final PgVectorEmbeddingStore embeddingStore;
    private final IFileInfoService fileInfoService;
    private final StorageService storageService;
    private final IAiDocumentService documentService;
    private final XcOcrEngine ocrEngine;
    private final IFileOcrTextService ocrTextService;
    /** 音视频转写编排（流式落临时文件 → Vosk 识别 → 时间轴落库） */
    private final MediaTranscribeService mediaTranscribeService;
    private final IFileMediaTranscriptService mediaTranscriptService;
    /** Redis：向量清理失败时登记 docId（待清理集合），后续向量操作时补删，避免幽灵向量永久残留 */
    private final org.springframework.data.redis.core.StringRedisTemplate stringRedisTemplate;

    private final ApacheTikaDocumentParser documentParser;

    /** 向量化分批大小：单批 chunk 数上限，避免大文档一次性 embedAll 打爆 Ollama 超时/内存 */
    private static final int EMBED_BATCH = 64;

    /** 向量清理失败登记的 Redis 集合键（成员为 docId，每次向量操作开头尝试补删） */
    private static final String VECTOR_GC_KEY = "xc:ai:vector:gc";

    /** 向量清理失败重试次数与退避间隔 */
    private static final int GC_RETRY_MAX = 3;
    private static final long GC_RETRY_BACKOFF_MS = 500L;

    public AiIngestService(@Qualifier("aiIngestExecutor") ThreadPoolTaskExecutor ingestExecutor,
                           AiProperties aiProperties,
                           EmbeddingModel embeddingModel,
                           PgVectorEmbeddingStore embeddingStore,
                           IFileInfoService fileInfoService,
                           StorageService storageService,
                           IAiDocumentService documentService,
                           XcOcrEngine ocrEngine,
                           IFileOcrTextService ocrTextService,
                           MediaTranscribeService mediaTranscribeService,
                           IFileMediaTranscriptService mediaTranscriptService,
                           org.springframework.data.redis.core.StringRedisTemplate stringRedisTemplate) {
        this.ingestExecutor = ingestExecutor;
        this.aiProperties = aiProperties;
        this.embeddingModel = embeddingModel;
        this.embeddingStore = embeddingStore;
        this.fileInfoService = fileInfoService;
        this.storageService = storageService;
        this.documentService = documentService;
        this.ocrEngine = ocrEngine;
        this.ocrTextService = ocrTextService;
        this.mediaTranscribeService = mediaTranscribeService;
        this.mediaTranscriptService = mediaTranscriptService;
        this.stringRedisTemplate = stringRedisTemplate;
        this.documentParser = buildDocumentParser();
    }

    /**
     * 构建 Tika 解析器：默认 AutoDetectParser，仅做文本抽取（Word/Excel/PPT/TXT/MD/文本型 PDF）。
     * <p>图片/扫描件的 OCR 不再走 Tika 内置 TesseractOCRParser（原方案需系统安装 Tesseract），
     * 统一由 {@link #ocrImage}/{@link #ocrPdf} 兜底层调用 {@link XcOcrEngine} 进程内完成。
     * 用 supplier 形式保证每次 parse 拿到独立 ParseContext（解析器非线程安全，池内单线程）。</p>
     */
    private static ApacheTikaDocumentParser buildDocumentParser() {
        return new ApacheTikaDocumentParser();
    }

    /**
     * OCR 输入统一走临时文件：先把对象存储流落盘，再读字节交给 OCR 引擎。
     * 避免直接对网络流 readAllBytes 把整份大文件一次性压进堆；临时文件生命周期限于本次调用。
     */
    private byte[] readViaTempFile(String bucket, String objectKey) throws java.io.IOException {
        Path temp = Files.createTempFile("xc-ingest-", ".bin");
        try {
            try (InputStream in = storageService.get(bucket, objectKey)) {
                Files.copy(in, temp, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            return Files.readAllBytes(temp);
        } finally {
            try {
                Files.deleteIfExists(temp);
            } catch (Exception ignored) {
                // 临时文件清理失败不影响识别结果
            }
        }
    }

    /**
     * 文件中心上传的 OCR 识别入口（事件监听器调用）：
     * 从 MinIO 读字节 → 图片走 ocrImage / 扫描 PDF 走 ocrPdf → 返回整篇文本。
     * <p>与知识库 parse 共用同一套引擎，但此处不写向量、不建文档，只返回文本供调用方回写。</p>
     *
     * @throws IllegalStateException 文件不存在/格式不支持/未识别到文本
     */
    public String recognizeFile(String fileId) {
        FileInfo info = fileInfoService.getById(fileId);
        if (info == null) {
            throw new IllegalStateException("文件中心记录不存在（fileId=" + fileId + "）");
        }
        String fileName = info.getOriginalName() == null ? "" : info.getOriginalName().toLowerCase(Locale.ROOT);
        // 🔴 音视频必须先分流：1GB 媒体绝不能走 readAllBytes() 进堆
        if (MediaTranscribeService.isMedia(fileName) || MediaTranscribeService.isMedia(info.getExt())) {
            return mediaTranscribeService.recognize(fileId);
        }
        boolean pdf = fileName.endsWith(".pdf");
        if (!pdf && !isOcrCandidate(fileName)) {
            throw new IllegalStateException("该文件格式不支持 OCR 识别");
        }
        // 图片/PDF 统一走临时文件流式读取（与知识库 parse 口径一致）
        try {
            byte[] bytes = readViaTempFile(info.getBucket(), info.getObjectKey());
            return pdf ? ocrPdf(bytes).text() : ocrImage(bytes, fileName).text();
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("OCR 识别失败：" + e.getMessage(), e);
        }
    }

    /**
     * 提交异步解析（上传后/失败重试/重新解析均走此入口）。
     * <p>防抖：先用条件 UPDATE 原子抢占状态 pending/failed/ready → parsing
     * （where status != parsing），抢占失败说明已有解析在跑（含并发双击），直接跳过。
     * <p>兜底：线程池 worker 内抛出 Error 时会被 ThreadPoolExecutor 静默杀死
     * （无日志、状态永久卡 parsing），故必须在此捕获 Throwable 落 failed。</p>
     */
    public void submitParse(String docId) {
        // 防抖抢占：单条 UPDATE 天然原子，避免「pending 状态未起跑前的并发重复入队」
        boolean claimed = documentService.update(new LambdaUpdateWrapper<AiDocument>()
                .eq(AiDocument::getId, docId)
                .ne(AiDocument::getStatus, "parsing")
                .set(AiDocument::getStatus, "parsing")
                .set(AiDocument::getErrorMsg, null)
                .set(AiDocument::getUpdateTime, LocalDateTime.now()));
        if (!claimed) {
            log.info("文档已在解析中，跳过重复入队 docId={}", docId);
            return;
        }
        ingestExecutor.execute(() -> {
            try {
                parse(docId);
            } catch (Throwable t) {
                log.error("解析任务被 Throwable 终止 docId={}", docId, t);
                try {
                    AiDocument doc = documentService.getById(docId);
                    if (doc != null) {
                        doc.setStatus("failed");
                        doc.setErrorMsg(abbreviate("解析线程异常终止: " + t));
                        saveDocState(doc);
                    }
                } catch (Exception e) {
                    log.error("回写失败状态时出错 docId={}", docId, e);
                }
            }
        });
    }

    /**
     * 解析单文档：状态机推进，任何异常落 failed + error_msg，可重试
     */
    public void parse(String docId) {
        drainPendingVectorDeletes();
        AiDocument doc = documentService.getById(docId);
        if (doc == null) {
            log.warn("待解析文档不存在 docId={}", docId);
            return;
        }
        // submitParse 已抢占 parsing；此处兜底（历史调用方绕过抢占时）
        if (!"parsing".equals(doc.getStatus())) {
            doc.setStatus("parsing");
        }
        doc.setErrorMsg(null);
        saveDocState(doc);
        String fileName = doc.getFileName() == null ? "" : doc.getFileName().toLowerCase(Locale.ROOT);
        boolean ocrCandidate = isOcrCandidate(fileName);
        boolean pdf = fileName.endsWith(".pdf");
        boolean media = MediaTranscribeService.isMedia(fileName) || MediaTranscribeService.isMedia(doc.getFileType());
        try {
            FileInfo info = fileInfoService.getById(doc.getFileId());
            if (info == null) {
                throw new IllegalStateException("文件中心记录不存在（fileId=" + doc.getFileId() + "）");
            }
            // 1、Tika 抽取全文；图片/扫描版 PDF 若 Tika 没抽到文本 → 进程内 OCR 引擎兜底（XcOcrEngine）
            Document document;
            // 🔴 一次识别复用：文件中心上传时已识别的文本优先取用，避免同一张图跑两遍 OCR
            String cached = (ocrCandidate || pdf || media) ? ocrTextService.textOf(doc.getFileId()) : null;
            if (cached != null && !cached.isBlank()) {
                String text = media ? mediaTranscribeService.textWithTimestamps(doc.getFileId(), cached) : cached;
                log.info("复用文件中心已识别文本 docId={} file={} chars={}", docId, fileName, text.length());
                document = Document.from(text);
            } else if (media) {
                // 音视频：转写结果带 [mm:ss] 前缀，后续分块/向量化/RAG 零改动
                String raw = mediaTranscribeService.recognize(doc.getFileId());
                document = Document.from(mediaTranscribeService.textWithTimestamps(doc.getFileId(), raw));
            } else if (ocrCandidate || pdf) {
                // 图片/扫描 PDF：统一临时文件流式读取，避免网络流一次性 readAllBytes 入堆
                byte[] bytes = readViaTempFile(info.getBucket(), info.getObjectKey());
                try {
                    document = documentParser.parse(new ByteArrayInputStream(bytes));
                } catch (BlankDocumentException e) {
                    if (pdf) {
                        log.info("Tika 未抽到 PDF 文本（扫描件），走逐页渲染 OCR 兜底 docId={} file={}", docId, fileName);
                        document = ocrPdf(bytes);
                    } else {
                        log.info("Tika 未抽到图片文本，走进程内 OCR 引擎兜底 docId={} file={}", docId, fileName);
                        document = ocrImage(bytes, fileName);
                    }
                }
            } else try (InputStream in = storageService.get(info.getBucket(), info.getObjectKey())) {
                document = documentParser.parse(in);
            }
            // 🔴 AI 知识库上传的图片/扫描 PDF：同一次识别结果回写文件中心，
            //   「我的文件 → 识别文字」即可查看（上传时已登记 processing，此处只在 processing 时写入）。
            //   success 内部按状态条件更新，重复解析/并发不会互相覆盖。
            if (ocrCandidate || pdf || media) {
                // 媒体回写带时间点的全文，文件中心「识别文字」看到的即最终入库文本
                ocrTextService.success(doc.getFileId(), document.text());
            }
            // 2、分块前注入元数据（检索过滤/引用溯源全靠它，分块自动继承）。
            //    run_id 标识本次解析轮次：先写新向量、成功后再按「doc_id 相同且 run_id 不同」
            //    删除旧向量（pgvector 的 IsNotEqualTo 生成 is null or !=，无 run_id 的存量旧向量同样命中），
            //    保证 embed 失败窗口内旧数据仍可检索，不做「先删后写」的清空式重建。
            String runId = docId + "-" + System.currentTimeMillis();
            document.metadata()
                    .put("kb_id", doc.getKbId())
                    .put("doc_id", doc.getId())
                    .put("run_id", runId)
                    .put("file_name", doc.getFileName() == null ? "" : doc.getFileName())
                    .put("source_type", media ? "media" : "document");
            // 3、分块：Markdown 走结构感知切分（标题路径前缀 + 整块切分），
            // 其余格式走通用递归切分（段落+句子边界，中文友好）
            List<TextSegment> segments;
            if (fileName.endsWith(".md") || fileName.endsWith(".markdown")) {
                segments = MdChunkSplitter.split(document,
                        aiProperties.getRag().getChunkSize(), aiProperties.getRag().getChunkOverlap());
            } else {
                segments = DocumentSplitters.recursive(
                        aiProperties.getRag().getChunkSize(), aiProperties.getRag().getChunkOverlap()).split(document);
            }
            if (segments.isEmpty()) {
                throw new IllegalStateException("未解析出任何文本内容（可能是纯图片扫描件）");
            }
            // 3.5、超大块二次切分：Tika 对无分隔符长文本（日志/表格/代码）切分器可能切不动，
            //     残留的超长块既会拖慢 bge-m3 向量化，也会在问答时撑爆上下文；按字符硬切兜底。
            segments = splitOversized(segments, aiProperties);
            // 4、分批向量化（EMBED_BATCH/批，避免大文档一次性请求打爆 Ollama 超时/内存峰值），
            //    全部成功后一次性落库；任何一批失败即整体失败，旧向量原样保留
            List<Embedding> embeddings = new java.util.ArrayList<>(segments.size());
            for (int i = 0; i < segments.size(); i += EMBED_BATCH) {
                List<TextSegment> batch = segments.subList(i, Math.min(i + EMBED_BATCH, segments.size()));
                embeddings.addAll(embeddingModel.embedAll(batch).content());
            }
            embeddingStore.addAll(embeddings, segments);
            // 5、新向量落库成功后清理旧轮次向量（doc_id 相同且 run_id 不同，含存量 NULL 行）
            embeddingStore.removeAll(dev.langchain4j.store.embedding.filter.Filter.and(
                    MetadataFilterBuilder.metadataKey("doc_id").isEqualTo(docId),
                    MetadataFilterBuilder.metadataKey("run_id").isNotEqualTo(runId)));
            // 6、就绪
            doc.setStatus("ready");
            doc.setChunkCount(segments.size());
            doc.setErrorMsg(null);
            saveDocState(doc);
            log.info("文档解析完成 docId={} chunks={} runId={}", docId, segments.size(), runId);
        } catch (Exception e) {
            log.error("文档解析失败 docId={}", docId, e);
            // 图片/PDF 识别或解析失败时同步文件中心状态，前端才能显示「重新识别」
            if (ocrCandidate || pdf || media) {
                ocrTextService.fail(doc.getFileId(), "知识库解析失败: "
                        + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
            }
            doc.setStatus("failed");
            doc.setErrorMsg(abbreviate(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
            saveDocState(doc);
        }
    }

    /**
     * 图片类文件：Tika 未抽到文本时走 {@link XcOcrEngine} 进程内识别
     * （RapidOcr PP-OCRv4 ONNX，替代原 Tesseract 外部进程方案——无 psm 模式概念，
     * det 模型按框检测，原「留白页 psm 3 误判无文本需降级 psm 6」的坑不复存在）。
     * 失败时抛异常，由 parse() 落 failed + error_msg。
     */
    private Document ocrImage(byte[] bytes, String fileName) throws Exception {
        AiProperties.Ocr ocr = aiProperties.getOcr();
        if (ocr == null || !Boolean.TRUE.equals(ocr.getEnabled())) {
            throw new IllegalStateException("图片未抽出文本，且 OCR 已关闭");
        }
        String out = ocrEngine.recognize(bytes, fileName);
        if (out.isBlank()) {
            throw new IllegalStateException("OCR 未识别出文本");
        }
        return Document.from(out);
    }

    /**
     * 扫描版 PDF 兜底：Tika 抽不到文本时，用 PDFBox 逐页渲染成 PNG，再复用 {@link #ocrImage} 走进程内 OCR 引擎。
     * <p>页数上限防止超大 PDF 把异步线程池长时间占住；每页渲染 DPI 折中 200（中文识别率与速度平衡）。
     * 逐页文本以双换行拼接，后续分块/向量化逻辑与文本型 PDF 完全一致。</p>
     */
    private Document ocrPdf(byte[] bytes) {
        AiProperties.Ocr ocr = aiProperties.getOcr();
        if (ocr == null || !Boolean.TRUE.equals(ocr.getEnabled())) {
            throw new IllegalStateException("扫描版 PDF 未抽出文本，且 OCR 已关闭");
        }
        final int maxPages = 200;
        // PDFBox 3.x：Loader.loadPDF(byte[]) / PDFRenderer#renderImageWithDPI
        try (PDDocument pdf = Loader.loadPDF(bytes)) {
            int pages = pdf.getNumberOfPages();
            if (pages <= 0) {
                throw new IllegalStateException("PDF 无页面");
            }
            if (pages > maxPages) {
                throw new IllegalStateException("扫描版 PDF 页数 " + pages + " 超过 OCR 上限 " + maxPages + " 页");
            }
            PDFRenderer renderer = new PDFRenderer(pdf);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < pages; i++) {
                BufferedImage image = renderer.renderImageWithDPI(i, 200f);
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                if (!ImageIO.write(image, "png", bos)) {
                    throw new IllegalStateException("PDF 第 " + (i + 1) + " 页渲染失败（无 PNG 编码器）");
                }
                Document page = ocrImage(bos.toByteArray(), "page-" + (i + 1) + ".png");
                if (i > 0) {
                    sb.append("\n\n");
                }
                sb.append(page.text());
                log.info("扫描版 PDF 逐页 OCR 完成 页 {}/{}", i + 1, pages);
            }
            if (sb.toString().isBlank()) {
                throw new IllegalStateException("扫描版 PDF 逐页 OCR 未识别出任何文本");
            }
            return Document.from(sb.toString().trim());
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("扫描版 PDF 渲染失败：" + e.getMessage(), e);
        }
    }

    /** 需要做 OCR 兜底的图片扩展名（与 KB 解析白名单保持一致，另兼容 tif/tiff） */
    private static boolean isOcrCandidate(String fileName) {
        return fileName.endsWith(".jpg") || fileName.endsWith(".jpeg") || fileName.endsWith(".png")
                || fileName.endsWith(".bmp") || fileName.endsWith(".gif") || fileName.endsWith(".webp")
                || fileName.endsWith(".tif") || fileName.endsWith(".tiff");
    }

    /**
     * 状态回写：显式 set 全部关注列（updateById 会忽略 null 字段，导致 error_msg 清不掉）
     */
    private void saveDocState(AiDocument doc) {
        documentService.update(new LambdaUpdateWrapper<AiDocument>()
                .eq(AiDocument::getId, doc.getId())
                .set(AiDocument::getStatus, doc.getStatus())
                .set(AiDocument::getErrorMsg, doc.getErrorMsg())
                .set(AiDocument::getChunkCount, doc.getChunkCount())
                .set(AiDocument::getUpdateTime, LocalDateTime.now()));
    }

    /**
     * 超大块二次切分：超过 chunkSize * oversizeFactor 的分块按字符硬切（不依赖分隔符）。
     * <p>保留原分块 metadata（kb_id/doc_id/file_name），重叠取 chunkOverlap 跨块不丢语义。
     * oversizeFactor<=0 时关闭；chunkSize 非法时原样返回。</p>
     */
    private List<TextSegment> splitOversized(List<TextSegment> segments, AiProperties props) {
        Double factor = props.getContext().getOversizeFactor();
        int chunkSize = props.getRag().getChunkSize() == null ? 500 : props.getRag().getChunkSize();
        int overlap = props.getRag().getChunkOverlap() == null ? 50 : props.getRag().getChunkOverlap();
        if (factor == null || factor <= 0 || chunkSize <= 0) {
            return segments;
        }
        int threshold = (int) (chunkSize * factor);
        List<TextSegment> result = new java.util.ArrayList<>();
        int splitCount = 0;
        for (TextSegment seg : segments) {
            String text = seg.text();
            if (text == null || text.length() <= threshold) {
                result.add(seg);
                continue;
            }
            int step = Math.max(1, chunkSize - overlap);
            for (int start = 0; start < text.length(); start += step) {
                int end = Math.min(text.length(), start + chunkSize);
                result.add(TextSegment.from(text.substring(start, end), seg.metadata()));
                if (end >= text.length()) {
                    break;
                }
            }
            splitCount++;
        }
        if (splitCount > 0) {
            log.info("超大块二次切分：{} 块被拆分，分块总数 {} -> {}", splitCount, segments.size(), result.size());
        }
        return result;
    }

    /**
     * 删除文档时清理其在向量库中的全部分块。
     * <p>防幽灵向量：失败重试 {@value GC_RETRY_MAX} 次，仍失败则登记 Redis 待清理集合
     * （{@value VECTOR_GC_KEY}），后续任意向量操作开头会尝试补删，不阻断业务删除。</p>
     */
    public void removeVectors(String docId) {
        drainPendingVectorDeletes();
        for (int attempt = 1; attempt <= GC_RETRY_MAX; attempt++) {
            try {
                embeddingStore.removeAll(MetadataFilterBuilder.metadataKey("doc_id").isEqualTo(docId));
                return;
            } catch (Exception e) {
                log.error("清理文档向量失败（第 {}/{} 次）docId={}", attempt, GC_RETRY_MAX, docId, e);
                if (attempt < GC_RETRY_MAX) {
                    try {
                        Thread.sleep(GC_RETRY_BACKOFF_MS);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }
        // 重试耗尽：登记待清理，等待后续向量操作补删
        try {
            stringRedisTemplate.opsForSet().add(VECTOR_GC_KEY, docId);
            log.error("文档向量清理重试耗尽，已登记待清理集合 docId={}", docId);
        } catch (Exception e) {
            log.error("登记向量待清理集合失败（Redis 不可用），残留向量需人工处理 docId={}", docId, e);
        }
    }

    /**
     * 补删历史清理失败的向量（每次向量操作开头调用，best-effort，异常不影响主流程）
     */
    private void drainPendingVectorDeletes() {
        try {
            java.util.Set<String> pending = stringRedisTemplate.opsForSet().members(VECTOR_GC_KEY);
            if (pending == null || pending.isEmpty()) {
                return;
            }
            for (String docId : pending) {
                try {
                    embeddingStore.removeAll(MetadataFilterBuilder.metadataKey("doc_id").isEqualTo(docId));
                    stringRedisTemplate.opsForSet().remove(VECTOR_GC_KEY, docId);
                    log.info("补删历史待清理向量成功 docId={}", docId);
                } catch (Exception e) {
                    log.warn("补删历史待清理向量失败，保留登记 docId={}: {}", docId, e.getMessage());
                }
            }
        } catch (Exception e) {
            log.debug("读取向量待清理集合失败（Redis 不可用），跳过补删：{}", e.getMessage());
        }
    }

    private static String abbreviate(String msg) {
        return msg.length() > 500 ? msg.substring(0, 500) : msg;
    }
}
