package com.xuanchen.ai.config.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.xuanchen.ai.config.AiChatModelRegistry;
import com.xuanchen.ai.config.AiProperties;
import com.xuanchen.ai.config.entity.AiConfig;
import com.xuanchen.ai.config.mapper.AiConfigMapper;
import com.xuanchen.ai.config.service.IAiConfigService;
import com.xuanchen.common.utils.JsonUtils;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 运行时配置实现。
 * <p>DB 只存「被页面改过的键」：未存的键继续读 yml，因此直接改 yml 仍生效；
 * 页面保存的键优先。启动时把覆盖应用到 AiProperties（所有消费点共享同一对象），
 * 并重建模型注册表 —— 这样无需改动检索/解析/联网各消费点的代码即可热生效。</p>
 *
 * @author XuanChen
 * @date 2026-11-22
 */
@Service
@RequiredArgsConstructor
public class AiConfigServiceImpl extends ServiceImpl<AiConfigMapper, AiConfig> implements IAiConfigService {

    public static final String KEY_MODELS = "models";
    public static final String KEY_RAG_MAX_RESULTS = "rag.maxResults";
    public static final String KEY_RAG_MIN_SCORE = "rag.minScore";
    public static final String KEY_RAG_CHUNK_SIZE = "rag.chunkSize";
    public static final String KEY_RAG_CHUNK_OVERLAP = "rag.chunkOverlap";
    public static final String KEY_WEB_ENABLED = "webSearch.enabled";
    public static final String KEY_WEB_ENGINES = "webSearch.engines";
    public static final String KEY_GATE_ENABLED = "gate.enabled";
    public static final String KEY_GATE_MIN_COVERAGE = "gate.minCoverage";
    public static final String KEY_GATE_SORT_WEIGHT = "gate.sortWeight";

    private final AiProperties props;
    private final AiChatModelRegistry registry;

    /** yml 原始快照：reset 时恢复（@PostConstruct 时 props 仍是纯 yml 值） */
    private List<AiProperties.ModelDef> ymlModels;
    private Integer ymlMaxResults;
    private Double ymlMinScore;
    private Integer ymlChunkSize;
    private Integer ymlChunkOverlap;
    private Boolean ymlWebEnabled;
    private List<String> ymlEngines;
    private Boolean ymlGateEnabled;
    private Double ymlGateMinCoverage;
    private Double ymlGateSortWeight;

    @PostConstruct
    @Override
    public void applyOnStartup() {
        snapshotYml();
        apply(readOverrides());
    }

    private void snapshotYml() {
        ymlModels = copyModels(props.getModels());
        ymlMaxResults = props.getRag().getMaxResults();
        ymlMinScore = props.getRag().getMinScore();
        ymlChunkSize = props.getRag().getChunkSize();
        ymlChunkOverlap = props.getRag().getChunkOverlap();
        ymlWebEnabled = props.getWebSearch().getEnabled();
        ymlEngines = props.getWebSearch().getEngines() == null
                ? new ArrayList<>() : new ArrayList<>(props.getWebSearch().getEngines());
        AiProperties.LexicalGate lg = props.getLexicalGate();
        ymlGateEnabled = lg.getEnabled();
        ymlGateMinCoverage = lg.getMinCoverage();
        ymlGateSortWeight = lg.getSortWeight();
    }

    @Override
    public Map<String, Object> getConfig() {
        Map<String, String> overrides = readOverrides();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("models", props.getModels() == null ? List.of() : props.getModels());

        AiProperties.Rag rag = props.getRag();
        Map<String, Object> ragMap = new LinkedHashMap<>();
        ragMap.put("maxResults", rag.getMaxResults());
        ragMap.put("minScore", rag.getMinScore());
        ragMap.put("chunkSize", rag.getChunkSize());
        ragMap.put("chunkOverlap", rag.getChunkOverlap());
        out.put("rag", ragMap);

        AiProperties.WebSearch web = props.getWebSearch();
        Map<String, Object> webMap = new LinkedHashMap<>();
        webMap.put("enabled", Boolean.TRUE.equals(web.getEnabled()));
        webMap.put("engines", web.getEngines() == null ? List.of() : web.getEngines());
        out.put("webSearch", webMap);

        AiProperties.LexicalGate lg = props.getLexicalGate();
        Map<String, Object> gateMap = new LinkedHashMap<>();
        gateMap.put("enabled", Boolean.TRUE.equals(lg.getEnabled()));
        gateMap.put("minCoverage", lg.getMinCoverage());
        gateMap.put("sortWeight", lg.getSortWeight());
        out.put("gate", gateMap);

        Map<String, String> sources = new LinkedHashMap<>();
        for (String key : List.of(KEY_MODELS, KEY_RAG_MAX_RESULTS, KEY_RAG_MIN_SCORE,
                KEY_RAG_CHUNK_SIZE, KEY_RAG_CHUNK_OVERLAP, KEY_WEB_ENABLED, KEY_WEB_ENGINES,
                KEY_GATE_ENABLED, KEY_GATE_MIN_COVERAGE, KEY_GATE_SORT_WEIGHT)) {
            sources.put(key, overrides.containsKey(key) ? "db" : "yml");
        }
        out.put("sources", sources);
        return out;
    }

