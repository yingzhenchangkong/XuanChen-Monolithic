package com.xuanchen.common.job.core;

import com.xuanchen.common.job.entity.SysJob;
import lombok.Data;

import java.util.Map;

/**
 * 任务执行上下文，贯穿 JobDispatcher → JobRunner → JobHandler。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
@Data
public class JobExecutionContext {

    /** 任务编码 */
    private String jobCode;

    /** 触发类型：1 定时 2 手动 3 重试 */
    private int triggerType;

    /** 执行实例标识（IP:port:uuid） */
    private String instanceId;

    /** 重试次数（来自 sys_job.fail_count） */
    private int retryTimes;

    /** 任务参数（由 sys_job.params JSON 解析） */
    private Map<String, Object> params;

    /** 本次执行的 sys_job 行快照 */
    private SysJob sysJob;

    /** 本次执行日志 id（JobRunner 填充） */
    private String logId;
}
