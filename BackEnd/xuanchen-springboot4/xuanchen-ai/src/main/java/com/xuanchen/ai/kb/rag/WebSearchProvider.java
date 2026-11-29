package com.xuanchen.ai.kb.rag;

import java.util.List;
import java.util.Map;

/**
 * 联网搜索提供者：把用户问题发往外部/自建搜索引擎，返回与知识库 refs 同结构的片段。
 * <p>实现需保证：返回项的 key 至少含 content（正文）、fileName（标题）、source（固定 web）、
 * url（来源链接）、score（相关性），以便 AiChatService 直接并入 refs，复用 [n] 编号与落库链路。</p>
 * <p>失败不应抛异常到主链路：返回空列表即可，问答自动降级为纯知识库。</p>
 *
 * @author XuanChen
 * @date 2026-11-21
 */
public interface WebSearchProvider {

    /**
     * 联网检索
     *
     * @param query 检索关键词（通常是 Query 改写后的独立问句）
     * @return 命中片段列表；空列表表示未启用/失败/无结果，主链路自动降级
     */
    List<Map<String, Object>> search(String query);

    /**
     * 带审计的联网检索：在 search 基础上返回每个引擎的尝试明细。
     * <p>默认实现直接包装 search，仅产出一个 success/empty 汇总，不落库；
     * SearXngWebSearchProvider 覆盖本方法以收集逐个引擎的过程数据。</p>
     *
     * @param query 检索关键词
     * @param ctx   审计上下文（可为 null，此时不关心归属）
     * @return 检索结果 + 审计过程数据
     */
    default WebSearchOutcome searchWithAudit(String query, WebSearchAuditContext ctx) {
        long start = System.nanoTime();
        List<Map<String, Object>> refs = search(query);
        int cost = (int) ((System.nanoTime() - start) / 1_000_000L);
        String status = refs == null || refs.isEmpty() ? "empty" : "success";
        List<WebSearchOutcome.Attempt> attempts = List.of(
                new WebSearchOutcome.Attempt("-", status, null, refs == null ? 0 : refs.size(), cost, null, List.of()));
        return new WebSearchOutcome(refs == null ? List.of() : refs, attempts, false, cost,
                refs != null && !refs.isEmpty(), null);
    }

    /** 总开关是否开启（配置层） */
    boolean isEnabled();

    /** 服务是否可用（未熔断且至少有一个健康引擎） */
    boolean isAvailable();

    /** 当前轮询引擎标识（供健康检查/日志展示） */
    String currentEngine();
}
