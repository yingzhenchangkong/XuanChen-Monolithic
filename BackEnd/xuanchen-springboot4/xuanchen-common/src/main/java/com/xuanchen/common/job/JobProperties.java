package com.xuanchen.common.job;

import jakarta.annotation.PostConstruct;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.lang.management.ManagementFactory;
import java.util.List;
import java.util.UUID;

/**
 * 统一调度中心配置（前缀 xuanchen.job，详见 application-job.yml）。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
@Data
@Component
@ConfigurationProperties(prefix = "xuanchen.job")
public class JobProperties {

    /** 整体开关：false 时调度器停止（纯 API 节点可整体关调度） */
    private boolean enabled = true;

    /** 扫描 tick 间隔（毫秒），默认 1s，决定 cron 最小粒度 */
    private long tickMs = 1000;

    /** 单轮最多领取的任务数 */
    private int batchSize = 200;

    private int executorCore = 4;
    private int executorMax = 8;
    private int executorQueue = 200;

    private int defaultTimeoutSeconds = 300;
    private int defaultRetryMax = 3;
    private int defaultRetryBackoffSeconds = 60;

    /** 执行日志保留天数（由 jobLogClean 任务清理） */
    private int logRetentionDays = 30;

    /**
     * P2 业务任务镜像模式：true 时 api_schedule / api_collect 每行业务任务在 sys_job
     * 建镜像行（apiSchedule:&lt;id&gt; / apiCollect:&lt;id&gt;）由统一 tick 直驱，
     * 扫描器（apiScheduleScan / apiCollectScan）自动退出；false 时维持扫描器驱动。
     * 切换由 api 模块 ApiJobMirrorSync 在启动时 reconcile。
     */
    private boolean businessMirror = false;

    /**
     * 镜像模式（businessMirror=true）下需由 Dispatcher 跳过的扫描器 jobCode。
     * 这些行仍保留在 sys_job 供运维查看/启停，但派发阶段直接跳过（不 CAS、不写 last_run_time、
     * 不投递、不产生空转 SUCCESS 日志），防双跑在此完成，因此启动校准无需再改动它们的 enabled。
     */
    private List<String> mirrorScanCodes = List.of("apiScheduleScan", "apiCollectScan");

    private String zone = "Asia/Shanghai";

    /** 执行实例标识（IP:port:uuid），用于执行日志区分多实例 */
    private String instanceId = "";

    @PostConstruct
    public void init() {
        if (instanceId == null || instanceId.isBlank()) {
            String host = System.getenv("HOSTNAME");
            if (host == null || host.isBlank()) {
                host = "host";
            }
            instanceId = host + ":" + ManagementFactory.getRuntimeMXBean().getName()
                    + ":" + UUID.randomUUID().toString().substring(0, 8);
        }
    }
}
