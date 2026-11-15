package com.xuanchen.ai.config;

import com.xuanchen.common.utils.JsonUtils;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ollama 原生重排（rerank）客户端：调用 Ollama 的 {@code /api/rerank} 接口对候选片段做精排。
 * <p>采用 JDK 内置 HttpClient，零额外依赖。开启重排需先在 Ollama 拉取重排模型
 * （如 bge-reranker-v2-m3）。任何异常/未启用都返回 null，由调用方回退到向量相似度排序，
 * 不影响主链路。</p>
 *
 * @author XuanChen
 * @date 2026-11-08
 */
@Slf4j
public class OllamaRerankClient {

    private final boolean enabled;
    private final String baseUrl;
    private final String model;
    private final HttpClient http;

    public OllamaRerankClient(boolean enabled, String baseUrl, String model) {
        this.enabled = enabled;
        this.baseUrl = baseUrl;
        this.model = model;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    }

    public boolean isEnabled() {
        return enabled;
    }

    /**
     * 按 query 对候选文档重排。
     *
     * @param query     用户问题
     * @param documents 候选文档文本（顺序即返回 index 的语义）
     * @return 按相关性降序的 {@link RerankResult} 列表；不可用/失败时返回 null
     */
    public List<RerankResult> rerank(String query, List<String> documents) {
        if (!enabled || documents == null || documents.isEmpty()) {
            return null;
        }
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", model);
            body.put("prompt", query);
            body.put("documents", documents);
            String json = JsonUtils.toJson(body);
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl.replaceAll("/+$", "") + "/api/rerank"))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(30))
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() != 200) {
                log.warn("rerank 接口返回非 200：{}", resp.statusCode());
                return null;
            }
            var root = JsonUtils.parseToJsonNode(resp.body());
            var results = root.get("results");
            if (results == null || !results.isArray()) {
                return null;
            }
            List<RerankResult> list = new ArrayList<>();
            for (var n : results) {
                list.add(new RerankResult(n.get("index").asInt(), n.get("relevance_score").asDouble()));
            }
            list.sort((a, b) -> Double.compare(b.score, a.score));
            return list;
        } catch (Exception e) {
            log.warn("rerank 调用失败，回退向量排序：{}", e.getMessage());
            return null;
        }
    }

    /** 重排结果：候选在原列表中的下标 + 相关性分数 */
    public static class RerankResult {
        public final int index;
        public final double score;

        public RerankResult(int index, double score) {
            this.index = index;
            this.score = score;
        }
    }
}