    @Override
    public void saveConfig(Map<String, Object> body, String userName) {
        if (body == null) {
            throw new IllegalArgumentException("配置内容不能为空");
        }
        Map<String, String> overrides = new LinkedHashMap<>();

        // 模型清单：非空，每项 id/model 必填；存 JSON 数组字符串
        Object models = body.get("models");
        if (!(models instanceof List<?> list) || list.isEmpty()) {
            throw new IllegalArgumentException("模型清单至少保留 1 项");
        }
        for (Object item : list) {
            if (!(item instanceof Map<?, ?> m)) {
                throw new IllegalArgumentException("模型清单格式错误");
            }
            if (str(m.get("id")).isEmpty() || str(m.get("model")).isEmpty()) {
                throw new IllegalArgumentException("模型清单的标识与 Ollama 模型名均不能为空");
            }
        }
        overrides.put(KEY_MODELS, JsonUtils.toJson(models));

        Object ragRaw = body.get("rag");
        if (!(ragRaw instanceof Map<?, ?> rag)) {
            throw new IllegalArgumentException("检索参数不能为空");
        }
        int maxResults = intOf(rag.get("maxResults"), -1);
        double minScore = doubleOf(rag.get("minScore"), -1d);
        int chunkSize = intOf(rag.get("chunkSize"), -1);
        int chunkOverlap = intOf(rag.get("chunkOverlap"), -1);
        if (maxResults < 1 || maxResults > 50) {
            throw new IllegalArgumentException("召回数量须为 1~50");
        }
        if (minScore < 0d || minScore > 1d) {
            throw new IllegalArgumentException("相似度阈值须为 0~1");
        }
        if (chunkSize < 100 || chunkSize > 8000) {
            throw new IllegalArgumentException("分块大小须为 100~8000 字符");
        }
        if (chunkOverlap < 0 || chunkOverlap >= chunkSize) {
            throw new IllegalArgumentException("分块重叠须 ≥0 且小于分块大小");
        }
        overrides.put(KEY_RAG_MAX_RESULTS, String.valueOf(maxResults));
        overrides.put(KEY_RAG_MIN_SCORE, String.valueOf(minScore));
        overrides.put(KEY_RAG_CHUNK_SIZE, String.valueOf(chunkSize));
        overrides.put(KEY_RAG_CHUNK_OVERLAP, String.valueOf(chunkOverlap));

        Object webRaw = body.get("webSearch");
        if (!(webRaw instanceof Map<?, ?> web)) {
            throw new IllegalArgumentException("联网搜索参数不能为空");
        }
        boolean enabled = web.get("enabled") instanceof Boolean b ? b
                : Boolean.parseBoolean(str(web.get("enabled")));
        List<String> engines = enginesOf(web.get("engines"));
        if (enabled && engines.isEmpty()) {
            throw new IllegalArgumentException("启用联网搜索时至少配置 1 个搜索引擎");
        }
        overrides.put(KEY_WEB_ENABLED, String.valueOf(enabled));
        overrides.put(KEY_WEB_ENGINES, String.join(",", engines));

        Object gateRaw = body.get("gate");
        if (!(gateRaw instanceof Map<?, ?> gate)) {
            throw new IllegalArgumentException("检索门禁参数不能为空");
        }
        boolean gateEnabled = gate.get("enabled") instanceof Boolean gb ? gb
                : Boolean.parseBoolean(str(gate.get("enabled")));
        double minCoverage = doubleOf(gate.get("minCoverage"), 0.10d);
        double sortWeight = doubleOf(gate.get("sortWeight"), 0.20d);
        if (minCoverage < 0d || minCoverage > 1d) {
            throw new IllegalArgumentException("覆盖率阈值须为 0~1");
        }
        if (sortWeight < 0d || sortWeight > 1d) {
            throw new IllegalArgumentException("精排权重须为 0~1");
        }
        overrides.put(KEY_GATE_ENABLED, String.valueOf(gateEnabled));
        overrides.put(KEY_GATE_MIN_COVERAGE, String.valueOf(minCoverage));
        overrides.put(KEY_GATE_SORT_WEIGHT, String.valueOf(sortWeight));

        overrides.forEach((key, value) -> put(key, value, userName));
        apply(overrides);
    }

