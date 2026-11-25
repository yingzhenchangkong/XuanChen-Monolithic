package com.xuanchen.ai.chat.controller;

import com.xuanchen.ai.chat.entity.AiMessage;
import com.xuanchen.ai.chat.entity.AiSession;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xuanchen.ai.chat.rag.AiChatService;
import com.xuanchen.ai.chat.service.IAiMessageService;
import com.xuanchen.ai.chat.service.IAiSessionService;
import com.xuanchen.ai.config.AiProperties;
import com.xuanchen.ai.service.ILogAiService;
import com.xuanchen.common.entity.Result;
import com.xuanchen.common.service.IAuthServiceCommon;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

/**
 * AI 流式问答控制器。
 * <p>POST /ai/chat 返回 SseEmitter：响应头 text/event-stream，
 * 前端必须用 fetch + ReadableStream 消费（EventSource 不支持 POST 与自定义鉴权头）。</p>
 *
 * @author XuanChen
 * @date 2026-10-29
 */
@RestController
@RequestMapping("/ai")
public class AiChatController {

    private final AiChatService aiChatService;
    private final IAiSessionService sessionService;
    private final IAiMessageService messageService;
    private final IAuthServiceCommon authServiceCommon;
    private final ILogAiService auditService;

    public AiChatController(AiChatService aiChatService,
                            IAiSessionService sessionService,
                            IAiMessageService messageService,
                            IAuthServiceCommon authServiceCommon,
                            ILogAiService auditService) {
        this.aiChatService = aiChatService;
        this.sessionService = sessionService;
        this.messageService = messageService;
        this.authServiceCommon = authServiceCommon;
        this.auditService = auditService;
    }

    /** 问答请求体 */
    public static class ChatReq {
        /** 会话id（空 = 新建会话） */
        private String sessionId;
        /** 用户问题 */
        private String question;
        /** 检索的知识库范围（空 = 会话绑定范围或全库） */
        private List<String> kbIds;
        /** 对话模型标识（空或未知 = 默认模型，见 /ai/model/list） */
        private String model;
        /** 重新生成：待替换的助手消息 id（非空时复用其前置用户消息，删除该消息及其后所有消息） */
        private String regenerateAssistantId;
        /** 本次是否联网搜索（需后端总开关 xuanchen.ai.web-search.enabled=true 才生效） */
        private Boolean webSearch;
        /** 提示词模板id（角色设定；空/无效回退默认模板或配置） */
        private String promptId;

        public String getSessionId() {
            return sessionId;
        }

        public String getQuestion() {
            return question;
        }

        public List<String> getKbIds() {
            return kbIds;
        }

        public String getModel() {
            return model;
        }

        public String getRegenerateAssistantId() {
            return regenerateAssistantId;
        }

        public Boolean getWebSearch() {
            return webSearch;
        }

        public String getPromptId() {
            return promptId;
        }
    }

    /** 消息反馈请求体 */
    public static class FeedbackReq {
        /** 助手消息 id */
        private String messageId;
        /** 反馈：1 赞 / -1 踩 / 0 取消 */
        private Integer feedback;

        public String getMessageId() {
            return messageId;
        }

        public Integer getFeedback() {
            return feedback;
        }
    }

    /**
     * 可选对话模型清单（前端下拉选择用；首个为默认模型）
     */
    @GetMapping("/model/list")
    public Result<List<AiProperties.ModelDef>> modelList() {
        return Result.success(aiChatService.modelList());
    }

    /**
     * 流式问答（SSE）
     */
    @PostMapping("/chat")
    public SseEmitter chat(@RequestBody ChatReq req, HttpServletRequest request) {
        String question = req.getQuestion();
        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException("问题不能为空");
        }
        String userName = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        return aiChatService.chatStream(userName, req.getSessionId(), question.trim(), req.getKbIds(),
                req.getModel(), req.getRegenerateAssistantId(),
                Boolean.TRUE.equals(req.getWebSearch()), isAdmin(), req.getPromptId(),
                request.getRemoteAddr());
    }

    /**
     * 消息反馈（点赞/点踩）：校验消息归属后更新 feedback 列
     */
    @PostMapping("/message/feedback")
    public Result<String> feedback(@RequestBody FeedbackReq req, HttpServletRequest request) {
        if (req.getMessageId() == null || req.getMessageId().isBlank()) {
            return Result.badRequest("消息ID不能为空");
        }
        String userName = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        AiMessage msg = messageService.getById(req.getMessageId());
        if (msg == null) {
            return Result.badRequest("消息不存在或已被删除");
        }
        // 校验消息归属（会话必须属于当前用户）
        sessionService.getOwned(msg.getSessionId(), userName);
        int fb = req.getFeedback() == null ? 0 : req.getFeedback();
        if (fb != 0 && fb != 1 && fb != -1) {
            fb = 0;
        }
        messageService.update(new LambdaUpdateWrapper<AiMessage>()
                .eq(AiMessage::getId, msg.getId())
                .set(AiMessage::getFeedback, fb));
        // 补审计：此前 feedback 只更新列不落 log_ai，导致审计 action 分布缺失 feedback
        auditService.log(userName, "feedback", "ai-chat", msg.getId(),
                fb == 1 ? "赞" : fb == -1 ? "踩" : "取消反馈", request.getRemoteAddr());
        return Result.success("ok");
    }

    /**
     * 当前用户会话列表（按最近活跃倒序）
     */
    @GetMapping("/session/list")
    public Result<List<AiSession>> sessionList(HttpServletRequest request) {
        String userName = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        return Result.success(sessionService.listByUser(userName));
    }

    /**
     * 会话消息列表（按时间正序）
     */
    @GetMapping("/session/{id}/messages")
    public Result<List<AiMessage>> messages(@PathVariable("id") String sessionId, HttpServletRequest request) {
        String userName = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        sessionService.getOwned(sessionId, userName);
        return Result.success(messageService.listBySession(sessionId));
    }

    /**
     * 删除会话（连同消息）
     */
    @DeleteMapping("/session/{id}")
    public Result<String> deleteSession(@PathVariable("id") String sessionId, HttpServletRequest request) {
        String userName = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        sessionService.deleteWithMessages(sessionId, userName);
        return Result.success("删除成功");
    }

    // sb4 鉴权走 Spring Security：与 sb3 Shiro hasRole("admin") 同构，决定是否放行私有知识库
    private static boolean isAdmin() {
        org.springframework.security.core.Authentication authentication =
                org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_admin".equals(a.getAuthority()));
    }
}
