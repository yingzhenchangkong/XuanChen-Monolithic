package com.xuanchen.ai.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.xuanchen.ai.entity.LogAiWebSearch;
import com.xuanchen.ai.entity.LogAiWebSearchAttempt;
import com.xuanchen.ai.service.ILogAiWebSearchService;
import com.xuanchen.common.entity.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * AI 联网搜索审计管理（后台只读）。
 * <p>路径挂在 /ai/** 下，继承 SecurityConfig 的 admin URL 拦截，类级 @PreAuthorize 为第二道防线。</p>
 *
 * @author XuanChen
 * @date 2026-11-28
 */
@RestController
@RequestMapping("/ai/websearch-audit")
@RequiredArgsConstructor
@PreAuthorize("hasRole('admin')")
public class AiWebSearchAuditController {

    private final ILogAiWebSearchService logAiWebSearchService;

    /** 审计列表（按用户 / 引擎 / 成功状态 / 时间范围筛选） */
    @GetMapping("/list")
    public Result<IPage<LogAiWebSearch>> list(LogAiWebSearch query,
            @RequestParam(name = "beginTime", required = false) String beginTime,
            @RequestParam(name = "endTime", required = false) String endTime,
            @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
            @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize) {
        return Result.success(logAiWebSearchService.pageQuery(query, beginTime, endTime, pageNo, pageSize));
    }

    /** 某次检索的引擎尝试明细 */
    @GetMapping("/detail")
    public Result<List<LogAiWebSearchAttempt>> detail(
            @RequestParam(name = "logId") String logId) {
        return Result.success(logAiWebSearchService.attempts(logId));
    }

    /** 统计：今日次数 / 区间次数 / 趋势 / 活跃用户 / 引擎失败 TOP */
    @GetMapping("/stats")
    public Result<Map<String, Object>> stats(
            @RequestParam(name = "days", defaultValue = "7") Integer days) {
        return Result.success(logAiWebSearchService.stats(days == null ? 7 : days));
    }
}
