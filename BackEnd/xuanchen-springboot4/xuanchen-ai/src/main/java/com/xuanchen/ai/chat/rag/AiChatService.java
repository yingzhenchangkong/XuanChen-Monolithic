package com.xuanchen.ai.chat.rag;

import com.xuanchen.ai.chat.entity.AiMessage;
import com.xuanchen.ai.chat.entity.AiSession;
import com.xuanchen.ai.chat.service.IAiMessageService;
import com.xuanchen.ai.chat.service.IAiSessionService;
import com.xuanchen.ai.config.AiChatModelRegistry;
import com.xuanchen.ai.config.AiProperties;
import com.xuanchen.ai.service.IAiAuditService;
import com.xuanchen.ai.service.IAiQuotaService;
import com.xuanchen.ai.kb.rag.AiSearchService;
import com.xuanchen.ai.kb.service.IAiKbService;
import com.xuanchen.common.utils.JsonUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 流式问答服务（RAG）。
 * <p>链路：问题 → 向量检索（复用 AiSearchService）→ 拼引用上下文 →
 * StreamingChatModel 逐 token 回调 → SseEmitter 下发；结束后引用与答案落库。</p>
 * <p>SSE 事件协议（data 均为 JSON 字符串）：</p>
 * <ul>
 *   <li>增量：{"delta":"..."}</li>
 *   <li>结束：{"done":true,"sessionId":"...","refs":[...]}</li>
 *   <li>失败：{"error":"..."}</li>
 * </ul>
 *
 * @author XuanChen
 * @date 2026-10-29
 */
@Slf4j
@Service
public class AiChatService {

    /** 多轮上下文最多携带的历史消息条数 */
    private static final int HISTORY_LIMIT = 10;
    /** 引用块摘要截断长度（字符） */
    private static final int SNIPPET_LEN = 200;

    private final AiChatModelRegistry modelRegistry;
    private final AiSearchService aiSearchService;
    private final IAiKbService kbService;
    private final IAiSessionService sessionService;
    private final IAiMessageService messageService;
    private final AiProperties aiProperties;
    private final IAiQuotaService quotaService;
    private final IAiAuditService auditService;

    public AiChatService(AiChatModelRegistry modelRegistry,
                         AiSearchService aiSearchService,
                         IAiKbService kbService,
                         IAiSessionService sessionService,
                         IAiMessageService messageService,
                         AiProperties aiProperties,
                         IAiQuotaService quotaService,
                         IAiAuditService auditService) {
        this.modelRegistry = modelRegistry;
        this.aiSearchService = aiSearchService;
        this.kbService = kbService;
        this.sessionService = sessionService;
        this.messageService = messageService;
        this.aiProperties = aiProperties;
        this.quotaService = quotaService;
        this.auditService = auditService;
    }

