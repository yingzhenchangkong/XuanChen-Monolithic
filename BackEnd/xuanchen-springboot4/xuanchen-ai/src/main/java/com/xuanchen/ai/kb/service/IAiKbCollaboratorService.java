package com.xuanchen.ai.kb.service;

import com.xuanchen.ai.kb.entity.AiKbCollaborator;

import java.util.List;

/**
 * Service接口-->AI知识库协作成员
 *
 * @author XuanChen
 * @date 2026-11-21
 */
public interface IAiKbCollaboratorService {

    /**
     * 协作者列表（仅属主/admin 可查看）
     */
    List<AiKbCollaborator> listByKb(String kbId, String username, boolean isAdmin);

    /**
     * 新增/覆盖协作者（权限 1=可编辑 2=只读，仅属主/admin）
     */
    void add(String kbId, String targetUser, Integer permission, String username, boolean isAdmin);

    /**
     * 移除协作者（仅属主/admin）
     */
    void remove(String kbId, String targetUser, String username, boolean isAdmin);

    /**
     * 查询用户在某知识库上的协作权限（1=可编辑 2=只读，非协作者返回 null）
     */
    Integer permissionOf(String kbId, String username);

    /**
     * 查询用户作为协作者可访问的全部 kbId（用于列表/检索的可见性过滤）
     */
    List<String> listKbIdsByUser(String username);
}
