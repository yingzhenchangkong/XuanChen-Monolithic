package com.xuanchen.api.task;

import com.xuanchen.api.entity.ApiCollect;
import com.xuanchen.api.service.IApiCollectService;
import com.xuanchen.common.job.annotation.XcJob;
import com.xuanchen.common.job.core.JobExecutionContext;
import com.xuanchen.common.job.core.JobHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 采集任务调度器：扫描 api_collect 中到期任务并直驱执行（游标推进 / 退避 / 死信由服务层落库）。
 *
 * <p>由统一调度中心驱动（@XcJob，cron 0/5 * * * * ? 真正秒级生效）。
 * 多实例单执行由调度器 DB CAS + Redis 锁保证，本类不再逐任务加锁（仅单实例扫描）。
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

    @Autowired
    private IApiCollectService collectService;
    @Autowired
    private com.xuanchen.common.job.JobProperties jobProps;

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
        for (ApiCollect task : dueList) {
            try {
                collectService.runTask(task, now);
            } catch (Exception e) {
                log.error("[JOB] apiCollectScan 任务执行失败 id={} name={}", task.getId(), task.getName(), e);
            }
        }
        if (!dueList.isEmpty()) {
            log.info("[JOB] apiCollectScan 处理 {} 个到期任务", dueList.size());
        }
    }
}
