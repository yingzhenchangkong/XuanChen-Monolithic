package com.xuanchen.ai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * AI 差异化配额规则（表 ai_quota_rule）。
 *
 * @author XuanChen
 * @date 2026-11-22
 */
@Data
@TableName("ai_quota_rule")
public class AiQuotaRule implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    /** 维度：1=用户 2=角色 3=部门 99=全局 */
    private Integer scopeType;

    /** 对象：username / role_code / dept_code；全局固定 GLOBAL */
    private String scopeValue;

    /** 每日上限，0=不限量 */
    private Integer dailyLimit;

    /** 排序（仅展示，命中取最严格与其无关） */
    private Integer priority;

    /** 1=启用 0=停用 */
    private Integer status;

    private String remark;

    private String createBy;

    private LocalDateTime createTime;

    private String updateBy;

    private LocalDateTime updateTime;
}
