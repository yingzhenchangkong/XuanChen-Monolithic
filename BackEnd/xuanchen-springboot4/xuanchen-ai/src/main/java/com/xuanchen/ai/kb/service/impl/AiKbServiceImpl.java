package com.xuanchen.ai.kb.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.xuanchen.ai.kb.entity.AiDocument;
import com.xuanchen.ai.kb.entity.AiKb;
import com.xuanchen.ai.kb.mapper.AiDocumentMapper;
import com.xuanchen.ai.kb.mapper.AiKbMapper;
import com.xuanchen.ai.kb.rag.AiIngestService;
import com.xuanchen.ai.kb.service.IAiKbCollaboratorService;
import com.xuanchen.ai.kb.service.IAiKbService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Service接口实现类-->AI知识库
 *
 * @author XuanChen
 * @date 2026-10-29
 */
@Slf4j
@Service
public class AiKbServiceImpl extends ServiceImpl<AiKbMapper, AiKb> implements IAiKbService {

    @Autowired
    private AiDocumentMapper documentMapper;
    @Autowired
    private AiIngestService ingestService;
    @Autowired
    private IAiKbCollaboratorService collaboratorService;

    @Override
    public IPage<AiKb> listKb(Page<AiKb> page, AiKb kb, String userName, boolean isAdmin) {
        QueryWrapper<AiKb> queryWrapper = new QueryWrapper<>();
        queryWrapper.like(kb.getKbName() != null && !kb.getKbName().isBlank(), "kb_name", kb.getKbName());
        queryWrapper.eq(kb.getStatus() != null, "status", kb.getStatus());
        // 可见性过滤：admin 全部；普通用户 = 公开(visibility IS NULL 兼容存量) OR 自己创建 OR 是协作者
        if (!isAdmin) {
            List<String> collabKbIds = collaboratorService.listKbIdsByUser(userName);
            queryWrapper.and(w -> {
                w.eq("visibility", 1).or().isNull("visibility").or().eq("create_by", userName);
                if (!collabKbIds.isEmpty()) {
                    w.or().in("id", collabKbIds);
                }
            });
        }
        queryWrapper.orderByDesc("create_time");
        return this.page(page, queryWrapper);
    }

    @Override
    public boolean ifExistsName(AiKb kb) {
        QueryWrapper<AiKb> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("kb_name", kb.getKbName());
        queryWrapper.ne(kb.getId() != null && !kb.getId().isBlank(), "id", kb.getId());
        return this.count(queryWrapper) > 0;
    }

    @Override
    public IPage<AiKb> listRecycleBin(Page<AiKb> page, AiKb kb) {
        return page.setRecords(baseMapper.listRecycleBin(page, kb));
    }

    @Override
    public void revertRecycleBin(String ids) {
        baseMapper.revertRecycleBin(Arrays.asList(ids.split(",")));
    }

    @Override
    public void deleteRecycleBin(String ids) {
        List<String> idList = Arrays.asList(ids.split(","));
        for (String id : idList) {
            // 级联清理：该库下文档的向量（物理）与文档行（物理），最后物理删知识库行
            // （文档行 del_flag 仍为 0，selectList 可正常查出）
            for (AiDocument doc : documentMapper.selectList(
                    new QueryWrapper<AiDocument>().eq("kb_id", id).select("id"))) {
                ingestService.removeVectors(doc.getId());
            }
            documentMapper.hardDeleteByKbId(id);
        }
        baseMapper.deleteRecycleBin(idList);
    }

