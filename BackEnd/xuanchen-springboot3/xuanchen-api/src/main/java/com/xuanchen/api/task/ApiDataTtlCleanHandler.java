package com.xuanchen.api.task;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.xuanchen.api.entity.ApiCollect;
import com.xuanchen.api.entity.ApiData;
import com.xuanchen.api.mapper.ApiDataMapper;
import com.xuanchen.api.service.IApiCollectService;
import com.xuanchen.common.job.annotation.XcJob;
import com.xuanchen.common.job.core.JobExecutionContext;
import com.xuanchen.common.job.core.JobHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 采集数据 TTL 清理：按各任务的 ttl_days 删除超期 api_data（ttl_days=0 永久保留）。
 *
 * <p>由统一调度中心驱动（@XcJob，cron 0 10 3 * * ? 与文件清理错峰）。
 *
 * @author XuanChen
 * @date 2026-11-14
 */
@Slf4j
@Component
@XcJob(code = "apiDataTtlClean", name = "采集数据TTL清理", group = "api", type = 2,
        cron = "0 10 3 * * ?", lockTtlSeconds = 1800, timeoutSeconds = 1800,
        retryMax = 2, retryBackoffSeconds = 600, owner = "admin",
        remark = "按 ttl_days 清理超期 api_data")
public class ApiDataTtlCleanHandler implements JobHandler {

    @Autowired
    private IApiCollectService collectService;
    @Autowired
    private ApiDataMapper dataMapper;

    @Override
    public void execute(JobExecutionContext ctx) {
        try {
            List<ApiCollect> tasks = collectService.listTtlTasks();
            for (ApiCollect task : tasks) {
                int days = task.getTtlDays() == null ? 0 : task.getTtlDays();
                if (days <= 0) {
                    continue;
                }
                LocalDateTime threshold = LocalDateTime.now().minusDays(days);
                int removed = dataMapper.delete(new QueryWrapper<ApiData>()
                        .eq("api_code", task.getApiCode())
                        .lt("create_time", threshold));
                if (removed > 0) {
                    log.info("[JOB] apiDataTtlClean task={} api={} 删除 {} 行（保留 {} 天）",
                            task.getName(), task.getApiCode(), removed, days);
                }
            }
        } catch (Exception e) {
            log.error("[JOB] apiDataTtlClean TTL 清理失败", e);
        }
    }
}
