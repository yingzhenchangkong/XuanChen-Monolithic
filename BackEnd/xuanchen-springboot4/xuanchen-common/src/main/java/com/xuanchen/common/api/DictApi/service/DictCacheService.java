package com.xuanchen.common.api.DictApi.service;

import com.xuanchen.common.api.DictApi.entity.DictItemVO;
import com.xuanchen.common.api.DictApi.entity.DictMetaVO;
import com.xuanchen.common.api.DictApi.mapper.DictApiMapper;
import com.xuanchen.common.cache.CacheDomains;
import com.xuanchen.common.cache.CacheSupport;
import com.xuanchen.common.utils.JsonUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * 字典数据 Redis 缓存服务（common 层统一入口）。
 * <p>
 * 设计约定：
 * <ul>
 *   <li>MySQL 仍是唯一数据源，Redis 只做缓存；{@code xuanchen.dict.cache-enabled=false}
 *       （或全局 {@code xuanchen.cache.enabled=false}）时全部读请求直查库。</li>
 *   <li>键统一走 {@link CacheSupport} 的版本号机制：数据键为
 *       {@code sys:cache:dict:<版本号>:item:<dictCode>} 与 {@code sys:cache:dict:<版本号>:meta}；
 *       写操作提交后 bump DICT 域版本，所有旧键同时失效并按 TTL 自然回收，
 *       无需按编码精确删键，也不存在「删键后被并发回填旧值」窗口。</li>
 *   <li>缓存里存全量项（空字典写空值标记防穿透），由各消费方按需过滤，保持现有行为：
 *       /system/dict/select 不过滤，Excel 导出翻译只取 status=1 且 del_flag=0，人员导入不过滤。</li>
 *   <li>失效统一挂在事务提交后（afterCommit），回滚不会 bump；启动预热写入新版本键，
 *       定时全量对齐由 CacheSupport.scheduledReconcile 覆盖（DICT 已在 CacheDomains.ALL），
 *       兜底 DBA 直改库；所有 Redis 异常均降级为查库，不让字典功能因 Redis 故障而 500。</li>
 * </ul>
 * 序列化用 {@code JsonUtils.fromJson(json, XxxVO[].class)} 而非 TypeReference：
 * sb3 是 Jackson 2、sb4 是 Jackson 3，用数组 Class 可让双端源码完全一致。
 *
 * @author XuanChen
 * @date 2026-11-12
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DictCacheService {

    private final DictApiMapper dictApiMapper;
    private final CacheSupport cacheSupport;

    /** 字典缓存独立开关（叠加在全局 xuanchen.cache.enabled 之上），关闭后所有读请求直查数据库 */
    @Value("${xuanchen.dict.cache-enabled:true}")
    private boolean enabled = true;

    /** 字典项缓存有效期（秒）；写操作 bump 版本后旧键失效，TTL 仅作旧键回收兜底 */
    @Value("${xuanchen.dict.cache-ttl-seconds:86400}")
    private long ttlSeconds = 86_400L;

    /** 空字典 / 不存在编码的负缓存有效期（秒），防止穿透打库 */
    @Value("${xuanchen.dict.negative-ttl-seconds:300}")
    private long negativeTtlSeconds = 300L;

    // ==================== 读 ====================

    /**
     * 取某个字典的全量字典项（不过滤 status/del_flag，与 /system/dict/select 原语义一致）。
     */
    public List<DictItemVO> getItems(String dictCode) {
        if (dictCode == null || dictCode.isBlank()) {
            return List.of();
        }
        if (!enabled || !cacheSupport.isEnabled()) {
            return loadItems(dictCode);
        }
        String key = itemKey(dictCode);
        String raw = cacheSupport.read(CacheDomains.DICT, key);
        if (raw != null) {
            if (CacheSupport.NULL_MARK.equals(raw)) {
                return List.of();
            }
            try {
                DictItemVO[] arr = JsonUtils.fromJson(raw, DictItemVO[].class);
                if (arr != null) {
                    return new ArrayList<>(Arrays.asList(arr));
                }
            } catch (Exception e) {
                log.warn("字典缓存反序列化失败，降级回源数据库 dictCode={}", dictCode, e);
            }
        }
        List<DictItemVO> items = loadItems(dictCode);
        writeItems(key, items);
        return items;
    }

    /**
     * 供 Excel 导出翻译：只返回启用且未删除的字典项，构建 value -> text 映射。
     * 与 DictApiMapper.selectDictItemMap 的过滤条件保持一致。
     */
    public Map<String, String> getValueTextMap(String dictCode) {
        Map<String, String> mapping = new LinkedHashMap<>();
        for (DictItemVO item : getItems(dictCode)) {
            if (item.getStatus() != null && item.getStatus() == 1
                    && (item.getDelFlag() == null || item.getDelFlag() == 0)
                    && item.getDictItemValue() != null) {
                mapping.put(item.getDictItemValue(), item.getDictItemText());
            }
        }
        return mapping;
    }

    /**
     * 供 masterdata 人员导入：按多个字典编码取字典项，返回与 MdDictItemMapper 相同的列结构
     * （dictCode / dictItemText / dictItemValue），调用方无需改动解析逻辑。
     */
    public List<Map<String, Object>> selectByCodes(Collection<String> codes) {
        List<Map<String, Object>> rows = new ArrayList<>();
        if (codes == null || codes.isEmpty()) {
            return rows;
        }
        for (String code : new LinkedHashSet<>(codes)) {
            for (DictItemVO item : getItems(code)) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("dictCode", item.getDictCode());
                row.put("dictItemText", item.getDictItemText());
                row.put("dictItemValue", item.getDictItemValue());
                rows.add(row);
            }
        }
        return rows;
    }

    /**
     * 字典主表全量（供预热/运维观测；管理页分页列表仍直查库）。
     */
    public List<DictMetaVO> getMeta() {
        if (!enabled || !cacheSupport.isEnabled()) {
            return loadMeta();
        }
        String key = "meta";
        String raw = cacheSupport.read(CacheDomains.DICT, key);
        if (raw != null) {
            if (CacheSupport.NULL_MARK.equals(raw)) {
                return List.of();
            }
            try {
                DictMetaVO[] arr = JsonUtils.fromJson(raw, DictMetaVO[].class);
                if (arr != null) {
                    return new ArrayList<>(Arrays.asList(arr));
                }
            } catch (Exception e) {
                log.warn("字典主表缓存反序列化失败，降级回源数据库", e);
            }
        }
        List<DictMetaVO> meta = loadMeta();
        writeMeta(meta);
        return meta;
    }

    public String getVersion() {
        return cacheSupport.version(CacheDomains.DICT);
    }

    // ==================== 写失效 ====================

    /**
     * 字典变更后失效缓存。
     * <p>
     * 必须在 DB 写操作之后调用：有事务时注册 afterCommit 回调（回滚不会 bump），
     * 无事务时立即执行。bump 域版本后所有旧键同时失效、下次读回源并写入新版本键，
     * 因此无需按 dictCodes 精确删键；参数仅为兼容调用方签名保留。
     */
    public void refreshAfterCommit(String... dictCodes) {
        cacheSupport.afterCommit(() -> cacheSupport.bump(CacheDomains.DICT));
    }

    /**
     * 手工全量重建（管理端点 /system/dict/refreshCache 使用），返回统计信息。
     * 先 bump 版本，再按新版本预写全量键，重建后读请求无需逐键回源。
     */
    public Map<String, Object> refreshAllWithStats() {
        if (!enabled || !cacheSupport.isEnabled()) {
            return stats(0, 0);
        }
        try {
            cacheSupport.bump(CacheDomains.DICT);
            List<DictMetaVO> meta = loadMeta();
            writeMeta(meta);
            List<DictItemVO> items = loadAllItems();
            Map<String, List<DictItemVO>> grouped = groupByCode(meta, items);
            for (Map.Entry<String, List<DictItemVO>> entry : grouped.entrySet()) {
                writeItems(itemKey(entry.getKey()), entry.getValue());
            }
            return stats(grouped.size(), items.size());
        } catch (Exception e) {
            log.warn("字典缓存全量重建失败，读请求将回源数据库", e);
            return stats(0, 0);
        }
    }

    /** 启动预热：失败只记日志，绝不阻断应用启动 */
    @EventListener(ApplicationReadyEvent.class)
    public void warmUp() {
        if (!enabled || !cacheSupport.isEnabled()) {
            log.info("字典缓存已关闭（xuanchen.dict.cache-enabled=false 或全局开关关闭），跳过预热");
            return;
        }
        try {
            log.info("字典缓存预热完成：{}", refreshAllWithStats());
        } catch (Exception e) {
            log.warn("字典缓存预热失败，后续读请求将回源数据库", e);
        }
    }

    // ==================== 内部实现 ====================

    /**
     * 以主表编码为基准建组，子表里出现但主表已不存在的编码也一并纳入（避免孤儿项查不到）
     */
    private Map<String, List<DictItemVO>> groupByCode(List<DictMetaVO> meta, List<DictItemVO> items) {
        Map<String, List<DictItemVO>> grouped = new LinkedHashMap<>();
        for (DictMetaVO m : meta) {
            if (m.getDictCode() != null && !m.getDictCode().isBlank()) {
                grouped.put(m.getDictCode(), new ArrayList<>());
            }
        }
        for (DictItemVO item : items) {
            if (item.getDictCode() != null && !item.getDictCode().isBlank()) {
                grouped.computeIfAbsent(item.getDictCode(), k -> new ArrayList<>()).add(item);
            }
        }
        return grouped;
    }

    private String itemKey(String dictCode) {
        return "item:" + dictCode;
    }

    private void writeItems(String key, List<DictItemVO> items) {
        String json = items.isEmpty() ? null : JsonUtils.toJson(items.toArray(new DictItemVO[0]));
        long ttl = items.isEmpty() ? negativeTtlSeconds : ttlSeconds;
        cacheSupport.write(CacheDomains.DICT, key, json, ttl);
    }

    private void writeMeta(List<DictMetaVO> meta) {
        String json = meta.isEmpty() ? null : JsonUtils.toJson(meta.toArray(new DictMetaVO[0]));
        cacheSupport.write(CacheDomains.DICT, "meta", json, ttlSeconds);
    }

    private List<DictItemVO> loadItems(String dictCode) {
        List<DictItemVO> list = dictApiMapper.selectDictItemsByCode(dictCode);
        return list == null ? List.of() : list;
    }

    private List<DictItemVO> loadAllItems() {
        List<DictItemVO> list = dictApiMapper.selectAllDictItems();
        return list == null ? List.of() : list;
    }

    private List<DictMetaVO> loadMeta() {
        List<DictMetaVO> list = dictApiMapper.selectAllDict();
        return list == null ? List.of() : list;
    }

    private Map<String, Object> stats(int dictCount, int itemCount) {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("enabled", enabled && cacheSupport.isEnabled());
        stats.put("dictCount", dictCount);
        stats.put("itemCount", itemCount);
        stats.put("ttlSeconds", ttlSeconds);
        stats.put("version", getVersion());
        return stats;
    }
}
