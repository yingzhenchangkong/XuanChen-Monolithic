package com.xuanchen.ai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * AI 联网搜索审计主表（表 log_ai_web_search）。
 * <p>一次联网检索（用户点一次「联网」发问）记一行；每个被引擎尝试的明细见
 * {@link LogAiWebSearchAttempt}。写入失败不影响问答主链路。</p>
 *
 * @author XuanChen
 * @date 2026-11-28
 */
@Data
@TableName("log_ai_web_search")
public class LogAiWebSearch implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    /** 操作人 */
    private String username;

    /** 会话 id */
    private String sessionId;

    /** 用户原始问题（截断 500 字） */
    private String question;

    /** Query 改写后的检索词（截断 500 字） */
    private String searchQuery;

    /** 与 app.log 对齐的 traceId */
    private String traceId;

    /** 客户端 IP */
    private String clientIp;

    /** 是否命中内存缓存（命中时未真正访问上游引擎） */
    private Boolean cacheHit;

    /** 本次联网是否拿到结果 */
    private Boolean success;

    /** 联网返回的引用条数（裁剪前） */
    private Integer resultCount;

    /** 参与的引擎尝试次数 */
    private Integer engineCount;

    /** 失败的引擎次数 */
    private Integer failCount;

    /** 整次检索耗时（毫秒） */
    private Integer totalMs;

    /** 汇总错误信息（截断 500 字） */
    private String errorMsg;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 查询条件用：按参与引擎过滤（不落库，通过明细表 EXISTS 过滤） */
    @TableField(exist = false)
    private String engine;
}
