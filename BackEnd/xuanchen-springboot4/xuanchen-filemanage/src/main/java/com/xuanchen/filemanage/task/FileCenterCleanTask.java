package com.xuanchen.filemanage.task;

import com.xuanchen.common.job.annotation.XcJob;
import com.xuanchen.common.job.core.JobExecutionContext;
import com.xuanchen.common.job.core.JobHandler;
import com.xuanchen.filemanage.service.IFileChunkService;
import com.xuanchen.filemanage.service.IFileInfoService;
import com.xuanchen.filemanage.service.IFileShareService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 文件中心清理任务（回收站超期彻底删除 + 过期共享撤销 + 分片上传超期清理）。
 *
 * <p>由统一调度中心驱动（@XcJob），不再自带 @Scheduled。多实例单执行由调度器的
 * DB CAS + Redis 锁（key=xc:lock:job:fileClean）保证；MinIO 对象删除与引用计数在
 * 单实例下才安全。
 *
 * @author XuanChen
 * @date 2026-10-25
 */
@Slf4j
@Component
@XcJob(code = "fileClean", name = "文件中心清理", group = "file", type = 1,
        cron = "0 0 3 * * ?", lockTtlSeconds = 1800, timeoutSeconds = 1800,
        retryMax = 3, retryBackoffSeconds = 300, owner = "admin",
        remark = "回收站超期删除 + 过期共享撤销 + 分片上传超期清理")
public class FileCenterCleanTask implements JobHandler {

    private final IFileInfoService fileInfoService;
    private final IFileShareService fileShareService;
    private final IFileChunkService fileChunkService;

    @Value("${xuanchen.fileinfo.recycle-keep-days:30}")
    private int recycleKeepDays;

    public FileCenterCleanTask(IFileInfoService fileInfoService, IFileShareService fileShareService,
                              IFileChunkService fileChunkService) {
        this.fileInfoService = fileInfoService;
        this.fileShareService = fileShareService;
        this.fileChunkService = fileChunkService;
    }

    @Override
    public void execute(JobExecutionContext ctx) {
        cleanOnce();
    }

    private void cleanOnce() {
        try {
            int revoked = fileShareService.revokeExpired();
            if (revoked > 0) {
                log.info("[JOB] fileClean 过期共享撤销完成：{} 条", revoked);
            }
        } catch (Exception e) {
            log.error("[JOB] fileClean 过期共享撤销失败", e);
        }
        try {
            int cleaned = fileInfoService.cleanExpiredRecycle(recycleKeepDays);
            if (cleaned > 0) {
                log.info("[JOB] fileClean 回收站超期清理完成：{} 条（保留 {} 天）", cleaned, recycleKeepDays);
            }
        } catch (Exception e) {
            log.error("[JOB] fileClean 回收站超期清理失败", e);
        }
        try {
            fileChunkService.clearExpired();
        } catch (Exception e) {
            log.error("[JOB] fileClean 分片上传超期任务清理失败", e);
        }
    }
}
