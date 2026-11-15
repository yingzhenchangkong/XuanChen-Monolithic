package com.xuanchen.api.job;

import com.xuanchen.api.entity.ApiSchedule;
import com.xuanchen.api.mapper.ApiScheduleMapper;
import com.xuanchen.api.task.ApiScheduleTask;
import com.xuanchen.common.job.annotation.XcJob;
import com.xuanchen.common.job.core.JobExecutionContext;
import com.xuanchen.common.job.core.JobHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 镜像通用 handler（P2 业务任务收编）：按 params.taskId 执行单个 api_schedule 任务。
 *
 * <p>镜像行 job_code={@code apiSchedule:<id>}、handler={@code apiScheduleTask}，
 * 由 JobRunner 按 sys_job.handler 回退解析到本类（见 JobRunner.run）。
 * 本类 register=false，不注册独立 sys_job 行、不直接被调度。
 *
 * <p>复用 {@link ApiScheduleTask#runOne} 的单任务执行语义（执行 + 业务表时间推进），
 * 与扫描器模式行为一致；业务行已删除时静默结束（等 ApiJobMirrorSync.reconcile 清理镜像）。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
@Slf4j
@Component
@XcJob(code = "apiScheduleTask", name = "接口定时采集单任务", group = "api", type = 2,
        register = false, lockTtlSeconds = 600, timeoutSeconds = 600,
        retryMax = 3, retryBackoffSeconds = 300, owner = "admin",
        remark = "镜像行通用 handler：按 params.taskId 执行单个 api_schedule 任务")
public class ApiScheduleMirrorHandler implements JobHandler {

    @Autowired
    private ApiScheduleTask scheduleTask;
    @Autowired
    private ApiScheduleMapper scheduleMapper;

    @Override
    public void execute(JobExecutionContext ctx) {
        Object taskId = ctx.getParams() == null ? null : ctx.getParams().get("taskId");
        if (taskId == null || taskId.toString().isBlank()) {
            throw new IllegalArgumentException("镜像行缺少 params.taskId，jobCode=" + ctx.getJobCode());
        }
        ApiSchedule sched = scheduleMapper.selectById(taskId.toString());
        if (sched == null) {
            // 业务行已删（@TableLogic 过滤）：不抛错，等 reconcile 清理孤儿镜像
            log.warn("[JOB] apiScheduleTask 业务行不存在，跳过 taskId={}", taskId);
            return;
        }
        scheduleTask.runOne(sched, LocalDateTime.now());
    }
}
