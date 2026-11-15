package com.xuanchen.common.excel.resolver;

import com.xuanchen.common.api.DictApi.service.DictCacheService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * DB 数据字典翻译解析器（优先级最高）。
 * <p>
 * 翻译类型即 {@code sys_dict.dict_code}：运维在【字典管理】界面维护字典项，
 * 导出自动按最新字典翻译，无需改代码。数据源为 {@link DictCacheService}（Redis 缓存，
 * 未命中或 Redis 故障时回源数据库）；本类保留 {@link #CACHE_TTL_MS} 毫秒 JVM 本地缓存作为 L1，
 * 避免导出上千行时每行都访问 Redis。字典项变更后 L1 最多 60 秒陈旧，随后自动刷新。
 * <p>
 * 只取启用且未删除的字典项（过滤条件在 DictCacheService.getValueTextMap，与旧
 * DictApiMapper.selectDictItemMap 一致）；不存在的类型也会缓存空表（负缓存），到期后自然刷新。
 * <p>
 * 本解析器未命中（类型不是字典编码 / 字典里没有该值）时返回 null，
 * 由链上的自定义解析器继续兜底；全部未命中时导出原样输出编码。
 *
 * @author XuanChen
 * @date 2026-09-28
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class SysDictExcelDictResolver implements ExcelDictResolver {

    private final DictCacheService dictCacheService;

    /**
     * 字典映射本地缓存有效期：60 秒
     */
    private static final long CACHE_TTL_MS = 60_000L;

    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();

    private record CacheEntry(long expireAt, Map<String, String> valueToText) {
    }

    @Override
    public String resolve(String type, Object code) {
        return loadMapping(type).get(String.valueOf(code));
    }

    private Map<String, String> loadMapping(String dictCode) {
        long now = System.currentTimeMillis();
        CacheEntry entry = cache.get(dictCode);
        if (entry != null && entry.expireAt() > now) {
            return entry.valueToText();
        }
        Map<String, String> mapping = new HashMap<>();
        try {
            mapping.putAll(dictCacheService.getValueTextMap(dictCode));
        } catch (Exception e) {
            // 字典读取失败不应阻断导出：本轮不缓存，下轮重试，本次交给后续解析器兜底
            log.warn("导出翻译读取字典缓存失败，本轮不缓存 dictCode={}", dictCode, e);
            return Map.of();
        }
        // 不用 Map.copyOf：字典项的 text 允许为 null，copyOf 遇 null 值会抛 NPE
        cache.put(dictCode, new CacheEntry(now + CACHE_TTL_MS, new HashMap<>(mapping)));
        return mapping;
    }
}
