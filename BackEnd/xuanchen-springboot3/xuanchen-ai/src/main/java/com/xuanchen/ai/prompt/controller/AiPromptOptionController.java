package com.xuanchen.ai.prompt.controller;

import com.xuanchen.ai.prompt.entity.AiPromptTemplate;
import com.xuanchen.ai.prompt.service.IAiPromptTemplateService;
import com.xuanchen.common.entity.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * AI 提示词模板选项（助手角色下拉，登录用户可用）。
 * <p>只返回启用模板的 id/name/desc/isDefault，不含提示词正文与审计字段。</p>
 *
 * @author XuanChen
 * @date 2026-11-21
 */
@RestController
@RequestMapping("/ai/prompt")
public class AiPromptOptionController {

    @Autowired
    private IAiPromptTemplateService templateService;

    /** 助手角色下拉：启用中的模板 */
    @GetMapping("/options")
    public Result<List<AiPromptTemplate>> options() {
        return Result.success(templateService.listOptions());
    }
}
