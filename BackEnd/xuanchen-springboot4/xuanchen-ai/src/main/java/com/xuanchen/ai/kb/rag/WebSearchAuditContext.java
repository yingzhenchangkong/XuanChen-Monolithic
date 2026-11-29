package com.xuanchen.ai.kb.rag;

/**
 * 联网搜索审计上下文：由问答链路传入，供 Provider 埋点与审计落库使用。
 * <p>Provider 只负责收集过程数据，不感知存储；落库由 {@code ILogAiWebSearchService} 完成。</p>
 *
 * @param username  当前登录用户
 * @param sessionId 会话 id
 * @param question    用户原始问题
 * @param searchQuery Query 改写后的检索词（实际发给 SearXNG）
 * @param clientIp    客户端 IP
 * @param traceId     与 app.log 对齐的链路 id（MDC）
 * @author XuanChen
 * @date 2026-11-28
 */
public record WebSearchAuditContext(
        String username,
        String sessionId,
        String question,
        String searchQuery,
        String clientIp,
        String traceId) {
}
