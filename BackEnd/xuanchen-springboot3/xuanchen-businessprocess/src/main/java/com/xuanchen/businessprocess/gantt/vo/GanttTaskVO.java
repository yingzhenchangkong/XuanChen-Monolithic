package com.xuanchen.businessprocess.gantt.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 甘特任务视图对象（列表查询用，字段与 dhtmlx-gantt 的 task 一一对应）
 *
 * @author XuanChen
 * @date 2026-11-13
 */
@Data
public class GanttTaskVO implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private String projectId;
    private String parentId;
    private String taskName;
    private Integer taskType;
    private String startDate;
    private String endDate;
    private Integer duration;
    private Integer progress;
    private String assigneeUserName;
    /** 展示名：暂取 user_name，人员表拆分迁移完成后可改为 JOIN profile 的 real_name */
    private String assigneeName;
    private Integer priority;
    private Integer sortNo;
    private Integer status;
}
