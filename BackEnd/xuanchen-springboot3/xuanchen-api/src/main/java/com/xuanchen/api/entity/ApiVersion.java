package com.xuanchen.api.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 实体类-->数据接口服务-配置版本快照
 * 保存/回滚前的接口配置留痕（steps/契约/脱敏/密钥），不可变历史，支持一键回滚。
 *
 * @author XuanChen
 * @date 2026-11-14
 */
@Data
@TableName("api_version")
public class ApiVersion implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键（雪花，字符串存储）
     */
    private String id;

    /**
     * 接口ID（api_info.id）
     */
    private String apiId;

    /**
     * 接口编码
     */
    private String apiCode;

    /**
     * 版本号（接口内递增）
     */
    private Integer versionNo;

    /**
     * 快照：访问密钥
     */
    private String apiKey;

    /**
     * 快照：步骤链配置 JSON
     */
    private String steps;

    /**
     * 快照：响应契约
     */
    private String responseSchema;

    /**
     * 快照：脱敏字段
     */
    private String maskFields;

    /**
     * 操作人
     */
    private String changeBy;

    /**
     * 操作时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime changeTime;

    /**
     * 变更说明
     */
    private String remark;
}
