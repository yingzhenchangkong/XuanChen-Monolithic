package com.xuanchen.ai.kb.rag;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xuanchen.ai.asr.MediaTranscribeService;
import com.xuanchen.ai.kb.entity.AiDocument;
import com.xuanchen.ai.kb.service.IAiDocumentService;
import com.xuanchen.ai.kb.service.IAiKbService;
import com.xuanchen.common.event.FileRecognizeEvent;
import com.xuanchen.filemanage.entity.FileInfo;
import com.xuanchen.filemanage.service.IFileInfoService;
import com.xuanchen.filemanage.service.IFileOcrTextService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

/**
 * 文件识别事件监听器：接收文件中心上传事件，异步 OCR → 回写 file_ocr_text →
 * 可选建知识库文档（fileAndKb 模式，复用已识别文本，不重复识别）。
 *
 * <p>监听器内显式 ingestExecutor.execute()，不依赖 @EnableAsync（本工程未开启），
 * 不阻塞上传 HTTP 线程；OCR 引擎本身 recognize synchronized，天然排队不冲突。</p>
 *
 * @author XuanChen
 * @date 2026-11-23
 */
@Slf4j
@Component
public class FileRecognizeListener {

    @Autowired
    private AiIngestService ingestService;
    @Autowired
    private IFileOcrTextService ocrTextService;
    @Autowired
    private IFileInfoService fileInfoService;
    @Autowired
    private IAiDocumentService documentService;
    @Autowired
    private IAiKbService kbService;
    @Autowired
    @Qualifier("aiIngestExecutor")
    private ThreadPoolTaskExecutor ingestExecutor;
    /** 音视频转写独立池：长任务不能占用普通文档解析队列 */
    @Autowired
    @Qualifier("mediaTranscribeExecutor")
    private ThreadPoolTaskExecutor mediaTranscribeExecutor;
    @Autowired
    private MediaTranscribeService mediaTranscribeService;

    @EventListener(FileRecognizeEvent.class)
    public void onFileUploaded(FileRecognizeEvent event) {
        // 音视频走独立池；图片/PDF 仍走原文档池，两者互不阻塞
        boolean media = MediaTranscribeService.isMedia(event.getFileName());
        ThreadPoolTaskExecutor executor = media ? mediaTranscribeExecutor : ingestExecutor;
        executor.execute(() -> doRecognize(event));
    }

    /** 线程池内执行：OCR → 回写文本 → 可选建库文档 */
    private void doRecognize(FileRecognizeEvent event) {
        String fileId = event.getFileId();
        // filemanage 已 start() 注册 processing；重试路径也已注册，这里不再重复 start
        try {
            String text = ingestService.recognizeFile(fileId);
            if (text == null || text.isBlank()) {
                throw new IllegalStateException("OCR 未识别出文本");
            }
            ocrTextService.success(fileId, text);
            log.info("[OCR] 识别完成 fileId={} chars={} mode={}", fileId, text.length(), event.getMode());

            // 模式②：识别成功后建知识库文档（并行解析走 submitParse，会复用刚写的文本）
            if ("fileAndKb".equals(event.getMode())) {
                createKbDocument(event, fileId);
            }
        } catch (Exception e) {
            log.error("[OCR] 识别失败 fileId={} mode={}", fileId, event.getMode(), e);
            ocrTextService.fail(fileId, e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        }
    }

    /**
     * 建知识库文档：权限校验 + 格式/查重 + 落 pending + submitParse。
     * 失败不回滚已识别的文本——文件中心的 OCR 结果与知识库入库是两个独立产物。
     */
    private void createKbDocument(FileRecognizeEvent event, String fileId) {
        String kbId = event.getKbId();
        if (kbId == null || kbId.isBlank()) {
            log.warn("[OCR] fileAndKb 模式缺 kbId，仅保留文件中心文本 fileId={}", fileId);
            return;
        }
        FileInfo info = fileInfoService.getById(fileId);
        if (info == null) {
            log.warn("[OCR] fileAndKb 模式文件不存在 fileId={}", fileId);
            return;
        }
        try {
            // admin 标志由发布方在 HTTP 线程算好随事件传递（异步线程无安全上下文）
            kbService.requireWritable(kbId, event.getUsername(), event.isAdmin());
        } catch (IllegalArgumentException e) {
            log.warn("[OCR] fileAndKb 模式知识库无写权限 fileId={} kbId={} msg={}", fileId, kbId, e.getMessage());
            return;
        }
        // 一次查询同时判定存在性并取实体（原先 count + getOne 同条件查两次）
        // 重新识别场景：文档已存在，改走重新解析——识别刚写入了新文本，
        // 重新分块+向量化让知识库同步刷新，前端无需再手动点「重新解析」
        AiDocument exist = documentService.getOne(new LambdaQueryWrapper<AiDocument>()
                .eq(AiDocument::getKbId, kbId)
                .eq(AiDocument::getFileId, fileId)
                .last("LIMIT 1"));
        if (exist != null) {
            ingestService.submitParse(exist.getId());
            log.info("[OCR] 文档已存在，自动重新解析刷新向量 fileId={} docId={} kbId={}", fileId, exist.getId(), kbId);
            return;
        }
        AiDocument doc = new AiDocument();
        doc.setKbId(kbId);
        doc.setFileName(info.getOriginalName());
        doc.setFileId(fileId);
        doc.setFileType(info.getExt());
        doc.setFileSize(info.getFileSize());
        doc.setMd5(info.getMd5() == null ? null : info.getMd5().toLowerCase());
        doc.setStatus("pending");
        doc.setChunkCount(0);
        doc.setCreateBy(event.getUsername());
        doc.setCreateName(event.getUsername());
        documentService.save(doc);
        ingestService.submitParse(doc.getId());
        log.info("[OCR] fileAndKb 文档已建 fileId={} docId={} kbId={}", fileId, doc.getId(), kbId);
    }
}
