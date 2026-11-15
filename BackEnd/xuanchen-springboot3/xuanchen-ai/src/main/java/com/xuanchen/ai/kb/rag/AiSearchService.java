package com.xuanchen.ai.kb.rag;

import com.xuanchen.ai.config.AiProperties;
import com.xuanchen.ai.config.OllamaRerankClient;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.filter.MetadataFilterBuilder;
import dev.langchain4j.store.embedding.pgvector.PgVectorEmbeddingStore;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 向量检索服务-->问题向量化 + pgvector 相似检索（按知识库过滤、分数阈值）。
 * <p>P1 供检索测试页调参；P2 问答链路直接复用本服务。</p>
 *
 * @author XuanChen
 * @date 2026-10-29
 */
@Service
public class AiSearchService {

    private final AiProperties aiProperties;
    private final EmbeddingModel embeddingModel;
    private final PgVectorEmbeddingStore embeddingStore;
    private final OllamaRerankClient rerankClient;

    public AiSearchService(AiProperties aiProperties,
                           EmbeddingModel embeddingModel,
                           PgVectorEmbeddingStore embeddingStore,
                           OllamaRerankClient rerankClient) {
        this.aiProperties = aiProperties;
        this.embeddingModel = embeddingModel;
        this.embeddingStore = embeddingStore;
        this.rerankClient = rerankClient;
    }

    /**
     * 相似检索
     *
     * @param query    用户问题
     * @param kbIds    允许命中的知识库 id 列表（空列表含义取决于 restrict）
     * @param restrict 是否限制范围：true 时仅检索 kbIds 内的库（kbIds 为空则直接返回空集，不退回全库）；
     *                 false 时 kbIds 为空表示全库检索
     * @return 命中块列表：content/score/kbId/docId/fileName
     */
    public List<Map<String, Object>> search(String query, List<String> kbIds, boolean restrict) {
        // 限制范围但可访问列表为空 => 无结果，避免退回全库导致越权
        if (restrict && (kbIds == null || kbIds.isEmpty())) {
            return Collections.emptyList();
        }
        int topK = aiProperties.getRag().getMaxResults();
        // 开启重排时先取更多候选，再精排截断到 topK
        int candidates = rerankClient.isEnabled()
                ? topK * Math.max(1, aiProperties.getRerank().getCandidateMultiplier()) : topK;
        Embedding queryEmbedding = embeddingModel.embed(query).content();
        EmbeddingSearchRequest.EmbeddingSearchRequestBuilder builder = EmbeddingSearchRequest.builder()
                .queryEmbedding(queryEmbedding)
                .maxResults(candidates)
                .minScore(aiProperties.getRag().getMinScore());
        if (kbIds != null && !kbIds.isEmpty()) {
            builder.filter(MetadataFilterBuilder.metadataKey("kb_id").isIn(kbIds));
        }
        List<EmbeddingMatch<TextSegment>> matches = embeddingStore.search(builder.build()).matches();

        // 重排精排：用重排模型对候选重新打分排序（失败则保留向量顺序）
        if (rerankClient.isEnabled() && matches.size() > 1) {
            List<String> docs = matches.stream()
                    .map(m -> m.embedded().text()).collect(Collectors.toList());
            List<OllamaRerankClient.RerankResult> ranked = rerankClient.rerank(query, docs);
            if (ranked != null) {
                List<EmbeddingMatch<TextSegment>> reordered = new ArrayList<>();
                for (OllamaRerankClient.RerankResult r : ranked) {
                    if (r.index >= 0 && r.index < matches.size()) {
                        reordered.add(matches.get(r.index));
                    }
                }
                if (reordered.size() == matches.size()) {
                    matches = reordered;
                }
            }
            if (matches.size() > topK) {
                matches = new ArrayList<>(matches.subList(0, topK));
            }
        }

        List<Map<String, Object>> result = new ArrayList<>(matches.size());
        for (EmbeddingMatch<TextSegment> match : matches) {
            TextSegment segment = match.embedded();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("content", segment.text());
            item.put("score", match.score());
            Map<String, Object> meta = segment.metadata().toMap();
            item.put("kbId", meta.get("kb_id"));
            item.put("docId", meta.get("doc_id"));
            item.put("fileName", meta.get("file_name"));
            result.add(item);
        }
        return result;
    }
}
