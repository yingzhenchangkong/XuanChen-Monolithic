package com.xuanchen.common.task;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 导出任务产物（下载文件名 + 下载地址）
 *
 * @author XuanChen
 * @date 2026-11-12
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExportResult {

    /** 下载文件名（含扩展名） */
    private String fileName;
    /** 下载地址（MinIO 预签名 URL 或本地静态地址） */
    private String downloadUrl;
    /** 文件字节数 */
    private long sizeBytes;
}
