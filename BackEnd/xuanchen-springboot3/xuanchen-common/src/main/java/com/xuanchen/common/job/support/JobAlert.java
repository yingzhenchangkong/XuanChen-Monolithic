package com.xuanchen.common.job.support;

import com.xuanchen.common.server.WebSocketServer;
import com.xuanchen.common.utils.JsonUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 任务告警：死信等异常通过 WebSocket 推送管理员（复用现有 WebSocketServer）。
 * 推送失败不影响任务状态，仅记日志，避免告警通道故障阻断调度。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
@Slf4j
@Component
public class JobAlert {

    /** 告警接收人：默认推给 admin 账号（与 sys_menu 默认 create_by 一致） */
    private static final String ALERT_USER = "admin";

    /** Redis 锁降级告警冷却：Redis 抖动可能每秒触发，5 分钟内最多推一次，避免刷屏 */
    private static final AtomicLong LAST_DEGRADED_AT = new AtomicLong(0);
    private static final long DEGRADE_COOLDOWN_MS = TimeUnit.MINUTES.toMillis(5);

    /**
     * Redis 分布式锁不可用、任务降级为仅 DB CAS 抢占时告警。
     * 全局冷却窗口内静默；告警异常一律吞掉，绝不影响 fail-open 放行语义。
     */
    public void redisLockDegraded(String jobCode, Exception cause) {
        try {
            long now = System.currentTimeMillis();
            long last = LAST_DEGRADED_AT.get();
            if (now - last < DEGRADE_COOLDOWN_MS) {
                return;
            }
            if (!LAST_DEGRADED_AT.compareAndSet(last, now)) {
                return;
            }
            log.warn("[JOB-ALERT] Redis 锁不可用，任务降级为仅 DB CAS 抢占 jobCode={}（5 分钟内不重复告警）", jobCode, cause);
            Map<String, Object> msg = new LinkedHashMap<>();
            msg.put("type", "jobLockDegraded");
            msg.put("jobCode", jobCode);
            msg.put("time", LocalDateTime.now().toString());
            WebSocketServer.sendMessage(ALERT_USER, JsonUtils.toJson(msg));
        } catch (Exception e) {
            log.warn("[JOB-ALERT] 推送降级告警失败（不影响任务状态）", e);
        }
    }

    public void deadLetter(String jobCode, String error) {
        log.error("[JOB-ALERT] 任务进入死信，需人工恢复 jobCode={}，原因={}", jobCode, error);
        try {
            Map<String, Object> msg = new LinkedHashMap<>();
            msg.put("type", "jobDeadLetter");
            msg.put("jobCode", jobCode);
            msg.put("error", error);
            msg.put("time", LocalDateTime.now().toString());
            WebSocketServer.sendMessage(ALERT_USER, JsonUtils.toJson(msg));
        } catch (Exception e) {
            log.warn("[JOB-ALERT] 推送死信告警失败（不影响任务状态）", e);
        }
    }
}
