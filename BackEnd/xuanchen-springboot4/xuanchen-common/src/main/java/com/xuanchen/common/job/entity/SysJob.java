package com.xuanchen.common.job.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 统一任务调度定义（sys_job）。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
@Data
@TableName("sys_job")
public class SysJob implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    /** 任务编码（唯一） */
    private String jobCode;
    /** 任务名称 */
    private String jobName;
    /** 分组：system/business/file/api/cache */
    private String jobGroup;
    /** 1 系统运维任务 2 业务配置任务 */
    private Integer jobType;
    /** JobHandler SPI code，或 Spring bean 名 */
    private String handler;
    /** 任务参数 JSON */
    private String params;
    /** Spring 6 位 cron */
    private String cron;
    /** 固定间隔（毫秒） */
    private Long fixedDelayMs;
    /** 0 停用 1 启用 */
    private Integer enabled;
    /** 是否允许同任务并发 */
    private Integer allowConcurrent;
    /** 分布式锁 TTL（秒） */
    private Integer lockTtlSeconds;
    /** 单次执行超时（秒） */
    private Integer timeoutSeconds;
    /** 连续失败重试上限 */
    private Integer retryMax;
    /** 退避基数（秒） */
    private Integer retryBackoffSeconds;
    /** 1 立即补跑 2 跳过本次 3 按最后时间顺延 */
    private Integer misfirePolicy;
    /** 下次执行时间（NULL 表示尽快执行） */
    private LocalDateTime nextRunTime;
    private LocalDateTime lastRunTime;
    /** 1 成功 2 失败 3 超时 4 跳过 */
    private Integer lastStatus;
    private Long lastDurationMs;
    private String lastError;
    private Integer failCount;
    /** 1 死信（调度跳过，需手动恢复） */
    private Integer deadFlag;
    private LocalDateTime deadTime;
    /** 负责人（告警接收人） */
    private String owner;
    private String remark;

    private Integer delFlag;
    private String createBy;
    private LocalDateTime createTime;
    private String updateBy;
    private LocalDateTime updateTime;
}
