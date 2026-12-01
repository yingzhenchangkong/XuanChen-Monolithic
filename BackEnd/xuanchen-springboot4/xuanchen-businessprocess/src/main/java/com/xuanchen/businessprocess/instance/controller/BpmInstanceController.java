package com.xuanchen.businessprocess.instance.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xuanchen.common.entity.Result;
import com.xuanchen.common.guard.Idempotent;
import com.xuanchen.common.service.IAuthServiceCommon;
import com.xuanchen.businessprocess.instance.dto.BpmSubmitDTO;
import com.xuanchen.businessprocess.instance.entity.BpmInstance;
import com.xuanchen.businessprocess.instance.service.IBpmInstanceService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 控制器-->审批流程实例（登录即可）
 *
 * @author XuanChen
 * @date 2026-10-23
 */
@Slf4j
@RestController
@RequestMapping("/businessprocess/instance")
public class BpmInstanceController {

    @Autowired
    private IBpmInstanceService instanceService;
    @Autowired
    private IAuthServiceCommon authServiceCommon;

    /**
     * 发起申请
     */
    @PostMapping("/submit")
    @Idempotent(windowSeconds = 10)
    public Result<String> submit(@RequestBody BpmSubmitDTO dto, HttpServletRequest request) {
        String userName = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        String error = instanceService.submit(userName, dto);
        if (error != null) {
            return Result.badRequest(error);
        }
        return Result.success("提交成功!");
    }

    /**
     * 我的申请分页
     */
    @GetMapping("/mine")
    public Result<IPage<BpmInstance>> mine(BpmInstance query,
                                          @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                          @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                          HttpServletRequest request) {
        String userName = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        return Result.success(instanceService.listMine(new Page<>(pageNo, pageSize),
                userName, query.getStatus(), query.getBusinessSummary(), query.getDefinitionName()));
    }

    /**
     * 审批历史时间线
     */
    @GetMapping("/records")
    public Result<Map<String, Object>> records(@RequestParam(name = "instanceId") String instanceId) {
        return Result.success(instanceService.records(instanceId));
    }

    /**
     * 流程图渲染数据（XML + 当前/已走节点，前端高亮）
     */
    @GetMapping("/diagramState")
    public Result<Map<String, Object>> diagramState(@RequestParam(name = "instanceId") String instanceId) {
        return Result.success(instanceService.diagramState(instanceId));
    }

    /**
     * 发起人撤回
     */
    @PostMapping("/revoke")
    public Result<String> revoke(@RequestBody BpmInstance body, HttpServletRequest request) {
        if (body.getId() == null || body.getId().isBlank()) {
            return Result.badRequest("缺少流程实例ID！");
        }
        String userName = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        String error = instanceService.revoke(userName, body.getId());
        if (error != null) {
            return Result.badRequest(error);
        }
        return Result.success("撤回成功!");
    }

    /**
     * 发起人催办（WebSocket 提醒当前审批人）
     */
    @PostMapping("/urge")
    public Result<String> urge(@RequestBody BpmInstance body, HttpServletRequest request) {
        if (body.getId() == null || body.getId().isBlank()) {
            return Result.badRequest("缺少流程实例ID！");
        }
        String userName = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        String error = instanceService.urge(userName, body.getId());
        if (error != null) {
            return Result.badRequest(error);
        }
        return Result.success("已催办!");
    }

    // ---------- 审批附件预览（权限由 instanceService 做白名单 + 审批身份校验） ----------

    /** 预签名预览地址：图片/PDF/CAD/音视频/PDF 内联预览 */
    @GetMapping("/file/viewUrl")
    public Result<String> fileViewUrl(@RequestParam(name = "instanceId") String instanceId,
                                      @RequestParam(name = "fileId") String fileId,
                                      @RequestParam(name = "inline", defaultValue = "true") boolean inline,
                                      HttpServletRequest request) {
        String username = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        try {
            return Result.success("获取成功!",
                    instanceService.fileViewUrl(instanceId, fileId, username, isAdmin(), inline));
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            log.error("审批附件预览地址失败 instanceId={} fileId={}", instanceId, fileId, e);
            return Result.error("获取预览地址失败，请重试！");
        }
    }

    /** 文本类附件预览内容（服务端探测编码，前端可切换） */
    @GetMapping("/file/text")
    public Result<Map<String, Object>> fileText(@RequestParam(name = "instanceId") String instanceId,
                                                @RequestParam(name = "fileId") String fileId,
                                                @RequestParam(name = "charset", required = false) String charset,
                                                HttpServletRequest request) {
        String username = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        try {
            return Result.success("获取成功!",
                    instanceService.fileText(instanceId, fileId, username, isAdmin(), charset));
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            log.error("审批附件文本预览失败 instanceId={} fileId={}", instanceId, fileId, e);
            return Result.error("文本预览失败，请重试！");
        }
    }

    /** ONLYOFFICE 原格式只读预览配置 */
    @GetMapping("/file/officeConfig")
    public Result<Map<String, Object>> fileOfficeConfig(@RequestParam(name = "instanceId") String instanceId,
                                                        @RequestParam(name = "fileId") String fileId,
                                                        @RequestParam(name = "theme", required = false) String theme,
                                                        HttpServletRequest request) {
        String username = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        try {
            return Result.success("获取成功!",
                    instanceService.fileOfficeConfig(instanceId, fileId, username, isAdmin(), theme));
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            log.error("审批附件 Office 配置失败 instanceId={} fileId={}", instanceId, fileId, e);
            return Result.error("获取预览配置失败，请重试！");
        }
    }

    private static boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_admin".equals(a.getAuthority()));
    }
}
