package com.xuanchen.businessprocess.handler;

/**
 * 节点处理器执行阶段常量
 *
 * <p>SERVICE = 服务节点执行；ON_ENTER = 进入审批节点（生成待办前）；
 * ON_APPROVE = 审批通过；ON_REJECT = 审批驳回；ON_END = 流程到达结束节点（实时同步执行）。</p>
 *
 * @author XuanChen
 * @date 2026-11-08
 */
public final class BpmNodePhase {

    /** 服务节点（流程走到即执行） */
    public static final String SERVICE = "SERVICE";
    /** 进入审批节点（生成待办前） */
    public static final String ON_ENTER = "ON_ENTER";
    /** 审批通过 */
    public static final String ON_APPROVE = "ON_APPROVE";
    /** 审批驳回 */
    public static final String ON_REJECT = "ON_REJECT";
    /** 结束节点（token 到达结束事件，实时同步执行，失败回滚本次流转） */
    public static final String ON_END = "ON_END";

    private BpmNodePhase() {
    }
}
