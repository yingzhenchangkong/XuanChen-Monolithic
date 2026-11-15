package com.xuanchen.ai.controller;

import com.xuanchen.ai.config.AiProperties;
import com.xuanchen.common.entity.Result;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.filter.MetadataFilterBuilder;
import dev.langchain4j.store.embedding.pgvector.PgVectorEmbeddingStore;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * AI 健康探针：检查 Ollama（对话/向量模型）与向量库可达性，供运维监控与前端状态展示。
 * <p>无需登录，仅返回组件状态，不涉及业务数据。</p>
 *
 * @author XuanChen
 * @date 2026-11-02
 */
@Slf4j
@RestController
@RequestMapping("/ai")
public class AiHealthController {

    private final AiProperties aiProperties;
    private final PgVectorEmbeddingStore embeddingStore;

    public AiHealthController(AiProperties aiProperties, PgVectorEmbeddingStore embeddingStore) {
        this.aiProperties = aiProperties;
        this.embeddingStore = embeddingStore;
    }

    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        Map<String, Object> status = new LinkedHashMap<>();
        boolean chatUp = pingOllama(aiProperties.getChat().getBaseUrl());
        boolean embedUp = pingOllama(aiProperties.getEmbed().getBaseUrl());
        boolean vectorUp = pingVector();
        Map<String, Object> rerank = new LinkedHashMap<>();
        rerank.put("enabled", aiProperties.getRerank().getEnabled() != null && aiProperties.getRerank().getEnabled());
        rerank.put("model", aiProperties.getRerank().getModel());

        status.put("ollamaChat", chatUp ? "up" : "down");
        status.put("ollamaEmbed", embedUp ? "up" : "down");
        status.put("vector", vectorUp ? "up" : "down");
        status.put("rerank", rerank);
        status.put("allUp", chatUp && embedUp && vectorUp);
        status.put("time", LocalDateTime.now().toString());
        return Result.success(status);
    }

    /** 探测 Ollama 服务：GET /api/tags 返回 2xx/3xx 视为可达 */
    private boolean pingOllama(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            return false;
        }
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(3))
                    .build();
            String url = baseUrl.replaceAll("/$", "") + "/api/tags";
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(3))
                    .GET()
                    .build();
            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
            return resp.statusCode() >= 200 && resp.statusCode() < 400;
        } catch (Exception e) {
            log.debug("Ollama 探活失败 {}：{}", baseUrl, e.getMessage());
            return false;
        }
    }

    /** 探测向量库：用零向量 + 永不匹配的过滤条件做一次查询，验证数据库连接正常 */
    private boolean pingVector() {
        try {
            embeddingStore.search(EmbeddingSearchRequest.builder()
                    .queryEmbedding(Embedding.from(new float[1024]))
                    .filter(MetadataFilterBuilder.metadataKey("doc_id").isEqualTo("__health_check_none__"))
                    .maxResults(1)
                    .build());
            return true;
        } catch (Exception e) {
            log.debug("向量库探活失败：{}", e.getMessage());
            return false;
        }
    }
}
