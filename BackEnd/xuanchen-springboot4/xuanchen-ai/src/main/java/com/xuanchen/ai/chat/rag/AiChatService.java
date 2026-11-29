package com.xuanchen.ai.chat.rag;

import com.xuanchen.ai.chat.entity.AiMessage;
import com.xuanchen.ai.chat.entity.AiSession;
import com.xuanchen.ai.chat.service.IAiMessageService;
import com.xuanchen.ai.chat.service.IAiSessionService;
import com.xuanchen.ai.config.AiChatModelRegistry;
import com.xuanchen.ai.config.AiProperties;
import com.xuanchen.ai.service.ILogAiService;
import com.xuanchen.ai.service.ILogAiWebSearchService;
import com.xuanchen.ai.service.IAiQuotaRuleService;
import com.xuanchen.ai.service.IAiQuotaService;
import com.xuanchen.ai.kb.rag.AiSearchService;
import com.xuanchen.ai.kb.rag.WebSearchAuditContext;
import com.xuanchen.ai.kb.rag.WebSearchOutcome;
import com.xuanchen.ai.kb.rag.WebSearchProvider;
import com.xuanchen.ai.kb.service.IAiKbService;
import com.xuanchen.ai.prompt.service.IAiPromptTemplateService;
import com.xuanchen.common.utils.JsonUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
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

    private final AiChatModelRegistry modelRegistry;
    private final AiSearchService aiSearchService;
    private final WebSearchProvider webSearchProvider;
    private final IAiKbService kbService;
    private final IAiSessionService sessionService;
    private final IAiMessageService messageService;
    private final AiProperties aiProperties;
    private final IAiQuotaService quotaService;
    private final IAiQuotaRuleService ruleService;
    private final ILogAiService auditService;
    private final IAiPromptTemplateService promptTemplateService;
    private final ILogAiWebSearchService webSearchAuditService;

    public AiChatService(AiChatModelRegistry modelRegistry,
                         AiSearchService aiSearchService,
                         WebSearchProvider webSearchProvider,
                         IAiKbService kbService,
                         IAiSessionService sessionService,
                         IAiMessageService messageService,
                         AiProperties aiProperties,
                         IAiQuotaService quotaService,
                         IAiQuotaRuleService ruleService,
                         ILogAiService auditService,
                         IAiPromptTemplateService promptTemplateService,
                         ILogAiWebSearchService webSearchAuditService) {
        this.modelRegistry = modelRegistry;
        this.aiSearchService = aiSearchService;
        this.webSearchProvider = webSearchProvider;
        this.kbService = kbService;
        this.sessionService = sessionService;
        this.messageService = messageService;
        this.aiProperties = aiProperties;
        this.quotaService = quotaService;
        this.ruleService = ruleService;
        this.auditService = auditService;
        this.promptTemplateService = promptTemplateService;
        this.webSearchAuditService = webSearchAuditService;
    }

    /**
     * 流式问答入口
     *
     * @param userName 当前用户
     * @param sessionId 会话id（空则新建会话）
     * @param question  用户问题
     * @param kbIds     检索的知识库范围（空 = 会话已绑定的知识库或全库）
     * @param modelId   对话模型标识（空或未知 = 默认模型，见 xuanchen.ai.models 清单）
     * @param webSearch 是否本次联网搜索（前端开关 + 后端总开关双重控制）
     * @param promptId  提示词模板id（角色设定；空/无效回退默认模板或配置）
     * @return SseEmitter
     */
    public SseEmitter chatStream(String userName, String sessionId, String question, List<String> kbIds,
                                 String modelId, String regenerateAssistantId, boolean webSearch, boolean isAdmin,
                                 String promptId, String clientIp) {
        // 0、配额：对话前扣减当日额度，超限直接以 error 事件拒绝（不创建空会话）。
        // 差异化规则决策（USER>ROLE>DEPT>GLOBAL>yml；admin 豁免），命中来源记入 ai_quota.rule_scope
        IAiQuotaRuleService.Decision quotaDecision = ruleService.resolve(userName, isAdmin);
        if (!quotaService.tryConsume(userName, quotaDecision.limit(), quotaDecision.scope())) {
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
        // 1.1、审计：记录本次提问（含来源 IP，审计追溯链路完整）
        auditService.log(userName, "chat", "ai-chat", session.getId(), question, clientIp);

        // 1.5、重新生成：删掉目标助手消息及其后所有消息，复用其前置用户消息（避免重复落库与历史重复）
        boolean regenerating = regenerateAssistantId != null && !regenerateAssistantId.isBlank();
        if (regenerating) {
            AiMessage target = messageService.getById(regenerateAssistantId);
            if (target == null || !"assistant".equals(target.getRole())
                    || !session.getId().equals(target.getSessionId())) {
                throw new IllegalArgumentException("要重新生成的消息不存在或非法");
            }
            // 删除该助手消息及其后所有消息（后续轮次依赖本答案，一并作废）；前置用户消息保留。
            // 边界用 id（雪花单调）而非 createTime：同毫秒写入的消息不会被误删/漏删
            messageService.remove(new LambdaQueryWrapper<AiMessage>()
                    .eq(AiMessage::getSessionId, session.getId())
                    .ge(AiMessage::getId, target.getId()));
        }

        // 2、多轮历史（改写与上下文构建共用）
        List<AiMessage> history = messageService.recentMessages(session.getId(), HISTORY_LIMIT);

        // 3、检索命中的引用块（先于流式调用同步执行，约 1 秒）
        // 越权防护：显式指定的 kbIds 必须经过「存在且启用+可见性」校验；全被过滤时返回空集，
        // 不退回全库检索（见 AiSearchService.restrict）。
        // 未绑定任何知识库时也不做物理全库检索——退化为「当前用户可见知识库」全量，
        // 私有库内容不可能被他人命中（admin 可见全部启用库）。
        boolean explicit = kbIds != null && !kbIds.isEmpty();
        List<String> requested = explicit ? kbIds : parseKbIds(session.getKbIds());
        List<String> scope = kbService.resolveAccessibleKbIds(requested, userName, isAdmin);
        if (scope.isEmpty() && !explicit) {
            scope = kbService.listAccessibleKbIds(userName, isAdmin);
        }
        // scope 恒非 null：空集时 AiSearchService 直接返回空，不会退回物理全库
        boolean restrict = true;
        // 多轮 Query 改写：把代词/口语补全为独立检索问句（首轮无历史则跳过，零开销）
        String searchQuery = rewriteQuery(modelId, question, history);
        List<Map<String, Object>> rawRefs = aiSearchService.search(searchQuery, scope, restrict);
        // 3.1、联网搜索（可选）：并联进检索阶段，网络结果合并到 refs 后走同一套裁剪/[n]编号/落库链路
        // 仅当前端开关打开且后端总开关 enabled=true 时生效；失败返回空集，问答降级为纯知识库
        if (webSearch && webSearchProvider.isEnabled()) {
            WebSearchOutcome outcome = null;
            // 审计上下文：原话 / 改写后检索词分列留存，traceId 与 app.log 对齐
            WebSearchAuditContext ctx = new WebSearchAuditContext(
                    userName, session.getId(), question, searchQuery, clientIp, MDC.get("traceId"));
            try {
                outcome = webSearchProvider.searchWithAudit(searchQuery, ctx);
                List<Map<String, Object>> webRefs = outcome.refs();
                if (webRefs != null && !webRefs.isEmpty()) {
                    // 网络引用前置：用户主动开联网即想看时效信息，避免 trimRefs 按字符预算
                    // 顺序裁剪时先被知识库引用占满预算而整批丢弃；知识库引用仍保留在后面。
                    List<Map<String, Object>> merged = new ArrayList<>(webRefs);
                    merged.addAll(rawRefs);
                    rawRefs = merged;
                }
            } catch (Exception e) {
                log.warn("联网搜索异常，降级为纯知识库问答：{}", e.getMessage());
            } finally {
                // 审计写入 fail-safe：任何异常都不影响问答；开关在 Service 内部读取
                if (outcome != null) {
                    try {
                        webSearchAuditService.log(ctx, outcome);
                    } catch (Exception auditEx) {
                        log.warn("联网搜索审计写入失败：{}", auditEx.getMessage());
                    }
                }
            }
        }
        // 上下文预算：按字符裁剪引用条数/单条长度，前端展示的 [n] 编号与实际注入模型的一致
        // final 变量：匿名内部类 StreamingChatResponseHandler 收尾时要引用
        final List<Map<String, Object>> refs = trimRefs(rawRefs);

        // 4、构建多轮消息列表：系统提示 + 最近历史（按预算裁剪）+ 本轮问题
        List<dev.langchain4j.data.message.ChatMessage> messages = new ArrayList<>();
        messages.add(dev.langchain4j.data.message.SystemMessage.from(buildSystemPrompt(refs, promptId)));
        for (AiMessage h : trimHistory(history)) {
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
        // 用户选择的模型（空/未知回退默认），同一模型实例负责本轮流式与 Query 改写。
        // 模型解析/调用同步失败时退还本次额度（未产生任何输出，不应计费）
        SseEmitter emitter = new SseEmitter(aiProperties.getChat().getTimeoutSeconds() * 1000L);
        StringBuilder answer = new StringBuilder();
        // 指标打点：从「模型流式调用发出」起算，不含检索/Query 改写阶段；
        // 首 token 延迟 = 首个增量回调到达时刻 - 调用发出时刻，总耗时 = 完成回调 - 调用发出。
        final long streamStartNs = System.nanoTime();
        final long[] firstTokenNs = {0L};
        final String effectiveModelId = modelRegistry.resolveId(modelId);
        // 客户端断开标记：SSE 发送失败后跳过后续 send/append，减少无效处理
        // （上游模型流在 langchain4j 1.x 无取消 API，token 消耗无法中断，仅止损本地处理）
        boolean[] clientGone = {false};
        StreamingChatResponseHandler handler = new StreamingChatResponseHandler() {
            @Override
            public void onPartialResponse(String token) {
                if (clientGone[0]) {
                    return;
                }
                try {
                    emitter.send(SseEmitter.event().data(sse("delta", token)));
                    answer.append(token);
                    if (firstTokenNs[0] == 0L) {
                        firstTokenNs[0] = System.nanoTime();
                    }
                } catch (Exception e) {
                    clientGone[0] = true;
                    log.warn("SSE 发送失败（客户端可能已断开），后续增量跳过：{}", e.getMessage());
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
                    // token / 耗时指标：langchain4j 从 Ollama 的 prompt_eval_count / eval_count 回填；
                    // 上游未返回时留 null，看板聚合按 0 计，不中断落库
                    dev.langchain4j.model.output.TokenUsage usage = response == null ? null : response.tokenUsage();
                    if (usage != null) {
                        aiMsg.setInputTokens(usage.inputTokenCount());
                        aiMsg.setOutputTokens(usage.outputTokenCount());
                    }
                    aiMsg.setFirstTokenMs(firstTokenNs[0] > 0L
                            ? (int) ((firstTokenNs[0] - streamStartNs) / 1_000_000L) : null);
                    aiMsg.setTotalMs((int) ((System.nanoTime() - streamStartNs) / 1_000_000L));
                    aiMsg.setModelId(effectiveModelId);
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
                // 模型流式失败：本次对话未产生可用回答，退还已扣额度（SSE 发送失败=客户端断开不退）
                quotaService.refund(userName);
                try {
                    emitter.send(SseEmitter.event().data(sse("error",
                            "AI 服务异常，请稍后重试：" + error.getMessage())));
                } catch (Exception ignore) {
                    // 客户端已断开
                }
                emitter.completeWithError(error);
            }
        };
        try {
            StreamingChatModel selectedModel = modelRegistry.streaming(effectiveModelId);
            selectedModel.chat(messages, handler);
        } catch (Exception e) {
            // 模型解析/调用同步失败：未产生任何输出，退还已扣额度后原样抛出（由全局异常处理兜底）
            quotaService.refund(userName);
            throw e;
        }
        return emitter;
    }

    /** 可选对话模型清单（透传注册表配置，供前端选择） */
    public List<AiProperties.ModelDef> modelList() {
        return modelRegistry.list();
    }

    /**
     * 系统提示词：角色设定 + 检索到的知识库上下文（带引用编号）
     */
    private String buildSystemPrompt(List<Map<String, Object>> refs, String promptId) {
        StringBuilder sb = new StringBuilder();
        // 角色设定：指定模板（启用）→ 默认模板 → 配置兜底 → 历史硬编码，逐级回退
        String rolePrompt = promptTemplateService.resolveRolePrompt(promptId);
        if (rolePrompt == null || rolePrompt.isBlank()) {
            rolePrompt = aiProperties.getChat().getSystemPrompt();
        }
        if (rolePrompt == null || rolePrompt.isBlank()) {
            rolePrompt = "你是萱晨管理系统的智能助手，用简体中文回答，回答使用 Markdown 格式。";
        }
        sb.append(rolePrompt.stripTrailing());
        // Markdown 是前端渲染契约：管理员自定义角色模板未写明时也必须强制追加，
        // 避免模型退回纯文本导致标题/列表/表格/代码块不被渲染。
        if (!rolePrompt.contains("Markdown") && !rolePrompt.contains("markdown")) {
            sb.append("\n\n【输出格式】用简体中文、以 Markdown 格式组织回答（合理使用标题、列表、表格与代码块）；"
                    + "句末引用编号 [n] 照原样保留。");
        }
        if (refs == null || refs.isEmpty()) {
            sb.append("\n\n当前知识库中未检索到与问题相关的资料。请明确告知用户「根据现有知识库无法回答该问题」，"
                    + "不要基于推测编造内容；可建议用户补充相关文档或联系管理员。");
            return sb.toString();
        }
        sb.append("\n\n请主要依据下面编号的资料回答用户问题；")
          .append("引用信息时在句末标注对应编号（如 [1]）；资料中没有的内容不要编造。\n")
          .append("注意：标注「网络来源」的内容来自联网搜索，时效性强但可靠性需甄别；")
          .append("标注「知识库」的内容来自内部资料，二者冲突时以知识库为准，并如实说明差异。\n\n");
        for (int i = 0; i < refs.size(); i++) {
            Map<String, Object> ref = refs.get(i);
            boolean web = "web".equals(String.valueOf(ref.get("source")));
            sb.append("[").append(i + 1).append("] ")
              .append(web ? "网络来源" : "知识库").append("：")
              .append(ref.get("fileName"));
            if (web && ref.get("url") != null) {
                sb.append("（").append(ref.get("url")).append("）");
            }
            sb.append("\n").append(ref.get("content")).append("\n\n");
        }
        return sb.toString();
    }

    /**
     * 按字符预算裁剪引用：单条超长截断，累计超预算则丢弃后续（保留高分在前）。
     * <p>裁剪结果与落库/前端展示的 refs 同源，编号 [n] 始终与注入提示词一致。</p>
     */
    private List<Map<String, Object>> trimRefs(List<Map<String, Object>> refs) {
        if (refs == null || refs.isEmpty()) {
            return refs;
        }
        AiProperties.Context ctx = aiProperties.getContext();
        int maxChars = val(ctx.getRefMaxChars(), 0);
        int budget = val(ctx.getRefCharBudget(), 0);
        List<Map<String, Object>> result = new ArrayList<>();
        int used = 0;
        for (Map<String, Object> ref : refs) {
            Map<String, Object> item = new LinkedHashMap<>(ref);
            // 基础注入缓解：清洗引用文本中的控制字符（保留换行/制表），外部网页内容尤其需要
            String content = sanitize(String.valueOf(ref.get("content")));
            if (maxChars > 0 && content.length() > maxChars) {
                content = content.substring(0, maxChars) + "…";
            }
            item.put("content", content);
            int cost = content.length() + String.valueOf(ref.get("fileName")).length() + 16;
            if (budget > 0 && used + cost > budget && !result.isEmpty()) {
                break;
            }
            result.add(item);
            used += cost;
        }
        if (result.size() < refs.size()) {
            log.info("引用按预算裁剪：{} -> {} 条（budget={}字符）", refs.size(), result.size(), budget);
        }
        return result;
    }

    /**
     * 按字符预算裁剪多轮历史：单条截断（含剥离 think 段），从旧到新累计超预算则丢弃最旧的。
     */
    private List<AiMessage> trimHistory(List<AiMessage> history) {
        if (history == null || history.isEmpty()) {
            return history;
        }
        AiProperties.Context ctx = aiProperties.getContext();
        int maxChars = val(ctx.getHistoryMaxChars(), 0);
        int budget = val(ctx.getHistoryCharBudget(), 0);
        List<AiMessage> trimmed = new ArrayList<>();
        int used = 0;
        // 从最新往最旧累加，最后反转恢复时间顺序
        for (int i = history.size() - 1; i >= 0; i--) {
            AiMessage src = history.get(i);
            String content = stripThink(src.getContent());
            if (maxChars > 0 && content.length() > maxChars) {
                content = content.substring(0, maxChars) + "…";
            }
            int cost = content.length() + 8;
            if (budget > 0 && used + cost > budget && !trimmed.isEmpty()) {
                break;
            }
            AiMessage copy = new AiMessage();
            copy.setRole(src.getRole());
            copy.setContent(content);
            trimmed.add(copy);
            used += cost;
        }
        java.util.Collections.reverse(trimmed);
        if (trimmed.size() < history.size()) {
            log.info("历史按预算裁剪：{} -> {} 条（budget={}字符）", history.size(), trimmed.size(), budget);
        }
        return trimmed;
    }

    private static int val(Integer value, int fallback) {
        return value == null ? fallback : value;
    }

    /** 清洗文本中的控制字符（保留 \n \t），用于引用内容进提示词前的基础注入缓解 */
    private static String sanitize(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\n' || c == '\t' || c >= 32) {
                sb.append(c);
            }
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
