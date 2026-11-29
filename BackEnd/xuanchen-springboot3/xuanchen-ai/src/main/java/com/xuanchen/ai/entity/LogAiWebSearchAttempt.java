package com.xuanchen.ai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * AI 联网搜索审计明细表（表 log_ai_web_search_attempt）。
 * <p>每个被引擎尝试一次记一行，用于统计引擎成功率 / 耗时 / 失败原因。</p>
 *
 * @author XuanChen
 * @date 2026-11-28
 */
@Data
@TableName("log_ai_web_search_attempt")
public class LogAiWebSearchAttempt implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    /** 关联主表 id */
    private String logId;

    /** 引擎标识（cache 命中时为 '-'） */
    private String engine;

    /** 状态：success / empty / fail / cooldown_skip / cache */
    private String status;

    /** HTTP 状态码（缓存/熔断跳过为 null） */
    private Integer httpStatus;

    /** 该引擎返回条数 */
    private Integer resultCount;

    /** 该引擎耗时（毫秒） */
    private Integer costMs;

    /** 错误信息（截断 500 字） */
    private String errorMsg;

    /** 脱敏后的 Top URL 列表（JSON 数组字符串） */
    private String topUrls;

    /** 创建时间 */
    private LocalDateTime createTime;
}
