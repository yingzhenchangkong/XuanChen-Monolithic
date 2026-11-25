package com.xuanchen.filemanage.controller;

import com.xuanchen.common.entity.Result;
import com.xuanchen.common.utils.FileSecurityUtil;
import com.xuanchen.common.utils.UploadPathUtil;
import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.unit.DataSize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

import lombok.extern.slf4j.Slf4j;

/**
 * 控制器 --> 文件管理
 *
 * @author XuanChen
 * @date 2025-04-21
 */
@Slf4j
@RestController
@RequestMapping("/filemanage")
public class FileManageController {
    @Value("${xuanchen.path.upload}")
    private String uploadPath;

    /**
     * 启动时规范化为绝对路径并预建目录：配置错误/目录不可写在启动日志中即可发现，
     * 避免首次上传才报"文件保存失败"；后续落盘/读取统一使用该实例
     */
    private Path uploadRoot;

    @PostConstruct
    public void initUploadRoot() {
        uploadRoot = UploadPathUtil.resolve(uploadPath);
        try {
            Files.createDirectories(uploadRoot);
            log.info("文件上传根目录初始化成功: {}", uploadRoot);
        } catch (IOException e) {
            //不阻断启动（部分部署可能暂不使用上传），但必须明确告警
            log.error("文件上传根目录不可用: {}，请检查 xuanchen.path.upload 配置与目录权限", uploadRoot, e);
        }
    }

    /**
     * 上传文件大小上限（DataSize 格式，如 5MB）
     */
    @Value("${xuanchen.upload.max-size:5MB}")
    private String maxSize;

    /**
     * 扩展名 -> Content-Type 兜底映射（部分环境 Files.probeContentType 返回 null）。
     * 图片之外补齐媒体类（视频/音频）与 pdf：本地存储静态端点内联预览需要正确的 MIME，
     * 否则浏览器对 video/audio/pdf 按 octet-stream 处理会触发下载而不是播放/渲染。
     */
    private static final Map<String, String> INLINE_CONTENT_TYPES = new HashMap<>();

    static {
        INLINE_CONTENT_TYPES.put("jpg", "image/jpeg");
        INLINE_CONTENT_TYPES.put("jpeg", "image/jpeg");
        INLINE_CONTENT_TYPES.put("png", "image/png");
        INLINE_CONTENT_TYPES.put("gif", "image/gif");
        INLINE_CONTENT_TYPES.put("webp", "image/webp");
        INLINE_CONTENT_TYPES.put("bmp", "image/bmp");
        INLINE_CONTENT_TYPES.put("svg", "image/svg+xml");
        INLINE_CONTENT_TYPES.put("pdf", "application/pdf");
        INLINE_CONTENT_TYPES.put("txt", "text/plain;charset=UTF-8");
        INLINE_CONTENT_TYPES.put("md", "text/plain;charset=UTF-8");
        INLINE_CONTENT_TYPES.put("csv", "text/plain;charset=UTF-8");
        INLINE_CONTENT_TYPES.put("json", "application/json;charset=UTF-8");
        INLINE_CONTENT_TYPES.put("mp4", "video/mp4");
        INLINE_CONTENT_TYPES.put("mov", "video/quicktime");
        INLINE_CONTENT_TYPES.put("webm", "video/webm");
        INLINE_CONTENT_TYPES.put("ogg", "audio/ogg");
        INLINE_CONTENT_TYPES.put("mp3", "audio/mpeg");
        INLINE_CONTENT_TYPES.put("wav", "audio/wav");
        INLINE_CONTENT_TYPES.put("flac", "audio/flac");
        INLINE_CONTENT_TYPES.put("m4a", "audio/mp4");
    }

