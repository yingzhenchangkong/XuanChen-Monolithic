package com.xuanchen.common.cache.service;

import com.xuanchen.common.cache.CacheDomains;
import com.xuanchen.common.cache.CacheSupport;
import com.xuanchen.common.cache.entity.ConfigItemVO;
import com.xuanchen.common.cache.mapper.CacheMetaMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 系统参数缓存（模式 A：JVM 本地快照 + Redis 版本号广播）。
 *
 * <p>sys_config 表很小，但 /login、/captcha/generate、登录页/注册页每次都要读，
 * 属于「每请求必读」。因此数据本身放各 JVM 的本地快照，Redis 只存一个版本号用于
 * 跨实例失效：写操作提交后递增版本，各实例下次读取时比对版本不一致即重载。
 *
 * <p>Redis 不可用时版本号退化为固定哨兵值，本地快照继续服务到 TTL 到期，登录链路不受影响。
 * 降级总开关关闭时每次直查数据库。
 *
 * @author XuanChen
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ConfigCacheService {

    private final CacheSupport cacheSupport;
    private final CacheMetaMapper cacheMetaMapper;

    @Value("${xuanchen.cache.config-local-ttl-seconds:60}")
    private long localTtlSeconds = 60;

    private volatile Snapshot snapshot = new Snapshot(Collections.emptyMap(), 0L, "");

    private record Snapshot(Map<String, ConfigItemVO> items, long expireAt, String version) {
    }

    /**
     * 取参数实体（不过滤 status / del_flag，保持 /system/config/getConfigKeyValue 原语义）。
     */
    public ConfigItemVO get(String configKey) {
        if (configKey == null || configKey.isBlank()) {
            return null;
        }
        if (!cacheSupport.isEnabled()) {
            return cacheMetaMapper.selectConfigByKey(configKey.trim());
        }
        try {
            return snapshot().items().get(configKey.trim());
        } catch (Exception e) {
            log.warn("[CACHE] 系统参数快照读取失败 key={}，降级查库", configKey, e);
            return cacheMetaMapper.selectConfigByKey(configKey.trim());
        }
    }

    /**
     * 取启用中的参数值（等价于 AuthMapper.getConfigValueByKey 的 del_flag=0 AND status=1 语义）。
     */
    public String getEffectiveValue(String configKey) {
        ConfigItemVO item = get(configKey);
        return item != null && item.isEffective() ? item.getConfigValue() : null;
    }

    private Snapshot snapshot() {
        String version = cacheSupport.version(CacheDomains.CONFIG);
        Snapshot local = snapshot;
        if (isFresh(local, version)) {
            return local;
        }
        synchronized (this) {
            local = snapshot;
            String latest = cacheSupport.version(CacheDomains.CONFIG);
            if (isFresh(local, latest)) {
                return local;
            }
            return reload(latest);
        }
    }

    private boolean isFresh(Snapshot local, String version) {
        return local != null && local.expireAt() > System.currentTimeMillis()
                && Objects.equals(local.version(), version);
    }

    private Snapshot reload(String version) {
        Map<String, ConfigItemVO> map = new HashMap<>();
        List<ConfigItemVO> rows = cacheMetaMapper.selectAllConfig();
        if (rows != null) {
            for (ConfigItemVO row : rows) {
                if (row != null && row.getConfigKey() != null) {
                    map.put(row.getConfigKey().trim(), row);
                }
            }
        }
        Snapshot fresh = new Snapshot(Collections.unmodifiableMap(map),
                System.currentTimeMillis() + Math.max(1L, localTtlSeconds) * 1000L, version);
        snapshot = fresh;
        return fresh;
    }

    /** 启动预热：失败只记日志，绝不阻断应用启动 */
    @EventListener(ApplicationReadyEvent.class)
    public void warmUp() {
        cacheSupport.safe(() -> {
            forceReload();
            log.info("[CACHE] 系统参数缓存预热完成：{} 项", snapshot.items().size());
        });
    }

    /** 手工强制重建（供运维排查 / 定时兜底） */
    public void forceReload() {
        reload(cacheSupport.version(CacheDomains.CONFIG));
    }

    public Map<String, Object> stats() {
        Snapshot local = snapshot;
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("enabled", cacheSupport.isEnabled());
        stats.put("itemCount", local.items().size());
        stats.put("version", local.version());
        stats.put("localTtlSeconds", localTtlSeconds);
        return stats;
    }
}
