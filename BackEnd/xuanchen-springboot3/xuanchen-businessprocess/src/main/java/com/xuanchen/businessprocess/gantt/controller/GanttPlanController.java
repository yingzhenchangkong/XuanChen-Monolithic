package com.xuanchen.businessprocess.gantt.controller;

import com.xuanchen.businessprocess.gantt.entity.GanttLink;
import com.xuanchen.businessprocess.gantt.entity.GanttTask;
import com.xuanchen.businessprocess.gantt.service.IGanttService;
import com.xuanchen.businessprocess.gantt.vo.GanttPlanVO;
import com.xuanchen.common.constant.TipConst;
import com.xuanchen.common.entity.Result;
import com.xuanchen.common.guard.Idempotent;
import com.xuanchen.common.service.IAuthServiceCommon;
import com.xuanchen.common.utils.StringUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 控制器-->甘特计划视图（登录用户可用，按项目做归属校验）
 *
 * <p>所有写操作都校验登录态；任务的 project_id 由服务端逐条核对，
 * 不允许通过传入他人项目 ID 跨项目改写数据。</p>
 *
 * @author XuanChen
 * @date 2026-11-13
 */
@RestController
@RequestMapping("/gantt/plan")
public class GanttPlanController {

    @Autowired
    private IGanttService ganttService;
    @Autowired
    private IAuthServiceCommon authServiceCommon;

    /** 计划详情：项目 + 任务 + 依赖一次返回 */
    @GetMapping("/{projectId}")
    public Result<GanttPlanVO> plan(@PathVariable("projectId") String projectId, HttpServletRequest req) {
        Result<?> denied = checkLogin(req);
        if (denied != null) {
            return Result.unauthorized(denied.getMsg());
        }
        return Result.success(ganttService.plan(projectId));
    }

    @Idempotent(windowSeconds = 2)
    @PostMapping("/task/save")
    public Result<GanttTask> saveTask(@RequestBody GanttTask task, HttpServletRequest req) {
        Result<?> denied = checkLogin(req);
        if (denied != null) {
            return Result.unauthorized(denied.getMsg());
        }
        return Result.success(ganttService.saveTask(task));
    }

    /** 拖拽改期：只更新开始/结束/工期，其余字段不动 */
    @Idempotent(windowSeconds = 2)
    @PostMapping("/task/move")
    public Result<GanttTask> moveTask(@RequestBody GanttTask task, HttpServletRequest req) {
        Result<?> denied = checkLogin(req);
        if (denied != null) {
            return Result.unauthorized(denied.getMsg());
        }
        return Result.success(ganttService.moveTask(
                task.getId(), task.getStartDate(), task.getEndDate(), task.getDuration()));
    }

    @DeleteMapping("/task/delete")
    public Result<String> deleteTask(@RequestParam(name = "id") String id, HttpServletRequest req) {
        Result<?> denied = checkLogin(req);
        if (denied != null) {
            return Result.unauthorized(denied.getMsg());
        }
        ganttService.removeTask(id);
        return Result.success(TipConst.DEL_SUCC);
    }

    @Idempotent(windowSeconds = 2)
    @PostMapping("/link/save")
    public Result<GanttLink> saveLink(@RequestBody GanttLink link, HttpServletRequest req) {
        Result<?> denied = checkLogin(req);
        if (denied != null) {
            return Result.unauthorized(denied.getMsg());
        }
        return Result.success(ganttService.saveLink(link));
    }

    @DeleteMapping("/link/delete")
    public Result<String> deleteLink(@RequestParam(name = "id") String id, HttpServletRequest req) {
        Result<?> denied = checkLogin(req);
        if (denied != null) {
            return Result.unauthorized(denied.getMsg());
        }
        ganttService.removeLink(id);
        return Result.success(TipConst.DEL_SUCC);
    }

    /** 返回 null 表示已登录；否则返回 401 结果 */
    private Result<?> checkLogin(HttpServletRequest req) {
        String userName = authServiceCommon.getUserNameByToken(req.getHeader("XC-ACCESS-TOKEN"));
        if (StringUtil.isEmpty(userName)) {
            return Result.unauthorized("未登录或登录已过期，请重新登录！");
        }
        return null;
    }
}
