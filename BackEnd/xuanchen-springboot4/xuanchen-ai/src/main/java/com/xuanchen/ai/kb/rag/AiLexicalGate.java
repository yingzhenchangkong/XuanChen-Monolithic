package com.xuanchen.ai.kb.rag;

import com.xuanchen.ai.config.AiProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * 轻量检索门禁：用字符 bigram 覆盖率承担两项工作——
 * <ol>
 *   <li>域外拒答：问题与 top1 命中块的 bigram 覆盖率低于阈值时判定知识库无相关内容，清空召回；</li>
 *   <li>轻量精排：对召回结果按「余弦分 × (1-w) + 覆盖率 × w」排序，不调用任何外部模型。</li>
 * </ol>
 * <p>纯字符串运算，零外部依赖、微秒级开销。实测（53 块语料）：域内问题 top1 覆盖率
 * 14.3%~37.5%，域外问题全为 0%，区分度优于余弦分（域内 0.60 / 域外 0.47，区间重叠）。</p>
 *
 * @author XuanChen
 * @date 2026-11-23
 */
@Component
@RequiredArgsConstructor
public class AiLexicalGate {

    private final AiProperties props;

    private AiProperties.LexicalGate cfg() {
        AiProperties.LexicalGate gate = props.getLexicalGate();
        return gate == null ? new AiProperties.LexicalGate() : gate;
    }

    public boolean isEnabled() {
        return Boolean.TRUE.equals(cfg().getEnabled());
    }

    public double minCoverage() {
        Double v = cfg().getMinCoverage();
        return v == null ? 0.10d : v;
    }

    public double sortWeight() {
        Double v = cfg().getSortWeight();
        return v == null ? 0.20d : v;
    }

    /**
     * 提取问题文本的字符 bigram 集合（中日韩表意文字 + 字母数字，忽略标点与空白）。
     * 配置的停用字符（stopChars）会先从文本中剔除，用于过滤「的吗怎么」等虚词干扰；
     * 默认留空即保留全部 bigram（实测此配置区分度已足够）。
     */
    public Set<String> queryBigrams(String text) {
        if (text == null || text.isBlank()) {
            return Collections.emptySet();
        }
        String stop = cfg().getStopChars();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (stop != null && stop.indexOf(c) >= 0) {
                continue;
            }
            if (Character.isLetterOrDigit(c)) {
                sb.append(Character.toLowerCase(c));
            }
        }
        String cleaned = sb.toString();
        if (cleaned.length() < 2) {
            return Collections.emptySet();
        }
        Set<String> grams = new HashSet<>();
        for (int i = 0; i < cleaned.length() - 1; i++) {
            grams.add(cleaned.substring(i, i + 2));
        }
        return grams;
    }

    /** 问题 bigram 在文档文本中的覆盖率 = 交集大小 / 问题 bigram 数 */
    public double coverage(Set<String> queryGrams, String docText) {
        if (queryGrams == null || queryGrams.isEmpty() || docText == null || docText.isBlank()) {
            return 0d;
        }
        Set<String> docGrams = queryBigrams(docText);
        if (docGrams.isEmpty()) {
            return 0d;
        }
        int hit = 0;
        for (String g : queryGrams) {
            if (docGrams.contains(g)) {
                hit++;
            }
        }
        return (double) hit / queryGrams.size();
    }

    /**
     * 域外判定：问题 bigram 与 top1 命中块的覆盖率低于阈值时视为「知识库无相关内容」。
     * 问题 bigram 不足（单字/空）时返回 false，避免误杀短问题。
     */
    public boolean isOutOfScope(Set<String> queryGrams, String topDocText) {
        if (queryGrams == null || queryGrams.isEmpty()) {
            return false;
        }
        return coverage(queryGrams, topDocText) < minCoverage();
    }

    /** 轻量精排分：base 为向量余弦分（0~1）时加权有效；hybrid 的 RRF 分不同量纲，调用方须跳过加权 */
    public double weightedScore(double baseScore, double coverage) {
        double w = sortWeight();
        if (w <= 0d) {
            return baseScore;
        }
        return baseScore * (1d - w) + coverage * w;
    }
}
