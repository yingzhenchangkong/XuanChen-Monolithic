package com.xuanchen.api.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xuanchen.api.entity.Api;
import com.xuanchen.api.entity.ApiConsumer;
import com.xuanchen.api.entity.ApiGrant;
import com.xuanchen.api.service.IApiConsumerService;
import com.xuanchen.common.entity.Result;
import com.xuanchen.common.service.IAuthServiceCommon;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 控制器-->数据接口服务-开放接入方管理
 * 查询/文档：登录用户；写操作（保存/删除/重置密钥/启停/授权）：仅 admin。
 * POST 一律 FormData（与后端 @RequestParam 绑定约定一致）。
 *
 * @author XuanChen
 * @date 2026-11-14
 */
@Slf4j
@RestController
@RequestMapping("/api/consumer")
public class ApiConsumerController {

    @Autowired
    private IApiConsumerService consumerService;
    @Autowired
    private IAuthServiceCommon authServiceCommon;

    /**
     * 接入方分页列表
     */
    @GetMapping("/list")
    public Result<Page<ApiConsumer>> list(@RequestParam(name = "pageNo", defaultValue = "1") long pageNo,
                                          @RequestParam(name = "pageSize", defaultValue = "10") long pageSize,
                                          @RequestParam(name = "appName", required = false) String appName,
                                          @RequestParam(name = "appKey", required = false) String appKey,
                                          @RequestParam(name = "status", required = false) Integer status) {
        return Result.success(consumerService.pageList(pageNo, pageSize, appName, appKey, status));
    }

    /**
     * 新建/编辑接入方（FormData：id 可空、appName、rateLimit 可空、remark 可空）。
     * 新建响应携带 appKey/appSecret（secret 仅此一次明文返回）。
     */
    @PostMapping("/save")
    public Result<ApiConsumer> save(HttpServletRequest request) {
        if (!isAdmin()) {
            return Result.error("仅管理员可维护接入方！");
        }
        try {
            String rateLimitStr = request.getParameter("rateLimit");
            ApiConsumer row = consumerService.saveConsumer(request.getParameter("id"),
                    request.getParameter("appName"),
                    rateLimitStr == null || rateLimitStr.isBlank() ? null : Integer.valueOf(rateLimitStr),
                    request.getParameter("remark"), currentUsername(request));
            return Result.success("保存成功!", row);
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            log.error("接入方保存失败", e);
            return Result.error("保存失败，请重试！");
        }
    }

    /**
     * 删除接入方（级联清理授权）
     */
    @DeleteMapping("/delete")
    public Result<Void> delete(@RequestParam(name = "id") String id, HttpServletRequest request) {
        if (!isAdmin()) {
            return Result.error("仅管理员可删除接入方！");
        }
        try {
            consumerService.deleteConsumer(id, currentUsername(request));
            return Result.success("删除成功!", null);
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            log.error("接入方删除失败 id={}", id, e);
            return Result.error("删除失败，请重试！");
        }
    }

    /**
     * 重置应用密钥（响应携带新 secret，仅此一次明文返回）
     */
    @PostMapping("/reset")
    public Result<String> reset(@RequestParam(name = "id") String id, HttpServletRequest request) {
        if (!isAdmin()) {
            return Result.error("仅管理员可重置密钥！");
        }
        try {
            return Result.success("重置成功!", consumerService.resetSecret(id, currentUsername(request)));
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            log.error("接入方密钥重置失败 id={}", id, e);
            return Result.error("重置失败，请重试！");
        }
    }

    /**
     * 启用/停用（FormData：id、status 0/1）
     */
    @PostMapping("/status")
    public Result<Void> status(HttpServletRequest request) {
        if (!isAdmin()) {
            return Result.error("仅管理员可启停接入方！");
        }
        try {
            consumerService.changeStatus(request.getParameter("id"),
                    Integer.parseInt(request.getParameter("status")), currentUsername(request));
            return Result.success("操作成功!", null);
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            log.error("接入方启停失败", e);
            return Result.error("操作失败，请重试！");
        }
    }

    /**
     * 授权分页（按 appKey）
     */
    @GetMapping("/grant/list")
    public Result<Page<ApiGrant>> grantList(@RequestParam(name = "pageNo", defaultValue = "1") long pageNo,
                                            @RequestParam(name = "pageSize", defaultValue = "50") long pageSize,
                                            @RequestParam(name = "appKey") String appKey) {
        return Result.success(consumerService.grantPage(pageNo, pageSize, appKey));
    }

    /**
     * 保存授权（FormData：id 可空、appKey、apiCode、expireTime 可空）
     */
    @PostMapping("/grant/save")
    public Result<ApiGrant> grantSave(HttpServletRequest request) {
        if (!isAdmin()) {
            return Result.error("仅管理员可维护授权！");
        }
        try {
            ApiGrant grant = consumerService.grantSave(request.getParameter("id"),
                    request.getParameter("appKey"), request.getParameter("apiCode"),
                    request.getParameter("expireTime"), currentUsername(request));
            return Result.success("授权成功!", grant);
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            log.error("授权保存失败", e);
            return Result.error("授权失败，请重试！");
        }
    }

    /**
     * 删除授权
     */
    @DeleteMapping("/grant/delete")
    public Result<Void> grantDelete(@RequestParam(name = "id") String id, HttpServletRequest request) {
        if (!isAdmin()) {
            return Result.error("仅管理员可删除授权！");
        }
        try {
            consumerService.grantDelete(id, currentUsername(request));
            return Result.success("删除成功!", null);
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            log.error("授权删除失败 id={}", id, e);
            return Result.error("删除失败，请重试！");
        }
    }

    /**
     * 已发布接口列表（接口文档页）
     */
    @GetMapping("/docs")
    public Result<List<Api>> docs() {
        return Result.success(consumerService.docsList());
    }

    /**
     * 开放平台调用统计（按应用汇总 + 应用×接口明细）
     */
    @GetMapping("/stats")
    public Result<Map<String, Object>> stats(@RequestParam(name = "days", defaultValue = "7") int days) {
        return Result.success(consumerService.stats(days));
    }

    private String currentUsername(HttpServletRequest request) {
        return authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
    }

    /**
     * sb4（Spring Security）判断当前用户是否 admin
     */
    private static boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_admin".equals(a.getAuthority()));
    }
}
