package com.xuanchen.ai.controller;

import com.xuanchen.ai.config.service.IAiConfigService;
import com.xuanchen.ai.service.ILogAiService;
import com.xuanchen.common.entity.Result;
import com.xuanchen.common.service.IAuthServiceCommon;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * AI 运行时配置（后台）：模型清单 / 检索参数 / 联网引擎页面化。
 * <p>覆盖值存 ai_config，保存即应用到运行时；未配置的键继续用 application-ai.yml。
 * 路径挂在 /monitor/ai/** 下继承 admin URL 拦截，类级 @PreAuthorize 为第二道防线。</p>
 *
 * @author XuanChen
 * @date 2026-11-22
 */
@RestController
@RequestMapping("/monitor/ai/config")
@RequiredArgsConstructor
@PreAuthorize("hasRole('admin')")
public class AiConfigController {

    private final IAiConfigService configService;
    private final IAuthServiceCommon authServiceCommon;
    private final ILogAiService auditService;

    /** 生效配置 + 各键来源（db / yml） */
    @GetMapping
    public Result<Map<String, Object>> get() {
        return Result.success(configService.getConfig());
    }

    /** 保存配置（JSON）：写库并立即生效 */
    @PostMapping
    public Result<String> save(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        String userName = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        configService.saveConfig(body, userName);
        auditService.log(userName, "ai_config_save", "ai-config", null,
                "保存AI运行时配置（模型清单/检索参数/联网引擎）", request.getRemoteAddr());
        return Result.success("已保存，立即生效");
    }

    /** 恢复 yml 默认：删除全部覆盖并重新应用 */
    @PostMapping("/reset")
    public Result<String> reset(HttpServletRequest request) {
        String userName = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        configService.resetConfig(userName);
        auditService.log(userName, "ai_config_reset", "ai-config", null,
                "AI运行时配置恢复 application-ai.yml 默认值", request.getRemoteAddr());
        return Result.success("已恢复默认配置");
    }
}
