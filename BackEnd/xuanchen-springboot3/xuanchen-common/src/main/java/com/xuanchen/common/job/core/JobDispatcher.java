package com.xuanchen.common.job.core;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.xuanchen.common.job.JobProperties;
import com.xuanchen.common.job.entity.SysJob;
import com.xuanchen.common.job.mapper.SysJobMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 统一 tick（默认 1s）：扫描 sys_job 到期行 → DB CAS 抢占 → 投递 jobExecutor。
 *
 * <p>单实例抢占靠 UPDATE ... WHERE id=? AND (next_run_time IS NULL OR = oldNext) 的 affected=1 判定；
 * 多实例下只有一个实例能抢到，天然避免重复执行。NULL next_run_time 表示「尽快执行」。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
@Slf4j
@Component
public class JobDispatcher {

    private final SysJobMapper jobMapper;
    private final JobRunner jobRunner;
    private final JobProperties props;
    private final org.springframework.core.task.TaskExecutor dispatchExecutor;

    public JobDispatcher(SysJobMapper jobMapper, JobRunner jobRunner, JobProperties props,
                         @Qualifier("xcJobDispatchExecutor") org.springframework.core.task.TaskExecutor dispatchExecutor) {
        this.jobMapper = jobMapper;
        this.jobRunner = jobRunner;
        this.props = props;
        this.dispatchExecutor = dispatchExecutor;
    }

    @Scheduled(fixedDelayString = "${xuanchen.job.tick-ms:1000}")
    public void tick() {
        if (!props.isEnabled()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        List<SysJob> due = jobMapper.selectList(new QueryWrapper<SysJob>()
                .eq("enabled", 1)
                .eq("dead_flag", 0)
                .and(w -> w.isNull("next_run_time").or().le("next_run_time", now))
                .last("LIMIT " + props.getBatchSize()));
        for (SysJob job : due) {
            // 镜像模式下扫描器行由镜像行直驱，派发阶段直接跳过（不 CAS / 不写日志 / 不投递）。
            // 这样防双跑不依赖扫描器行的 enabled，启动校准也无需覆盖运维在页面上的启停。
            if (props.isBusinessMirror() && props.getMirrorScanCodes() != null
                    && props.getMirrorScanCodes().contains(job.getJobCode())) {
                continue;
            }
            LocalDateTime oldNext = job.getNextRunTime();
            LocalDateTime next = JobNextTime.computeNext(job, now, props.getZone());
            UpdateWrapper<SysJob> uw = new UpdateWrapper<SysJob>().eq("id", job.getId());
            if (oldNext == null) {
                uw.isNull("next_run_time");
            } else {
                uw.eq("next_run_time", oldNext);
            }
            uw.set("last_run_time", now).set("next_run_time", next);
            int n = jobMapper.update(null, uw);
            if (n == 1) {
                JobExecutionContext ctx = new JobExecutionContext();
                ctx.setJobCode(job.getJobCode());
                ctx.setSysJob(job);
                ctx.setTriggerType(1);
                ctx.setRetryTimes(job.getFailCount() == null ? 0 : job.getFailCount());
                ctx.setInstanceId(props.getInstanceId());
                ctx.setParams(parseParams(job.getParams()));
                dispatchExecutor.execute(() -> jobRunner.run(ctx));
            }
        }
    }

    private Map<String, Object> parseParams(String params) {
        if (params == null || params.isBlank()) {
            return java.util.Collections.emptyMap();
        }
        try {
            Map<String, Object> map = com.xuanchen.common.utils.JsonUtils.fromJson(params,
                    new com.fasterxml.jackson.core.type.TypeReference<java.util.Map<String, Object>>() {
                    });
            return map == null ? java.util.Collections.emptyMap() : map;
        } catch (Exception e) {
            return java.util.Collections.emptyMap();
        }
    }
}
