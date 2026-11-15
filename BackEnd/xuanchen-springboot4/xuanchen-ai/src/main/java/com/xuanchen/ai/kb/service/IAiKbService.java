package com.xuanchen.ai.kb.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.IService;
import com.xuanchen.ai.kb.entity.AiKb;

import java.util.List;

/**
 * Service接口-->AI知识库
 *
 * @author XuanChen
 * @date 2026-10-29
 */
public interface IAiKbService extends IService<AiKb> {

    /**
     * 分页查询知识库列表（按名称模糊、状态过滤）
     */
    IPage<AiKb> listKb(Page<AiKb> page, AiKb kb);

    /**
     * 名称是否已存在（编辑时排除自身）
     */
    boolean ifExistsName(AiKb kb);

    /**
     * 回收站分页（del_flag=1）
     */
    IPage<AiKb> listRecycleBin(Page<AiKb> page, AiKb kb);

    /**
     * 回收站还原（del_flag 置回 0，逗号分隔多个 id）
     */
    void revertRecycleBin(String ids);

    /**
     * 回收站彻底删除（物理删除 KB 行，并级联删除其下文档行与向量，逗号分隔多个 id）
     */
    void deleteRecycleBin(String ids);

    /**
     * 校验用户可检索的知识库范围：仅返回「存在且启用(status=1)」的 kbId。
     * <p>当前知识库为全局共享，故「可访问」=「存在且启用」；如需按用户/部门隔离，
     * 后续引入 ai_kb_user 关联表并在此过滤即可。被过滤掉的（不存在/已停用/已删除）
     * 不会退回全库检索，避免越权读取。</p>
     *
     * @param requested 客户端请求检索的 kbId 列表
     * @param userName  当前用户（预留，便于后续按用户隔离）
     * @return 经过滤的可访问 kbId 列表（可能为空）
     */
    List<String> resolveAccessibleKbIds(List<String> requested, String userName);
}
