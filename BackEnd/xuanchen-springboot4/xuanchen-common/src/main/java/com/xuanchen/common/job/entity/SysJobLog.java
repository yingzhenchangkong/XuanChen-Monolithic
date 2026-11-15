package com.xuanchen.common.job.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 统一任务执行日志（sys_job_log）。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
@Data
@TableName("sys_job_log")
public class SysJobLog implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    private String jobId;
    private String jobCode;
    /** 执行实例标识 */
    private String instanceId;
    /** 1 定时 2 手动 3 重试 */
    private Integer triggerType;
    private Integer retryTimes;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Long durationMs;
    /** 0 运行中 1 成功 2 失败 3 超时 4 跳过（未抢到锁） */
    private Integer status;
    /** 错误摘要 + 堆栈（截断 2000 字） */
    private String errorMsg;

    private LocalDateTime createTime;
}
