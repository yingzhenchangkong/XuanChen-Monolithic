package com.xuanchen.api.task;

import com.xuanchen.api.entity.ApiCollect;
import com.xuanchen.api.service.IApiCollectService;
import com.xuanchen.common.job.JobProperties;
import com.xuanchen.common.job.annotation.XcJob;
import com.xuanchen.common.job.core.JobExecutionContext;
import com.xuanchen.common.job.core.JobHandler;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 采集任务调度器：扫描 api_collect 中到期任务并直驱执行（游标推进 / 退避 / 死信由服务层落库）。
 *
 * <p>由统一调度中心驱动（@XcJob，cron 0/5 * * * * ? 真正秒级生效）。
 * 多实例单执行由调度器 DB CAS + Redis 锁保证，本类不再逐任务加锁（仅单实例扫描）。
 *
 * <p>扫描到多个到期任务时并发执行（专属小池，避免复用 worker 池造成自等待死锁），
 * 单个慢速工业读取不再阻塞同批其他任务；整批等待上限 9 分钟，留余量给 JobRunner 的 600s 外层超时。
 *
 * @author XuanChen
 * @date 2026-11-14
 */
@Slf4j
@Component
@XcJob(code = "apiCollectScan", name = "采集任务扫描", group = "api", type = 2,
        cron = "0/5 * * * * ?", lockTtlSeconds = 600, timeoutSeconds = 600,
        retryMax = 3, retryBackoffSeconds = 300, owner = "admin",
        remark = "扫描 api_collect 到期任务并直驱执行")
public class ApiCollectScanHandler implements JobHandler {

    /** 并发度：工业读取多为 IO 等待，4 路足够且不致打爆设备/线程池 */
    private static final int SCAN_PARALLELISM = 4;
    /** 整批等待上限，略小于 JobRunner 外层 600s，确保能正常收尾而非被外层强杀 */
    private static final long BATCH_WAIT_SECONDS = 540;

    private final ExecutorService scanExecutor = Executors.newFixedThreadPool(SCAN_PARALLELISM, new ThreadFactory() {
        private final AtomicInteger seq = new AtomicInteger(1);

        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "xc-collect-scan-" + seq.getAndIncrement());
            t.setDaemon(true);
            return t;
        }
    });

    @Autowired
    private IApiCollectService collectService;
    @Autowired
    private JobProperties jobProps;

    @Override
    public void execute(JobExecutionContext ctx) {
        // P2 镜像模式：api_collect 到期行由镜像行（apiCollect:<id>）直驱，扫描器退出防双跑
        if (jobProps.isBusinessMirror()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        List<ApiCollect> dueList;
        try {
            dueList = collectService.listDueTasks(now);
        } catch (Exception e) {
            log.error("[JOB] apiCollectScan 扫描到期任务失败", e);
            return;
        }
        if (dueList.isEmpty()) {
            return;
        }
        // 并发执行到期任务：每个 future 内部吞掉自身异常，保证互不拖累
        CompletableFuture<?>[] futures = dueList.stream()
                .map(task -> CompletableFuture.runAsync(() -> {
                    try {
                        collectService.runTask(task, now);
                    } catch (Exception e) {
                        log.error("[JOB] apiCollectScan 任务执行失败 id={} name={}", task.getId(), task.getName(), e);
                    }
                }, scanExecutor))
                .toArray(CompletableFuture[]::new);
        try {
            CompletableFuture.allOf(futures).get(BATCH_WAIT_SECONDS, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.warn("[JOB] apiCollectScan 等待批次完成中断/超时，已提交 {} 个任务", dueList.size(), e);
        }
        log.info("[JOB] apiCollectScan 处理 {} 个到期任务（并发度 {}）", dueList.size(), SCAN_PARALLELISM);
    }

    @PreDestroy
    public void shutdown() {
        scanExecutor.shutdown();
        try {
            if (!scanExecutor.awaitTermination(30, TimeUnit.SECONDS)) {
                scanExecutor.shutdownNow();
            }
        } catch (InterruptedException e) {
            scanExecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
