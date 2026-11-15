package com.xuanchen.system.dashboard.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * VO-->工作台日历事项
 *
 * <p>type 区分来源：todo = 个人待办（sys_todo，按截止日期 due_date 标点）；
 * approve = 待我审批（bpm_task status=1，按任务生成时间 create_time 标点）；
 * notice = 已发布公告（sys_notice status=1，按发布时间 publish_time 标点，含本人阅读状态）。</p>
 *
 * @author XuanChen
 * @date 2026-11-12
 */
@Data
public class DashboardCalendarVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 事项类型（todo=个人待办 approve=待我审批 notice=通知公告）
     */
    private String type;

    /**
     * 业务主键（sys_todo.id / bpm_task.id）
     */
    private String id;

    /**
     * 标题（待办事项 / 业务摘要）
     */
    private String title;

    /**
     * 标点日期（yyyy-MM-dd）
     */
    private String date;

    /**
     * 状态（todo: 0待办 1完成；approve: 1待处理）
     */
    private Integer status;

    /**
     * 待办优先级（1高 2中 3低，仅 type=todo）
     */
    private Integer priority;

    /**
     * 待办类型（字典 todo_type，仅 type=todo，空=未分类）
     */
    private String todoType;

    /**
     * 是否已逾期（仅 type=todo，服务端派生）
     */
    private Integer overdue;

    /**
     * 审批节点名称（仅 type=approve）
     */
    private String nodeName;

    /**
     * 流程实例主键（仅 type=approve，供工作台就地打开审批弹窗加载实例详情 / 流程图）
     */
    private String instanceId;

    /**
     * 处理结果（仅 type=approve：1同意 2驳回，未处理为空）
     */
    private Integer result;

    /**
     * 阅读状态（仅 type=notice：0未读 1已读）
     */
    private Integer readStatus;

    /**
     * 公告阅读记录主键（仅 type=notice，标记已读用）
     */
    private String noticeStatusId;
}
