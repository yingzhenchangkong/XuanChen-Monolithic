package com.xuanchen.common.job.handler;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.xuanchen.common.job.JobProperties;
import com.xuanchen.common.job.annotation.XcJob;
import com.xuanchen.common.job.core.JobExecutionContext;
import com.xuanchen.common.job.core.JobHandler;
import com.xuanchen.common.job.entity.SysJobLog;
import com.xuanchen.common.job.mapper.SysJobLogMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 自举任务：按保留天数清理 sys_job_log，避免日志表无限增长。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
@Slf4j
@Component
@RequiredArgsConstructor
@XcJob(code = "jobLogClean", name = "执行日志清理", group = "system", type = 1,
        cron = "0 20 3 * * ?", lockTtlSeconds = 600, timeoutSeconds = 600,
        retryMax = 1, retryBackoffSeconds = 600, owner = "admin",
        remark = "清理超过保留天数的 sys_job_log")
public class JobLogCleanHandler implements JobHandler {

    private final SysJobLogMapper logMapper;
    private final JobProperties props;

    @Override
    public void execute(JobExecutionContext ctx) {
        LocalDateTime threshold = LocalDateTime.now().minusDays(props.getLogRetentionDays());
        int removed = logMapper.delete(new QueryWrapper<SysJobLog>().lt("create_time", threshold));
        log.info("[JOB] jobLogClean 清理 {} 天前执行日志 {} 条", props.getLogRetentionDays(), removed);
    }
}
