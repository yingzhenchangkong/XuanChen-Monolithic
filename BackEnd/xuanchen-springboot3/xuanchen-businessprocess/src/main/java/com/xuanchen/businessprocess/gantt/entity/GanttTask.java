package com.xuanchen.businessprocess.gantt.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 实体类-->甘特任务
 *
 * @author XuanChen
 * @date 2026-11-13
 */
@Data
@TableName("gantt_task")
public class GanttTask implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    /** 所属项目 gantt_project.id */
    private String projectId;

    /** 父任务ID（根任务为空） */
    private String parentId;

    private String taskName;

    /** 类型（1任务 2里程碑 3汇总任务） */
    private Integer taskType;

    /** 开始日 yyyy-MM-dd */
    private String startDate;

    /** 结束日 yyyy-MM-dd */
    private String endDate;

    /** 工期（天） */
    private Integer duration;

    /** 进度百分比 0-100 */
    private Integer progress;

    /** 负责人 sys_account.user_name */
    private String assigneeUserName;

    /** 优先级（1高 2中 3低） */
    private Integer priority;

    private Integer sortNo;

    /** 状态（1正常 2已暂停） */
    private Integer status;

    @TableLogic
    private Integer delFlag;

    private String createBy;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    private String updateBy;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}
