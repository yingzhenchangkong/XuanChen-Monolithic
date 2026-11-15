package com.xuanchen.api.task;

import com.xuanchen.api.entity.Api;
import com.xuanchen.api.entity.ApiSchedule;
import com.xuanchen.api.mapper.ApiScheduleMapper;
import com.xuanchen.api.service.IApiInvokeService;
import com.xuanchen.api.service.impl.ApiServiceImpl;
import com.xuanchen.common.job.annotation.XcJob;
import com.xuanchen.common.job.core.JobExecutionContext;
import com.xuanchen.common.job.core.JobHandler;
import com.xuanchen.common.utils.StringUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 定时采集调度器：扫描 api_schedule 中到期任务并直接调用执行引擎（不走 HTTP）。
 *
 * <p>由统一调度中心驱动（@XcJob，cron 0/5 * * * * ? 真正秒级生效）。
 * 失败按短退避顺延而非跳到下一 cron 周期；cron 解析失败回退 1 小时（不再 +100 年停摆）。
 *
 * @author XuanChen
 * @date 2026-10-25
 */
@Slf4j
@Component
@XcJob(code = "apiScheduleScan", name = "接口定时采集扫描", group = "api", type = 2,
        cron = "0/5 * * * * ?", lockTtlSeconds = 600, timeoutSeconds = 600,
        retryMax = 3, retryBackoffSeconds = 300, owner = "admin",
        remark = "扫描 api_schedule 到期任务并直驱执行引擎")
public class ApiScheduleTask implements JobHandler {

    @org.springframework.beans.factory.annotation.Autowired
    private ApiServiceImpl apiService;
    @org.springframework.beans.factory.annotation.Autowired
    private IApiInvokeService invokeService;
    @org.springframework.beans.factory.annotation.Autowired
    private ApiScheduleMapper scheduleMapper;
    @org.springframework.beans.factory.annotation.Autowired
    private com.xuanchen.common.job.JobProperties jobProps;

    @Override
    public void execute(JobExecutionContext ctx) {
        // P2 镜像模式：api_schedule 到期行由镜像行（apiSchedule:<id>）直驱，扫描器退出防双跑
        if (jobProps.isBusinessMirror()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        List<ApiSchedule> dueList;
        try {
            dueList = apiService.listDueSchedules(now);
        } catch (Exception e) {
            log.error("[JOB] apiScheduleScan 扫描到期任务失败", e);
            return;
        }
        for (ApiSchedule sched : dueList) {
            runOne(sched, now);
        }
        if (!dueList.isEmpty()) {
            log.info("[JOB] apiScheduleScan 处理 {} 个到期任务", dueList.size());
        }
    }

    /** 单任务执行（public 供镜像 handler ApiScheduleMirrorHandler 复用同一语义） */
    public void runOne(ApiSchedule sched, LocalDateTime now) {
        String apiCode = sched.getApiCode();
        boolean success = false;
        try {
            Api api = invokeService.getPublishedByCode(apiCode);
            if (api == null) {
                log.warn("[JOB] apiScheduleScan 跳过：接口不存在或未发布 code={}", apiCode);
            } else {
                invokeService.execute(api, java.util.Map.of(), IApiInvokeService.TRIGGER_SCHEDULE, true);
                log.info("[JOB] apiScheduleScan 完成 code={}", apiCode);
            }
            success = true;
        } catch (Exception e) {
            log.error("[JOB] apiScheduleScan 执行失败 code={}", apiCode, e);
        } finally {
            try {
                ApiSchedule update = new ApiSchedule();
                update.setId(sched.getId());
                update.setLastRunTime(now);
                update.setNextRunTime(success ? nextTime(sched.getCron(), now) : now.plusMinutes(5));
                scheduleMapper.updateById(update);
            } catch (Exception e) {
                log.error("[JOB] apiScheduleScan 更新执行时间失败 id={}", sched.getId(), e);
            }
        }
    }

    private LocalDateTime nextTime(String cron, LocalDateTime from) {
        if (StringUtil.isEmpty(cron)) {
            return from.plusHours(1);
        }
        try {
            LocalDateTime next = CronExpression.parse(cron).next(from);
            return next == null ? from.plusHours(1) : next;
        } catch (Exception e) {
            log.warn("[JOB] apiScheduleScan cron 解析失败，回退 1 小时 cron={}", cron, e);
            return from.plusHours(1);
        }
    }
}
