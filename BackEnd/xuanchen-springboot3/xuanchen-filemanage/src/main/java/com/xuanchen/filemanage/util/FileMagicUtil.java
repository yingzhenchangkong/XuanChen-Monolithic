package com.xuanchen.filemanage.util;

import com.xuanchen.common.utils.FileSecurityUtil;

import java.util.Set;

/**
 * 工具类-->通用文件魔数识别（文件中心专用，图片魔数复用 FileSecurityUtil）
 * 白名单校验规则：扩展名必须在 GENERAL_ALLOW 内，且扩展名必须能被文件头真实类型集合覆盖，
 * 防止改后缀绕过；纯文本类（txt/md/csv/json）无稳定魔数，仅限白名单直接放行。
 *
 * @author XuanChen
 * @date 2026-10-25
 */
public final class FileMagicUtil {

    private FileMagicUtil() {
    }

    /**
     * 媒体类扩展名（浏览器原生可播的容器格式，供文件中心在线预览）。
     * 大小限制与普通文件分开（xuanchen.fileinfo.media-max-size，默认 1GB），
     * 上传校验与分片任务校验共用本集合，勿在其他类重复维护。
     */
    public static final Set<String> MEDIA_EXTS = Set.of(
            "mp4", "mov", "webm", "ogg", "mp3", "wav", "flac", "m4a");

    public static boolean isMediaExt(String ext) {
        return ext != null && MEDIA_EXTS.contains(ext);
    }

    /**
     * 通用上传允许的扩展名总白名单
     */
    public static final Set<String> GENERAL_ALLOW = Set.of(
            "jpg", "jpeg", "png", "gif", "webp", "bmp",
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
            "txt", "md", "csv", "json", "zip", "rar", "7z",
            "svg", "dwg", "dxf",
            //Tika 可解析的文档格式（知识库导入用）
            "html", "htm", "xml", "eml", "msg", "epub", "odt", "rtf",
            //媒体类与 MEDIA_EXTS 保持一致
            "mp4", "mov", "webm", "ogg", "mp3", "wav", "flac", "m4a");

    /**
     * 无稳定魔数、按扩展名直接放行的纯文本类
     */
    private static final Set<String> TEXT_EXT = Set.of("txt", "md", "csv", "json", "svg", "html", "htm", "xml", "eml", "rtf");

