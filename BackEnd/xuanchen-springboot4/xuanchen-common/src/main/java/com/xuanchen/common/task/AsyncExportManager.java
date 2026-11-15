package com.xuanchen.common.task;

import com.xuanchen.common.exception.BusinessException;
import com.xuanchen.common.utils.JsonUtils;
import com.xuanchen.common.utils.RedisUtil;
import com.xuanchen.common.utils.StringUtil;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.LongConsumer;

/**
 * 异步导出任务管理器：后台线程执行导出 + Redis 进度上报。
 *
 * <p>进度 key：xc:task:export:{taskId}。RUNNING 期间 TTL 600 秒并随进度更新续期，
 * 服务中断后残留进度自动清理；终态 TTL 1800 秒（与 MinIO 预签名 URL 有效期相当），
 * 供前端轮询拿到下载地址后自然过期。</p>
 *
 * <p>多实例部署时进度在 Redis 全局可见，但导出产物上传到 MinIO（或本地存储），
 * 下载地址与实例无关，轮询/下载可命中任意实例。</p>
 *
 * @author XuanChen
 * @date 2026-11-12
 */
@Slf4j
@Component
public class AsyncExportManager {

    private static final String KEY_PREFIX = "xc:task:export:";
    /** RUNNING 期间 TTL：每次进度更新续期，服务中断后残留进度在此时间内自动清理 */
    private static final long TTL_RUNNING_SECONDS = 600;
    /** 终态 TTL：与 MinIO 预签名 URL 默认有效期（30 分钟）相当 */
    private static final long TTL_DONE_SECONDS = 1800;
    /** 单实例并发导出上限 */
    private static final int MAX_CONCURRENT = 3;
    /** 排队上限：超出直接拒绝，避免任务无界堆积 */
    private static final int MAX_QUEUED = 20;

    private final RedisUtil redisUtil;
    private final ExecutorService executor = new ThreadPoolExecutor(
            MAX_CONCURRENT, MAX_CONCURRENT, 60L, TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(MAX_QUEUED),
            r -> {
                Thread t = new Thread(r, "async-export");
                t.setDaemon(true);
                return t;
            },
            new ThreadPoolExecutor.AbortPolicy());

    public AsyncExportManager(RedisUtil redisUtil) {
        this.redisUtil = redisUtil;
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdown();
    }

    /**
     * 提交异步导出任务
     *
     * @param taskName 任务名（即下载文件名，不含扩展名）
     * @param job      导出作业（写临时文件 + 汇报进度）
     * @param finisher 产物收尾（上传存储并生成下载地址）
     * @return taskId（用于轮询进度）
     */
    public String submit(String taskName, ExportJob job, ExportFinisher finisher) {
        String taskId = UUID.randomUUID().toString().replace("-", "");
        ExportTaskProgress progress = new ExportTaskProgress();
        progress.setTaskId(taskId);
        progress.setName(taskName);
        progress.setStatus(ExportTaskProgress.STATUS_RUNNING);
        progress.setProcessed(0L);
        save(progress, TTL_RUNNING_SECONDS);
        try {
            executor.execute(() -> run(taskId, taskName, job, finisher));
        } catch (RejectedExecutionException e) {
            markFailed(progress, "导出任务繁忙，请稍后再试！");
            throw new BusinessException(500, "导出任务繁忙，请稍后再试！");
        }
        return taskId;
    }

    /**
     * 读取任务进度；任务不存在或已过期返回 null
     */
    public ExportTaskProgress getProgress(String taskId) {
        if (StringUtil.isEmpty(taskId)) {
            return null;
        }
        try {
            Object value = redisUtil.get(KEY_PREFIX + taskId);
            if (value instanceof String json && StringUtil.isNotEmpty(json)) {
                return JsonUtils.fromJson(json, ExportTaskProgress.class);
            }
        } catch (Exception e) {
            log.warn("[EXPORT-TASK] 读取导出进度失败 taskId={}", taskId);
        }
        return null;
    }

    private void run(String taskId, String taskName, ExportJob job, ExportFinisher finisher) {
        ExportTaskProgress progress = new ExportTaskProgress();
        progress.setTaskId(taskId);
        progress.setName(taskName);
        progress.setStatus(ExportTaskProgress.STATUS_RUNNING);
        progress.setProcessed(0L);
        Path tempFile = null;
        try {
            Path dir = Paths.get(System.getProperty("java.io.tmpdir"), "xuanchen-export");
            Files.createDirectories(dir);
            tempFile = Files.createTempFile(dir, "export-", ".xlsx");
            LongConsumer rows = count -> {
                progress.setProcessed(count);
                save(progress, TTL_RUNNING_SECONDS);
            };
            job.produce(tempFile, rows);
            String downloadName = taskName + ".xlsx";
            ExportResult result = finisher.finish(tempFile, downloadName);
            progress.setStatus(ExportTaskProgress.STATUS_SUCCESS);
            progress.setFileName(result.getFileName());
            progress.setDownloadUrl(result.getDownloadUrl());
            save(progress, TTL_DONE_SECONDS);
            log.info("[EXPORT-TASK] 导出完成 taskId={} name={} processed={} url已生成",
                    taskId, taskName, progress.getProcessed());
        } catch (Exception e) {
            log.error("[EXPORT-TASK] 导出任务失败 taskId={} name={}", taskId, taskName, e);
            markFailed(progress, e.getMessage() == null ? "导出失败" : e.getMessage());
        } finally {
            if (tempFile != null) {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (Exception ignore) {
                    // 清理失败不影响结果，交给系统临时目录清理机制
                }
            }
        }
    }

    private void markFailed(ExportTaskProgress progress, String error) {
        progress.setStatus(ExportTaskProgress.STATUS_FAILED);
        progress.setError(error);
        save(progress, TTL_DONE_SECONDS);
    }

    private void save(ExportTaskProgress progress, long ttlSeconds) {
        try {
            redisUtil.set(KEY_PREFIX + progress.getTaskId(), JsonUtils.toJson(progress), ttlSeconds);
        } catch (Exception e) {
            log.warn("[EXPORT-TASK] 写入导出进度失败 taskId={} status={}",
                    progress.getTaskId(), progress.getStatus());
        }
    }
}