    /**
     * 流式问答入口
     *
     * @param userName 当前用户
     * @param sessionId 会话id（空则新建会话）
     * @param question  用户问题
     * @param kbIds     检索的知识库范围（空 = 会话已绑定的知识库或全库）
     * @param modelId   对话模型标识（空或未知 = 默认模型，见 xuanchen.ai.models 清单）
     * @return SseEmitter
     */
    public SseEmitter chatStream(String userName, String sessionId, String question, List<String> kbIds,
                                 String modelId, String regenerateAssistantId) {
        // 0、配额：对话前扣减当日额度，超限直接以 error 事件拒绝（不创建空会话）
        if (!quotaService.tryConsume(userName, aiProperties.getQuota().getDailyChatLimit())) {
            SseEmitter rejected = new SseEmitter(aiProperties.getChat().getTimeoutSeconds() * 1000L);
            try {
                rejected.send(SseEmitter.event().data(sse("error", "今日对话次数已达上限，请明日再试或联系管理员")));
                rejected.complete();
            } catch (Exception ignore) {
                rejected.completeWithError(ignore);
            }
            return rejected;
        }
        // 1、会话：不存在则新建（标题取首条提问），存在则校验归属
        AiSession session;
        if (sessionId == null || sessionId.isBlank()) {
            session = new AiSession();
            session.setUserName(userName);
            session.setTitle(question.length() > 50 ? question.substring(0, 50) : question);
            session.setKbIds(JsonUtils.toJson(kbIds == null ? new ArrayList<String>() : kbIds));
            sessionService.save(session);
        } else {
            session = sessionService.getOwned(sessionId, userName);
            // 显式指定知识库范围时同步更新会话绑定，后续轮次与重新打开会话沿用该范围
            if (kbIds != null && !kbIds.isEmpty()) {
                session.setKbIds(JsonUtils.toJson(kbIds));
                sessionService.updateById(session);
            }
        }
        // 1.1、审计：记录本次提问
        auditService.log(userName, "chat", "ai-chat", session.getId(), question, null);

        // 1.5、重新生成：删掉目标助手消息及其后所有消息，复用其前置用户消息（避免重复落库与历史重复）
        boolean regenerating = regenerateAssistantId != null && !regenerateAssistantId.isBlank();
        if (regenerating) {
            AiMessage target = messageService.getById(regenerateAssistantId);
            if (target == null || !"assistant".equals(target.getRole())
                    || !session.getId().equals(target.getSessionId())) {
                throw new IllegalArgumentException("要重新生成的消息不存在或非法");
            }
            // 删除该助手消息及其后所有消息（后续轮次依赖本答案，一并作废）；前置用户消息保留
            messageService.remove(new LambdaQueryWrapper<AiMessage>()
                    .eq(AiMessage::getSessionId, session.getId())
                    .ge(AiMessage::getCreateTime, target.getCreateTime()));
        }

        // 2、多轮历史（改写与上下文构建共用）
        List<AiMessage> history = messageService.recentMessages(session.getId(), HISTORY_LIMIT);

        // 3、检索命中的引用块（先于流式调用同步执行，约 1 秒）
        // 越权防护：显式指定的 kbIds 必须经过「存在且启用」校验；全被过滤时返回空集，
        // 不退回全库检索（见 AiSearchService.restrict）。
        boolean explicit = kbIds != null && !kbIds.isEmpty();
        List<String> requested = explicit ? kbIds : parseKbIds(session.getKbIds());
        List<String> scope = kbService.resolveAccessibleKbIds(requested, userName);
        boolean restrict = explicit || !scope.isEmpty();
        // 多轮 Query 改写：把代词/口语补全为独立检索问句（首轮无历史则跳过，零开销）
        String searchQuery = rewriteQuery(modelId, question, history);
        List<Map<String, Object>> refs = aiSearchService.search(searchQuery, scope, restrict);

        // 4、构建多轮消息列表：系统提示 + 最近历史 + 本轮问题
        List<dev.langchain4j.data.message.ChatMessage> messages = new ArrayList<>();
        messages.add(dev.langchain4j.data.message.SystemMessage.from(buildSystemPrompt(refs)));
        for (AiMessage h : history) {
            if ("user".equals(h.getRole())) {
                messages.add(dev.langchain4j.data.message.UserMessage.from(h.getContent()));
            } else if ("assistant".equals(h.getRole())) {
                messages.add(dev.langchain4j.data.message.AiMessage.from(h.getContent()));
            }
        }
        if (!regenerating) {
            messages.add(dev.langchain4j.data.message.UserMessage.from(question));
        }

        // 4、用户消息先落库（重新生成时复用已存在的用户消息，不再重复落库）
        if (!regenerating) {
            AiMessage userMsg = new AiMessage();
            userMsg.setSessionId(session.getId());
            userMsg.setRole("user");
            userMsg.setContent(question);
            messageService.save(userMsg);
        }

        // 5、流式调用与 SSE 下发；emitter 超时 = 模型超时，作为 Ollama 卡死时的兜底断流
        // 用户选择的模型（空/未知回退默认），同一模型实例负责本轮流式与 Query 改写
        StreamingChatModel selectedModel = modelRegistry.streaming(modelId);
        SseEmitter emitter = new SseEmitter(aiProperties.getChat().getTimeoutSeconds() * 1000L);
        StringBuilder answer = new StringBuilder();
        selectedModel.chat(messages, new StreamingChatResponseHandler() {
            @Override
            public void onPartialResponse(String token) {
                try {
                    emitter.send(SseEmitter.event().data(sse("delta", token)));
                    answer.append(token);
                } catch (Exception e) {
                    log.warn("SSE 发送失败（客户端可能已断开）：{}", e.getMessage());
                }
            }

            @Override
            public void onCompleteResponse(dev.langchain4j.model.chat.response.ChatResponse response) {
                try {
                    String full = stripThink(answer.toString());
                    // 助手消息 + 引用落库
                    AiMessage aiMsg = new AiMessage();
                    aiMsg.setSessionId(session.getId());
                    aiMsg.setRole("assistant");
                    aiMsg.setContent(full);
                    aiMsg.setRefs(JsonUtils.toJson(refs));
                    messageService.save(aiMsg);
                    // 触碰更新时间，会话列表按活跃度排序
                    session.setUpdateTime(java.time.LocalDateTime.now());
                    sessionService.updateById(session);
                    // 结束事件
                    Map<String, Object> end = new LinkedHashMap<>();
                    end.put("done", true);
                    end.put("sessionId", session.getId());
                    end.put("messageId", aiMsg.getId());
                    end.put("refs", refs);
                    emitter.send(SseEmitter.event().data(JsonUtils.toJson(end)));
                    emitter.complete();
                } catch (Exception e) {
                    log.error("问答收尾失败", e);
                    emitter.completeWithError(e);
                }
            }

            @Override
            public void onError(Throwable error) {
                log.error("流式问答失败：{}", error.getMessage(), error);
                try {
                    emitter.send(SseEmitter.event().data(sse("error",
                            "AI 服务异常，请稍后重试：" + error.getMessage())));
                } catch (Exception ignore) {
                    // 客户端已断开
                }
                emitter.completeWithError(error);
            }
        });
        return emitter;
    }

