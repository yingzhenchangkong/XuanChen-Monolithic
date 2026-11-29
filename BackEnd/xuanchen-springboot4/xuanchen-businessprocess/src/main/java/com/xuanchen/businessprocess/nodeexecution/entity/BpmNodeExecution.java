package com.xuanchen.businessprocess.nodeexecution.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 实体类-->节点处理器执行记录
 *
 * <p>幂等键：instance_id + node_key + handler_code + phase + enter_round
 * （同一节点被驳回重入时 enter_round 递增，允许再次执行）。</p>
 *
 * @author XuanChen
 * @date 2026-11-08
 */
@Data
@TableName("bpm_node_execution")
public class BpmNodeExecution implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private String id;

    /** 流程实例ID */
    private String instanceId;

    /** 节点标识（BPMN id） */
    private String nodeKey;

    /** 节点名称 */
    private String nodeName;

    /** 处理器标识 */
    private String handlerCode;

    /** 执行阶段：SERVICE / ON_ENTER / ON_APPROVE / ON_REJECT */
    private String phase;

    /** 节点轮次（同一节点第几次进入，从 1 开始） */
    private Integer enterRound;

    /** 状态：0待执行 1成功 2失败 3跳过 */
    private Integer status;

    /** 入参（JSON） */
    private String params;

    /** 出参（JSON） */
    private String result;

    /** 错误信息 */
    private String error;

    /** 耗时（毫秒） */
    private Integer costMs;

    /** 重试次数 */
    private Integer retryCount;

    /** 创建者 */
    private String createBy;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    /** 更新时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;
}
