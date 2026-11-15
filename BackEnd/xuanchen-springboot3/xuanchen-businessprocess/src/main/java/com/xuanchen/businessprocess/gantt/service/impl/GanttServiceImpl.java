package com.xuanchen.businessprocess.gantt.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.xuanchen.businessprocess.gantt.entity.GanttLink;
import com.xuanchen.businessprocess.gantt.entity.GanttProject;
import com.xuanchen.businessprocess.gantt.entity.GanttTask;
import com.xuanchen.businessprocess.gantt.mapper.GanttLinkMapper;
import com.xuanchen.businessprocess.gantt.mapper.GanttProjectMapper;
import com.xuanchen.businessprocess.gantt.mapper.GanttTaskMapper;
import com.xuanchen.businessprocess.gantt.service.IGanttService;
import com.xuanchen.businessprocess.gantt.vo.GanttLinkVO;
import com.xuanchen.businessprocess.gantt.vo.GanttPlanVO;
import com.xuanchen.common.cache.CacheDomains;
import com.xuanchen.common.cache.CacheSupport;
import com.xuanchen.common.exception.BusinessException;
import com.xuanchen.common.utils.StringUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 甘特图服务实现
 *
 * <p>一致性约定：计划数据要求实时（拖拽后必须立刻反映），因此不做读缓存；
 * 每次写操作提交后递增 GANTT 域版本号，让后续接入的工作台/统计缓存自动失效。</p>
 *
 * @author XuanChen
 * @date 2026-11-13
 */
@Service
public class GanttServiceImpl implements IGanttService {

    @Autowired
    private GanttProjectMapper projectMapper;
    @Autowired
    private GanttTaskMapper taskMapper;
    @Autowired
    private GanttLinkMapper linkMapper;
    @Autowired
    private CacheSupport cacheSupport;

    @Override
    public IPage<GanttProject> pageProject(IPage<GanttProject> page, String projectName, String ownerUserName) {
        LambdaQueryWrapper<GanttProject> qw = new LambdaQueryWrapper<>();
        if (StringUtil.isNotEmpty(projectName)) {
            qw.like(GanttProject::getProjectName, projectName);
        }
        if (StringUtil.isNotEmpty(ownerUserName)) {
            qw.eq(GanttProject::getOwnerUserName, ownerUserName);
        }
        qw.orderByDesc(GanttProject::getCreateTime);
        return projectMapper.selectPage(page, qw);
    }

    @Override
    public List<GanttProject> listProjects() {
        return projectMapper.selectList(new LambdaQueryWrapper<GanttProject>()
                .orderByDesc(GanttProject::getCreateTime));
    }

    @Override
    public IPage<GanttProject> pageProjectForExport(IPage<GanttProject> page, String lastId) {
        LambdaQueryWrapper<GanttProject> qw = new LambdaQueryWrapper<>();
        if (StringUtil.isNotEmpty(lastId)) {
            qw.gt(GanttProject::getId, lastId);
        }
        qw.orderByAsc(GanttProject::getId);
        return projectMapper.selectPage(page, qw);
    }

