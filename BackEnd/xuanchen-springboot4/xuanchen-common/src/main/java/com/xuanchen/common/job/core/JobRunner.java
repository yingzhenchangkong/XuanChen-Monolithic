package com.xuanchen.common.job.core;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.xuanchen.common.job.JobProperties;
import com.xuanchen.common.job.annotation.XcJob;
import com.xuanchen.common.job.entity.SysJob;
import com.xuanchen.common.job.entity.SysJobLog;
import com.xuanchen.common.job.mapper.SysJobLogMapper;
import com.xuanchen.common.job.mapper.SysJobMapper;
import com.xuanchen.common.job.support.JobAlert;
import com.xuanchen.common.job.support.JobLock;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.ApplicationContext;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * 统一执行模板：加锁 → 记日志 → 超时控制 → 执行 → 成功/失败/超时/死信 → 推进下次时间。
 *
 * <p>失败策略抽象自 {@code ApiCollectServiceImpl.markFailure}（指数退避 + 死信 + 首次死信告警），
 * 失败时按 retryBackoff*2^(n-1)（上限 1h）顺延；超 retryMax 进入死信并告警。
 * 多实例双保险：DB CAS 已抢占（Dispatcher），Redis 锁为辅助；Redis 故障由 JobLock 降级放行。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
@Slf4j
@Component
public class JobRunner {

    private final SysJobMapper jobMapper;
    private final SysJobLogMapper logMapper;
    private final JobLock jobLock;
    private final JobAlert jobAlert;
    private final JobProperties props;
    private final AsyncTaskExecutor workerExecutor;
    private final ApplicationContext applicationContext;

    private final Map<String, JobHandler> handlerByCode = new ConcurrentHashMap<>();

    public JobRunner(SysJobMapper jobMapper, SysJobLogMapper logMapper, JobLock jobLock,
                    JobAlert jobAlert, JobProperties props,
                    @Qualifier("xcJobWorkerExecutor") AsyncTaskExecutor workerExecutor,
                    ApplicationContext applicationContext) {
        this.jobMapper = jobMapper;
        this.logMapper = logMapper;
        this.jobLock = jobLock;
        this.jobAlert = jobAlert;
        this.props = props;
        this.workerExecutor = workerExecutor;
        this.applicationContext = applicationContext;
    }

    @PostConstruct
    public void init() {
        applicationContext.getBeansOfType(JobHandler.class).forEach((name, h) -> {
            XcJob a = h.getClass().getAnnotation(XcJob.class);
            if (a != null) {
                handlerByCode.put(a.code(), h);
            }
        });
    }

