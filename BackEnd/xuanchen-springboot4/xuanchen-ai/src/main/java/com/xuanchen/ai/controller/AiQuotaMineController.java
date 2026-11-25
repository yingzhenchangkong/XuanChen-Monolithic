package com.xuanchen.ai.controller;

import com.xuanchen.ai.service.IAiQuotaRuleService;
import com.xuanchen.common.entity.Result;
import com.xuanchen.common.service.IAuthServiceCommon;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 当前登录用户的配额查询（供 AI 助手面板展示「今日剩余」）。
 * <p>路径 /ai/** 仅需认证，不限制 admin；用户名一律取自服务端令牌，不信任前端传参。</p>
 *
 * @author XuanChen
 * @date 2026-11-22
 */
@RestController
@RequestMapping("/ai/quota")
@RequiredArgsConstructor
public class AiQuotaMineController {

    private final IAiQuotaRuleService ruleService;
    private final IAuthServiceCommon authServiceCommon;

    @GetMapping("/mine")
    public Result<Map<String, Object>> mine(HttpServletRequest request) {
        String userName = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        // admin 判定与知识库链路同口径：角色编码含 admin（不依赖 IAuthServiceCommon 新增方法）
        boolean isAdmin = ruleService.rolesOf(userName).stream().anyMatch("admin"::equalsIgnoreCase);
        return Result.success(ruleService.mine(userName, isAdmin));
    }
}