    /**
     * 依据文件头识别真实类型集合（同一魔数可能对应多种 Office 扩展名）。
     *
     * @param bytes 文件头（至少 8 字节）
     * @return 可信扩展名集合；无法识别返回空集合
     */
    public static Set<String> detectExtSet(byte[] bytes) {
        if (bytes == null || bytes.length < 8) {
            return Set.of();
        }
        //JPEG: FF D8 FF
        if ((bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return Set.of("jpg", "jpeg");
        }
        //PNG: 89 50 4E 47
        if ((bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47) {
            return Set.of("png");
        }
        //GIF87a/GIF89a
        if (bytes[0] == 'G' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == '8') {
            return Set.of("gif");
        }
        //BMP
        if (bytes[0] == 'B' && bytes[1] == 'M') {
            return Set.of("bmp");
        }
        //WEBP: RIFF....WEBP
        if (bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return Set.of("webp");
        }
        //PDF: %PDF-
        if (bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F' && bytes[4] == '-') {
            return Set.of("pdf");
        }
        //OLE2 复合文档（doc/xls/ppt 老格式）: D0 CF 11 E0 A1 B1 1A E1
        if ((bytes[0] & 0xFF) == 0xD0 && (bytes[1] & 0xFF) == 0xCF && (bytes[2] & 0xFF) == 0x11
                && (bytes[3] & 0xFF) == 0xE0 && (bytes[4] & 0xFF) == 0xA1 && (bytes[5] & 0xFF) == 0xB1
                && (bytes[6] & 0xFF) == 0x1A && (bytes[7] & 0xFF) == 0xE1) {
            return Set.of("doc", "xls", "ppt", "msg");
        }
        //ZIP 系容器（docx/xlsx/pptx/zip/epub/odt）: PK\x03\x04
        if (bytes[0] == 'P' && bytes[1] == 'K' && (bytes[2] & 0xFF) == 0x03 && (bytes[3] & 0xFF) == 0x04) {
            return Set.of("docx", "xlsx", "pptx", "zip", "epub", "odt");
        }
        //RAR: Rar!\x1A\x07
        if (bytes[0] == 'R' && bytes[1] == 'a' && bytes[2] == 'r' && bytes[3] == '!'
                && (bytes[4] & 0xFF) == 0x1A && (bytes[5] & 0xFF) == 0x07) {
            return Set.of("rar");
        }
        //7z: 37 7A BC AF 27 1C
        if ((bytes[0] & 0xFF) == 0x37 && bytes[1] == 'z' && (bytes[2] & 0xFF) == 0xBC
                && (bytes[3] & 0xFF) == 0xAF && (bytes[4] & 0xFF) == 0x27 && (bytes[5] & 0xFF) == 0x1C) {
            return Set.of("7z");
        }
        //DWG：文件头为版本字符串（AC1002~AC1032 / MC0.0 等），统一按 AC/MC 前缀识别
        if (bytes[0] == 'A' && bytes[1] == 'C' && bytes[2] == '1' && Character.isDigit((char) (bytes[3] & 0xFF))) {
            return Set.of("dwg");
        }
        if (bytes[0] == 'M' && bytes[1] == 'C' && bytes[2] == '0') {
            return Set.of("dwg");
        }
        //DXF：ASCII 文本，节头为 "  0\r\nSECTION" / "999" 注释开头，取前 64 字节做启发式
        if (looksLikeDxf(bytes)) {
            return Set.of("dxf");
        }
        //ISO BMFF 容器（mp4/mov/m4a/m4v）：偏移 4 起 "ftyp"，按 brand 细分
        if (bytes[4] == 'f' && bytes[5] == 't' && bytes[6] == 'y' && bytes[7] == 'p') {
            String brand = new String(bytes, 8, 4, java.nio.charset.StandardCharsets.US_ASCII);
            if (brand.startsWith("qt")) {
                return Set.of("mov");
            }
            if (brand.startsWith("M4A") || brand.startsWith("M4B")) {
                return Set.of("m4a");
            }
            return Set.of("mp4", "mov", "m4a");
        }
        //EBML 容器（webm/mkv）: 1A 45 DF A3（白名单只收 webm）
        if ((bytes[0] & 0xFF) == 0x1A && bytes[1] == 0x45 && (bytes[2] & 0xFF) == 0xDF && (bytes[3] & 0xFF) == 0xA3) {
            return Set.of("webm");
        }
        //OGG: "OggS"
        if (bytes[0] == 'O' && bytes[1] == 'g' && bytes[2] == 'g' && bytes[3] == 'S') {
            return Set.of("ogg");
        }
        //WAV: RIFF....WAVE（RIFF 已被 WEBP 分支排除，此处补 WAVE 子类型）
        if (bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'A' && bytes[10] == 'V' && bytes[11] == 'E') {
            return Set.of("wav");
        }
        //FLAC: "fLaC"
        if (bytes[0] == 'f' && bytes[1] == 'L' && bytes[2] == 'a' && bytes[3] == 'C') {
            return Set.of("flac");
        }
        //MP3: "ID3" 标签头或 0xFFEx 帧同步
        if ((bytes[0] == 'I' && bytes[1] == 'D' && bytes[2] == '3')
                || ((bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xE0) == 0xE0)) {
            return Set.of("mp3");
        }
        return Set.of();
    }

    /**
     * DXF 启发式识别：前 4 字符为数字/空白（组码），且前 64 字节内出现 SECTION 关键字
     */
    private static boolean looksLikeDxf(byte[] bytes) {
        char c0 = (char) (bytes[0] & 0xFF);
        char c1 = (char) (bytes[1] & 0xFF);
        boolean groupCodeStart = Character.isDigit(c0) || Character.isWhitespace(c0);
        boolean groupCodeLine2 = Character.isDigit(c1) || Character.isWhitespace(c1);
        if (!groupCodeStart || !groupCodeLine2) {
            return false;
        }
        StringBuilder head = new StringBuilder();
        for (int i = 0; i < Math.min(bytes.length, 64); i++) {
            head.append((char) (bytes[i] & 0xFF));
        }
        return head.toString().contains("SECTION");
    }

    /**
     * 通用上传完整校验：扩展名在总白名单内 + 魔数真实类型覆盖该扩展名（纯文本类除外）。
     *
     * @param originalFilename 已剥离路径的原始文件名
     * @param bytes            文件内容（至少 12 字节）
     * @return 归一化扩展名（jpeg→jpg）
     * @throws IllegalArgumentException 校验不通过
     */
    public static String validateGeneral(String originalFilename, byte[] bytes) {
        String ext = FileSecurityUtil.extensionOf(originalFilename);
        if (!GENERAL_ALLOW.contains(ext)) {
            throw new IllegalArgumentException("不支持的文件类型：" + ext);
        }
        ext = "jpeg".equals(ext) ? "jpg" : ext;
        if (TEXT_EXT.contains(ext)) {
            //纯文本类无稳定魔数，仅限总白名单直接放行
            return ext;
        }
        Set<String> realSet = detectExtSet(bytes);
        if (realSet.isEmpty() || !realSet.contains(ext)) {
            throw new IllegalArgumentException("文件内容与扩展名不符，禁止上传！");
        }
        return ext;
    }
}
