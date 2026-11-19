package com.xuanchen.common.job.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xuanchen.common.job.JobProperties;
import com.xuanchen.common.job.core.JobExecutionContext;
import com.xuanchen.common.job.core.JobNextTime;
import com.xuanchen.common.job.core.JobRunner;
import com.xuanchen.common.job.entity.SysJob;
import com.xuanchen.common.job.entity.LogJob;
import com.xuanchen.common.job.mapper.LogJobMapper;
import com.xuanchen.common.job.mapper.SysJobMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 调度管理业务能力：列表、执行日志、编辑、手动触发、死信恢复、日志清理。
 * 双端鉴权在 controller 层（sb3 @RequiresRoles / sb4 @PreAuthorize），此处不感知。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
@Slf4j
@Service
public class JobAdminService {

    private final SysJobMapper jobMapper;
    private final LogJobMapper logMapper;
    private final JobProperties props;
    private final JobRunner jobRunner;
    private final TaskExecutor dispatchExecutor;

    public JobAdminService(SysJobMapper jobMapper, LogJobMapper logMapper, JobProperties props,
                           JobRunner jobRunner,
                           @Qualifier("xcJobDispatchExecutor") TaskExecutor dispatchExecutor) {
        this.jobMapper = jobMapper;
        this.logMapper = logMapper;
        this.props = props;
        this.jobRunner = jobRunner;
        this.dispatchExecutor = dispatchExecutor;
    }

    public IPage<SysJob> pageList(SysJob query, long pageNo, long pageSize) {
        QueryWrapper<SysJob> qw = new QueryWrapper<>();
        if (query != null) {
            if (query.getJobCode() != null && !query.getJobCode().isBlank()) {
                qw.like("job_code", query.getJobCode());
            }
            if (query.getJobName() != null && !query.getJobName().isBlank()) {
                qw.like("job_name", query.getJobName());
            }
            if (query.getJobGroup() != null && !query.getJobGroup().isBlank()) {
                qw.eq("job_group", query.getJobGroup());
            }
            if (query.getEnabled() != null) {
                qw.eq("enabled", query.getEnabled());
            }
            if (query.getDeadFlag() != null) {
                qw.eq("dead_flag", query.getDeadFlag());
            }
        }
        qw.eq("del_flag", 0).orderByAsc("job_group", "job_code");
        return jobMapper.selectPage(new Page<>(pageNo, pageSize), qw);
    }

    public IPage<LogJob> logPage(String jobCode, Integer status, long pageNo, long pageSize) {
        QueryWrapper<LogJob> qw = new QueryWrapper<>();
        if (jobCode != null && !jobCode.isBlank()) {
            qw.eq("job_code", jobCode);
        }
        if (status != null) {
            qw.eq("status", status);
        }
        qw.orderByDesc("start_time");
        return logMapper.selectPage(new Page<>(pageNo, pageSize), qw);
    }

    /** 编辑：更新可调字段并立即按新 cron/间隔重算下次时间 */
    public boolean edit(SysJob dto) {
        if (dto == null || dto.getId() == null || dto.getId().isBlank()) {
            return false;
        }
        SysJob existing = jobMapper.selectById(dto.getId());
        if (existing == null) {
            return false;
        }
        existing.setJobName(dto.getJobName());
        existing.setJobGroup(dto.getJobGroup());
        existing.setCron(dto.getCron() == null || dto.getCron().isBlank() ? null : dto.getCron());
        existing.setFixedDelayMs(dto.getFixedDelayMs());
        existing.setEnabled(dto.getEnabled());
        existing.setAllowConcurrent(dto.getAllowConcurrent());
        existing.setLockTtlSeconds(dto.getLockTtlSeconds());
        existing.setTimeoutSeconds(dto.getTimeoutSeconds());
        existing.setRetryMax(dto.getRetryMax());
        existing.setRetryBackoffSeconds(dto.getRetryBackoffSeconds());
        existing.setMisfirePolicy(dto.getMisfirePolicy());
        existing.setOwner(dto.getOwner());
        existing.setRemark(dto.getRemark());
        existing.setParams(dto.getParams());
        existing.setUpdateTime(LocalDateTime.now());
        // 改了 cron/间隔立即生效：按新配置重算下次时间
        existing.setNextRunTime(JobNextTime.computeNext(existing, LocalDateTime.now(), props.getZone()));
        return jobMapper.updateById(existing) > 0;
    }

