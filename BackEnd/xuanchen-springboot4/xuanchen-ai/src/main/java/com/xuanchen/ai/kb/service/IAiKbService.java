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
     * <p>可见性过滤：admin 全部可见；普通用户 = 公开库 OR 自己创建 OR 自己是协作者。</p>
     */
    IPage<AiKb> listKb(Page<AiKb> page, AiKb kb, String userName, boolean isAdmin);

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
     * 校验用户可检索的知识库范围。
     * <p>可见集合 = 存在且启用(status=1) AND（公开 OR 属主=当前用户 OR 当前用户是协作者）。
     * admin 放行全部。被过滤掉的不会退回全库检索，避免越权读取。</p>
     *
     * @param userName 当前用户
     * @param isAdmin  是否管理员
     * @return 经过滤的可访问 kbId 列表（可能为空）
     */
    List<String> resolveAccessibleKbIds(List<String> requested, String userName, boolean isAdmin);

    /**
     * 用户当前可见（可检索）的全部知识库 id。
     * <p>admin = 全部启用库；普通用户 = 存在且启用(status=1) AND（公开 OR 属主 OR 协作者）。</p>
     * <p>用途：会话未绑定知识库时的「全库检索」必须以此集合为过滤范围，
     * 禁止物理全库检索（否则私有库内容会被越权命中）。</p>
     */
    List<String> listAccessibleKbIds(String userName, boolean isAdmin);

    /**
     * 校验用户对知识库是否有「读」权限（可见），无权限抛 IllegalArgumentException。
     * 读 = 公开 OR 属主 OR 任一协作者；admin 放行。
     */
    void requireVisible(String kbId, String userName, boolean isAdmin);

    /**
     * 校验用户对知识库是否有「写」权限（编辑知识库、文档增删改、解析、状态切换），
     * 无权限抛 IllegalArgumentException。写 = 属主 OR permission=1 协作者；admin 放行。
     */
    void requireWritable(String kbId, String userName, boolean isAdmin);

    /**
     * 校验用户对知识库是否有「管理」权限（删除知识库、回收站、协作者管理），
     * 无权限抛 IllegalArgumentException。管理 = 属主；admin 放行。
     */
    void requireOwner(String kbId, String userName, boolean isAdmin);
}
