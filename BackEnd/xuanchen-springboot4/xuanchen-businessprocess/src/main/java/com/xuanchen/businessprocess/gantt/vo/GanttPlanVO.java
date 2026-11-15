package com.xuanchen.businessprocess.gantt.vo;

import com.xuanchen.businessprocess.gantt.entity.GanttProject;
import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 计划详情聚合视图：一次请求返回项目 + 任务 + 依赖，避免前端 N+1
 *
 * @author XuanChen
 * @date 2026-11-13
 */
@Data
public class GanttPlanVO implements Serializable {
    private static final long serialVersionUID = 1L;

    private GanttProject project;
    private List<GanttTaskVO> tasks = new ArrayList<>();
    private List<GanttLinkVO> links = new ArrayList<>();
}
