package com.xuanchen.ai.kb.rag;

import com.xuanchen.ai.config.AiProperties;
import com.xuanchen.common.utils.JsonUtils;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 自建 SearXNG 联网搜索：主流引擎轮询切换，避免高频请求单一引擎触发上游封 IP。
 * <p>机制：</p>
 * <ul>
 *   <li>每次请求用 AtomicInteger 取模引擎列表，只带一个 {@code engines=xxx} 参数，
 *       让 SearXNG 本次仅走该引擎（实测 engines 参数生效）；</li>
 *   <li>某引擎连续失败达到阈值 → 熔断冷却 N 秒，冷却期内跳过，到期自动恢复重试；</li>
 *   <li>一轮内若首个引擎失败，降级尝试下一个引擎（最多试完整个列表），全失败返回空列表；</li>
 *   <li>解析 SearXNG 的 JSON 结果（results[]: title/url/content/engine/score），
 *       映射为与知识库 refs 同结构（content/fileName/source/url/score）。</li>
 * </ul>
 * <p>全程异常不外抛，问答自动降级为纯知识库。</p>
 *
 * @author XuanChen
 * @date 2026-11-21
 */
@Slf4j
public class SearXngWebSearchProvider implements WebSearchProvider {

    private final AiProperties.WebSearch cfg;
    private final HttpClient http;
    /** 轮询游标（读取时用 floorMod 归一，规避 Math.abs(Integer.MIN_VALUE) 为负的越界） */
    private final AtomicInteger cursor = new AtomicInteger();
    /** 每个引擎的连续失败次数 */
    private final Map<String, AtomicInteger> failures = new ConcurrentHashMap<>();
    /** 每个引擎的熔断冷却截止时间（Instant，null=未熔断） */
    private final Map<String, Instant> cooldownUntil = new ConcurrentHashMap<>();
    /** 同问题结果缓存（key=归一化问题，value=带过期时间的引用列表），避免重复打上游引擎 */
    private final Map<String, CachedResult> searchCache = new ConcurrentHashMap<>();

    /** 搜索缓存条目：结果 + 过期时间（默认 10 分钟） */
    private record CachedResult(List<Map<String, Object>> refs, Instant expireAt) {
    }

    private static final int CACHE_MAX_ENTRIES = 100;
    private static final Duration CACHE_TTL = Duration.ofMinutes(10);

