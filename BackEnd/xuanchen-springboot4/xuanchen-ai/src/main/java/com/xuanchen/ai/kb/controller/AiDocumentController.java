package com.xuanchen.ai.kb.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xuanchen.ai.kb.dto.AiDocImportDTO;
import com.xuanchen.ai.kb.dto.AiDocReparseDTO;
import com.xuanchen.ai.kb.dto.AiDocTextDTO;
import com.xuanchen.ai.kb.entity.AiDocument;
import com.xuanchen.ai.kb.entity.AiKb;
import com.xuanchen.ai.kb.rag.AiIngestService;
import com.xuanchen.ai.kb.service.IAiDocumentService;
import com.xuanchen.ai.kb.service.IAiKbService;
import com.xuanchen.ai.service.ILogAiService;
import com.xuanchen.common.entity.Result;
import com.xuanchen.common.service.IAuthServiceCommon;
import jakarta.servlet.http.HttpServletRequest;
import com.xuanchen.filemanage.entity.FileInfo;
import com.xuanchen.filemanage.service.IFileInfoService;
import com.xuanchen.filemanage.service.IFileOcrTextService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.util.DigestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 控制器-->AI知识库文档（上传/解析/删除）
 *
 * @author XuanChen
 * @date 2026-10-29
 */
@Slf4j
@RestController
@RequestMapping("/ai/kb/doc")
public class AiDocumentController {

    /**
     * 知识库文档统一业务类型：作为 MinIO objectKey 首段（bizType 白名单格式校验通过）
     */
    private static final String BIZ_TYPE = "ai-kb";

    /**
     * 手动录入正文长度上限（字符），防止超大文本一次性打爆向量化
     */
    private static final int TEXT_MAX_CHARS = 200_000;

    /**
     * 文本预览单次最大读取字节数（与文件中心 FileInfoController 预览口径一致）
     */
    private static final int TEXT_PREVIEW_MAX_BYTES = 512 * 1024;

    /**
     * AI 知识库支持解析的文档扩展名白名单（Apache Tika 可抽取文本并适合向量入库的格式）
     * <p>图片格式由进程内 OCR 引擎识别（RapidOcr PP-OCRv4 ONNX，模型随 jar 内置，
     * 配置见 application-ai.yml ocr 段）。压缩包/CAD 等仍在此拦截。</p>
     */
    private static final Set<String> KB_PARSEABLE_EXTS = Set.of(
            "pdf",                                          // PDF（含扫描件，走 OCR）
            "doc", "docx",                                  // Word
            "xls", "xlsx",                                  // Excel
            "ppt", "pptx",                                  // PowerPoint
            "txt", "md", "markdown",                        // 纯文本/Markdown
            "html", "htm", "xml",                           // 网页/XML
            "eml", "msg",                                   // 邮件
            "epub", "odt", "rtf",                           // 电子书/开放文档/富文本
            "jpg", "jpeg", "png", "bmp", "gif", "webp",    // 图片（进程内 OCR 引擎识别）
            "mp4", "mov", "webm", "ogg",                    // 视频（FFmpeg 抽轨 + Vosk 转写）
            "mp3", "wav", "flac", "m4a"                     // 音频（Vosk 离线转写）
    );

    /**
     * 生成给用户的「支持格式列表」展示文案
     */
    private static final String KB_PARSEABLE_DESC = "pdf、doc、docx、xls、xlsx、ppt、pptx、txt、md、html、xml、epub、odt、rtf、eml、msg、jpg、png（图片需 OCR）、mp4、mov、webm、ogg、mp3、wav、flac、m4a（音视频需 ASR）";

    @Autowired
    private IAiKbService kbService;
    @Autowired
    private IAiDocumentService documentService;
    @Autowired
    private AiIngestService ingestService;
    @Autowired
    private IFileInfoService fileInfoService;
    @Autowired
    private IFileOcrTextService ocrTextService;
    @Autowired
    private IAuthServiceCommon authServiceCommon;
    @Autowired
    private ILogAiService auditService;

    /**
     * 分页查询知识库下的文档
     */
    @GetMapping("/list")
    public Result<IPage<AiDocument>> list(AiDocument doc,
                                          @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                          @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                          HttpServletRequest request) {
        if (doc.getKbId() == null || doc.getKbId().isBlank()) {
            return Result.badRequest("缺少知识库ID！");
        }
        try {
            kbService.requireVisible(doc.getKbId(), currentUser(request), isAdmin());
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        }
        return Result.success(documentService.listDoc(new Page<>(pageNo, pageSize), doc));
    }

