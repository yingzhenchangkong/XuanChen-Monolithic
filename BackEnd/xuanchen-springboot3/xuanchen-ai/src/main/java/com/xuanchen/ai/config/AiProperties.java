package com.xuanchen.ai.config;

import java.util.ArrayList;
import java.util.List;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * AI 模块配置项（xuanchen.ai.*）。
 * <p>chat/embed 走本地 Ollama；vector 指向独立 PostgreSQL(xuanchen-kb) 向量库。</p>
 * <p>models 为可选的对话模型清单（供前端选择），为空时仅使用 chat.model 单模型。</p>
 */
@Data
@ConfigurationProperties(prefix = "xuanchen.ai")
public class AiProperties {

    private Chat chat = new Chat();
    private Embed embed = new Embed();
    private Vector vector = new Vector();
    private Rag rag = new Rag();
    private Rerank rerank = new Rerank();
    private Quota quota = new Quota();
    private List<ModelDef> models = new ArrayList<>();

    /** 可选对话模型定义（供前端下拉选择，首个为默认模型） */
    @Data
    public static class ModelDef {
        /** 模型标识（前端传值，如 gemma4） */
        private String id;
        /** 展示名（如「Gemma4 高质量」） */
        private String name;
        /** Ollama 模型名（如 gemma4:latest） */
        private String model;
        /** 温度（可选，留空取 chat.temperature） */
        private Double temperature;
    }

    /** 对话模型配置 */
    @Data
    public static class Chat {
        /** Ollama 服务地址 */
        private String baseUrl = "http://localhost:11434";
        /** 对话模型名（gemma4） */
        private String model = "gemma4";
        private Double temperature = 0.7d;
        /** 本地推理较慢，超时放宽（秒）；流式问答整体上限，超时后端主动断流并返回错误事件 */
        private Long timeoutSeconds = 120L;
    }

    /** 向量化模型配置 */
    @Data
    public static class Embed {
        private String baseUrl = "http://localhost:11434";
        /** 向量模型名（bge-m3，1024 维） */
        private String model = "bge-m3";
    }

    /** 向量库（PostgreSQL + pgvector）配置 */
    @Data
    public static class Vector {
        private String host = "localhost:5433";
        private String database = "xuanchen-kb";
        private String user = "postgres";
        private String password = "";
        /** 分块向量表（由 PgVectorEmbeddingStore 首次启动自动建表） */
        private String table = "ai_chunk";
        /** 向量维度，必须与 embed 模型输出一致 */
        private Integer dimension = 1024;
        /** 连接池最大连接数 */
        private Integer maxPoolSize = 5;
    }

    /** RAG 检索参数 */
    @Data
    public static class Rag {
        /** 检索条数 topK */
        private Integer maxResults = 5;
        /** 相似度下限（langchain4j 归一化分数 0~1） */
        private Double minScore = 0.6d;
        /** 分块大小（字符） */
        private Integer chunkSize = 500;
        /** 分块重叠（字符） */
        private Integer chunkOverlap = 50;
    }

    /** 重排（Rerank）参数；开启后向量检索先取 topK*倍数 候选，再经重排模型精排 */
    @Data
    public static class Rerank {
        /** 是否启用重排（默认关闭；开启需先 ollama pull bge-reranker-v2-m3） */
        private Boolean enabled = false;
        /** 重排模型（Ollama 本地模型名） */
        private String model = "bge-reranker-v2-m3";
        /** 候选倍数：向量检索取 maxResults * multiplier 个候选再精排 */
        private Integer candidateMultiplier = 3;
    }

    /** 配额（限流）参数 */
    @Data
    public static class Quota {
        /** 每用户每日对话次数上限（0 = 不限制） */
        private Integer dailyChatLimit = 0;
    }
}
