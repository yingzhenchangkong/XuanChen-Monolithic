package com.xuanchen.ai.kb.rag;

import com.xuanchen.ai.config.AiProperties;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.filter.MetadataFilterBuilder;
import dev.langchain4j.store.embedding.pgvector.PgVectorEmbeddingStore;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 向量检索服务-->问题向量化 + pgvector 相似检索 + 轻量门禁（按知识库过滤、分数阈值、域外拒答）。
 * <p>P1 供检索测试页调参；P2 问答链路直接复用本服务。</p>
 * <p>{@link AiLexicalGate} 用字符 bigram 覆盖率做域外拒答与轻量加权精排，纯内存微秒级。</p>
 *
 * @author XuanChen
 * @date 2026-10-29
 */
@Slf4j
@Service
public class AiSearchService {

    private final AiProperties aiProperties;
    private final EmbeddingModel embeddingModel;
    private final PgVectorEmbeddingStore embeddingStore;
    private final AiLexicalGate lexicalGate;

    public AiSearchService(AiProperties aiProperties,
                           EmbeddingModel embeddingModel,
                           PgVectorEmbeddingStore embeddingStore,
                           AiLexicalGate lexicalGate) {
        this.aiProperties = aiProperties;
        this.embeddingModel = embeddingModel;
        this.embeddingStore = embeddingStore;
        this.lexicalGate = lexicalGate;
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
        // 轻量门禁：取 topK 候选；候选不足时多取几条供加权精排
        int candidates = topK;
        Embedding queryEmbedding = embeddingModel.embed(query).content();
        // hybrid 模式的 score 是 RRF 融合分（上限约 2/(k+1)，k=60 时约 0.033），
        // 与 vector 模式的 0~1 余弦归一化分不同量纲；传 0.6 会全被过滤，故 hybrid 传 0，靠 topK 截断。
        boolean hybrid = "hybrid".equalsIgnoreCase(aiProperties.getVector().getSearchMode());
        double minScore = hybrid ? 0d : aiProperties.getRag().getMinScore();
        EmbeddingSearchRequest.EmbeddingSearchRequestBuilder builder = EmbeddingSearchRequest.builder()
                .queryEmbedding(queryEmbedding)
                .maxResults(candidates)
                .minScore(minScore);
        if (kbIds != null && !kbIds.isEmpty()) {
            builder.filter(MetadataFilterBuilder.metadataKey("kb_id").isIn(kbIds));
        }
        List<EmbeddingMatch<TextSegment>> matches = embeddingStore.search(builder.build()).matches();
        if (matches.isEmpty()) {
            return Collections.emptyList();
        }

        // 轻量门禁：问题 bigram 与 top1 覆盖率低于阈值 → 判定知识库无相关内容，清空召回。
        // 问答链路 buildSystemPrompt 已有「无法回答、不要编造」兜底话术，无需改问答代码。
        Set<String> queryGrams = Collections.emptySet();
        List<Double> coverages = null;
        if (lexicalGate.isEnabled()) {
            queryGrams = lexicalGate.queryBigrams(query);
            if (!queryGrams.isEmpty()) {
                double topCoverage = lexicalGate.coverage(queryGrams, matches.get(0).embedded().text());
                if (lexicalGate.isOutOfScope(queryGrams, matches.get(0).embedded().text())) {
                    log.info("轻量门禁判定域外：问题={} top1覆盖率={:.2%} 阈值={:.2%}，清空召回",
                            query, topCoverage, lexicalGate.minCoverage());
                    return Collections.emptyList();
                }
                // 轻量精排：覆盖率加权排序；hybrid 的 RRF 分数不同量纲，跳过加权
                if (lexicalGate.sortWeight() > 0d && !hybrid && matches.size() > 1) {
                    coverages = new ArrayList<>(matches.size());
                    for (EmbeddingMatch<TextSegment> m : matches) {
                        coverages.add(lexicalGate.coverage(queryGrams, m.embedded().text()));
                    }
                    final List<Double> cv = coverages;
                    final List<EmbeddingMatch<TextSegment>> finalMatches = matches;
                    List<Integer> order = new ArrayList<>(matches.size());
                    for (int i = 0; i < matches.size(); i++) {
                        order.add(i);
                    }
                    order.sort(Comparator.comparingDouble((Integer i) ->
                            lexicalGate.weightedScore(finalMatches.get(i).score(), cv.get(i))).reversed());
                    List<EmbeddingMatch<TextSegment>> reordered = new ArrayList<>(matches.size());
                    List<Double> reorderedCv = new ArrayList<>(matches.size());
                    for (Integer idx : order) {
                        reordered.add(matches.get(idx));
                        reorderedCv.add(cv.get(idx));
                    }
                    matches = reordered;
                    coverages = reorderedCv;
                    log.info("轻量门禁加权精排：问题={} 候选{}块 权重={}", query, matches.size(), lexicalGate.sortWeight());
                }
            }
        }
        if (matches.size() > topK) {
            matches = new ArrayList<>(matches.subList(0, topK));
            if (coverages != null) {
                coverages = coverages.subList(0, topK);
            }
        }

        List<Map<String, Object>> result = new ArrayList<>(matches.size());
        for (int i = 0; i < matches.size(); i++) {
            EmbeddingMatch<TextSegment> match = matches.get(i);
            TextSegment segment = match.embedded();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("content", segment.text());
            item.put("score", match.score());
            if (coverages != null) {
                item.put("coverage", coverages.get(i));
            }
            Map<String, Object> meta = segment.metadata().toMap();
            item.put("kbId", meta.get("kb_id"));
            item.put("docId", meta.get("doc_id"));
            item.put("fileName", meta.get("file_name"));
            result.add(item);
        }
        return result;
    }
}