    /**
     * 上传文档：复用文件中心上传（MinIO/去重/配额/安全校验），随后自动提交异步解析
     */
    @PostMapping("/upload")
    public Result<String> upload(@RequestParam("file") MultipartFile file,
                                 @RequestParam("kbId") String kbId,
                                 HttpServletRequest request) {
        Result<String> kbCheck = checkKbUsable(kbId);
        if (kbCheck != null) {
            return kbCheck;
        }
        String authErr = checkWritable(kbId, request);
        if (authErr != null) {
            return Result.badRequest(authErr);
        }
        //0、知识库可解析格式校验（在文件中心收货之前拦截，避免产生孤儿 file_info 记录）
        String ext = extractExt(file.getOriginalFilename());
        Result<String> extCheck = checkParseableExt(ext);
        if (extCheck != null) {
            return extCheck;
        }
        // 内容指纹查重：在文件中心收货之前拦截，避免拒绝后留下孤儿 file_info 记录
        String md5;
        try {
            md5 = DigestUtils.md5DigestAsHex(file.getBytes());
        } catch (IOException e) {
            return Result.error("读取上传文件失败！");
        }
        AiDocument dup = findDuplicate(kbId, md5);
        if (dup != null) {
            return Result.badRequest("上传失败：相同内容的文档「" + dup.getFileName() + "」已存在于本知识库，请勿重复上传！");
        }
        FileInfo info = fileInfoService.upload(file, BIZ_TYPE, currentUser(request));
        // 图片/扫描 PDF：建 processing 记录，解析线程抽到文本后回写 file_ocr_text，
        // 这样「我的文件 → 识别文字」与知识库问答看到的是同一次识别结果，不重复跑 OCR
        if (isOcrExt(ext)) {
            try {
                ocrTextService.start(info.getId(), info.getOriginalName(), currentUser(request));
            } catch (Exception e) {
                log.warn("[OCR] 建立识别记录失败 fileId={}（不影响知识库解析）", info.getId(), e);
            }
        }
        AiDocument doc = buildDoc(kbId, info, md5);
        documentService.save(doc);
        // 上传即解析：失败可重试，状态前端轮询
        ingestService.submitParse(doc.getId());
        auditService.log(currentUser(request), "doc_upload", "ai-kb",
                doc.getId(), file.getOriginalFilename(), request.getRemoteAddr());
        return Result.success("上传成功，解析中!");
    }

    /**
     * 手动录入知识：正文包装为 txt 复用文件中心字节存储（同一套校验/配额/objectKey），随后自动解析
     */
    @PostMapping("/text")
    public Result<String> text(@RequestBody AiDocTextDTO dto, HttpServletRequest request) {
        if (dto.getKbId() == null || dto.getKbId().isBlank()) {
            return Result.badRequest("缺少知识库ID！");
        }
        Result<String> kbCheck = checkKbUsable(dto.getKbId());
        if (kbCheck != null) {
            return kbCheck;
        }
        String authErr = checkWritable(dto.getKbId(), request);
        if (authErr != null) {
            return Result.badRequest(authErr);
        }
        if (dto.getContent() == null || dto.getContent().isBlank()) {
            return Result.badRequest("正文内容不能为空！");
        }
        if (dto.getContent().length() > TEXT_MAX_CHARS) {
            return Result.badRequest("正文过长（上限 " + TEXT_MAX_CHARS + " 字符），请拆分为多个片段分次录入！");
        }
        String title = dto.getTitle() == null || dto.getTitle().isBlank()
                ? "手动录入-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                : dto.getTitle().trim();
        if (title.length() > 100) {
            title = title.substring(0, 100);
        }
        String username = currentUser(request);
        byte[] bytes = dto.getContent().getBytes(StandardCharsets.UTF_8);
        String md5 = DigestUtils.md5DigestAsHex(bytes);
        AiDocument dup = findDuplicate(dto.getKbId(), md5);
        if (dup != null) {
            return Result.badRequest("录入失败：相同内容的文档「" + dup.getFileName() + "」已存在于本知识库，请勿重复录入！");
        }
        FileInfo info = fileInfoService.store(bytes, title + ".txt", BIZ_TYPE, username);
        AiDocument doc = buildDoc(dto.getKbId(), info, md5);
        documentService.save(doc);
        ingestService.submitParse(doc.getId());
        auditService.log(username, "doc_text", "ai-kb", doc.getId(), title, request.getRemoteAddr());
        return Result.success("录入成功，解析中!");
    }

