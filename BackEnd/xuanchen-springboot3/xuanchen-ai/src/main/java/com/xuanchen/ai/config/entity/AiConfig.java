package com.xuanchen.ai.config.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * AI 运行时配置覆盖（表 ai_config）。
 * <p>只保存管理员在页面改动过的键；未保存的键继续用 application-ai.yml 的值。
 * 这样改 yml 仍能生效，页面改的值则优先。</p>
 *
 * @author XuanChen
 * @date 2026-11-22
 */
@Data
@TableName("ai_config")
public class AiConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 配置键（models / rag.maxResults / webSearch.engines 等） */
    @TableId(type = IdType.INPUT)
    private String configKey;

    /** 配置值（models 为 JSON 数组，其余为标量或逗号分隔字符串） */
    private String configValue;

    /** 最后修改人 */
    private String updateBy;

    /** 最后修改时间 */
    private LocalDateTime updateTime;
}
