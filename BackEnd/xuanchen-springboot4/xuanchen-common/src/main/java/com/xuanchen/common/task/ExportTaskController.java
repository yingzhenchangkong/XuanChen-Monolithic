package com.xuanchen.common.task;

import com.xuanchen.common.entity.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 控制器-->异步导出任务进度轮询（登录用户均可查询，taskId 为不可猜测的 UUID）
 *
 * <p>前端流程：POST 各模块 /exportExcelAsync 拿 taskId → 每 1 秒轮询本接口 →
 * SUCCESS 时取 downloadUrl 触发下载，FAILED 或「任务不存在」时提示错误。</p>
 *
 * @author XuanChen
 * @date 2026-11-12
 */
@RestController
@RequestMapping("/task/export")
@RequiredArgsConstructor
public class ExportTaskController {

    private final AsyncExportManager asyncExportManager;

    /**
     * 轮询导出任务进度
     *
     * @param taskId 任务 ID
     * @return 进度数据；任务不存在或已过期时返回失败结果
     */
    @GetMapping("/progress")
    public Result<ExportTaskProgress> progress(@RequestParam String taskId) {
        ExportTaskProgress progress = asyncExportManager.getProgress(taskId);
        if (progress == null) {
            return Result.badRequest("导出任务不存在或已过期！");
        }
        return Result.success(progress);
    }
}