    /**
     * 从文件中心导入已有文件：不重复上传，按 file_info.id 直接建关联后解析
     * <p>校验：文件存在且未删除、归属当前用户、同一知识库内不重复导入。</p>
     */
    @PostMapping("/importFromCenter")
    public Result<String> importFromCenter(@RequestBody AiDocImportDTO dto, HttpServletRequest request) {
        if (dto.getKbId() == null || dto.getKbId().isBlank()) {
            return Result.badRequest("缺少知识库ID！");
        }
        Result<String> kbCheck = checkKbUsable(dto.getKbId());
        if (kbCheck != null) {
            return kbCheck;
        }
        String authErr = checkWritable(dto.getKbId(), request);
        if (authErr != null) {
            return Result.badRequest(authErr);
        }
        if (dto.getFileIds() == null || dto.getFileIds().isEmpty()) {
            return Result.badRequest("请选择要导入的文件！");
        }
        String username = currentUser(request);
        List<AiDocument> toSave = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        for (String fileId : dto.getFileIds()) {
            FileInfo info = fileInfoService.getById(fileId);
            if (info == null) {
                skipped.add(fileId + "(不存在)");
                continue;
            }
            if (!username.equals(info.getUsername())) {
                skipped.add(info.getOriginalName() + "(仅支持导入本人文件)");
                continue;
            }
            // 知识库可解析格式校验（文件中心的图片/压缩包/CAD 等无法被 Tika 抽取文本）
            String fileExt = info.getExt() == null ? extractExt(info.getOriginalName())
                    : info.getExt().toLowerCase(Locale.ROOT);
            if (!KB_PARSEABLE_EXTS.contains(fileExt)) {
                skipped.add(info.getOriginalName() + "(不支持该格式，仅支持 " + KB_PARSEABLE_DESC + ")");
                continue;
            }
            long dup = documentService.count(new LambdaQueryWrapper<AiDocument>()
                    .eq(AiDocument::getKbId, dto.getKbId())
                    .eq(AiDocument::getFileId, fileId));
            if (dup > 0) {
                skipped.add(info.getOriginalName() + "(已导入过)");
                continue;
            }
            // 内容指纹查重：同一份内容重新上传过（fileId 不同）也拦下
            AiDocument dupByMd5 = findDuplicate(dto.getKbId(), info.getMd5());
            if (dupByMd5 != null) {
                skipped.add(info.getOriginalName() + "(内容与已有文档重复)");
                continue;
            }
            toSave.add(buildDoc(dto.getKbId(), info, info.getMd5()));
        }
        for (AiDocument doc : toSave) {
            documentService.save(doc);
            ingestService.submitParse(doc.getId());
        }
        if (toSave.isEmpty()) {
            return Result.badRequest("没有可导入的文件：" + String.join("、", skipped));
        }
        auditService.log(username, "doc_import", "ai-kb", null,
                "从文件中心导入 " + toSave.size() + " 个文档", request.getRemoteAddr());
        String msg = "成功导入 " + toSave.size() + " 个文档，解析中!";
        if (!skipped.isEmpty()) {
            msg += " 跳过 " + skipped.size() + " 个：" + String.join("、", skipped);
        }
        return Result.success(msg);
    }

    /**
     * 触发（重新）解析：先清旧向量再重新入库，用于失败重试与调参后重建。
     * <p>卡死看护：parsing 状态超过 10 分钟无进展视为解析线程异常中断
     * （典型场景：IDE Debug 断点挂起异步线程），此时允许强制重新入队。</p>
     */
    @PostMapping("/parse")
    public Result<String> parse(@RequestParam("id") String id, HttpServletRequest request) {
        AiDocument doc = documentService.getById(id);
        if (doc == null) {
            return Result.badRequest("文档不存在或已被删除！");
        }
        String authErr = checkWritable(doc.getKbId(), request);
        if (authErr != null) {
            return Result.badRequest(authErr);
        }
        if (isParsingFresh(doc)) {
            return Result.badRequest("正在解析中，请耐心等待（大文档为分钟级任务）！");
        }
        ingestService.submitParse(id);
        auditService.log(currentUser(request), "doc_parse", "ai-kb", id, null, request.getRemoteAddr());
        return Result.success("已提交解析!");
    }

