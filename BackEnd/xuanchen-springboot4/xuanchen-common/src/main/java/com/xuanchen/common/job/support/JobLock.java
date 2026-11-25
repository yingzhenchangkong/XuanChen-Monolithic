package com.xuanchen.common.job.support;

import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 任务级分布式锁：以 jobCode 为粒度。
 *
 * <p>设计遵循 §4.4「DB CAS 抢占为主、Redis 锁为辅」：Redis 不可用时降级为「允许执行」，
 * 仅靠 JobDispatcher 的 DB CAS 保证单实例抢占（不全体停摆），并打 WARN 暴露降级。
 * 释放用 Lua「GET 相等才 DEL」，避免任务超时锁过期后误删其他实例新锁。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
@Slf4j
@Component
public class JobLock {

    private static final String KEY_PREFIX = "xc:lock:job:";
    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT;

    static {
        UNLOCK_SCRIPT = new DefaultRedisScript<>();
        UNLOCK_SCRIPT.setScriptText(
                "if redis.call('GET', KEYS[1]) == ARGV[1] then "
                        + "return redis.call('DEL', KEYS[1]) "
                        + "else return 0 end");
        UNLOCK_SCRIPT.setResultType(Long.class);
    }

    private final StringRedisTemplate stringRedisTemplate;
    private final JobAlert jobAlert;
    private final ThreadLocal<String> holder = new ThreadLocal<>();

    public JobLock(StringRedisTemplate stringRedisTemplate, JobAlert jobAlert) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.jobAlert = jobAlert;
    }

    /**
     * @return true = 已获取锁 / Redis 不可用降级放行；false = 锁被其他实例持有，本轮跳过
     */
    public boolean tryLock(String jobCode, int ttlSeconds) {
        String key = KEY_PREFIX + jobCode;
        String h = UUID.randomUUID().toString();
        try {
            Boolean ok = stringRedisTemplate.opsForValue().setIfAbsent(key, h, ttlSeconds, TimeUnit.SECONDS);
            if (Boolean.TRUE.equals(ok)) {
                holder.set(h);
                return true;
            }
            return false;
        } catch (Exception e) {
            log.warn("[JOB] Redis 不可用，任务 {} 降级为仅 DB CAS 抢占（可能多实例重复执行，需关注）", jobCode, e);
            // 告警可能失败，绝不能破坏 fail-open 放行语义（JobAlert 内部已吞异常，此处再兜一层）
            try {
                jobAlert.redisLockDegraded(jobCode, e);
            } catch (Exception ignored) {
                // 告警失败不影响任务
            }
            return true;
        }
    }

    public void unlock(String jobCode) {
        String h = holder.get();
        if (h == null) {
            return;
        }
        holder.remove();
        try {
            stringRedisTemplate.execute(UNLOCK_SCRIPT, List.of(KEY_PREFIX + jobCode), h);
        } catch (Exception e) {
            log.warn("[JOB] Redis 释放锁失败，锁将按 TTL 自然过期 jobCode={}", jobCode, e);
        }
    }
}
