package com.xuanchen.api.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xuanchen.api.entity.ApiPoint;
import com.xuanchen.api.service.IApiPointService;
import com.xuanchen.common.entity.Result;
import com.xuanchen.common.service.IAuthServiceCommon;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 控制器-->数据接口服务-工业采集位号（按采集任务绑定）
 *
 * @author XuanChen
 * @date 2026-11-14
 */
@Slf4j
@RestController
@RequestMapping("/api/collect/point")
public class ApiPointController {

    @Autowired
    private IApiPointService pointService;
    @Autowired
    private IAuthServiceCommon authServiceCommon;

    /**
     * 位号分页（按任务）
     */
    @GetMapping("/list")
    public Result<Page<ApiPoint>> list(@RequestParam(name = "taskId") String taskId,
                                       @RequestParam(name = "pageNo", defaultValue = "1") long pageNo,
                                       @RequestParam(name = "pageSize", defaultValue = "100") long pageSize) {
        return Result.success(pointService.pageList(taskId, pageNo, pageSize));
    }

    /**
     * 新建/编辑位号
     */
    @PostMapping("/save")
    public Result<ApiPoint> save(HttpServletRequest request) {
        if (!isAdmin()) {
            return Result.error("仅管理员可维护采集位号！");
        }
        try {
            ApiPoint row = pointService.savePoint(
                    request.getParameter("id"),
                    request.getParameter("taskId"),
                    request.getParameter("pointCode"),
                    request.getParameter("pointName"),
                    request.getParameter("address"),
                    request.getParameter("fieldKey"),
                    request.getParameter("dataType"),
                    request.getParameter("scale"),
                    request.getParameter("offset"),
                    request.getParameter("deadZone"),
                    request.getParameter("unit"),
                    parseNullableInt(request.getParameter("enabled")),
                    currentUsername(request));
            return Result.success("保存成功!", row);
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            log.error("采集位号保存失败", e);
            return Result.error("保存失败，请重试！");
        }
    }

    /**
     * 删除位号（逻辑删）
     */
    @DeleteMapping("/delete")
    public Result<Void> delete(@RequestParam(name = "id") String id, HttpServletRequest request) {
        if (!isAdmin()) {
            return Result.error("仅管理员可维护采集位号！");
        }
        try {
            pointService.deletePoint(id, currentUsername(request));
            return Result.success("删除成功!", null);
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            log.error("采集位号删除失败 id={}", id, e);
            return Result.error("删除失败，请重试！");
        }
    }

    /**
     * sb4（Spring Security）判断当前用户是否 admin
     */
    private static boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream().anyMatch(a -> "ROLE_admin".equals(a.getAuthority()));
    }

    private String currentUsername(HttpServletRequest request) {
        return authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
    }

    private Integer parseNullableInt(String s) {
        try {
            return s == null || s.isBlank() ? null : Integer.valueOf(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
