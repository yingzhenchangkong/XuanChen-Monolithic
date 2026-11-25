package com.xuanchen.ai.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.xuanchen.ai.entity.LogAi;
import com.xuanchen.ai.service.ILogAiService;
import com.xuanchen.common.entity.Result;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.shiro.authz.annotation.RequiresRoles;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * AI 审计日志管理（后台）。
 * <p>路径挂在 /monitor/ai/** 下，自动继承 SecurityConfig 的 admin URL 拦截，
 * 类级 @PreAuthorize 为第二道防线。日志只读，写入由各业务链路的 log() 负责。</p>
 *
 * @author XuanChen
 * @date 2026-11-21
 */
@RestController
@RequiresRoles("admin")
@RequestMapping("/monitor/ai/audit")
public class AiAuditController {

    @Autowired
    private ILogAiService logAiService;

    /** 审计日志列表（按用户 / 动作 / 模块 / 时间范围筛选） */
    @GetMapping("/list")
    public Result<IPage<LogAi>> list(LogAi query,
            @RequestParam(name = "beginTime", required = false) String beginTime,
            @RequestParam(name = "endTime", required = false) String endTime,
            @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
            @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
            HttpServletRequest req) {
        return Result.success(logAiService.pageQuery(query, beginTime, endTime, pageNo, pageSize));
    }

    /** 统计：按动作/模块分组 + 近 N 日趋势 + 活跃用户 TOP */
    @GetMapping("/stats")
    public Result<Map<String, Object>> stats(
            @RequestParam(name = "days", defaultValue = "7") Integer days) {
        return Result.success(logAiService.stats(days == null ? 7 : days));
    }
}
