package com.xuanchen.ai.prompt.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.spring.service.IService;
import com.xuanchen.ai.prompt.entity.AiPromptTemplate;

import java.util.List;

/**
 * AI提示词模板服务接口
 *
 * @author XuanChen
 * @date 2026-11-21
 */
public interface IAiPromptTemplateService extends IService<AiPromptTemplate> {

    /** 管理端分页（名称模糊 + 状态筛选） */
    IPage<AiPromptTemplate> pageQuery(String name, Integer status, Integer pageNo, Integer pageSize);

    /** 助手下拉：启用中的模板（id + name） */
    List<AiPromptTemplate> listOptions();

    /**
     * 解析本轮应使用的角色设定文本：
     * 指定 promptId（启用）→ 其内容；否则默认模板（启用）→ 其内容；否则 null（由调用方回退配置/硬编码）。
     */
    String resolveRolePrompt(String promptId);

    /** 保存（新增/编辑）：维护 is_default 全局唯一（设默认时先把其余清 0） */
    boolean saveTemplate(AiPromptTemplate t);

    /** 启停切换（只更新 status 列） */
    boolean changeStatus(String id, Integer status);

    /** 设为默认（唯一约束：先清其余再置 1） */
    boolean setDefault(String id);
}
