package com.xuanchen.common.job.core;

import com.xuanchen.common.job.entity.SysJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.support.CronExpression;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.concurrent.TimeUnit;

/**
 * 计算下次执行时间：cron 优先，其次 fixedDelayMs，最后兜底 1 小时。
 * 与现有 {@code ApiCollectServiceImpl.cronNext} 思路一致（cron 解析失败回退、不抛异常）。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
@Slf4j
public final class JobNextTime {

    private JobNextTime() {
    }

    public static LocalDateTime computeNext(SysJob job, LocalDateTime now, String zone) {
        String cron = job.getCron();
        if (cron != null && !cron.trim().isEmpty()) {
            try {
                CronExpression expr = CronExpression.parse(cron.trim());
                LocalDateTime next = expr.next(now);
                return next != null ? next : now.plusHours(1);
            } catch (Exception e) {
                log.warn("[JOB] cron 解析失败，回退 1 小时后重试 cron={}", cron, e);
                return now.plusHours(1);
            }
        }
        Long fixed = job.getFixedDelayMs();
        if (fixed != null && fixed > 0) {
            return now.plus(fixed, TimeUnit.MILLISECONDS.toChronoUnit());
        }
        return now.plusHours(1);
    }

    /** 退避：backoff * 2^(n-1)，上限 1 小时 */
    public static LocalDateTime backoffNext(int retryBackoffSeconds, int failCount, LocalDateTime now) {
        int n = Math.max(1, failCount);
        long seconds = (long) retryBackoffSeconds * (1L << Math.min(n - 1, 10));
        seconds = Math.min(seconds, 3600L);
        return now.plusSeconds(seconds);
    }

    /** 工具方法：把 zone 字符串解析为 ZoneId，非法值回退 Asia/Shanghai */
    public static ZoneId zoneId(String zone) {
        try {
            return ZoneId.of(zone);
        } catch (Exception e) {
            return ZoneId.of("Asia/Shanghai");
        }
    }
}