    @Override
    public GanttProject getProject(String id) {
        GanttProject project = projectMapper.selectById(id);
        if (project == null) {
            throw new BusinessException(404, "项目不存在或已被删除！");
        }
        return project;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public GanttProject saveProject(GanttProject project) {
        if (StringUtil.isEmpty(project.getProjectCode()) || StringUtil.isEmpty(project.getProjectName())) {
            throw new BusinessException(400, "项目编号与项目名称不能为空！");
        }
        Long exists = projectMapper.selectCount(new LambdaQueryWrapper<GanttProject>()
                .eq(GanttProject::getProjectCode, project.getProjectCode()));
        if (exists != null && exists > 0) {
            throw new BusinessException(409, "项目编号已存在！");
        }
        if (project.getStatus() == null) {
            project.setStatus(1);
        }
        if (StringUtil.isEmpty(project.getOwnerUserName())) {
            project.setOwnerUserName("admin");
        }
        project.setId(null);
        project.setDelFlag(null);
        projectMapper.insert(project);
        invalidate();
        return project;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public GanttProject updateProject(GanttProject project) {
        if (StringUtil.isEmpty(project.getId())) {
            throw new BusinessException(400, "缺少项目ID！");
        }
        getProject(project.getId());
        Long exists = projectMapper.selectCount(new LambdaQueryWrapper<GanttProject>()
                .eq(GanttProject::getProjectCode, project.getProjectCode())
                .ne(GanttProject::getId, project.getId()));
        if (exists != null && exists > 0) {
            throw new BusinessException(409, "项目编号已存在！");
        }
        project.setDelFlag(null);
        projectMapper.updateById(project);
        invalidate();
        return project;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeProject(String ids) {
        if (StringUtil.isEmpty(ids)) {
            throw new BusinessException(400, "缺少项目ID！");
        }
        List<String> idList = Arrays.asList(ids.split(","));
        projectMapper.deleteBatchIds(idList);
        taskMapper.delete(new LambdaQueryWrapper<GanttTask>().in(GanttTask::getProjectId, idList));
        linkMapper.delete(new LambdaQueryWrapper<GanttLink>().in(GanttLink::getProjectId, idList));
        invalidate();
    }

    @Override
    public GanttPlanVO plan(String projectId) {
        if (StringUtil.isEmpty(projectId)) {
            throw new BusinessException(400, "缺少项目ID！");
        }
        GanttProject project = getProject(projectId);
        GanttPlanVO vo = new GanttPlanVO();
        vo.setProject(project);
        vo.setTasks(taskMapper.selectPlanTasks(projectId));

        List<GanttLink> links = linkMapper.selectList(new LambdaQueryWrapper<GanttLink>()
                .eq(GanttLink::getProjectId, projectId)
                .orderByAsc(GanttLink::getId));
        List<GanttLinkVO> linkVOs = new ArrayList<>();
        for (GanttLink link : links) {
            GanttLinkVO item = new GanttLinkVO();
            item.setId(link.getId());
            item.setProjectId(link.getProjectId());
            item.setSourceTaskId(link.getSourceTaskId());
            item.setTargetTaskId(link.getTargetTaskId());
            item.setLinkType(link.getLinkType());
            item.setLag(link.getLag());
            linkVOs.add(item);
        }
        vo.setLinks(linkVOs);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public GanttTask saveTask(GanttTask task) {
        if (StringUtil.isEmpty(task.getProjectId()) || StringUtil.isEmpty(task.getTaskName())) {
            throw new BusinessException(400, "所属项目与任务名称不能为空！");
        }
        getProject(task.getProjectId());
        int days = normalizeDates(task);
        if (task.getDuration() == null || task.getDuration() <= 0) {
            task.setDuration(days);
        }
        if (task.getTaskType() == null) {
            task.setTaskType(1);
        }
        if (task.getProgress() == null) {
            task.setProgress(0);
        }
        if (task.getPriority() == null) {
            task.setPriority(2);
        }
        if (task.getSortNo() == null) {
            task.setSortNo(0);
        }
        if (task.getStatus() == null) {
            task.setStatus(1);
        }
        if (StringUtil.isNotEmpty(task.getParentId())) {
            GanttTask parent = taskMapper.selectById(task.getParentId());
            if (parent == null || !task.getProjectId().equals(parent.getProjectId())) {
                throw new BusinessException(400, "父任务不存在或不属于当前项目！");
            }
        }
        task.setDelFlag(null);
        if (StringUtil.isEmpty(task.getId())) {
            task.setId(null);
            taskMapper.insert(task);
        } else {
            GanttTask old = taskMapper.selectById(task.getId());
            if (old == null || !task.getProjectId().equals(old.getProjectId())) {
                throw new BusinessException(403, "无权修改该任务！");
            }
            taskMapper.updateById(task);
        }
        invalidate();
        return task;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public GanttTask moveTask(String id, String startDate, String endDate, Integer duration) {
        GanttTask task = taskMapper.selectById(id);
        if (task == null) {
            throw new BusinessException(404, "任务不存在或已被删除！");
        }
        task.setStartDate(startDate);
        task.setEndDate(endDate);
        int days = normalizeDates(task);
        task.setDuration(duration == null || duration <= 0 ? days : duration);
        task.setDelFlag(null);
        taskMapper.updateById(task);
        invalidate();
        return task;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeTask(String id) {
        GanttTask task = taskMapper.selectById(id);
        if (task == null) {
            throw new BusinessException(404, "任务不存在或已被删除！");
        }
        Long children = taskMapper.selectCount(new LambdaQueryWrapper<GanttTask>()
                .eq(GanttTask::getParentId, id));
        if (children != null && children > 0) {
            throw new BusinessException(400, "请先删除子任务！");
        }
        linkMapper.delete(new LambdaQueryWrapper<GanttLink>()
                .and(w -> w.eq(GanttLink::getSourceTaskId, id).or().eq(GanttLink::getTargetTaskId, id)));
        taskMapper.deleteById(id);
        invalidate();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public GanttLink saveLink(GanttLink link) {
        if (StringUtil.isEmpty(link.getProjectId())
                || StringUtil.isEmpty(link.getSourceTaskId())
                || StringUtil.isEmpty(link.getTargetTaskId())) {
            throw new BusinessException(400, "项目与前后置任务不能为空！");
        }
        if (link.getSourceTaskId().equals(link.getTargetTaskId())) {
            throw new BusinessException(400, "任务不能依赖自身！");
        }
        GanttTask source = taskMapper.selectById(link.getSourceTaskId());
        GanttTask target = taskMapper.selectById(link.getTargetTaskId());
        if (source == null || target == null
                || !link.getProjectId().equals(source.getProjectId())
                || !link.getProjectId().equals(target.getProjectId())) {
            throw new BusinessException(400, "前后置任务必须属于同一项目！");
        }
        if (link.getLinkType() == null) {
            link.setLinkType(0);
        }
        if (link.getLag() == null) {
            link.setLag(0);
        }
        Long exists = linkMapper.selectCount(new LambdaQueryWrapper<GanttLink>()
                .eq(GanttLink::getSourceTaskId, link.getSourceTaskId())
                .eq(GanttLink::getTargetTaskId, link.getTargetTaskId())
                .eq(GanttLink::getLinkType, link.getLinkType()));
        if (exists != null && exists > 0) {
            throw new BusinessException(409, "该依赖关系已存在！");
        }
        link.setDelFlag(null);
        link.setId(null);
        linkMapper.insert(link);
        invalidate();
        return link;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeLink(String id) {
        if (linkMapper.selectById(id) == null) {
            throw new BusinessException(404, "依赖关系不存在或已被删除！");
        }
        linkMapper.deleteById(id);
        invalidate();
    }

    /** 校验日期格式与先后关系，返回工期天数（含首尾） */
    private int normalizeDates(GanttTask task) {
        String start = task.getStartDate();
        String end = task.getEndDate();
        if (StringUtil.isEmpty(start) || StringUtil.isEmpty(end)) {
            throw new BusinessException(400, "开始日期与结束日期不能为空！");
        }
        try {
            LocalDate s = LocalDate.parse(start);
            LocalDate e = LocalDate.parse(end);
            if (e.isBefore(s)) {
                throw new BusinessException(400, "结束日期不能早于开始日期！");
            }
            return (int) (ChronoUnit.DAYS.between(s, e) + 1);
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(400, "日期格式错误，应为 yyyy-MM-dd！");
        }
    }

    /** 事务提交后递增 GANTT 域版本，Redis 故障时由 CacheSupport 兜底吞异常 */
    private void invalidate() {
        cacheSupport.afterCommit(() -> cacheSupport.bump(CacheDomains.GANTT));
    }
}