    /**
     * 批量（重新）解析：循环复用单条解析的「卡死看护」逻辑，适合换模型/调参后全量重建。
     * <p>对不存在、已删除、正在解析（且未超 10 分钟卡死阈值）的文档自动跳过，
     * 仅统计成功入队数量，不中断其余文档；返回成功/跳过汇总。</p>
     */
    @PostMapping("/reparseBatch")
    public Result<String> reparseBatch(@RequestBody AiDocReparseDTO dto, HttpServletRequest request) {
        List<String> ids = dto.getIds();
        if (ids == null || ids.isEmpty()) {
            return Result.badRequest("请选择要重新解析的文档！");
        }
        int queued = 0;
        List<String> skipped = new ArrayList<>();
        for (String id : ids) {
            AiDocument doc = documentService.getById(id);
            if (doc == null) {
                skipped.add(id + "(不存在或已删除)");
                continue;
            }
            if (isParsingFresh(doc)) {
                skipped.add(doc.getFileName() + "(解析中，请稍后再试)");
                continue;
            }
            String authErr = checkWritable(doc.getKbId(), request);
            if (authErr != null) {
                return Result.badRequest(authErr);
            }
            ingestService.submitParse(id);
            queued++;
        }
        if (queued == 0) {
            return Result.badRequest("没有可重新解析的文档：" + String.join("、", skipped));
        }
        auditService.log(currentUser(request), "doc_reparse", "ai-kb", null,
                "批量重解析 " + queued + " 个文档：" + String.join(",", ids), request.getRemoteAddr());
        String msg = "已提交 " + queued + " 个文档重新解析，解析中!";
        if (!skipped.isEmpty()) {
            msg += " 跳过 " + skipped.size() + " 个：" + String.join("、", skipped);
        }
        return Result.success(msg);
    }

    /**
     * 原文件预览地址（预签名 URL）：图片/PDF 内联打开，CAD 取带有效期预签名供前端解析渲染。
     * <p>权限口径：文档列表/解析/删除等管理操作同层——能看到该知识库文档即可预览其原文件，
     * 文件中心「我的文件」的属主防线不适用于知识库共享场景，故走 filemanage 内部通道（无属主校验）。</p>
     */
    @GetMapping("/viewUrl")
    public Result<String> viewUrl(@RequestParam("docId") String docId,
                                  @RequestParam(name = "inline", defaultValue = "true") boolean inline,
                                  HttpServletRequest request) {
        AiDocument doc = requireDocWithFile(docId);
        if (doc == null) {
            return Result.badRequest("文档不存在或已被删除！");
        }
        String visibleErr = checkVisible(doc.getKbId(), request);
        if (visibleErr != null) {
            return Result.badRequest(visibleErr);
        }
        try {
            String url = fileInfoService.getUrlInternal(doc.getFileId(), inline);
            auditService.log(currentUser(request), "doc_preview", "ai-kb",
                    doc.getId(), doc.getFileName(), request.getRemoteAddr());
            return Result.success("获取成功!", url);
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            log.error("获取知识库文档预览地址失败 docId={}", docId, e);
            return Result.error("获取预览地址失败，请重试！");
        }
    }

    /**
     * 原文件文本内容（txt/md 预览）：服务端探测/指定编码解码，权限口径同 {@link #viewUrl}。路径避开手动录入 POST /text
     */
    @GetMapping("/textContent")
    public Result<Map<String, Object>> docText(@RequestParam("docId") String docId,
                                               @RequestParam(name = "charset", required = false) String charset,
                                               HttpServletRequest request) {
        AiDocument doc = requireDocWithFile(docId);
        if (doc == null) {
            return Result.badRequest("文档不存在或已被删除！");
        }
        String visibleErr = checkVisible(doc.getKbId(), request);
        if (visibleErr != null) {
            return Result.badRequest(visibleErr);
        }
        try {
            return Result.success("获取成功!", fileInfoService.textContentInternal(doc.getFileId(), charset,
                    TEXT_PREVIEW_MAX_BYTES));
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            log.error("知识库文档文本预览失败 docId={}", docId, e);
            return Result.error("文本预览失败，请重试！");
        }
    }

    /**
     * 预览前置校验：文档存在且关联了文件中心文件，返回文档；否则返回 null
     */
    private AiDocument requireDocWithFile(String docId) {
        if (docId == null || docId.isBlank()) {
            return null;
        }
        AiDocument doc = documentService.getById(docId);
        if (doc == null || doc.getFileId() == null || doc.getFileId().isBlank()) {
            return null;
        }
        return doc;
    }

    /**
     * 卡死看护：parsing 状态且更新时间在过去 10 分钟内，视为正常解析中，禁止重复入队。
     * <p>超过 10 分钟视为解析线程异常中断（典型场景：IDE Debug 断点挂起异步线程），允许强制重新入队。</p>
     */
    private boolean isParsingFresh(AiDocument doc) {
        return "parsing".equals(doc.getStatus()) && doc.getUpdateTime() != null
                && doc.getUpdateTime().isAfter(LocalDateTime.now().minusMinutes(10));
    }

