package com.xuanchen.system.sysnotice.task;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.xuanchen.common.job.annotation.XcJob;
import com.xuanchen.common.job.core.JobExecutionContext;
import com.xuanchen.common.job.core.JobHandler;
import com.xuanchen.system.sysnotice.constant.NoticeConst;
import com.xuanchen.system.sysnotice.entity.SysNotice;
import com.xuanchen.system.sysnotice.service.ISysNoticePublishService;
import com.xuanchen.system.sysnotice.service.ISysNoticeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 定时发布调度器：扫描到点的「待发布」通知并逐条发布。
 *
 * <p>由统一调度中心驱动（@XcJob，原 30s 固定间隔改为 cron 0/30 * * * * ? 即秒级生效）。
 * 发布动作在 ISysNoticePublishService#publishDue 中带独立事务 + 行锁，单条失败不影响同批次。
 * 失败重试 / 死信 / 告警统一由 JobRunner 负责，本类不再维护内存失败计数。
 *
 * @author XuanChen
 * @date 2026-11-10
 */
@Slf4j
@Component
@XcJob(code = "noticePublish", name = "定时通知发布", group = "system", type = 1,
        cron = "0/30 * * * * ?", lockTtlSeconds = 60, timeoutSeconds = 120,
        retryMax = 3, retryBackoffSeconds = 120, owner = "admin",
        remark = "扫描到点待发布通知并逐条发布")
public class NoticeScheduleTask implements JobHandler {

    /** 单轮最多处理条数，避免一次捞出过多导致长事务 */
    private static final int BATCH_SIZE = 100;

    private final ISysNoticeService noticeService;
    private final ISysNoticePublishService publishService;

    public NoticeScheduleTask(ISysNoticeService noticeService, ISysNoticePublishService publishService) {
        this.noticeService = noticeService;
        this.publishService = publishService;
    }

    @Override
    public void execute(JobExecutionContext ctx) {
        List<SysNotice> dueList;
        try {
            dueList = noticeService.list(new QueryWrapper<SysNotice>()
                    .select("id")
                    .eq("status", NoticeConst.STATUS_PENDING)
                    .eq("publish_type", NoticeConst.PUBLISH_TYPE_SCHEDULED)
                    .isNotNull("publish_time")
                    .le("publish_time", LocalDateTime.now())
                    .last("LIMIT " + BATCH_SIZE));
        } catch (Exception e) {
            log.error("[JOB] noticePublish 扫描到期通知失败", e);
            return;
        }
        int processed = 0;
        for (SysNotice notice : dueList) {
            processed++;
            try {
                publishService.publishDue(notice.getId());
            } catch (Exception e) {
                log.error("[JOB] noticePublish 处理通知失败 noticeId={}", notice.getId(), e);
            }
        }
        if (processed > 0) {
            log.info("[JOB] noticePublish 本轮处理 {} 条到期通知", processed);
        }
    }
}
