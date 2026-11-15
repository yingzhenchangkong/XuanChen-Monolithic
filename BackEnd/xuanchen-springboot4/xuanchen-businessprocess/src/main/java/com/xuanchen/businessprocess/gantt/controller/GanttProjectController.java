package com.xuanchen.businessprocess.gantt.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xuanchen.businessprocess.gantt.entity.GanttProject;
import com.xuanchen.businessprocess.gantt.service.IGanttService;
import com.xuanchen.common.constant.TipConst;
import com.xuanchen.common.entity.Result;
import com.xuanchen.common.excel.FesodSheetExportUtil;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;

/**
 * 控制器-->甘特项目管理（管理员维护）
 *
 * @author XuanChen
 * @date 2026-11-13
 */
@RestController
@RequestMapping("/gantt/project")
@RequiredArgsConstructor
@PreAuthorize("hasRole('admin')")
public class GanttProjectController {

    private final IGanttService ganttService;

    @GetMapping("/list")
    public Result<IPage<GanttProject>> list(GanttProject project,
            @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
            @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize) {
        Page<GanttProject> page = new Page<>(pageNo, pageSize);
        return Result.success(ganttService.pageProject(page, project.getProjectName(), project.getOwnerUserName()));
    }

    /** 甘特视图的项目下拉 */
    @GetMapping("/select")
    public Result<List<GanttProject>> select() {
        return Result.success(ganttService.listProjects());
    }

    @PostMapping("/add")
    public Result<GanttProject> add(@RequestBody GanttProject project) {
        return Result.success(TipConst.ADD_SUCC, ganttService.saveProject(project));
    }

    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<GanttProject> edit(@RequestBody GanttProject project) {
        return Result.success(TipConst.EDIT_SUCC, ganttService.updateProject(project));
    }

    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam(name = "id") String id) {
        ganttService.removeProject(id);
        return Result.success(TipConst.DEL_SUCC);
    }

    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam(name = "ids") String ids) {
        ganttService.removeProject(ids);
        return Result.success(TipConst.DEL_BATCH_SUCC);
    }

    /** 同步导出（游标分页）。异步导出框架已就绪，数据量上来后可切换 exportExcelAsync */
    @GetMapping("/exportExcel")
    public void exportExcel(HttpServletResponse response) throws IOException {
        FesodSheetExportUtil.export(response, "项目计划", GanttProject.class,
                GanttProject::getId, (lastId, batchSize) ->
                        ganttService.pageProjectForExport(
                                FesodSheetExportUtil.cursorPage(batchSize), lastId).getRecords());
    }
}
