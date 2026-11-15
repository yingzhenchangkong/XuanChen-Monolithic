package com.xuanchen.common.job.handler;

import com.xuanchen.common.cache.CacheDomains;
import com.xuanchen.common.cache.CacheSupport;
import com.xuanchen.common.job.annotation.XcJob;
import com.xuanchen.common.job.core.JobExecutionContext;
import com.xuanchen.common.job.core.JobHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 缓存定时全量对齐：覆盖 DBA 直改库等绕过业务入口的变更。
 * 原 CacheSupport.scheduledReconcile 的 @Scheduled 已迁移到本 Handler 由统一调度驱动。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
@Slf4j
@Component
@RequiredArgsConstructor
@XcJob(code = "cacheReconcile", name = "缓存全量对齐", group = "cache", type = 1,
        cron = "0 0 * * * ?", lockTtlSeconds = 120, timeoutSeconds = 600,
        retryMax = 2, retryBackoffSeconds = 300, owner = "admin",
        remark = "递增各域版本号使旧缓存键失效，覆盖绕过业务入口的库变更")
public class CacheReconcileHandler implements JobHandler {

    private final CacheSupport cacheSupport;

    @Override
    public void execute(JobExecutionContext ctx) {
        for (String domain : CacheDomains.ALL) {
            cacheSupport.bump(domain);
        }
        log.info("[JOB] cacheReconcile 完成，已递增 {} 个域版本", CacheDomains.ALL.length);
    }
}