    /**
     * 通用 文件上传（当前业务仅允许图片：头像）
     * 安全约束：
     * 1. customPath 逐段白名单校验，拒绝绝对路径/盘符/“..”/编码穿越/非法字符；
     * 2. 原始文件名剥离客户端路径，强制要求主名+扩展名，扩展名限图片白名单；
     * 3. 服务端大小校验；
     * 4. 文件头魔数识别真实类型，必须与扩展名一致，防止改后缀绕过；
     * 5. 存储文件名由服务端生成，落盘路径必须包含在上传根目录之内。
     *
     * @param request
     * @return 入库用相对路径
     */
    @PostMapping(value = "/upload")
    public Result<String> upload(HttpServletRequest request) {
        //1、校验业务子目录
        String subPath;
        try {
            subPath = FileSecurityUtil.sanitizeSubPath(request.getParameter("customPath"));
        } catch (IllegalArgumentException e) {
            return badRequest("上传目录非法：" + e.getMessage());
        }

        //2、获取并校验上传文件对象
        MultipartFile multipartFile = null;
        if (request instanceof MultipartHttpServletRequest multipartRequest) {
            multipartFile = multipartRequest.getFile("file");
        }
        if (multipartFile == null || multipartFile.isEmpty()) {
            return badRequest("上传文件不能为空！");
        }

        //3、文件名与扩展名白名单
        String ext;
        String originalFilename;
        try {
            originalFilename = FileSecurityUtil.stripClientPath(multipartFile.getOriginalFilename());
            ext = FileSecurityUtil.normalizeImageExt(FileSecurityUtil.extensionOf(originalFilename));
        } catch (IllegalArgumentException e) {
            return badRequest(e.getMessage());
        }

        //4、文件大小校验
        long maxBytes = DataSize.parse(maxSize).toBytes();
        if (multipartFile.getSize() > maxBytes) {
            return badRequest("文件大小超出限制（最大 " + maxSize + "）！");
        }

        //5、读取内容并用魔数识别真实类型
        byte[] fileBytes;
        try {
            fileBytes = multipartFile.getBytes();
        } catch (IOException e) {
            return Result.error("文件读取失败，请重试！");
        }
        String realExt = FileSecurityUtil.detectImageExt(fileBytes);
        if (realExt == null || !realExt.equals(ext)) {
            return badRequest("文件内容不是合法图片，禁止上传！");
        }

        //6、按“原文件名_年月日时分秒毫秒.ext”生成存储名，根目录 containment 校验后落盘；
        //   同一毫秒同名上传时追加短随机后缀，避免互相覆盖
        String storedName;
        try {
            storedName = FileSecurityUtil.buildTimestampedStoredName(originalFilename, realExt);
        } catch (IllegalArgumentException e) {
            return badRequest(e.getMessage());
        }
        String dbRelativePath = subPath.isEmpty() ? storedName : subPath + "/" + storedName;
        Path target;
        try {
            target = FileSecurityUtil.resolveUnderRoot(uploadRoot, dbRelativePath);
        } catch (IllegalArgumentException e) {
            return badRequest(e.getMessage());
        }
        if (Files.exists(target)) {
            storedName = FileSecurityUtil.buildTimestampedStoredName(originalFilename, realExt,
                    FileSecurityUtil.shortHexSuffix());
            dbRelativePath = subPath.isEmpty() ? storedName : subPath + "/" + storedName;
            try {
                target = FileSecurityUtil.resolveUnderRoot(uploadRoot, dbRelativePath);
            } catch (IllegalArgumentException e) {
                return badRequest(e.getMessage());
            }
        }
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, fileBytes);
        } catch (IOException e) {
            return Result.error("文件保存失败，请重试！");
        }
        return Result.success("上传成功", dbRelativePath);
    }

    /**
     * 预览图片 / 媒体 / 下载文件
     * 安全约束：相对路径经规范化后必须仍位于上传根目录内（拒绝“..”、绝对路径、编码穿越、符号链接逃逸）；
     * 图片/媒体/pdf/文本按 inline 参数内联预览（无参数时图片等白名单类型默认 inline），其余以 attachment 下载。
     *
     * @param request
     * @param response
     */
    @GetMapping(value = "/static/**")
    public void view(HttpServletRequest request, HttpServletResponse response) {
        //容器已对 URL 完成一次解码，此处禁止再次 URLDecoder.decode（双重解码会把 %252e%252e 还原成 .. 形成绕过）
        String relPath = extractPathFromPattern(request);
        if (relPath == null || relPath.isBlank()) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        Path root = uploadRoot;
        Path target;
        try {
            target = FileSecurityUtil.resolveUnderRoot(root, relPath);
        } catch (IllegalArgumentException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        if (!Files.isRegularFile(target)) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        //toRealPath 解析符号链接后再次校验，防止链接逃逸
        Path rootReal;
        Path targetReal;
        try {
            rootReal = root.toRealPath();
            targetReal = target.toRealPath();
        } catch (IOException e) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        if (!targetReal.startsWith(rootReal)) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        String fileName = targetReal.getFileName().toString();
        String ext;
        try {
            ext = FileSecurityUtil.extensionOf(fileName);
        } catch (IllegalArgumentException e) {
            ext = "";
        }
        String contentType = INLINE_CONTENT_TYPES.getOrDefault(ext, "application/octet-stream");
        //LocalStorageService#previewUrl 生成的地址带 inline 参数：true=内联预览（图片/媒体/pdf/文本），
        //false=强制下载；历史链接无参数时保持旧行为（按扩展名映射内联）
        String inlineParam = request.getParameter("inline");
        boolean inline = inlineParam != null
                ? Boolean.parseBoolean(inlineParam)
                : INLINE_CONTENT_TYPES.containsKey(ext);
        String encodedName = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");

        response.setContentType(contentType);
        response.setHeader("Content-Disposition",
                (inline ? "inline" : "attachment") + "; filename*=UTF-8''" + encodedName);
        try {
            response.setContentLengthLong(Files.size(targetReal));
            try (OutputStream outputStream = response.getOutputStream()) {
                Files.copy(targetReal, outputStream);
            }
            response.flushBuffer();
        } catch (IOException e) {
            //客户端中断等写入异常无需处理
        }
    }

    private static Result<String> badRequest(String msg) {
        return Result.badRequest(msg);
    }

    /**
     * 把指定URL后的字符串全部截断当成参数
     * 这么做是为了防止URL中包含中文或者特殊字符（/等）时，匹配不了的问题
     *
     * @param request
     * @return
     */
    private static String extractPathFromPattern(final HttpServletRequest request) {
        String path = (String) request.getAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE);
        String bestMatchPattern = (String) request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        return new AntPathMatcher().extractPathWithinPattern(bestMatchPattern, path);
    }
}