    /**
     * 删除文档（逻辑删除 + 清理向量；MinIO 文件保留在文件中心）
     */
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam("id") String id, HttpServletRequest request) {
        AiDocument doc = documentService.getById(id);
        if (doc == null) {
            return Result.badRequest("文档不存在或已被删除！");
        }
        String authErr = checkWritable(doc.getKbId(), request);
        if (authErr != null) {
            return Result.badRequest(authErr);
        }
        ingestService.removeVectors(id);
        documentService.removeById(id);
        return Result.success("删除成功!");
    }

    /**
     * 写权限校验：失败返回错误 Result，成功返回 null
     */
    private String checkWritable(String kbId, HttpServletRequest request) {
        try {
            kbService.requireWritable(kbId, currentUser(request), isAdmin());
            return null;
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
    }

    /**
     * 读（可见）权限校验：失败返回错误 Result，成功返回 null
     */
    private String checkVisible(String kbId, HttpServletRequest request) {
        try {
            kbService.requireVisible(kbId, currentUser(request), isAdmin());
            return null;
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
    }

    private String currentUser(HttpServletRequest request) {
        return authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
    }

    // sb4 鉴权走 Spring Security：与 sb3 Shiro hasRole("admin") 同构
    private static boolean isAdmin() {
        org.springframework.security.core.Authentication authentication =
                org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_admin".equals(a.getAuthority()));
    }

    /**
     * 知识库可用性校验：存在且启用返回 null，否则返回错误 Result
     */
    private Result<String> checkKbUsable(String kbId) {
        AiKb kb = kbService.getById(kbId);
        if (kb == null) {
            return Result.badRequest("知识库不存在或已被删除！");
        }
        if (kb.getStatus() == null || kb.getStatus() != 1) {
            return Result.badRequest("知识库已停用，请先启用再添加文档！");
        }
        return null;
    }

    /** 图片/PDF/音视频：解析时走 OCR 或 ASR，需要同步登记 file_ocr_text 供文件中心查看 */
    private static boolean isOcrExt(String ext) {
        if (ext == null) {
            return false;
        }
        return switch (ext.toLowerCase(Locale.ROOT)) {
            case "jpg", "jpeg", "png", "bmp", "gif", "webp", "pdf",
                    "mp4", "mov", "webm", "ogg", "mp3", "wav", "flac", "m4a" -> true;
            default -> false;
        };
    }

    /**
     * 知识库可解析格式校验：扩展名在白名单内返回 null，否则返回包含支持格式列表的错误 Result
     */
    private Result<String> checkParseableExt(String ext) {
        if (ext == null || ext.isBlank() || !KB_PARSEABLE_EXTS.contains(ext.toLowerCase(Locale.ROOT))) {
            return Result.badRequest("不支持该文档格式（" + (ext == null ? "未知" : ext) + "），仅支持：" + KB_PARSEABLE_DESC);
        }
        return null;
    }

    /**
     * 从文件名中提取小写扩展名（不含点号），文件名无扩展名时返回空串
     */
    private static String extractExt(String filename) {
        if (filename == null) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    /**
     * 知识库内容查重：同知识库内已有未失败文档的内容指纹（MD5）与本次一致即视为重复。
     * <p>failed 文档放行（视为未入柜，允许重传修复）；跨知识库不去重（各库独立检索范围）。</p>
     */
    private AiDocument findDuplicate(String kbId, String md5) {
        if (md5 == null || md5.isBlank()) {
            return null;
        }
        // 不用 last("LIMIT 1")（方言写死）：uk(kb_id, md5) 语义上至多一行，getOne(false) 安全取首条
        return documentService.getOne(new LambdaQueryWrapper<AiDocument>()
                .eq(AiDocument::getKbId, kbId)
                .eq(AiDocument::getMd5, md5.toLowerCase())
                .ne(AiDocument::getStatus, "failed"), false);
    }

    /**
     * 由文件中心元数据构建待入库文档（pending，解析由线程池异步推进）
     */
    private AiDocument buildDoc(String kbId, FileInfo info, String md5) {
        AiDocument doc = new AiDocument();
        doc.setKbId(kbId);
        doc.setFileName(info.getOriginalName());
        doc.setFileId(info.getId());
        doc.setFileType(info.getExt());
        doc.setFileSize(info.getFileSize());
        // 内容指纹（统一小写，与文件中心 md5Hex 口径一致）
        doc.setMd5(md5 == null ? null : md5.toLowerCase());
        doc.setStatus("pending");
        doc.setChunkCount(0);
        return doc;
    }
}
