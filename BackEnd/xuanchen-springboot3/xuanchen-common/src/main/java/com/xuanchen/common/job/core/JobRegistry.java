package com.xuanchen.common.job.core;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.xuanchen.common.job.JobProperties;
import com.xuanchen.common.job.annotation.XcJob;
import com.xuanchen.common.job.entity.SysJob;
import com.xuanchen.common.job.mapper.SysJobMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeansException;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 启动注册：扫描所有 {@link JobHandler} Bean，按 {@link XcJob} 注解 upsert sys_job。
 * 仅补缺失（job_code 不存在才插入），不覆盖 DBA 在页面改过的 cron / 启停等字段。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
@Slf4j
@Component
@Order(1) // 先注册系统任务行，供业务镜像 reconcile(@Order(2)) 做启停校准
public class JobRegistry implements ApplicationRunner, ApplicationContextAware {

    private final SysJobMapper jobMapper;
    private final JobProperties props;
    private ApplicationContext applicationContext;

    public JobRegistry(SysJobMapper jobMapper, JobProperties props) {
        this.jobMapper = jobMapper;
        this.props = props;
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
    }

    @Override
    public void run(ApplicationArguments args) {
        sync();
    }

    public void sync() {
        if (!props.isEnabled()) {
            log.info("[JOB] 调度已关闭（xuanchen.job.enabled=false），跳过任务注册");
            return;
        }
        var handlers = applicationContext.getBeansOfType(JobHandler.class);
        int added = 0;
        for (JobHandler handler : handlers.values()) {
            XcJob ann = handler.getClass().getAnnotation(XcJob.class);
            if (ann == null || !ann.register()) {
                // register=false：镜像通用 handler（apiScheduleTask 等），不注册独立 sys_job 行
                continue;
            }
            SysJob existing = jobMapper.selectOne(
                    new QueryWrapper<SysJob>().eq("job_code", ann.code()));
            if (existing == null) {
                SysJob job = toJob(ann);
                job.setNextRunTime(JobNextTime.computeNext(job, LocalDateTime.now(), props.getZone()));
                job.setCreateTime(LocalDateTime.now());
                jobMapper.insert(job);
                added++;
                log.info("[JOB] 注册新任务 code={} name={}", ann.code(), ann.name());
            }
        }
        if (added > 0) {
            log.info("[JOB] 共注册 {} 个新任务", added);
        }
    }

    private SysJob toJob(XcJob ann) {
        SysJob job = new SysJob();
        job.setJobCode(ann.code());
        job.setJobName(ann.name());
        job.setJobGroup(ann.group());
        job.setJobType(ann.type());
        job.setHandler(ann.code());
        job.setParams(ann.params());
        job.setCron(ann.cron().isEmpty() ? null : ann.cron());
        job.setFixedDelayMs(ann.fixedDelayMs() <= 0 ? null : ann.fixedDelayMs());
        job.setEnabled(ann.enabled() ? 1 : 0);
        job.setAllowConcurrent(ann.allowConcurrent() ? 1 : 0);
        job.setLockTtlSeconds(ann.lockTtlSeconds());
        job.setTimeoutSeconds(ann.timeoutSeconds());
        job.setRetryMax(ann.retryMax());
        job.setRetryBackoffSeconds(ann.retryBackoffSeconds());
        job.setMisfirePolicy(ann.misfirePolicy());
        job.setFailCount(0);
        job.setDeadFlag(0);
        job.setOwner(ann.owner());
        job.setRemark(ann.remark());
        job.setDelFlag(0);
        return job;
    }
}