    /** 手动触发一次（triggerType=2），不打乱既定节奏（不修改 next_run_time） */
    public boolean run(String jobCode) {
        SysJob job = jobMapper.selectOne(new QueryWrapper<SysJob>().eq("job_code", jobCode));
        if (job == null) {
            return false;
        }
        JobExecutionContext ctx = new JobExecutionContext();
        ctx.setJobCode(job.getJobCode());
        ctx.setSysJob(job);
        ctx.setTriggerType(2);
        ctx.setRetryTimes(job.getFailCount() == null ? 0 : job.getFailCount());
        ctx.setInstanceId(props.getInstanceId());
        ctx.setParams(java.util.Collections.emptyMap());
        dispatchExecutor.execute(() -> jobRunner.run(ctx));
        log.info("[JOB] 手动触发 jobCode={}", jobCode);
        return true;
    }

    /** 死信恢复：清空失败计数与死信标记，立即排一次 */
    public boolean resume(String jobCode) {
        int n = jobMapper.update(null, new UpdateWrapper<SysJob>()
                .eq("job_code", jobCode)
                .set("dead_flag", 0).set("fail_count", 0).set("dead_time", null)
                .set("next_run_time", LocalDateTime.now()).set("update_time", LocalDateTime.now()));
        return n > 0;
    }

    /**
     * 启用 / 停用：只改 enabled 与下次执行时间，不触碰失败计数与死信标记。
     * 启用时按 cron/间隔重算 next_run_time（避免停用期间累积的过期时间导致启用瞬间补跑）；
     * 停用时不改时间，Dispatcher 查询条件带 enabled=1，下轮起不再捞取。
     * 已提交到 worker 的执行不中断（不打断本次运行）；死信任务启用后仍需 /resume 才会执行。
     */
    public boolean toggle(String jobCode, Integer enabled) {
        if (jobCode == null || jobCode.isBlank() || enabled == null || (enabled != 0 && enabled != 1)) {
            return false;
        }
        SysJob job = jobMapper.selectOne(new QueryWrapper<SysJob>().eq("job_code", jobCode));
        if (job == null) {
            return false;
        }
        LocalDateTime now = LocalDateTime.now();
        UpdateWrapper<SysJob> uw = new UpdateWrapper<SysJob>()
                .eq("job_code", jobCode)
                .set("enabled", enabled)
                .set("update_time", now);
        if (enabled == 1) {
            job.setEnabled(1);
            uw.set("next_run_time", JobNextTime.computeNext(job, now, props.getZone()));
        }
        int n = jobMapper.update(null, uw);
        log.info("[JOB] {} jobCode={}", enabled == 1 ? "启用" : "停用", jobCode);
        return n > 0;
    }

    /** 清理执行日志（按保留天数，可选 jobCode） */
    public int cleanLog(String jobCode, Integer days) {
        int d = (days == null || days <= 0) ? props.getLogRetentionDays() : days;
        LocalDateTime threshold = LocalDateTime.now().minusDays(d);
        QueryWrapper<LogJob> qw = new QueryWrapper<LogJob>().lt("create_time", threshold);
        if (jobCode != null && !jobCode.isBlank()) {
            qw.eq("job_code", jobCode);
        }
        return logMapper.delete(qw);
    }

    /** 死信批量重放：恢复全部死信任务（清 dead_flag/fail_count，立即排一次），返回恢复行数 */
    public int replayDeadLetters() {
        return jobMapper.update(null, new UpdateWrapper<SysJob>()
                .eq("dead_flag", 1)
                .set("dead_flag", 0).set("fail_count", 0).set("dead_time", null)
                .set("next_run_time", LocalDateTime.now()).set("update_time", LocalDateTime.now()));
    }

    /** 执行耗时看板：近 days 天按任务聚合执行次数 / 成功 / 失败 / 平均与最大耗时（days 上限 90） */
    public List<Map<String, Object>> logStats(int days) {
        int d = days <= 0 ? 7 : Math.min(days, 90);
        return logMapper.selectStats(LocalDateTime.now().minusDays(d));
    }

    /** 启动注册（供 controller 触发，无需重启） */
    public void registrySync() {
        // JobRegistry 在应用启动时已执行；此处保留扩展点
    }
}
