package com.xuanchen.ai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * AI 操作审计日志（表 ai_audit_log）。
 *
 * @author XuanChen
 * @date 2026-11-02
 */
@Data
@TableName("ai_audit_log")
public class AiAuditLog implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    /** 操作人 */
    private String username;

    /** 动作：chat / doc_upload / doc_text / doc_import / doc_parse / doc_reparse / doc_delete / feedback */
    private String action;

    /** 模块：ai-chat / ai-kb */
    private String module;

    /** 业务id：sessionId / docId */
    private String bizId;

    /** 详情（问题/文件名等，已截断） */
    private String detail;

    /** 客户端IP */
    private String ip;

    /** 创建时间 */
    private LocalDateTime createTime;
}
