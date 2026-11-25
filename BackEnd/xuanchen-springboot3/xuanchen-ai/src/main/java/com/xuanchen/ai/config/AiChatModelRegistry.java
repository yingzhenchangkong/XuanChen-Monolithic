package com.xuanchen.ai.config;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.ollama.OllamaChatModel;
import dev.langchain4j.model.ollama.OllamaStreamingChatModel;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 对话模型注册表：按配置清单（xuanchen.ai.models）为每个模型构建
 * 阻塞 / 流式两个实例，供前端「选择模型」按 id 取用。
 * <p>清单为空时自动以 chat.model 兜底为一个默认项，保证单模型场景行为不变。
 * 请求传入未知 id 时回退默认模型，不报错。</p>
 *
 * @author XuanChen
 * @date 2026-11-08
 */
@Slf4j
public class AiChatModelRegistry {

    private final Map<String, ChatModel> blocking = new LinkedHashMap<>();
    private final Map<String, StreamingChatModel> streaming = new LinkedHashMap<>();
    private final List<AiProperties.ModelDef> defs = new ArrayList<>();

    public AiChatModelRegistry(AiProperties props) {
        reload(props);
    }

    /**
     * 按最新配置重建模型实例（页面保存模型清单后调用，无需重启）。
     * <p>clear + 重建期间用 synchronized 串行化，避免请求取到半更新状态；
     * LangChain4j 模型实例无外部资源句柄，旧实例由 GC 回收。</p>
     */
    public synchronized void reload(AiProperties props) {
        blocking.clear();
        streaming.clear();
        defs.clear();
        AiProperties.Chat c = props.getChat();
        List<AiProperties.ModelDef> models = props.getModels();
        if (models == null || models.isEmpty()) {
            // 未配置清单：以 chat.model 兜底为唯一默认项
            AiProperties.ModelDef def = new AiProperties.ModelDef();
            def.setId(c.getModel());
            def.setName(c.getModel());
            def.setModel(c.getModel());
            def.setTemperature(c.getTemperature());
            models = List.of(def);
        }
        for (AiProperties.ModelDef def : models) {
            if (def.getId() == null || def.getId().isBlank() || def.getModel() == null || def.getModel().isBlank()) {
                log.warn("AI 模型清单存在缺少 id/model 的条目，已跳过：{}", def);
                continue;
            }
            Double temperature = def.getTemperature() != null ? def.getTemperature() : c.getTemperature();
            // 显式上下文窗口：本地模型默认窗口偏小，RAG 片段+多轮历史叠加会触发 Ollama 反复重算，
            // 实测首 token 可拖到分钟级；numCtx=0 时不设置，保留模型/服务端默认值。
            Integer numCtx = c.getNumCtx() != null && c.getNumCtx() > 0 ? c.getNumCtx() : null;
            OllamaChatModel.OllamaChatModelBuilder blockingBuilder = OllamaChatModel.builder()
                    .baseUrl(c.getBaseUrl())
                    .modelName(def.getModel())
                    .temperature(temperature)
                    .timeout(Duration.ofSeconds(c.getTimeoutSeconds()));
            OllamaStreamingChatModel.OllamaStreamingChatModelBuilder streamingBuilder = OllamaStreamingChatModel.builder()
                    .baseUrl(c.getBaseUrl())
                    .modelName(def.getModel())
                    .temperature(temperature)
                    .timeout(Duration.ofSeconds(c.getTimeoutSeconds()));
            if (numCtx != null) {
                blockingBuilder.numCtx(numCtx);
                streamingBuilder.numCtx(numCtx);
            }
            blocking.put(def.getId(), blockingBuilder.build());
            streaming.put(def.getId(), streamingBuilder.build());
            defs.add(def);
            log.info("注册 AI 对话模型：{} -> {}（temperature={}）", def.getId(), def.getModel(), temperature);
        }
        log.info("AI 模型清单加载完成，共 {} 个（默认 {}）", defs.size(), defaultId());
    }

    /** 首个清单项即默认模型 id */
    public synchronized String defaultId() {
        return defs.isEmpty() ? null : defs.get(0).getId();
    }

    /** 解析实际生效的模型 id（未知/空 id 回退默认），用于指标落库与日志 */
    public synchronized String resolveId(String id) {
        if (id != null && streaming.containsKey(id)) {
            return id;
        }
        return defaultId();
    }

    /**
     * 按 id 取流式模型；id 为空或未知时回退默认模型
     */
    public synchronized StreamingChatModel streaming(String id) {
        StreamingChatModel m = id == null ? null : streaming.get(id);
        return m != null ? m : streaming.get(defaultId());
    }

    /**
     * 按 id 取阻塞模型（Query 改写等后台调用）；id 为空或未知时回退默认模型
     */
    public synchronized ChatModel blocking(String id) {
        ChatModel m = id == null ? null : blocking.get(id);
        return m != null ? m : blocking.get(defaultId());
    }

    /** 模型清单（下发前端选择用；返回副本避免 reload 并发修改） */
    public synchronized List<AiProperties.ModelDef> list() {
        return new ArrayList<>(defs);
    }
}
