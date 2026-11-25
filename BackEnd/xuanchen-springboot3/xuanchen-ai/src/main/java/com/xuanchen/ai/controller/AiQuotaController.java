package com.xuanchen.ai.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.xuanchen.ai.config.AiProperties;
import com.xuanchen.ai.entity.AiQuota;
import com.xuanchen.ai.entity.AiQuotaRule;
import com.xuanchen.ai.service.IAiQuotaRuleService;
import com.xuanchen.ai.service.IAiQuotaService;
import com.xuanchen.ai.service.ILogAiService;
import com.xuanchen.common.entity.Result;
import com.xuanchen.common.service.IAuthServiceCommon;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.shiro.authz.annotation.RequiresRoles;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * AI 配额管理（后台，sb3 Shiro 版）。
 * <p>路径挂在 /monitor/ai/** 下，类级 @RequiresRoles 为第二道防线。用量监控与差异化规则维护。</p>
 *
 * @author XuanChen
 * @date 2026-11-21
 */
@RestController
@RequiresRoles("admin")
@RequestMapping("/monitor/ai/quota")
public class AiQuotaController {

    @Autowired
    private IAiQuotaService aiQuotaService;

    @Autowired
    private IAiQuotaRuleService ruleService;

    @Autowired
    private IAuthServiceCommon authServiceCommon;

    @Autowired
    private ILogAiService auditService;

    @Autowired
    private AiProperties aiProperties;

    /** 配额列表（按用户模糊 / 日期范围筛选） */
    @GetMapping("/list")
    public Result<IPage<AiQuota>> list(AiQuota query,
            @RequestParam(name = "beginDate", required = false) String beginDate,
            @RequestParam(name = "endDate", required = false) String endDate,
            @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
            @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize) {
        return Result.success(aiQuotaService.pageQuery(query, beginDate, endDate, pageNo, pageSize));
    }

    /** 统计：今日概览 + 近 N 日趋势 + 用户用量 TOP + 生效限额 */
    @GetMapping("/stats")
    public Result<Map<String, Object>> stats(
            @RequestParam(name = "days", defaultValue = "7") Integer days) {
        return Result.success(aiQuotaService.stats(days == null ? 7 : days));
    }

    /** 读取全局上限配置（兼容旧接口） */
    @GetMapping("/config")
    public Result<Map<String, Object>> config() {
        Map<String, Object> info = aiQuotaService.configInfo();
        info.put("ymlDefault", aiProperties.getQuota().getDailyChatLimit());
        return Result.success(info);
    }

    /** 保存全局上限（0=不限量），写 GLOBAL 规则，保存即热生效，并落审计 */
    @PostMapping("/config")
    public Result<String> saveConfig(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        int limit;
        try {
            Object raw = body == null ? null : body.get("limit");
            limit = raw == null ? -1 : Integer.parseInt(String.valueOf(raw).trim());
        } catch (NumberFormatException e) {
            limit = -1;
        }
        if (limit < 0 || limit > 100_000) {
            return Result.error("每日上限须为 0~100000 之间的整数（0 表示不限量）");
        }
        String userName = authServiceCommon.getCurrentUserName();
        aiQuotaService.saveDailyLimit(limit, userName);
        auditService.log(userName, "quota_config", "ai-quota", null,
                "全局每日对话上限=" + limit + (limit == 0 ? "（不限量）" : ""), request.getRemoteAddr());
        return Result.success("已保存，立即生效");
    }

    // ---------------- 差异化规则 ----------------

    @GetMapping("/rule/list")
    public Result<List<AiQuotaRule>> ruleList(
            @RequestParam(name = "scopeType", required = false) Integer scopeType,
            @RequestParam(name = "status", required = false) Integer status,
            @RequestParam(name = "keyword", required = false) String keyword) {
        return Result.success(ruleService.listRules(scopeType, status, keyword));
    }

    @PostMapping("/rule/save")
    public Result<String> ruleSave(@RequestBody AiQuotaRule rule, HttpServletRequest request) {
        String userName = authServiceCommon.getCurrentUserName();
        try {
            ruleService.saveRule(rule, userName);
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        }
        auditService.log(userName, "quota_rule_save", "ai-quota", rule.getId(),
                "维度=" + rule.getScopeType() + " 对象=" + rule.getScopeValue() + " 上限=" + rule.getDailyLimit(),
                request.getRemoteAddr());
        return Result.success("已保存，立即生效");
    }

    @PostMapping("/rule/delete")
    public Result<String> ruleDelete(@RequestParam(name = "id") String id, HttpServletRequest request) {
        String userName = authServiceCommon.getCurrentUserName();
        ruleService.deleteRule(id);
        auditService.log(userName, "quota_rule_delete", "ai-quota", id, "删除配额规则", request.getRemoteAddr());
        return Result.success("已删除");
    }

    @PostMapping("/rule/toggle")
    public Result<String> ruleToggle(@RequestParam(name = "id") String id,
            @RequestParam(name = "status") Integer status, HttpServletRequest request) {
        String userName = authServiceCommon.getCurrentUserName();
        ruleService.toggleRule(id, status, userName);
        auditService.log(userName, "quota_rule_toggle", "ai-quota", id,
                "规则" + (status == 1 ? "启用" : "停用"), request.getRemoteAddr());
        return Result.success(status == 1 ? "已启用" : "已停用");
    }
}
