package com.xuanchen.common.job.handler;

import com.xuanchen.common.job.annotation.XcJob;
import com.xuanchen.common.job.core.JobExecutionContext;
import com.xuanchen.common.job.core.JobHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * 导出残留清理：清理异步导出临时目录（java.io.tmpdir/xuanchen-export）中
 * 超过 24 小时的残留文件。
 *
 * <p>AsyncExportManager 正常流程已在 finally 中 Files.deleteIfExists 自删临时文件，
 * 本任务只兜底「服务崩溃 / kill -9 导致 finally 未执行」的孤儿文件，防止 tmpdir 无限膨胀。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
@Slf4j
@Component
@XcJob(code = "exportArtifactClean", name = "导出残留清理", group = "system", type = 1,
        cron = "0 40 3 * * ?", lockTtlSeconds = 600, timeoutSeconds = 600,
        retryMax = 1, retryBackoffSeconds = 600, owner = "admin",
        remark = "兜底清理异步导出临时目录中超过 24 小时的残留文件（正常流程已自删）")
public class ExportArtifactCleanHandler implements JobHandler {

    /** 异步导出临时目录（与 AsyncExportManager 保持一致） */
    static final String EXPORT_DIR_NAME = "xuanchen-export";

    /** 残留判定阈值：修改时间早于 24 小时前才清理（避免误删正在生成的导出文件） */
    private static final long RETAIN_HOURS = 24;

    @Override
    public void execute(JobExecutionContext ctx) {
        Path dir = Paths.get(System.getProperty("java.io.tmpdir"), EXPORT_DIR_NAME);
        if (!Files.isDirectory(dir)) {
            return;
        }
        Instant threshold = Instant.now().minus(RETAIN_HOURS, ChronoUnit.HOURS);
        int removed = 0;
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "export-*")) {
            for (Path file : stream) {
                if (!Files.isRegularFile(file)) {
                    continue;
                }
                try {
                    if (Files.getLastModifiedTime(file).toInstant().isBefore(threshold)
                            && Files.deleteIfExists(file)) {
                        removed++;
                    }
                } catch (IOException e) {
                    log.warn("[JOB] exportArtifactClean 删除失败 file={}", file, e);
                }
            }
        } catch (IOException e) {
            log.warn("[JOB] exportArtifactClean 遍历目录失败 dir={}", dir, e);
            return;
        }
        if (removed > 0) {
            log.info("[JOB] exportArtifactClean 清理 {} 小时前导出残留文件 {} 个", RETAIN_HOURS, removed);
        }
    }
}
