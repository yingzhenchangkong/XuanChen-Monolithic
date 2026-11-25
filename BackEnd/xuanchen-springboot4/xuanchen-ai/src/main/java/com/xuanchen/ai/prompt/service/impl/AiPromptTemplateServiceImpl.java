package com.xuanchen.ai.prompt.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.xuanchen.ai.prompt.entity.AiPromptTemplate;
import com.xuanchen.ai.prompt.mapper.AiPromptTemplateMapper;
import com.xuanchen.ai.prompt.service.IAiPromptTemplateService;
import com.xuanchen.common.utils.StringUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * AI提示词模板服务实现。
 *
 * @author XuanChen
 * @date 2026-11-21
 */
@Service
public class AiPromptTemplateServiceImpl extends ServiceImpl<AiPromptTemplateMapper, AiPromptTemplate>
        implements IAiPromptTemplateService {

    /** 模板内容长度上限（字符）：超大提示词会撑爆模型上下文预算 */
    private static final int CONTENT_MAX_CHARS = 20_000;

    @Override
    public IPage<AiPromptTemplate> pageQuery(String name, Integer status, Integer pageNo, Integer pageSize) {
        LambdaQueryWrapper<AiPromptTemplate> q = new LambdaQueryWrapper<>();
        if (StringUtil.isNotEmpty(name)) {
            q.like(AiPromptTemplate::getTemplateName, name);
        }
        if (status != null) {
            q.eq(AiPromptTemplate::getStatus, status);
        }
        q.orderByDesc(AiPromptTemplate::getIsDefault).orderByAsc(AiPromptTemplate::getCreateTime);
        return page(new Page<>(pageNo, pageSize), q);
    }

    @Override
    public List<AiPromptTemplate> listOptions() {
        return list(new LambdaQueryWrapper<AiPromptTemplate>()
                .eq(AiPromptTemplate::getStatus, 1)
                .select(AiPromptTemplate::getId, AiPromptTemplate::getTemplateName,
                        AiPromptTemplate::getTemplateDesc, AiPromptTemplate::getIsDefault)
                .orderByDesc(AiPromptTemplate::getIsDefault).orderByAsc(AiPromptTemplate::getCreateTime));
    }

    @Override
    public String resolveRolePrompt(String promptId) {
        AiPromptTemplate t = null;
        if (StringUtil.isNotEmpty(promptId)) {
            t = getOne(new LambdaQueryWrapper<AiPromptTemplate>()
                    .eq(AiPromptTemplate::getId, promptId)
                    .eq(AiPromptTemplate::getStatus, 1), false);
        }
        if (t == null) {
            // 不用 last("limit 1")（方言写死）：默认标记唯一约束 + clearOtherDefaults 保证至多一行，
            // 排序取首条兜底脏数据
            t = list(new LambdaQueryWrapper<AiPromptTemplate>()
                    .eq(AiPromptTemplate::getIsDefault, 1)
                    .eq(AiPromptTemplate::getStatus, 1)
                    .orderByDesc(AiPromptTemplate::getCreateTime))
                    .stream().findFirst().orElse(null);
        }
        return t == null ? null : t.getPromptContent();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean saveTemplate(AiPromptTemplate t) {
        if (t.getTemplateName() != null && t.getTemplateName().length() > 100) {
            throw new IllegalArgumentException("模板名称过长（上限 100 字符）！");
        }
        if (t.getPromptContent() != null && t.getPromptContent().length() > CONTENT_MAX_CHARS) {
            throw new IllegalArgumentException("模板内容过长（上限 " + CONTENT_MAX_CHARS + " 字符），请精简角色设定！");
        }
        if (t.getStatus() == null) {
            t.setStatus(1);
        }
        if (t.getIsDefault() == null) {
            t.setIsDefault(0);
        }
        // 设默认时先清其余（updateById 忽略 null，必须用 LambdaUpdateWrapper.set 显式置 0）
        if (t.getIsDefault() == 1) {
            clearOtherDefaults(t.getId());
        }
        if (StringUtil.isEmpty(t.getId())) {
            return save(t);
        }
        return updateById(t);
    }

    @Override
    public boolean changeStatus(String id, Integer status) {
        AiPromptTemplate db = new AiPromptTemplate();
        db.setId(id);
        db.setStatus(status);
        return updateById(db);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean setDefault(String id) {
        AiPromptTemplate t = getById(id);
        // 已停用的模板不允许设为默认（resolve 只认启用模板，否则默认标记形同虚设）
        if (t == null || t.getStatus() == null || t.getStatus() != 1) {
            return false;
        }
        clearOtherDefaults(id);
        AiPromptTemplate upd = new AiPromptTemplate();
        upd.setId(id);
        upd.setIsDefault(1);
        return updateById(upd);
    }

    /** 把除 keepId 之外的模板默认标记清 0（显式 set(null 不生效)） */
    private void clearOtherDefaults(String keepId) {
        LambdaQueryWrapper<AiPromptTemplate> q = new LambdaQueryWrapper<>();
        q.eq(AiPromptTemplate::getIsDefault, 1);
        if (StringUtil.isNotEmpty(keepId)) {
            q.ne(AiPromptTemplate::getId, keepId);
        }
        AiPromptTemplate upd = new AiPromptTemplate();
        upd.setIsDefault(0);
        update(upd, q);
    }
}
