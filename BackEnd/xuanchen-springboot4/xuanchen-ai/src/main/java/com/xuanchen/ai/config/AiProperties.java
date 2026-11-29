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
    private Context context = new Context();
    private LexicalGate lexicalGate = new LexicalGate();
    private Ocr ocr = new Ocr();
    private Asr asr = new Asr();
    private Quota quota = new Quota();
    private WebSearch webSearch = new WebSearch();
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
        /** 显式上下文窗口（token）：gemma4 等模型默认窗口小，超大 RAG 上下文会拖慢首 token；0 = 用模型默认值 */
        private Integer numCtx = 8192;
        /** 兜底角色设定：模板表无可用模板时使用（与历史硬编码一致） */
        private String systemPrompt = "你是萱晨管理系统的智能助手，用简体中文回答，回答使用 Markdown 格式。";
    }

    /** 上下文预算配置：控制注入模型的历史/引用总量，防止本地 CPU 推理被超长上下文拖垮 */
    @Data
    public static class Context {
        /** 注入系统提示词的引用片段总字符预算（约 1.5 token/字符）；0 = 不限制 */
        private Integer refCharBudget = 2400;
        /** 单条引用片段最大字符数（超出截断，避免单块就吃满预算） */
        private Integer refMaxChars = 600;
        /** 注入的历史消息总字符预算（最近优先，从旧到新丢弃）；0 = 不限制 */
        private Integer historyCharBudget = 4000;
        /** 单条历史消息最大字符数 */
        private Integer historyMaxChars = 1200;
        /** 超大块二次切分阈值：超过 chunkSize * 该倍数的分块按字符硬切；0 = 不切 */
        private Double oversizeFactor = 2.0d;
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
        /**
         * 检索模式：vector=纯稠密 cosine（默认）；hybrid=向量+全文 RRF 融合。
         * hybrid 需 PG 已装 zhparser 等中文分词扩展并把 textSearchConfig 设为对应配置，
         * 否则 simple 配置对中文几乎不分词，关键词召回无效（仅向量部分生效）。
         */
        private String searchMode = "vector";
        /** 是否创建 ivfflat 向量索引（数据量大时开启；小库无需） */
        private Boolean useIndex = false;
        /** 全文检索配置名：simple（默认）或 zhparser 创建的中文配置名 */
        private String textSearchConfig = "simple";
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

    /**
     * 轻量检索门禁：字符 bigram 覆盖率做域外拒答 + 轻量加权精排。
     * 纯字符串运算、零外部依赖、微秒级。
     */
    @Data
    public static class LexicalGate {
        /** 是否启用门禁（默认开启：域外问题直接返回空，问答链路已有拒答提示词） */
        private Boolean enabled = true;
        /** 域外判定阈值：top1 覆盖率低于该值视为知识库无相关内容（0.10，实测域内≥0.14/域外=0） */
        private Double minCoverage = 0.10d;
        /** 轻量精排权重：最终分 = 余弦分×(1-w) + 覆盖率×w；0=不调序 */
        private Double sortWeight = 0.20d;
        /** 可选停用字符：从文本中剔除后再提 bigram，如「的吗呢啊请问」；默认空 */
        private String stopChars = "";
    }

    /**
     * OCR 配置：知识库图片/扫描件识别兜底层（XcOcrEngine → RapidOcr PP-OCRv4 ONNX，
     * 纯 Java 进程内推理，模型随 jar 内置，无需系统安装任何 OCR 软件）。
     */
    @Data
    public static class Ocr {
        /** 是否启用 OCR 兜底（默认开启；关闭后图片/扫描件解析直接报「未抽出文本」） */
        private Boolean enabled = true;
    }

    /**
     * 音视频转写配置（Vosk 离线模型 + JavaCV 抽轨）。
     * <p>模型不随 jar 内置，部署时把 vosk-model-small-cn 放到 model-path 指向目录；
     * 缺模型只影响音视频识别，文档解析链路不受影响。</p>
     */
    @Data
    public static class Asr {
        /** 是否启用音视频转写（默认开启；关闭后媒体文件不触发识别） */
        private Boolean enabled = true;
        /** Vosk 中文模型目录（绝对路径或相对工作目录），如 models/vosk/vosk-model-small-cn-0.22 */
        private String modelPath = "models/vosk/vosk-model-small-cn-0.22";
    }

    /** 配额（限流）参数 */
    @Data
    public static class Quota {
        /** 每用户每日对话次数上限（0 = 不限制） */
        private Integer dailyChatLimit = 0;
    }

    /**
     * 联网搜索（自建 SearXNG）。默认关闭，前端开关主动打开后才走网络。
     * 引擎轮询：每次请求只打 engines 列表中的一个引擎，AtomicInteger 轮换，
     * 避免高频请求单一引擎触发上游封 IP；某引擎失败时自动降级到下一个。
     */
    @Data
    public static class WebSearch {
        /** 是否启用联网搜索总开关（默认关闭） */
        private Boolean enabled = false;
        /** SearXNG 服务地址 */
        private String baseUrl = "http://127.0.0.1:18080";
        /** 连接超时（秒） */
        private Integer connectTimeout = 3;
        /** 读取超时（秒）：上游引擎较慢，放宽但设上限 */
        private Integer readTimeout = 8;
        /** 单次请求返回的网页条数 */
        private Integer maxResults = 5;
        /**
         * 参与轮询的引擎名（对应 SearXNG settings.yml 中的 name，按此次本机实测可用排序）。
         * 每次请求只带一个引擎，按顺序轮换；某项实测无结果时会被自动摘除（见 Provider 的动态熔断）。
         */
        private List<String> engines = new ArrayList<>();
        /** 连续失败达到该次数后熔断该引擎（秒级冷却），冷却后自动恢复重试 */
        private Integer failureThreshold = 2;
        /** 引擎熔断冷却时长（秒） */
        private Integer cooldownSeconds = 120;
        /** 联网搜索审计（默认开启，URL 默认脱敏） */
        private Audit audit = new Audit();
    }

    /** 联网搜索审计配置：写入 log_ai_web_search / log_ai_web_search_attempt */
    @Data
    public static class Audit {
        /** 是否记录联网检索审计 */
        private Boolean enabled = true;
        /** 是否脱敏 URL（去 query/fragment），默认 true；排障可临时关掉 */
        private Boolean maskUrlQuery = true;
    }
}
