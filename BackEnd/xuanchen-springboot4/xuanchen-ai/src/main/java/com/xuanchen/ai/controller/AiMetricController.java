package com.xuanchen.ai.controller;

import com.xuanchen.ai.chat.service.IAiMessageService;
import com.xuanchen.common.entity.Result;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * AI Token / 耗时指标统计（后台，用量看板数据源）。
 * <p>路径挂在 /monitor/ai/** 下，自动继承 admin URL 拦截，
 * 类级 @PreAuthorize 为第二道防线。数据来自 ai_message 新增的
 * input_tokens / output_tokens / first_token_ms / total_ms 列（只统计 assistant 消息）。</p>
 *
 * @author XuanChen
 * @date 2026-11-22
 */
@RestController
@PreAuthorize("hasRole('admin')")
@RequestMapping("/monitor/ai/metric")
public class AiMetricController {

    @Autowired
    private IAiMessageService messageService;

    /** Token / 耗时统计：总量、均值 + 按天趋势 + 模型 TOP + 用户 TOP（days 钳制 1~90，默认 7） */
    @GetMapping("/stats")
    public Result<Map<String, Object>> stats(
            @RequestParam(name = "days", defaultValue = "7") Integer days) {
        return Result.success(messageService.metricStats(days == null ? 7 : days));
    }
}
