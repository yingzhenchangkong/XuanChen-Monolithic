package com.xuanchen.ai.kb.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.xuanchen.ai.kb.entity.AiKb;
import com.xuanchen.ai.kb.entity.AiKbCollaborator;
import com.xuanchen.ai.kb.mapper.AiKbCollaboratorMapper;
import com.xuanchen.ai.kb.mapper.AiKbMapper;
import com.xuanchen.ai.kb.service.IAiKbCollaboratorService;
import com.xuanchen.common.service.IAuthServiceCommon;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Service接口实现类-->AI知识库协作成员
 *
 * @author XuanChen
 * @date 2026-11-21
 */
@Slf4j
@Service
public class AiKbCollaboratorServiceImpl extends ServiceImpl<AiKbCollaboratorMapper, AiKbCollaborator>
        implements IAiKbCollaboratorService {

    @Autowired
    private AiKbMapper kbMapper;
    @Autowired
    private IAuthServiceCommon authServiceCommon;

    @Override
    public List<AiKbCollaborator> listByKb(String kbId, String username, boolean isAdmin) {
        requireOwner(kbId, username, isAdmin);
        return this.lambdaQuery().eq(AiKbCollaborator::getKbId, kbId)
                .orderByDesc(AiKbCollaborator::getCreateTime).list();
    }

    @Override
    public void add(String kbId, String targetUser, Integer permission, String username, boolean isAdmin) {
        AiKb kb = requireOwner(kbId, username, isAdmin);
        if (targetUser == null || targetUser.isBlank()) {
            throw new IllegalArgumentException("请填写协作者账号！");
        }
        if (permission == null || (permission != 1 && permission != 2)) {
            throw new IllegalArgumentException("协作权限非法（1=可编辑 2=只读）！");
        }
        if (targetUser.equals(kb.getCreateBy())) {
            throw new IllegalArgumentException("知识库属主无需添加为协作者！");
        }
        //目标必须是平台内有效账号（未删除且未停用），与 file_collaborator 口径一致
        Map<String, Object> target = authServiceCommon.getUserByUserName(targetUser);
        if (target == null
                || !Integer.valueOf(0).equals(toInt(target.get("delFlag")))
                || !Integer.valueOf(1).equals(toInt(target.get("status")))) {
            throw new IllegalArgumentException("协作者账号不存在或已被禁用！");
        }
        AiKbCollaborator collab = new AiKbCollaborator();
        // 主键交给 MP ASSIGN_ID（雪花）自动生成，与全库主键策略统一
        collab.setKbId(kbId);
        collab.setUsername(targetUser);
        collab.setPermission(permission);
        collab.setCreateBy(username);
        collab.setCreateTime(LocalDateTime.now());
        // 已存在则覆盖权限（便于直接调整 1<->2），唯一键 uk_kb_collab 保证不重复
        boolean exists = this.lambdaQuery().eq(AiKbCollaborator::getKbId, kbId)
                .eq(AiKbCollaborator::getUsername, targetUser).count() > 0;
        if (exists) {
            this.lambdaUpdate().eq(AiKbCollaborator::getKbId, kbId)
                    .eq(AiKbCollaborator::getUsername, targetUser)
                    .set(AiKbCollaborator::getPermission, permission)
                    .set(AiKbCollaborator::getCreateBy, username)
                    .set(AiKbCollaborator::getCreateTime, LocalDateTime.now())
                    .update();
        } else {
            this.save(collab);
        }
        log.info("添加/更新知识库协作者 kbId={} target={} permission={} operator={}", kbId, targetUser, permission,
                username);
    }

    @Override
    public void remove(String kbId, String targetUser, String username, boolean isAdmin) {
        requireOwner(kbId, username, isAdmin);
        this.lambdaUpdate().eq(AiKbCollaborator::getKbId, kbId)
                .eq(AiKbCollaborator::getUsername, targetUser).remove();
        log.info("移除知识库协作者 kbId={} target={} operator={}", kbId, targetUser, username);
    }

    @Override
    public Integer permissionOf(String kbId, String username) {
        if (kbId == null || username == null || username.isBlank()) {
            return null;
        }
        AiKbCollaborator collab = this.lambdaQuery().eq(AiKbCollaborator::getKbId, kbId)
                .eq(AiKbCollaborator::getUsername, username)
                // 不用 last("LIMIT 1")（方言写死），list 后取首条；uk 约束保证至多一行
                .list().stream().findFirst().orElse(null);
        return collab == null ? null : collab.getPermission();
    }

    @Override
    public List<String> listKbIdsByUser(String username) {
        if (username == null || username.isBlank()) {
            return List.of();
        }
        return this.lambdaQuery().eq(AiKbCollaborator::getUsername, username)
                .select(AiKbCollaborator::getKbId).list().stream()
                .map(AiKbCollaborator::getKbId).distinct().collect(Collectors.toList());
    }

    /**
     * 校验知识库存在且操作人是属主（或 admin），返回知识库元数据
     */
    private AiKb requireOwner(String kbId, String username, boolean isAdmin) {
        AiKb kb = kbId == null || kbId.isBlank() ? null : kbMapper.selectById(kbId);
        if (kb == null) {
            throw new IllegalArgumentException("知识库不存在或已删除！");
        }
        if (!isAdmin && !username.equals(kb.getCreateBy())) {
            throw new IllegalArgumentException("仅知识库属主可管理协作者！");
        }
        return kb;
    }

    private static Integer toInt(Object value) {
        if (value instanceof Number n) {
            return n.intValue();
        }
        try {
            return value == null ? null : Integer.valueOf(String.valueOf(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
