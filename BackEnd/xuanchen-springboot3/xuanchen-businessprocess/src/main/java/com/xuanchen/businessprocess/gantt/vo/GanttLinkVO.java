package com.xuanchen.businessprocess.gantt.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 甘特依赖视图对象
 *
 * @author XuanChen
 * @date 2026-11-13
 */
@Data
public class GanttLinkVO implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private String projectId;
    /** 前置任务ID */
    private String sourceTaskId;
    /** 后置任务ID */
    private String targetTaskId;
    /** 0 FS / 1 SS / 2 FF / 3 SF */
    private Integer linkType;
    private Integer lag;
}
