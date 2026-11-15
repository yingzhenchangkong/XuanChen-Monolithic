package com.xuanchen.ai.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.xuanchen.ai.entity.AiAuditLog;

/**
 * AI 审计日志服务。
 *
 * @author XuanChen
 * @date 2026-11-02
 */
public interface IAiAuditService extends IService<AiAuditLog> {

    /**
     * 记录一条 AI 操作审计。
     *
     * @param username 操作人
     * @param action   动作（chat / doc_upload / doc_parse ...）
     * @param module   模块（ai-chat / ai-kb）
     * @param bizId    业务 id（sessionId / docId）
     * @param detail   详情（问题/文件名等，内部会截断）
     * @param ip       客户端 IP（可为 null）
     */
    void log(String username, String action, String module, String bizId, String detail, String ip);
}
