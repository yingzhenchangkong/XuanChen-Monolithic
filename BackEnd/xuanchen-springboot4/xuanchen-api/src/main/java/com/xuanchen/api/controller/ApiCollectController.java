package com.xuanchen.api.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xuanchen.api.entity.ApiCollect;
import com.xuanchen.api.mapper.ApiCollectMapper;
import com.xuanchen.api.service.IApiCollectService;
import com.xuanchen.common.entity.Result;
import com.xuanchen.common.service.IAuthServiceCommon;
import com.xuanchen.common.utils.RedisUtil;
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

import java.util.Map;

/**
 * 控制器-->数据接口服务-采集任务（数据采集一级菜单）
 * 查询：登录用户；写操作/手动执行：仅 admin。POST 一律 FormData。
 *
 * @author XuanChen
 * @date 2026-11-14
 */
@Slf4j
@RestController
@RequestMapping("/api/collect")
public class ApiCollectController {

    @Autowired
    private IApiCollectService collectService;
    @Autowired
    private IAuthServiceCommon authServiceCommon;
    @Autowired
    private RedisUtil redisUtil;
    @Autowired
    private ApiCollectMapper collectMapper;

    /**
     * 任务分页列表
     */
    @GetMapping("/list")
    public Result<Page<ApiCollect>> list(@RequestParam(name = "pageNo", defaultValue = "1") long pageNo,
                                         @RequestParam(name = "pageSize", defaultValue = "10") long pageSize,
                                         @RequestParam(name = "name", required = false) String name,
                                         @RequestParam(name = "apiCode", required = false) String apiCode,
                                         @RequestParam(name = "enabled", required = false) Integer enabled) {
        return Result.success(collectService.pageList(pageNo, pageSize, name, apiCode, enabled));
    }

    /**
     * 采集统计（任务概览 + 指定天数内执行趋势/慢接口/失败TOP）
     */
    @GetMapping("/stats")
    public Result<Map<String, Object>> stats(@RequestParam(name = "days", defaultValue = "7") int days) {
        return Result.success(collectService.stats(days));
    }

    /**
     * 采集任务最新值：读取 api:latest:{apiCode} 缓存层（供大屏/报表秒级取数，无需查库）
     * 仅登录用户可读；无缓存时返回 null。
     */
    @GetMapping("/latest")
    public Result<Object> latest(@RequestParam(name = "id") String id) {
        ApiCollect task = collectMapper.selectById(id);
        if (task == null) {
            return Result.error("采集任务不存在或已删除！");
        }
        Object cached = redisUtil.get("api:latest:" + task.getApiCode());
        return Result.success(cached);
    }

    /**
     * 死信任务分页（连续失败超过重试上限，调度已跳过）
     */
    @GetMapping("/dead/list")
    public Result<Page<ApiCollect>> deadList(@RequestParam(name = "pageNo", defaultValue = "1") long pageNo,
                                             @RequestParam(name = "pageSize", defaultValue = "10") long pageSize,
                                             @RequestParam(name = "name", required = false) String name,
                                             @RequestParam(name = "apiCode", required = false) String apiCode,
                                             @RequestParam(name = "enabled", required = false) Integer enabled) {
        return Result.success(collectService.deadPage(pageNo, pageSize, name, apiCode, enabled));
    }

    /**
     * 死信重放：重置状态并立即执行一次（admin）
     */
    @PostMapping("/replay")
    public Result<Map<String, Object>> replay(@RequestParam(name = "id") String id, HttpServletRequest request) {
        if (!isAdmin()) {
            return Result.error("仅管理员可重放采集任务！");
        }
        try {
            return Result.success("重放完成!", collectService.replay(id, currentUsername(request)));
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            log.error("采集任务死信重放失败 id={}", id, e);
            return Result.error("重放失败：" + e.getMessage());
        }
    }

    /**
     * 恢复调度：仅重置死信状态，等待 cron 到点自然执行（admin）
     */
    @PostMapping("/revive")
    public Result<Void> revive(@RequestParam(name = "id") String id, HttpServletRequest request) {
        if (!isAdmin()) {
            return Result.error("仅管理员可恢复采集任务！");
        }
        try {
            collectService.revive(id, currentUsername(request));
            return Result.success("已恢复调度!", null);
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            log.error("采集任务恢复调度失败 id={}", id, e);
            return Result.error("恢复失败，请重试！");
        }
    }

    /**
     * 新建/编辑任务（FormData：id 可空、name、apiCode、cron、enabled 可空、
     * cursorField/cursorParam/cursorValue 可空、retryMax/retryBackoff/ttlDays 可空、remark 可空）
     */
    @PostMapping("/save")
    public Result<ApiCollect> save(HttpServletRequest request) {
        if (!isAdmin()) {
            return Result.error("仅管理员可维护采集任务！");
        }
        try {
            ApiCollect row = collectService.saveTask(
                    request.getParameter("id"),
                    request.getParameter("name"),
                    request.getParameter("apiCode"),
                    request.getParameter("cron"),
                    parseNullableInt(request.getParameter("enabled")),
                    request.getParameter("cursorField"),
                    request.getParameter("cursorParam"),
                    request.getParameter("cursorValue"),
                    parseNullableInt(request.getParameter("retryMax")),
                    parseNullableInt(request.getParameter("retryBackoff")),
                    parseNullableInt(request.getParameter("ttlDays")),
                    request.getParameter("remark"),
                    request.getParameter("sourceType"),
                    request.getParameter("protocolConfig"),
                    currentUsername(request));
            return Result.success("保存成功!", row);
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            log.error("采集任务保存失败", e);
            return Result.error("保存失败，请重试！");
        }
    }

    /**
     * 删除任务（逻辑删）
     */
    @DeleteMapping("/delete")
    public Result<Void> delete(@RequestParam(name = "id") String id, HttpServletRequest request) {
        if (!isAdmin()) {
            return Result.error("仅管理员可删除采集任务！");
        }
        try {
            collectService.deleteTask(id, currentUsername(request));
            return Result.success("删除成功!", null);
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            log.error("采集任务删除失败 id={}", id, e);
            return Result.error("删除失败，请重试！");
        }
    }

    /**
     * 重置边缘上报密钥（明文仅此一次返回；X-Ingest-Key 用于 /open/ingest/{taskId}）
     */
    @PostMapping("/ingestKey")
    public Result<String> resetIngestKey(@RequestParam(name = "id") String id, HttpServletRequest request) {
        if (!isAdmin()) {
            return Result.error("仅管理员可重置上报密钥！");
        }
        try {
            return Result.success("重置成功!", collectService.resetIngestKey(id, currentUsername(request)));
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            log.error("采集任务上报密钥重置失败 id={}", id, e);
            return Result.error("重置失败，请重试！");
        }
    }

    /**
     * 手动执行一次（与调度共用执行与状态推进逻辑）
     */
    @PostMapping("/run")
    public Result<Map<String, Object>> run(@RequestParam(name = "id") String id, HttpServletRequest request) {
        if (!isAdmin()) {
            return Result.error("仅管理员可手动执行采集任务！");
        }
        try {
            return Result.success("执行完成!", collectService.runOnce(id, currentUsername(request)));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            log.error("采集任务手动执行失败 id={}", id, e);
            return Result.error("执行失败：" + e.getMessage());
        }
    }

    private static Integer parseNullableInt(String s) {
        return s == null || s.isBlank() ? null : Integer.valueOf(s);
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
