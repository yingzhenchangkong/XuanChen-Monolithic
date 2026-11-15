package com.xuanchen.common.cache.service;

import com.xuanchen.common.cache.CacheDomains;
import com.xuanchen.common.cache.CacheSupport;
import com.xuanchen.common.utils.JsonUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.function.Supplier;

/**
 * 大屏 / 报表「定义」缓存。
 *
 * <p>只缓存渲染所需的静态定义（配置 JSON、数据集元信息），<b>不缓存数据集查询结果</b>：
 * 大屏每次打开仍会执行 SQL（单条 SELECT、max-rows 2000），结果时效性由业务决定，
 * 本次不擅自引入陈旧数据。这样既省掉定义的重复查库，也不改变数据新鲜度。
 *
 * <p>用 JsonUtils.parseToMap 读写 Map，避免为两套 Jackson（sb3 Jackson2 / sb4 Jackson3）
 * 引入带 LocalDateTime 的实体序列化差异。
 *
 * @author XuanChen
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DefinitionCacheService {

    private final CacheSupport cacheSupport;

    @Value("${xuanchen.cache.screen-ttl-seconds:3600}")
    private long screenTtlSeconds = 3600;

    @Value("${xuanchen.cache.report-ttl-seconds:3600}")
    private long reportTtlSeconds = 3600;

    public Map<String, Object> screenDef(String code, Supplier<Map<String, Object>> loader) {
        return get(CacheDomains.SCREEN, "screen:" + code, screenTtlSeconds, loader);
    }

    public Map<String, Object> reportDef(String code, Supplier<Map<String, Object>> loader) {
        return get(CacheDomains.REPORT, "report:" + code, reportTtlSeconds, loader);
    }

    private Map<String, Object> get(String domain, String key, long ttl,
                                    Supplier<Map<String, Object>> loader) {
        if (!cacheSupport.isEnabled()) {
            return loader.get();
        }
        String raw = cacheSupport.read(domain, key);
        if (raw != null) {
            if (CacheSupport.NULL_MARK.equals(raw)) {
                return null;
            }
            try {
                return JsonUtils.parseToMap(raw);
            } catch (Exception e) {
                log.warn("[CACHE] 定义反序列化失败 domain={} key={}，降级回源", domain, key, e);
            }
        }
        Map<String, Object> value = loader.get();
        cacheSupport.write(domain, key,
                value == null ? CacheSupport.NULL_MARK : JsonUtils.toJson(value), ttl);
        return value;
    }
}
