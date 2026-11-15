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
            blocking.put(def.getId(), OllamaChatModel.builder()
                    .baseUrl(c.getBaseUrl())
                    .modelName(def.getModel())
                    .temperature(temperature)
                    .timeout(Duration.ofSeconds(c.getTimeoutSeconds()))
                    .build());
            streaming.put(def.getId(), OllamaStreamingChatModel.builder()
                    .baseUrl(c.getBaseUrl())
                    .modelName(def.getModel())
                    .temperature(temperature)
                    .timeout(Duration.ofSeconds(c.getTimeoutSeconds()))
                    .build());
            defs.add(def);
            log.info("注册 AI 对话模型：{} -> {}（temperature={}）", def.getId(), def.getModel(), temperature);
        }
    }

    /** 首个清单项即默认模型 id */
    public String defaultId() {
        return defs.isEmpty() ? null : defs.get(0).getId();
    }

    /**
     * 按 id 取流式模型；id 为空或未知时回退默认模型
     */
    public StreamingChatModel streaming(String id) {
        StreamingChatModel m = id == null ? null : streaming.get(id);
        return m != null ? m : streaming.get(defaultId());
    }

    /**
     * 按 id 取阻塞模型（Query 改写等后台调用）；id 为空或未知时回退默认模型
     */
    public ChatModel blocking(String id) {
        ChatModel m = id == null ? null : blocking.get(id);
        return m != null ? m : blocking.get(defaultId());
    }

    /** 模型清单（下发前端选择用） */
    public List<AiProperties.ModelDef> list() {
        return defs;
    }
}
