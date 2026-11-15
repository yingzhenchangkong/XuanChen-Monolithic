package com.xuanchen.common.task;

import java.nio.file.Path;

/**
 * 导出产物收尾：把临时文件持久化（如上传 MinIO）并生成下载地址。
 *
 * <p>common 不感知存储实现，由业务模块注入（见 filemanage 模块的
 * ExportArtifactUploader）；临时文件本体由 AsyncExportManager 统一删除。</p>
 *
 * @author XuanChen
 * @date 2026-11-12
 */
@FunctionalInterface
public interface ExportFinisher {

    /**
     * 持久化导出文件
     *
     * @param tempFile     导出生成的临时文件
     * @param downloadName 下载文件名（含扩展名）
     * @return 下载结果（文件名 + 下载地址）
     */
    ExportResult finish(Path tempFile, String downloadName) throws Exception;
}