    @Override
    public List<String> resolveAccessibleKbIds(List<String> requested, String userName, boolean isAdmin) {
        if (requested == null || requested.isEmpty()) {
            return Collections.emptyList();
        }
        if (isAdmin) {
            // admin 只需过滤「存在且启用」；@TableLogic 自动附加 del_flag=0
            return list(new QueryWrapper<AiKb>().in("id", requested).eq("status", 1))
                    .stream().map(AiKb::getId).collect(Collectors.toList());
        }
        // 可见 = 存在且启用 AND（公开 OR 属主是当前用户 OR 当前用户是协作者）
        List<String> collabKbIds = collaboratorService.listKbIdsByUser(userName);
        LambdaQueryWrapper<AiKb> q = new LambdaQueryWrapper<AiKb>()
                .in(AiKb::getId, requested).eq(AiKb::getStatus, 1);
        q.and(w -> {
            w.eq(AiKb::getVisibility, 1).or().isNull(AiKb::getVisibility).or().eq(AiKb::getCreateBy, userName);
            if (!collabKbIds.isEmpty()) {
                w.or().in(AiKb::getId, collabKbIds);
            }
        });
        List<AiKb> accessible = list(q);
        if (accessible.size() != requested.size()) {
            Set<String> ok = accessible.stream().map(AiKb::getId).collect(Collectors.toSet());
            List<String> rejected = requested.stream()
                    .filter(id -> !ok.contains(id)).collect(Collectors.toList());
            log.warn("用户 {} 请求了不可访问的知识库(不存在/停用/已删除/无权)：{}", userName, rejected);
        }
        return accessible.stream().map(AiKb::getId).collect(Collectors.toList());
    }

    @Override
    public List<String> listAccessibleKbIds(String userName, boolean isAdmin) {
        // admin = 全部启用库；普通用户 = 启用 AND（公开 OR 属主 OR 协作者）
        LambdaQueryWrapper<AiKb> q = new LambdaQueryWrapper<AiKb>().eq(AiKb::getStatus, 1);
        if (!isAdmin) {
            List<String> collabKbIds = collaboratorService.listKbIdsByUser(userName);
            q.and(w -> {
                w.eq(AiKb::getVisibility, 1).or().isNull(AiKb::getVisibility).or().eq(AiKb::getCreateBy, userName);
                if (!collabKbIds.isEmpty()) {
                    w.or().in(AiKb::getId, collabKbIds);
                }
            });
        }
        return list(q).stream().map(AiKb::getId).collect(Collectors.toList());
    }

    @Override
    public void requireVisible(String kbId, String userName, boolean isAdmin) {
        AiKb kb = getKbOrThrow(kbId);
        if (isAdmin || isOwner(kb, userName)) {
            return;
        }
        if (isPublic(kb) || collaboratorService.permissionOf(kbId, userName) != null) {
            return;
        }
        throw new IllegalArgumentException("无权访问该知识库！");
    }

    @Override
    public void requireWritable(String kbId, String userName, boolean isAdmin) {
        AiKb kb = getKbOrThrow(kbId);
        if (isAdmin || isOwner(kb, userName)) {
            return;
        }
        if (Integer.valueOf(1).equals(collaboratorService.permissionOf(kbId, userName))) {
            return;
        }
        throw new IllegalArgumentException("无权编辑该知识库（需要属主或可编辑协作者权限）！");
    }

    @Override
    public void requireOwner(String kbId, String userName, boolean isAdmin) {
        AiKb kb = getKbOrThrow(kbId);
        if (!isAdmin && !isOwner(kb, userName)) {
            throw new IllegalArgumentException("仅知识库属主或管理员可执行此操作！");
        }
    }

    private AiKb getKbOrThrow(String kbId) {
        AiKb kb = kbId == null || kbId.isBlank() ? null : this.getById(kbId);
        if (kb == null) {
            throw new IllegalArgumentException("知识库不存在或已被删除！");
        }
        return kb;
    }

    private static boolean isOwner(AiKb kb, String userName) {
        return userName != null && userName.equals(kb.getCreateBy());
    }

    /** visibility 为空视为公开，兼容存量数据与老客户端 */
    private static boolean isPublic(AiKb kb) {
        return kb.getVisibility() == null || kb.getVisibility() == 1;
    }
}
