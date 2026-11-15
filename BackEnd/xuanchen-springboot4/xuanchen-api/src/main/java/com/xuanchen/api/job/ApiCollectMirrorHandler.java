package com.xuanchen.api.job;

import com.xuanchen.api.entity.ApiCollect;
import com.xuanchen.api.mapper.ApiCollectMapper;
import com.xuanchen.api.service.IApiCollectService;
import com.xuanchen.common.job.annotation.XcJob;
import com.xuanchen.common.job.core.JobExecutionContext;
import com.xuanchen.common.job.core.JobHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 镜像通用 handler（P2 业务任务收编）：按 params.taskId 执行单个 api_collect 任务。
 *
 * <p>镜像行 job_code={@code apiCollect:<id>}、handler={@code apiCollectTask}，
 * 由 JobRunner 按 sys_job.handler 回退解析到本类（见 JobRunner.run）。
 * 本类 register=false，不注册独立 sys_job 行、不直接被调度。
 *
 * <p>异常直接抛出交由统一 JobRunner 做重试/退避/死信/告警（sys_job 层）；
 * 业务层游标推进与退避（markFailure/markSuccess）仍由 runTask 落 api_collect，
 * 两层台账并存、互不覆盖。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
@Slf4j
@Component
@XcJob(code = "apiCollectTask", name = "采集单任务执行", group = "api", type = 2,
        register = false, lockTtlSeconds = 600, timeoutSeconds = 600,
        retryMax = 3, retryBackoffSeconds = 300, owner = "admin",
        remark = "镜像行通用 handler：按 params.taskId 执行单个 api_collect 任务")
public class ApiCollectMirrorHandler implements JobHandler {

    @Autowired
    private IApiCollectService collectService;
    @Autowired
    private ApiCollectMapper collectMapper;

    @Override
    public void execute(JobExecutionContext ctx) {
        Object taskId = ctx.getParams() == null ? null : ctx.getParams().get("taskId");
        if (taskId == null || taskId.toString().isBlank()) {
            throw new IllegalArgumentException("镜像行缺少 params.taskId，jobCode=" + ctx.getJobCode());
        }
        ApiCollect task = collectMapper.selectById(taskId.toString());
        if (task == null) {
            // 业务行已删（@TableLogic 过滤）：不抛错，等 reconcile 清理孤儿镜像
            log.warn("[JOB] apiCollectTask 业务行不存在，跳过 taskId={}", taskId);
            return;
        }
        collectService.runTask(task, LocalDateTime.now());
    }
}