    public void run(JobExecutionContext ctx) {
        SysJob job = ctx.getSysJob();
        String code = job.getJobCode();
        long start = System.currentTimeMillis();

        // 1. 锁（Redis 故障降级放行，靠 DB CAS 兜底）
        boolean locked = jobLock.tryLock(code,
                Math.max(job.getLockTtlSeconds() == null ? 300 : job.getLockTtlSeconds(),
                        job.getTimeoutSeconds() == null ? 300 : job.getTimeoutSeconds()));
        if (!locked) {
            writeLog(ctx, 4, start, "未获取到分布式锁（其他实例执行中）", null);
            return;
        }

        String logId = null;
        try {
            // 2. 落 RUNNING 日志
            SysJobLog log = new SysJobLog();
            log.setJobId(job.getId());
            log.setJobCode(code);
            log.setInstanceId(props.getInstanceId());
            log.setTriggerType(ctx.getTriggerType());
            log.setRetryTimes(ctx.getRetryTimes());
            log.setStartTime(LocalDateTime.now());
            log.setCreateTime(LocalDateTime.now());
            log.setStatus(0);
            logMapper.insert(log);
            logId = log.getId();

            // 3. 执行（worker 线程 + 超时）
            JobHandler resolved = handlerByCode.get(code);
            if (resolved == null && job.getHandler() != null && !job.getHandler().isBlank()) {
                // 回退：镜像行（job_code=apiSchedule:<id> 等）按 sys_job.handler 字段解析通用 handler，
                // 单任务标识由 ctx.params.taskId 携带
                resolved = handlerByCode.get(job.getHandler());
            }
            final JobHandler handler = resolved;
            if (handler == null) {
                throw new IllegalStateException("未找到 jobCode=" + code + " 对应的 JobHandler");
            }
            Future<?> future = workerExecutor.submit(() -> {
                try {
                    handler.execute(ctx);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
                return null;
            });
            try {
                future.get(job.getTimeoutSeconds() == null ? 300 : job.getTimeoutSeconds(), TimeUnit.SECONDS);
                onSuccess(job, ctx, start, logId);
            } catch (TimeoutException te) {
                future.cancel(true);
                onFail(job, ctx, start, logId, 3, "执行超时（"
                        + (job.getTimeoutSeconds() == null ? 300 : job.getTimeoutSeconds()) + "s）");
            } catch (ExecutionException ee) {
                Throwable cause = ee.getCause() != null ? ee.getCause() : ee;
                onFail(job, ctx, start, logId, 2, stack(cause));
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                onFail(job, ctx, start, logId, 2, stack(ie));
            }
        } catch (Exception e) {
            // 非执行异常（如 handler 未找到）：记失败，不影响锁释放
            onFail(job, ctx, start, logId, 2, stack(e));
        } finally {
            jobLock.unlock(code);
        }
    }

    private void onSuccess(SysJob job, JobExecutionContext ctx, long start, String logId) {
        long cost = System.currentTimeMillis() - start;
        if (logId != null) {
            logMapper.update(null, new UpdateWrapper<SysJobLog>()
                    .eq("id", logId).set("end_time", LocalDateTime.now())
                    .set("duration_ms", cost).set("status", 1));
        }
        jobMapper.update(null, new UpdateWrapper<SysJob>()
                .eq("id", job.getId())
                .set("fail_count", 0).set("dead_flag", 0).set("last_status", 1)
                .set("last_duration_ms", cost).set("last_error", null)
                .set("last_run_time", LocalDateTime.now()));
        log.info("[JOB] {} 完成，耗时 {} ms", job.getJobCode(), cost);
    }

    private void onFail(SysJob job, JobExecutionContext ctx, long start, String logId, int status, String error) {
        long cost = System.currentTimeMillis() - start;
        int failCount = (job.getFailCount() == null ? 0 : job.getFailCount()) + 1;
        int retryMax = job.getRetryMax() == null ? props.getDefaultRetryMax() : job.getRetryMax();
        int retryBackoff = job.getRetryBackoffSeconds() == null ? props.getDefaultRetryBackoffSeconds() : job.getRetryBackoffSeconds();
        boolean dead = failCount > retryMax;
        LocalDateTime now = LocalDateTime.now();

        if (logId != null) {
            logMapper.update(null, new UpdateWrapper<SysJobLog>()
                    .eq("id", logId).set("end_time", now).set("duration_ms", cost)
                    .set("status", status).set("error_msg", truncate(error, 2000)));
        }
        UpdateWrapper<SysJob> uw = new UpdateWrapper<SysJob>().eq("id", job.getId());
        uw.set("fail_count", failCount).set("last_status", status)
                .set("last_duration_ms", cost).set("last_error", truncate(error, 500))
                .set("last_run_time", now);
        if (dead) {
            uw.set("dead_flag", 1).set("dead_time", now).set("next_run_time", null);
            jobMapper.update(null, uw);
            jobAlert.deadLetter(job.getJobCode(), truncate(error, 500));
        } else {
            // 退避顺延，尽快重试
            uw.set("next_run_time", JobNextTime.backoffNext(retryBackoff, failCount, now));
            jobMapper.update(null, uw);
            log.warn("[JOB] {} 执行失败（第 {} 次），{} 后重试：{}", job.getJobCode(), failCount,
                    JobNextTime.backoffNext(retryBackoff, failCount, now), truncate(error, 200));
        }
    }

    private void writeLog(JobExecutionContext ctx, int status, long start, String error, String stack) {
        SysJobLog log = new SysJobLog();
        log.setJobId(ctx.getSysJob().getId());
        log.setJobCode(ctx.getSysJob().getJobCode());
        log.setInstanceId(props.getInstanceId());
        log.setTriggerType(ctx.getTriggerType());
        log.setRetryTimes(ctx.getRetryTimes());
        log.setStartTime(LocalDateTime.now());
        log.setEndTime(LocalDateTime.now());
        log.setDurationMs(System.currentTimeMillis() - start);
        log.setStatus(status);
        log.setErrorMsg(truncate(error + (stack != null ? "\n" + stack : ""), 2000));
        log.setCreateTime(LocalDateTime.now());
        logMapper.insert(log);
    }

    private static String stack(Throwable t) {
        java.io.StringWriter sw = new java.io.StringWriter();
        t.printStackTrace(new java.io.PrintWriter(sw));
        return sw.toString();
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() <= max ? s : s.substring(0, max);
    }
}
