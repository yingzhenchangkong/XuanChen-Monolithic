package com.xuanchen.system.job.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.xuanchen.common.entity.Result;
import com.xuanchen.common.job.entity.SysJob;
import com.xuanchen.common.job.entity.LogJob;
import com.xuanchen.common.job.service.JobAdminService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 统一调度管理接口（admin）。业务编排在 common.job.JobAdminService，鉴权在此层。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
@Slf4j
@RestController
@PreAuthorize("hasRole('admin')")
@RequestMapping("/system/job")
public class SysJobController {

    @Autowired
    private JobAdminService jobAdminService;

    @GetMapping("/list")
    public Result<IPage<SysJob>> list(SysJob query,
                                      @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                      @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize) {
        return Result.success(jobAdminService.pageList(query, pageNo, pageSize));
    }

    @GetMapping("/log")
    public Result<IPage<LogJob>> log(@RequestParam(name = "jobCode", required = false) String jobCode,
                                        @RequestParam(name = "status", required = false) Integer status,
                                        @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                        @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize) {
        return Result.success(jobAdminService.logPage(jobCode, status, pageNo, pageSize));
    }

    @PostMapping("/edit")
    public Result<String> edit(@RequestBody SysJob job) {
        return jobAdminService.edit(job) ? Result.success("操作成功") : Result.error("操作失败，任务不存在");
    }

    @PostMapping("/run")
    public Result<String> run(@RequestParam("jobCode") String jobCode) {
        return jobAdminService.run(jobCode) ? Result.success("已触发执行") : Result.error("任务不存在");
    }

    @PostMapping("/resume")
    public Result<String> resume(@RequestParam("jobCode") String jobCode) {
        return jobAdminService.resume(jobCode) ? Result.success("已恢复") : Result.error("任务不存在");
    }

    /** 启用 / 停用：enabled=1 启用（按 cron 重算下次时间），0 停用 */
    @PostMapping("/toggle")
    public Result<String> toggle(@RequestParam("jobCode") String jobCode,
                                 @RequestParam("enabled") Integer enabled) {
        if (enabled == null || (enabled != 0 && enabled != 1)) {
            return Result.error("状态值只能为 0 或 1");
        }
        return jobAdminService.toggle(jobCode, enabled)
                ? Result.success(enabled == 1 ? "已启用" : "已停用")
                : Result.error("操作失败，任务不存在");
    }

    @PostMapping("/log/clean")
    public Result<String> cleanLog(@RequestParam(name = "jobCode", required = false) String jobCode,
                                   @RequestParam(name = "days", required = false) Integer days) {
        int n = jobAdminService.cleanLog(jobCode, days);
        return Result.success("已清理 " + n + " 条日志");
    }

    /** 死信批量重放（重放中心）：恢复全部死信任务并立即排一次 */
    @PostMapping("/replayDead")
    public Result<String> replayDead() {
        int n = jobAdminService.replayDeadLetters();
        return Result.success("已恢复 " + n + " 个死信任务");
    }

    /** 执行耗时看板：近 days 天按任务聚合次数 / 成功 / 失败 / 平均与最大耗时 */
    @GetMapping("/log/stats")
    public Result<java.util.List<java.util.Map<String, Object>>> logStats(
            @RequestParam(name = "days", defaultValue = "7") Integer days) {
        return Result.success(jobAdminService.logStats(days));
    }
}
