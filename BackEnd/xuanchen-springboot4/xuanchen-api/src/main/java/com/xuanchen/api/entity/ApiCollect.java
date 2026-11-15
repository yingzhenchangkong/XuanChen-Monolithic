package com.xuanchen.api.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 实体类-->数据接口服务-采集任务
 * 相比 api_schedule 的增强：增量游标、失败重试退避、数据 TTL、失败状态跟踪。
 * 目标端由接口步骤链决定：链上有 collect 步骤则库表直连写入，否则结果归档 api_data。
 *
 * @author XuanChen
 * @date 2026-11-14
 */
@Data
@TableName("api_collect")
public class ApiCollect implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键（雪花，字符串存储）
     */
    private String id;

    /**
     * 任务名称
     */
    private String name;

    /**
     * 来源接口编码（source_type=api 时须已发布；industrial 时为统计标识标签）
     */
    private String apiCode;

    /**
     * 采集来源类型（api=接口链路，industrial=工业直采）
     */
    private String sourceType;

    /**
     * 工业协议配置 JSON（industrial 时必填：protocol/endpoint/unitId|rack|slot 等）
     */
    private String protocolConfig;

    /**
     * 采集周期 cron（Spring 6 位格式，支持秒级如 "0/5 * * * * ?"）
     */
    private String cron;

    /**
     * 是否启用（0停用，1启用）
     */
    private Integer enabled;

    /**
     * 增量游标字段（结果行内字段名，空=全量采集）
     */
    private String cursorField;

    /**
     * 游标入参名（空=同 cursorField，注入 params.{cursorParam}）
     */
    private String cursorParam;

    /**
     * 游标当前值（成功后按结果最大值推进）
     */
    private String cursorValue;

    /**
     * 连续失败重试次数（超过后回到正常 cron 节奏）
     */
    private Integer retryMax;

    /**
     * 重试退避基数（秒，指数递增，上限1小时）
     */
    private Integer retryBackoff;

    /**
     * 采集数据保留天数（0=永久，仅清理 api_data）
     */
    private Integer ttlDays;

    /**
     * 上次执行时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime lastRunTime;

    /**
     * 下次执行时间（到点即被调度器扫描执行）
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime nextRunTime;

    /**
     * 连续失败次数
     */
    private Integer failCount;

    /**
     * 最近失败原因
     */
    private String lastError;

    /**
     * 边缘上报密钥（空=未启用 ingest；仅重置时明文返回一次）
     */
    @JsonIgnore
    private String ingestKey;

    /**
     * 死信状态（0正常，1死信：连续失败超过重试上限，调度跳过，须重放/恢复）
     */
    private Integer deadFlag;

    /**
     * 进入死信时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime deadTime;

    /**
     * 备注
     */
    private String remark;

    /**
     * 删除状态（0正常，1已删除）
     */
    @TableLogic
    private Integer delFlag;

    /**
     * 创建人
     */
    private String createBy;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    /**
     * 更新人
     */
    private String updateBy;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;
}