    /** 可选对话模型清单（透传注册表配置，供前端选择） */
    public List<AiProperties.ModelDef> modelList() {
        return modelRegistry.list();
    }

    /**
     * 系统提示词：角色设定 + 检索到的知识库上下文（带引用编号）
     */
    private String buildSystemPrompt(List<Map<String, Object>> refs) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是萱晨管理系统的智能助手，用简体中文回答，回答使用 Markdown 格式。");
        if (refs == null || refs.isEmpty()) {
            sb.append("当前知识库中未检索到与问题相关的资料。请明确告知用户「根据现有知识库无法回答该问题」，"
                    + "不要基于推测编造内容；可建议用户补充相关文档或联系管理员。");
            return sb.toString();
        }
        sb.append("请主要依据下面编号的知识库片段回答用户问题；")
          .append("引用信息时在句末标注对应编号（如 [1]）；片段中没有的内容不要编造。\n\n");
        for (int i = 0; i < refs.size(); i++) {
            Map<String, Object> ref = refs.get(i);
            String content = String.valueOf(ref.get("content"));
            if (content.length() > SNIPPET_LEN * 3) {
                content = content.substring(0, SNIPPET_LEN * 3);
            }
            sb.append("[").append(i + 1).append("] 来源：")
              .append(ref.get("fileName")).append("\n")
              .append(content).append("\n\n");
        }
        return sb.toString();
    }

    /** 去掉思考型模型（gemma4）输出的 think 段，只保留正式答案落库 */
    private String stripThink(String text) {
        if (text == null) {
            return "";
        }
        return text.replaceAll("(?s)<think>.*?</think>", "").trim();
    }

    @SuppressWarnings("unchecked")
    private List<String> parseKbIds(String kbIdsJson) {
        if (kbIdsJson == null || kbIdsJson.isBlank()) {
            return new ArrayList<>();
        }
        // 用原始 List 类型反序列化，避开 Jackson 2/3 TypeReference 双版本差异
        return JsonUtils.fromJson(kbIdsJson, List.class);
    }

    /**
     * 多轮 Query 改写：用最近历史上下文，把用户的口语/代词问题补全为独立、自包含的检索问句。
     * <p>首轮（无历史）原样返回，不触发额外模型调用；调用失败时回退原始问题，不影响主链路。</p>
     */
    private String rewriteQuery(String modelId, String question, List<AiMessage> history) {
        if (history == null || history.isEmpty()) {
            return question;
        }
        StringBuilder ctx = new StringBuilder();
        int start = Math.max(0, history.size() - 4);
        for (int i = start; i < history.size(); i++) {
            AiMessage m = history.get(i);
            ctx.append("user".equals(m.getRole()) ? "用户" : "助手").append("：")
                    .append(m.getContent()).append("\n");
        }
        String prompt = "你负责把多轮对话中的最新问题改写成一句独立、自包含、适合知识库向量检索的中文问句。"
                + "只输出改写后的问句本身，不要任何解释或多余文字。\n\n"
                + "对话历史：\n" + ctx + "\n最新问题：" + question;
        try {
            String rewritten = modelRegistry.blocking(modelId).chat(prompt);
            return (rewritten == null || rewritten.isBlank()) ? question : rewritten.trim();
        } catch (Exception e) {
            log.warn("Query 改写失败，回退原始问题：{}", e.getMessage());
            return question;
        }
    }

    /** 构造单键 SSE 事件 JSON */
    private String sse(String key, String value) {
        Map<String, Object> map = new LinkedHashMap<>(2);
        map.put(key, value);
        return JsonUtils.toJson(map);
    }
}
