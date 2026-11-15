package com.xuanchen.filemanage.storage;

import com.xuanchen.common.task.ExportResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * 异步导出产物上传器-->把导出临时文件落入文件中心存储并生成下载地址。
 *
 * <p>供各业务模块的导出收尾（ExportFinisher）注入使用；对象键规范：
 * export/yyyyMM/uuid_下载名，与附件同桶（defaultBucket）。产物为临时文件，
 * 依赖 MinIO 生命周期策略或人工定期清理 export/ 前缀。</p>
 *
 * @author XuanChen
 * @date 2026-11-12
 */
@Component
@RequiredArgsConstructor
public class ExportArtifactUploader {

    private static final String OBJECT_KEY_PREFIX = "export/";
    private static final String XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final StorageService storageService;
    private final StorageProperties storageProperties;

    /**
     * 上传导出文件
     *
     * @param tempFile     导出生成的临时文件
     * @param downloadName 下载文件名（含扩展名，如「操作日志导出.xlsx」）
     * @return 下载结果（文件名 + 预签名下载地址）
     */
    public ExportResult upload(Path tempFile, String downloadName) throws Exception {
        String bucket = storageProperties.getDefaultBucket();
        String objectKey = OBJECT_KEY_PREFIX
                + DateTimeFormatter.ofPattern("yyyyMM").format(LocalDate.now())
                + "/" + UUID.randomUUID().toString().replace("-", "")
                + "_" + downloadName;
        long size = Files.size(tempFile);
        try (InputStream in = Files.newInputStream(tempFile)) {
            storageService.put(bucket, objectKey, in, size, XLSX_MIME);
        }
        // inline=false：浏览器直接下载而非内联打开；预签名 URL 有效期与进度 TTL 相当
        String url = storageService.previewUrl(bucket, objectKey, downloadName, false, XLSX_MIME);
        return new ExportResult(downloadName, url, size);
    }
}
