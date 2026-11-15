package com.xuanchen.businessprocess.gantt.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.xuanchen.businessprocess.gantt.entity.GanttLink;
import com.xuanchen.businessprocess.gantt.entity.GanttProject;
import com.xuanchen.businessprocess.gantt.entity.GanttTask;
import com.xuanchen.businessprocess.gantt.vo.GanttPlanVO;

import java.util.List;

/**
 * 甘特图服务接口
 *
 * @author XuanChen
 * @date 2026-11-13
 */
public interface IGanttService {

    IPage<GanttProject> pageProject(IPage<GanttProject> page, String projectName, String ownerUserName);

    /** 导出用游标分页：按主键升序翻页，lastId 为上一批最后一条的 ID */
    IPage<GanttProject> pageProjectForExport(IPage<GanttProject> page, String lastId);

    List<GanttProject> listProjects();

    GanttProject getProject(String id);

    GanttProject saveProject(GanttProject project);

    GanttProject updateProject(GanttProject project);

    void removeProject(String ids);

    /** 计划详情：项目 + 任务 + 依赖一次返回 */
    GanttPlanVO plan(String projectId);

    GanttTask saveTask(GanttTask task);

    /** 拖拽改期 */
    GanttTask moveTask(String id, String startDate, String endDate, Integer duration);

    void removeTask(String id);

    GanttLink saveLink(GanttLink link);

    void removeLink(String id);
}
