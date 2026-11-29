package com.xuanchen.ai.kb.rag;

import java.util.List;
import java.util.Map;

/**
 * 联网搜索结果 + 审计过程数据。
 * <p>Provider 的 {@code searchWithAudit} 返回本对象：refs 供问答链路正常拼接引用，
 * attempts 供审计落库。普通 {@code search} 调用方拿不到本对象，行为不变。</p>
 *
 * @param refs       命中片段（与知识库 refs 同结构）
 * @param attempts   每个引擎的尝试明细
 * @param cacheHit   是否命中内存缓存
 * @param totalMs    整次检索耗时（毫秒）
 * @param success    是否拿到结果
 * @param errorMsg   汇总错误（全失败时非空）
 * @author XuanChen
 * @date 2026-11-28
 */
public record WebSearchOutcome(
        List<Map<String, Object>> refs,
        List<Attempt> attempts,
        boolean cacheHit,
        long totalMs,
        boolean success,
        String errorMsg) {

    /** 单次引擎尝试明细 */
    public record Attempt(
            String engine,
            String status,
            Integer httpStatus,
            int resultCount,
            long costMs,
            String errorMsg,
            List<String> urls) {
    }
}
