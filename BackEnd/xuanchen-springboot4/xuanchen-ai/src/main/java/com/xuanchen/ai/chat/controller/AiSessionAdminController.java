package com.xuanchen.ai.chat.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xuanchen.ai.chat.entity.AiMessage;
import com.xuanchen.ai.chat.entity.AiSession;
import com.xuanchen.ai.chat.service.IAiMessageService;
import com.xuanchen.ai.chat.service.IAiSessionService;
import com.xuanchen.ai.service.ILogAiService;
import com.xuanchen.common.entity.Result;
import com.xuanchen.common.service.IAuthServiceCommon;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 会话管理（后台 admin）。
 * <p>路径挂在 /monitor/ai/** 下，自动继承 SecurityConfig 的 admin URL 拦截，
 * 类级 @PreAuthorize 为第二道防线。与用户侧 /ai/session/** 的区别：
 * 管理端可查看全部用户会话、按用户/标题筛选、回看任意会话消息、强制删除。</p>
 *
 * @author XuanChen
 * @date 2026-11-22
 */
@RestController
@RequestMapping("/monitor/ai/session")
@RequiredArgsConstructor
@PreAuthorize("hasRole('admin')")
public class AiSessionAdminController {

    private final IAiSessionService sessionService;
    private final IAiMessageService messageService;
    private final ILogAiService auditService;
    private final IAuthServiceCommon authServiceCommon;

    /** 管理端会话列表（分页，按用户/标题模糊，附带消息条数） */
    @GetMapping("/list")
    public Result<IPage<Map<String, Object>>> list(
            @RequestParam(name = "userName", required = false) String userName,
            @RequestParam(name = "title", required = false) String title,
            @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
            @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize) {
        LambdaQueryWrapper<AiSession> wrapper = new LambdaQueryWrapper<>();
        if (userName != null && !userName.isBlank()) {
            wrapper.like(AiSession::getUserName, userName);
        }
        if (title != null && !title.isBlank()) {
            wrapper.like(AiSession::getTitle, title);
        }
        wrapper.orderByDesc(AiSession::getUpdateTime).orderByDesc(AiSession::getCreateTime);

        IPage<AiSession> page = sessionService.page(new Page<>(pageNo, pageSize), wrapper);
        List<Map<String, Object>> records = page.getRecords().stream().map(session -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", session.getId());
            row.put("userName", session.getUserName());
            row.put("title", session.getTitle());
            row.put("kbIds", session.getKbIds());
            row.put("messageCount", messageService.count(
                    new LambdaQueryWrapper<AiMessage>().eq(AiMessage::getSessionId, session.getId())));
            row.put("createTime", session.getCreateTime());
            row.put("updateTime", session.getUpdateTime());
            return row;
        }).toList();

        Page<Map<String, Object>> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(records);
        return Result.success(result);
    }

    /** 回看任意会话的消息（时间正序） */
    @GetMapping("/messages")
    public Result<List<AiMessage>> messages(@RequestParam("id") String sessionId) {
        return Result.success(messageService.listBySession(sessionId));
    }

    /** 强制删除会话（连同消息，跳过用户归属校验） */
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam("id") String sessionId, HttpServletRequest request) {
        AiSession session = sessionService.getById(sessionId);
        if (session == null) {
            return Result.error("会话不存在");
        }
        sessionService.deleteWithMessagesAsAdmin(sessionId);
        String admin = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        auditService.log(admin, "session_delete_admin", "ai-chat", sessionId,
                "管理员删除会话：" + session.getTitle(), request.getRemoteAddr());
        return Result.success("删除成功");
    }
}
