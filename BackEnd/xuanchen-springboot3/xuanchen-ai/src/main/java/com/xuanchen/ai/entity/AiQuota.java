package com.xuanchen.ai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * AI 配额（按用户按日计数，表 ai_quota）。
 *
 * @author XuanChen
 * @date 2026-11-02
 */
@Data
@TableName("ai_quota")
public class AiQuota implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    /** 用户 */
    private String username;

    /** 配额日期（yyyy-MM-dd） */
    private String quotaDate;

    /** 当日已用对话次数 */
    private Integer usedCount;

    /** 当日上限（冗余存储，便于查看历史） */
    private Integer limitCount;

    /** 额度来源维度：USER / ROLE / DEPT / GLOBAL / ADMIN / YML（差异化配额命中来源） */
    private String ruleScope;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
