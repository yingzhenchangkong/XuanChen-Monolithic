package com.xuanchen.ai.job;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xuanchen.ai.entity.AiQuota;
import com.xuanchen.ai.service.IAiQuotaService;
import com.xuanchen.common.job.annotation.XcJob;
import com.xuanchen.common.job.core.JobExecutionContext;
import com.xuanchen.common.job.core.JobHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * AI 配额清理：删除超过保留天数的 ai_quota 按日计数行。
 *
 * <p>ai_quota 每用户每天一行（对话链路 tryConsume 写入），无逻辑删；
 * 本任务按天滚动清理，防止表无限膨胀。用量明细如需长期留存，
 * 建议由用量看板导出后再清理。</p>
 *
 * @author XuanChen
 * @date 2026-11-21
 */
@Slf4j
@Component
@RequiredArgsConstructor
@XcJob(code = "aiQuotaClean", name = "AI配额清理", group = "ai", type = 1,
        cron = "0 50 3 * * ?", lockTtlSeconds = 600, timeoutSeconds = 600,
        retryMax = 1, retryBackoffSeconds = 600, owner = "admin",
        remark = "清理超过保留天数（默认90天）的 ai_quota 按日计数行")
public class AiQuotaCleanHandler implements JobHandler {

    /** 配额行保留天数：仅保留最近 90 天 */
    private static final int RETAIN_DAYS = 90;

    private final IAiQuotaService quotaService;

    @Override
    public void execute(JobExecutionContext ctx) {
        String cutoff = LocalDate.now().minusDays(RETAIN_DAYS).format(DateTimeFormatter.ISO_LOCAL_DATE);
        boolean removed = quotaService.remove(new LambdaQueryWrapper<AiQuota>()
                .lt(AiQuota::getQuotaDate, cutoff));
        log.info("[JOB] aiQuotaClean 清理 {} 之前 ai_quota 配额行：{}", cutoff, removed ? "完成" : "无数据");
    }
}
