package com.xuanchen.ai.kb.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xuanchen.ai.kb.entity.AiKbSnapshot;
import com.xuanchen.ai.kb.service.IAiKbService;
import com.xuanchen.ai.kb.service.IAiKbSnapshotService;
import com.xuanchen.ai.service.ILogAiService;
import com.xuanchen.common.entity.Result;
import com.xuanchen.common.service.IAuthServiceCommon;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 控制器-->AI知识库快照（配置 + 文档清单；回滚走重新解析重建向量）。
 * 鉴权沿用知识库的 requireWritable（属主/可编辑协作者/admin）。
 *
 * @author XuanChen
 * @date 2026-11-22
 */
@RestController
@RequestMapping("/ai/kb/snapshot")
@RequiredArgsConstructor
public class AiKbSnapshotController {

    private final IAiKbSnapshotService snapshotService;
    private final IAiKbService kbService;
    private final IAuthServiceCommon authServiceCommon;
    private final ILogAiService auditService;

    /** 分页列出某知识库的快照 */
    @GetMapping("/list")
    public Result<IPage<AiKbSnapshot>> list(@RequestParam(name = "kbId") String kbId,
                                            @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                            @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                            HttpServletRequest request) {
        try {
            kbService.requireVisible(kbId, currentUser(request), isAdmin());
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        }
        return Result.success(snapshotService.listByKb(new Page<>(pageNo, pageSize), kbId));
    }

    /** 创建快照（写权限），body: {kbId, snapshotName?, remark?} */
    @PostMapping("/create")
    public Result<String> create(@RequestBody Map<String, String> body, HttpServletRequest request) {
        String kbId = body.get("kbId");
        if (kbId == null || kbId.isBlank()) {
            return Result.badRequest("缺少知识库ID！");
        }
        String userName = currentUser(request);
        try {
            kbService.requireWritable(kbId, userName, isAdmin());
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        }
        AiKbSnapshot snapshot = snapshotService.create(kbId, body.get("snapshotName"), body.get("remark"), userName);
        auditService.log(userName, "kb_snapshot_create", "ai-kb", kbId,
                "创建知识库快照：" + snapshot.getSnapshotName(), request.getRemoteAddr());
        return Result.success("快照创建成功!");
    }

    /** 回滚到快照（写权限）：恢复配置 + 按文档清单重建向量；body: {snapshotId} */
    @PostMapping("/rollback")
    public Result<String> rollback(@RequestBody Map<String, String> body, HttpServletRequest request) {
        String snapshotId = body.get("snapshotId");
        if (snapshotId == null || snapshotId.isBlank()) {
            return Result.badRequest("缺少快照ID！");
        }
        AiKbSnapshot snapshot = snapshotService.getById(snapshotId);
        if (snapshot == null) {
            return Result.badRequest("快照不存在！");
        }
        String userName = currentUser(request);
        try {
            kbService.requireWritable(snapshot.getKbId(), userName, isAdmin());
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        }
        int rebuilt = snapshotService.rollback(snapshotId, userName);
        auditService.log(userName, "kb_snapshot_rollback", "ai-kb", snapshot.getKbId(),
                "回滚知识库快照，重建文档 " + rebuilt + " 篇", request.getRemoteAddr());
        return Result.success("已回滚，正在重新解析 " + rebuilt + " 篇文档");
    }

    /** 删除快照（写权限），@RequestParam 用 FormData */
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam(name = "snapshotId") String snapshotId,
                                 HttpServletRequest request) {
        AiKbSnapshot snapshot = snapshotService.getById(snapshotId);
        if (snapshot == null) {
            return Result.badRequest("快照不存在！");
        }
        String userName = currentUser(request);
        try {
            kbService.requireWritable(snapshot.getKbId(), userName, isAdmin());
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        }
        snapshotService.removeSnapshot(snapshotId);
        auditService.log(userName, "kb_snapshot_delete", "ai-kb", snapshot.getKbId(),
                "删除知识库快照：" + snapshot.getSnapshotName(), request.getRemoteAddr());
        return Result.success("删除成功!");
    }

    private String currentUser(HttpServletRequest request) {
        return authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
    }

    private static boolean isAdmin() {
        var authentication = org.springframework.security.core.context.SecurityContextHolder.getContext()
                .getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_admin".equals(a.getAuthority()));
    }
}
