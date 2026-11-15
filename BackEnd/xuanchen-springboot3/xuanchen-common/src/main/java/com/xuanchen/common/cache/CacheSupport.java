package com.xuanchen.common.cache;

import com.xuanchen.common.utils.RedisUtil;
import com.xuanchen.common.lock.RedisLockUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Set;
import java.util.UUID;

/**
 * 业务元数据缓存统一基础件。
 *
 * <p>职责：key 规范、版本号失效、事务提交后回调、Redis 异常保护、一键降级。
 * 所有新缓存服务都必须经由本类访问 Redis —— {@link RedisUtil#get(String)} 本身没有
 * 异常保护，Redis 故障时直接抛异常会让业务接口 500。
 *
 * <p>一致性模型：写操作由 {@link CacheInvalidationAspect} 在事务提交后调用
 * {@link #bump(String)} 递增域版本号；读操作把版本号拼进数据键，因此版本一变，
 * 全实例的所有旧键同时失效，读请求回源查库并写入新版本键。回滚不会 bump。
 *
 * @author XuanChen
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CacheSupport {

    public static final String VERSION_PREFIX = "sys:cache:version:";
    public static final String DATA_PREFIX = "sys:cache:";
    /** 空值标记：避免「查库返回 null」反复回源 */
    public static final String NULL_MARK = "__NULL__";

    private final RedisUtil redisUtil;
    private final RedisLockUtil redisLockUtil;

    /** 全局一键降级：false = 所有业务缓存直查数据库 */
    @Value("${xuanchen.cache.enabled:true}")
    private boolean enabled = true;

    @Value("${xuanchen.cache.default-ttl-seconds:3600}")
    private long defaultTtlSeconds = 3600;

    public boolean isEnabled() {
        return enabled;
    }

    public long defaultTtlSeconds() {
        return defaultTtlSeconds > 0 ? defaultTtlSeconds : 3600;
    }

    /**
     * 读取域版本号。Redis 不可用时返回固定哨兵值，本地快照仍可继续服务到 TTL 到期。
     */
    public String version(String domain) {
        if (!enabled) {
            return "off";
        }
        try {
            Object raw = redisUtil.get(VERSION_PREFIX + domain);
            return raw == null ? "0" : String.valueOf(raw);
        } catch (Exception e) {
            log.debug("[CACHE] 读取版本失败 domain={}，按本地快照处理", domain, e);
            return "degraded";
        }
    }

    /**
     * 读缓存，未命中 / 异常均返回 null，由调用方回源查库。
     */
    public String read(String domain, String key) {
        if (!enabled) {
            return null;
        }
        try {
            Object raw = redisUtil.get(dataKey(domain, key));
            return raw == null ? null : String.valueOf(raw);
        } catch (Exception e) {
            log.debug("[CACHE] 读取失败 domain={} key={}，降级回源", domain, key, e);
            return null;
        }
    }

    /**
     * 写缓存。json 为 null 时写空值标记。
     */
    public void write(String domain, String key, String json, long ttlSeconds) {
        if (!enabled) {
            return;
        }
        try {
            redisUtil.set(dataKey(domain, key), json == null ? NULL_MARK : json,
                    ttlSeconds > 0 ? ttlSeconds : defaultTtlSeconds());
        } catch (Exception e) {
            log.debug("[CACHE] 写入失败 domain={} key={}", domain, key, e);
        }
    }

    /**
     * 递增域版本号（写操作提交后调用）。版本号键无 TTL，保证长期有效。
     */
    public void bump(String domain) {
        if (!enabled) {
            return;
        }
        try {
            redisUtil.set(VERSION_PREFIX + domain, UUID.randomUUID().toString());
        } catch (Exception e) {
            log.warn("[CACHE] 版本递增失败 domain={}，旧缓存将在 TTL 内自然失效", domain, e);
        }
    }

    /**
     * 事务提交后执行；无事务时立即执行。回调异常一律吞掉，不影响已提交的业务写操作。
     */
    public void afterCommit(Runnable task) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    safe(task);
                }
            });
        } else {
            safe(task);
        }
    }

    public void safe(Runnable task) {
        try {
            task.run();
        } catch (Exception e) {
            log.warn("[CACHE] 缓存任务执行失败", e);
        }
    }

    /**
     * 按前缀清理（仅用 SCAN，禁止 KEYS）。
     */
    public void deleteByPrefix(String prefix) {
        if (!enabled) {
            return;
        }
        try {
            Set<String> keys = redisUtil.scanKeys(prefix + "*");
            if (keys != null && !keys.isEmpty()) {
                redisUtil.del(keys.toArray(new String[0]));
            }
        } catch (Exception e) {
            log.warn("[CACHE] 前缀清理失败 prefix={}", prefix, e);
        }
    }

    /**
     * 定时全量对齐逻辑已迁移到 {@code com.xuanchen.common.job.handler.CacheReconcileHandler}，
     * 由统一调度中心驱动（@XcJob cron 0 0 * * * ?）。本类只保留 bump 等基础能力。
     */
    private String dataKey(String domain, String key) {
        return DATA_PREFIX + domain + ":" + version(domain) + ":" + key;
    }
}
