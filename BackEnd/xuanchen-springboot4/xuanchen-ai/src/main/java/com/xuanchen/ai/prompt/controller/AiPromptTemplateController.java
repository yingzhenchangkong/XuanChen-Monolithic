package com.xuanchen.ai.prompt.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.xuanchen.ai.prompt.entity.AiPromptTemplate;
import com.xuanchen.ai.prompt.service.IAiPromptTemplateService;
import com.xuanchen.common.entity.Result;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * AI 提示词模板管理（后台）。
 * <p>路径挂 /monitor/ai/prompt/** 继承 admin URL 拦截，类级 @PreAuthorize 为第二道防线；
 * 助手侧只读选项走 {@link AiPromptOptionController}（登录用户可用，不带 admin 注解）。</p>
 *
 * @author XuanChen
 * @date 2026-11-21
 */
@RestController
@PreAuthorize("hasRole('admin')")
@RequestMapping("/monitor/ai/prompt")
public class AiPromptTemplateController {

    @Autowired
    private IAiPromptTemplateService templateService;

    /** 模板分页列表 */
    @GetMapping("/list")
    public Result<IPage<AiPromptTemplate>> list(
            @RequestParam(name = "name", required = false) String name,
            @RequestParam(name = "status", required = false) Integer status,
            @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
            @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize) {
        return Result.success(templateService.pageQuery(name, status, pageNo, pageSize));
    }

    /** 新增/编辑（带 id = 编辑） */
    @PostMapping("/save")
    public Result<String> save(@RequestBody AiPromptTemplate template) {
        if (template.getTemplateName() == null || template.getTemplateName().isBlank()) {
            return Result.badRequest("模板名称不能为空！");
        }
        if (template.getPromptContent() == null || template.getPromptContent().isBlank()) {
            return Result.badRequest("角色设定内容不能为空！");
        }
        try {
            templateService.saveTemplate(template);
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        }
        return Result.success(template.getId() == null ? "添加成功!" : "修改成功!");
    }

    /** 删除（逻辑删除） */
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam(name = "id") String id) {
        AiPromptTemplate db = templateService.getById(id);
        if (db == null) {
            return Result.badRequest("模板不存在或已被删除！");
        }
        // 默认模板允许删除：删除后助手回退「配置 systemPrompt → 硬编码默认」
        templateService.removeById(id);
        return Result.success("删除成功!");
    }

    /** 启停切换（body: {id, status}） */
    @PostMapping("/changeStatus")
    public Result<String> changeStatus(@RequestBody AiPromptTemplate template) {
        if (template.getId() == null || template.getId().isBlank() || template.getStatus() == null) {
            return Result.badRequest("缺少模板ID或目标状态！");
        }
        templateService.changeStatus(template.getId(), template.getStatus());
        return Result.success(template.getStatus() == 1 ? "启用成功!" : "停用成功!");
    }

    /** 设为默认（唯一约束，先清其余） */
    @PostMapping("/setDefault")
    public Result<String> setDefault(@RequestBody Map<String, String> body) {
        String id = body.get("id");
        if (id == null || id.isBlank()) {
            return Result.badRequest("缺少模板ID！");
        }
        if (!templateService.setDefault(id)) {
            return Result.badRequest("模板不存在、已删除或已停用（停用模板不可设为默认）！");
        }
        return Result.success("已设为默认!");
    }
}
