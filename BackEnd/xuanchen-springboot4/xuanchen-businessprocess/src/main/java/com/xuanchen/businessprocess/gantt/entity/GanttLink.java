package com.xuanchen.businessprocess.gantt.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 实体类-->甘特任务依赖
 *
 * @author XuanChen
 * @date 2026-11-13
 */
@Data
@TableName("gantt_link")
public class GanttLink implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    private String projectId;

    /** 前置任务ID */
    private String sourceTaskId;

    /** 后置任务ID */
    private String targetTaskId;

    /** 依赖类型（0完成-开始 1开始-开始 2完成-完成 3开始-完成） */
    private Integer linkType;

    /**
     * 延迟天数。
     * `lag` 是 MySQL 8.0 窗口函数保留字，MyBatis-Plus 自动生成的 SELECT/INSERT/UPDATE
     * 不会给列名加反引号，裸写会报 SQLSyntaxErrorException（计划详情接口 500）。
     * 这里显式指定带反引号的列名；手写 SQL 时同样必须使用 `lag` 或 t.`lag`。
     */
    @TableField("`lag`")
    private Integer lag;

    @TableLogic
    private Integer delFlag;

    private String createBy;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    private String updateBy;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}