    @Override
    public void resetConfig(String userName) {
        baseMapper.delete(null);
        props.setModels(copyModels(ymlModels));
        props.getRag().setMaxResults(ymlMaxResults);
        props.getRag().setMinScore(ymlMinScore);
        props.getRag().setChunkSize(ymlChunkSize);
        props.getRag().setChunkOverlap(ymlChunkOverlap);
        props.getWebSearch().setEnabled(ymlWebEnabled);
        props.getWebSearch().setEngines(ymlEngines == null ? new ArrayList<>() : new ArrayList<>(ymlEngines));
        AiProperties.LexicalGate lg = props.getLexicalGate();
        lg.setEnabled(ymlGateEnabled);
        lg.setMinCoverage(ymlGateMinCoverage);
        lg.setSortWeight(ymlGateSortWeight);
        registry.reload(props);
    }

    private void put(String key, String value, String userName) {
        AiConfig row = new AiConfig();
        row.setConfigKey(key);
        row.setConfigValue(value);
        row.setUpdateBy(userName);
        row.setUpdateTime(LocalDateTime.now());
        saveOrUpdate(row);
    }

    private Map<String, String> readOverrides() {
        Map<String, String> out = new HashMap<>();
        for (AiConfig row : list(Wrappers.<AiConfig>lambdaQuery().isNotNull(AiConfig::getConfigValue))) {
            out.put(row.getConfigKey(), row.getConfigValue());
        }
        return out;
    }

    /** 把 DB 覆盖应用到共享的 AiProperties，再重建模型实例 */
    private void apply(Map<String, String> ov) {
        String modelsJson = ov.get(KEY_MODELS);
        if (modelsJson != null && !modelsJson.isBlank()) {
            AiProperties.ModelDef[] defs = JsonUtils.fromJson(modelsJson, AiProperties.ModelDef[].class);
            if (defs != null && defs.length > 0) {
                props.setModels(new ArrayList<>(Arrays.asList(defs)));
            }
        }
        Integer maxResults = intOf(ov.get(KEY_RAG_MAX_RESULTS), -1);
        if (maxResults >= 1 && maxResults <= 50) {
            props.getRag().setMaxResults(maxResults);
        }
        Double minScore = doubleOf(ov.get(KEY_RAG_MIN_SCORE), -1d);
        if (minScore >= 0d && minScore <= 1d) {
            props.getRag().setMinScore(minScore);
        }
        Integer chunkSize = intOf(ov.get(KEY_RAG_CHUNK_SIZE), -1);
        if (chunkSize >= 100 && chunkSize <= 8000) {
            props.getRag().setChunkSize(chunkSize);
        }
        Integer overlap = intOf(ov.get(KEY_RAG_CHUNK_OVERLAP), -1);
        if (overlap >= 0 && chunkSize != null && overlap < chunkSize) {
            props.getRag().setChunkOverlap(overlap);
        }
        String enabled = ov.get(KEY_WEB_ENABLED);
        if (enabled != null) {
            props.getWebSearch().setEnabled(Boolean.parseBoolean(enabled));
        }
        String engines = ov.get(KEY_WEB_ENGINES);
        if (engines != null) {
            props.getWebSearch().setEngines(enginesOf(engines));
        }
        String gateEnabled = ov.get(KEY_GATE_ENABLED);
        if (gateEnabled != null) {
            props.getLexicalGate().setEnabled(Boolean.parseBoolean(gateEnabled));
        }
        Double gateMin = doubleOf(ov.get(KEY_GATE_MIN_COVERAGE), -1d);
        if (gateMin >= 0d && gateMin <= 1d) {
            props.getLexicalGate().setMinCoverage(gateMin);
        }
        Double gateWeight = doubleOf(ov.get(KEY_GATE_SORT_WEIGHT), -1d);
        if (gateWeight >= 0d && gateWeight <= 1d) {
            props.getLexicalGate().setSortWeight(gateWeight);
        }
        registry.reload(props);
    }

    private List<AiProperties.ModelDef> copyModels(List<AiProperties.ModelDef> src) {
        return src == null ? new ArrayList<>() : new ArrayList<>(src);
    }

    private List<String> enginesOf(Object raw) {
        List<String> out = new ArrayList<>();
        if (raw instanceof List<?> list) {
            for (Object o : list) {
                String s = str(o);
                if (!s.isEmpty() && out.size() < 20) {
                    out.add(s);
                }
            }
        } else if (raw instanceof String s) {
            for (String part : s.split(",")) {
                String v = part.trim();
                if (!v.isEmpty() && out.size() < 20) {
                    out.add(v);
                }
            }
        }
        return out;
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o).trim();
    }

    private static int intOf(Object o, int fallback) {
        if (o instanceof Number n) {
            return n.intValue();
        }
        try {
            return str(o).isEmpty() ? fallback : Integer.parseInt(str(o));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static double doubleOf(Object o, double fallback) {
        if (o instanceof Number n) {
            return n.doubleValue();
        }
        try {
            return str(o).isEmpty() ? fallback : Double.parseDouble(str(o));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
