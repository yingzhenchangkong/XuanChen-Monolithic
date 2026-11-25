package com.xuanchen.ai.kb.controller;

import com.xuanchen.ai.kb.entity.AiKbCollaborator;
import com.xuanchen.ai.kb.service.IAiKbCollaboratorService;
import com.xuanchen.common.entity.Result;
import com.xuanchen.common.service.IAuthServiceCommon;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 控制器-->AI知识库协作成员
 * <p>鉴权口径与在线文档协作者一致：列表/新增/移除仅属主或 admin；
 * sb3 走 Shiro hasRole("admin")，与 sb4 hasRole('admin') 同构。</p>
 *
 * @author XuanChen
 * @date 2026-11-21
 */
@Slf4j
@RestController
@RequestMapping("/ai/kb/collab")
public class AiKbCollaboratorController {

    @Autowired
    private IAiKbCollaboratorService collaboratorService;
    @Autowired
    private IAuthServiceCommon authServiceCommon;

    /**
     * 协作者列表（仅属主/admin）
     */
    @GetMapping("/list")
    public Result<List<AiKbCollaborator>> list(@RequestParam(name = "kbId") String kbId,
                                               HttpServletRequest request) {
        String username = currentUser(request);
        try {
            return Result.success("获取成功!", collaboratorService.listByKb(kbId, username, isAdmin()));
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        }
    }

    /**
     * 添加/覆盖协作者（FormData：kbId、username、permission=1可编辑/2只读）
     */
    @PostMapping("/add")
    public Result<Void> add(HttpServletRequest request) {
        String username = currentUser(request);
        try {
            String permissionRaw = request.getParameter("permission");
            Integer permission = permissionRaw == null || permissionRaw.isBlank() ? null
                    : Integer.valueOf(permissionRaw);
            collaboratorService.add(request.getParameter("kbId"), request.getParameter("username"),
                    permission, username, isAdmin());
            return Result.success("添加成功!", null);
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            log.error("添加知识库协作者失败 kbId={}", request.getParameter("kbId"), e);
            return Result.error("添加失败，请重试！");
        }
    }

    /**
     * 移除协作者
     */
    @DeleteMapping("/delete")
    public Result<Void> remove(@RequestParam(name = "kbId") String kbId,
                               @RequestParam(name = "username") String targetUser,
                               HttpServletRequest request) {
        String username = currentUser(request);
        try {
            collaboratorService.remove(kbId, targetUser, username, isAdmin());
            return Result.success("移除成功!", null);
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            log.error("移除知识库协作者失败 kbId={} target={}", kbId, targetUser, e);
            return Result.error("移除失败，请重试！");
        }
    }

    private String currentUser(HttpServletRequest request) {
        return authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
    }

    // sb4 鉴权走 Spring Security：与 sb3 Shiro hasRole("admin") 同构
    private static boolean isAdmin() {
        org.springframework.security.core.Authentication authentication =
                org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_admin".equals(a.getAuthority()));
    }
}