    public SearXngWebSearchProvider(AiProperties.WebSearch cfg) {
        this.cfg = cfg;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(val(cfg.getConnectTimeout(), 3)))
                .build();
    }

    @Override
    public boolean isEnabled() {
        return cfg.getEnabled() != null && cfg.getEnabled();
    }

    @Override
    public boolean isAvailable() {
        return isEnabled() && engines().stream().anyMatch(e -> !isCooling(e));
    }

    @Override
    public String currentEngine() {
        List<String> es = engines();
        return es.isEmpty() ? "-" : es.get(Math.floorMod(cursor.get(), es.size()));
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> search(String query) {
        if (!isEnabled() || query == null || query.isBlank()) {
            return Collections.emptyList();
        }
        // 同问题缓存命中（10 分钟内）直接返回，降低上游引擎压力
        String cacheKey = query.trim().toLowerCase();
        CachedResult cached = searchCache.get(cacheKey);
        if (cached != null && Instant.now().isBefore(cached.expireAt())) {
            return cached.refs();
        }
        if (cached != null) {
            searchCache.remove(cacheKey);
        }
        List<Map<String, Object>> result = doSearchWithEngines(query);
        if (!result.isEmpty()) {
            // 简单上限控制：超限即整体清空（缓存只是降频手段，清空无正确性影响）
            if (searchCache.size() >= CACHE_MAX_ENTRIES) {
                searchCache.clear();
            }
            searchCache.put(cacheKey, new CachedResult(result, Instant.now().plus(CACHE_TTL)));
        }
        return result;
    }

    /** 逐引擎轮询尝试（原 search 主体） */
    private List<Map<String, Object>> doSearchWithEngines(String query) {
        List<String> engines = engines();
        if (engines.isEmpty()) {
            log.warn("联网搜索未配置任何引擎，跳过");
            return Collections.emptyList();
        }
        // 从轮询位置开始，最多尝试整个引擎列表（跳过冷却中的），任一成功即返回；
        // floorMod 保证 Integer.MIN_VALUE 也不会出现负索引
        int size = engines.size();
        int start = Math.floorMod(cursor.getAndIncrement(), size);
        for (int i = 0; i < size; i++) {
            String engine = engines.get((start + i) % size);
            if (isCooling(engine)) {
                continue;
            }
            try {
                List<Map<String, Object>> result = doSearch(query, engine);
                if (!result.isEmpty()) {
                    clearFailure(engine); // 成功即重置该引擎失败计数
                    log.info("联网搜索命中：engine={} 条数={} query={}", engine, result.size(), query);
                    return result;
                }
                // 有请求成功但零结果：视为正常（该引擎无相关结果），不算失败，但继续试下一个引擎
                log.debug("联网搜索引擎 {} 无结果，尝试下一个", engine);
            } catch (Exception e) {
                recordFailure(engine, e);
                log.warn("联网搜索引擎 {} 失败，尝试下一个：{}", engine, e.getMessage());
            }
        }
        return Collections.emptyList();
    }

    /** 单引擎实际请求 + 解析 */
    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> doSearch(String query, String engine) throws Exception {
        String q = URLEncoder.encode(query, StandardCharsets.UTF_8);
        // 🔴 不要加 categories=general！实测带它会让 SearXNG 忽略 engines 过滤、跑 general 分类下
        // 所有引擎（含超时的 google cse、反爬的 baidu、崩溃的 sogou），拖到超时并误触发熔断。
        // 只带 engines=xxx 时轮询才真正生效（实测结果 engine 字段全是指定引擎）。
        String url = cfg.getBaseUrl() + "/search?q=" + q
                + "&format=json&engines=" + engine
                + "&safesearch=0";
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(val(cfg.getReadTimeout(), 8)))
                .GET()
                .build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (resp.statusCode() != 200) {
            throw new IllegalStateException("HTTP " + resp.statusCode());
        }
        Map<String, Object> body = JsonUtils.fromJson(resp.body(), Map.class);
        if (body == null) {
            return Collections.emptyList();
        }
        Object resultsObj = body.get("results");
        if (!(resultsObj instanceof List)) {
            return Collections.emptyList();
        }
        int max = val(cfg.getMaxResults(), 5);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Object o : (List<Object>) resultsObj) {
            if (!(o instanceof Map)) {
                continue;
            }
            Map<String, Object> item = (Map<String, Object>) o;
            String content = str(item.get("content"));
            String title = str(item.get("title"));
            String link = str(item.get("url"));
            if (content.isBlank() && title.isBlank()) {
                continue;
            }
            Map<String, Object> ref = new LinkedHashMap<>();
            ref.put("content", content.isBlank() ? title : content);
            ref.put("fileName", title.isBlank() ? "[网络]" : title);
            ref.put("source", "web");
            ref.put("url", link);
            ref.put("engine", engine);
            ref.put("score", 0.0); // 联网结果无向量相似度，交由排序置信度处理
            out.add(ref);
            if (out.size() >= max) {
                break;
            }
        }
        return out;
    }

    /** 当前生效的引擎列表（配置为空时用本机实测可用的默认池） */
    private List<String> engines() {
        List<String> es = cfg.getEngines();
        if (es == null || es.isEmpty()) {
            // 本机 2026-11-21 实测：baidu 被反爬（302→seccaptcha 验证码）始终失败，排除；
            // sogou 因 SearXNG 镜像 bug 间歇可用（成功时有结果、失败会熔断跳过），纳入轮询池；
            // bing/360search/mojeek/yandex/startpage 稳定可用。
            return DEFAULT_ENGINES;
        }
        return es;
    }

    private static final List<String> DEFAULT_ENGINES = Collections.unmodifiableList(
            java.util.Arrays.asList("bing", "sogou", "360search", "mojeek", "yandex", "startpage"));

    private boolean isCooling(String engine) {
        Instant until = cooldownUntil.get(engine);
        return until != null && Instant.now().isBefore(until);
    }

    private void recordFailure(String engine, Exception e) {
        int n = failures.computeIfAbsent(engine, k -> new AtomicInteger()).incrementAndGet();
        if (n >= val(cfg.getFailureThreshold(), 2)) {
            cooldownUntil.put(engine, Instant.now().plusSeconds(val(cfg.getCooldownSeconds(), 120)));
            failures.put(engine, new AtomicInteger(0));
            log.warn("联网搜索引擎 {} 连续失败 {} 次，熔断 {} 秒", engine, n, val(cfg.getCooldownSeconds(), 120));
        }
    }

    private void clearFailure(String engine) {
        failures.put(engine, new AtomicInteger(0));
        cooldownUntil.remove(engine);
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o).trim();
    }

    private static int val(Integer v, int fallback) {
        return v == null ? fallback : v;
    }
}
