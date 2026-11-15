package com.xuanchen.common.lock;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Redis 分布式锁（SET NX EX + Lua 校验持有者释放）。
 *
 * <p>用途：调度任务（定时通知发布、缓存定时对齐等）在多实例部署时保证单实例执行；
 * 临界区内业务本身仍应有幂等/行锁兜底（如 publishDue 的 selectForUpdate），
 * 本锁只负责「减少重复执行」，不是强一致互斥。
 *
 * <p>语义与边界：
 * <ul>
 *   <li>锁带 TTL：持有者崩溃后其他实例最多等待一个 TTL 即可接管，不会死锁；</li>
 *   <li>释放用 Lua「GET 相等才 DEL」原子完成，只删自己持有的锁，
 *       避免任务超时锁已过期后误删其他实例的新锁；</li>
 *   <li>任务执行时间超过 TTL 时锁会提前过期，可能出现短暂双执行——
 *       给调度类任务设置 TTL 时应略大于单轮最长执行时间；</li>
 *   <li>Redis 故障时加锁失败视为「未获取到锁」直接跳过本轮（fail-close），
 *       不降级为无锁执行，避免多实例并发写。</li>
 * </ul>
 * 键约定：{@code xc:lock:<业务>}（P1 规范确立的冒号风格）。
 *
 * @author XuanChen
 * @date 2026-11-12
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisLockUtil {

    private final StringRedisTemplate stringRedisTemplate;

    /**
     * 安全释放 Lua：只有当前持有者（GET == holder）才允许 DEL，原子完成
     */
    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT;

    static {
        UNLOCK_SCRIPT = new DefaultRedisScript<>();
        UNLOCK_SCRIPT.setScriptText(
                "if redis.call('GET', KEYS[1]) == ARGV[1] then "
                        + "return redis.call('DEL', KEYS[1]) "
                        + "else return 0 end");
        UNLOCK_SCRIPT.setResultType(Long.class);
    }

    /**
     * 加锁执行：拿到锁则执行任务并在结束后释放，未拿到锁（其他实例正在执行 / Redis 故障）
     * 直接跳过并返回 false。
     *
     * @param key        锁键（建议 xc:lock:<业务> 风格）
     * @param ttlSeconds 锁 TTL（秒），应略大于任务单轮最长执行时间
     * @param task       临界区任务
     * @return true = 已获取锁并执行完成；false = 未获取到锁，本轮跳过
     */
    public boolean runWithLock(String key, long ttlSeconds, Runnable task) {
        String holder = UUID.randomUUID().toString();
        if (!tryLock(key, holder, ttlSeconds)) {
            return false;
        }
        try {
            task.run();
            return true;
        } finally {
            unlock(key, holder);
        }
    }

    /**
     * 尝试加锁（Redis 故障时返回 false，不抛异常）。
     */
    public boolean tryLock(String key, String holder, long ttlSeconds) {
        try {
            Boolean ok = stringRedisTemplate.opsForValue()
                    .setIfAbsent(key, holder, ttlSeconds, TimeUnit.SECONDS);
            return Boolean.TRUE.equals(ok);
        } catch (Exception e) {
            log.error("Redis 加锁失败，视为未获取到锁 key={}", key, e);
            return false;
        }
    }

    /**
     * 释放锁（只删自己持有的；Redis 故障时仅记日志，锁将按 TTL 自然过期）。
     */
    public void unlock(String key, String holder) {
        try {
            stringRedisTemplate.execute(UNLOCK_SCRIPT, List.of(key), holder);
        } catch (Exception e) {
            log.error("Redis 释放锁失败，锁将按 TTL 自然过期 key={}", key, e);
        }
    }
}
