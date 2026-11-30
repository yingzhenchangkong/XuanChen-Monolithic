package com.xuanchen.api.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.xuanchen.common.cache.CacheSupport;
import com.xuanchen.common.datasource.DatasourceConnectionFactory;
import com.xuanchen.common.datasource.DatasourceProvider;
import com.xuanchen.common.datasource.QueryLimits;
import com.xuanchen.common.datasource.QueryRunner;
import com.xuanchen.common.entity.DatasourceInfo;
import com.xuanchen.common.utils.JsonUtils;
import com.xuanchen.common.utils.RedisUtil;
import com.xuanchen.common.utils.SqlGuard;
import com.xuanchen.common.db.DbDialect;
import com.xuanchen.common.db.DbDialects;
import com.xuanchen.common.db.DbVendor;
import com.xuanchen.api.engine.StepDef;
import com.xuanchen.api.engine.TemplateEval;
import com.xuanchen.api.entity.Api;
import com.xuanchen.api.entity.ApiData;
import com.xuanchen.api.entity.LogApi;
import com.xuanchen.api.mapper.ApiDataMapper;
import com.xuanchen.api.mapper.LogApiMapper;
import com.xuanchen.api.mapper.ApiMapper;
import com.xuanchen.api.service.IApiInvokeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;
import com.fasterxml.jackson.core.type.TypeReference;

import com.xuanchen.common.server.WebSocketServer;

import org.springframework.util.DigestUtils;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Set;
import java.net.URI;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 服务实现-->数据接口服务-执行引擎（分发器）
 * 设计要点：
 * - 无脚本引擎，四类声明式步骤（sql/http/map/save），配置即能力；
 * - sql 步骤强制只读 SELECT + 原生 JDBC PreparedStatement（命名参数 :param → ?）；
 * - 路由缓存：Redis api:route:{code} 存已发布接口 JSON，变更时失效；
 * - 每次执行落 log_api（成功/失败、耗时）。
 *
 * @author XuanChen
 * @date 2026-10-25
 */
@Slf4j
@Service
public class ApiInvokeServiceImpl implements IApiInvokeService {

    public static final String ROUTE_KEY_PREFIX = "api:route:";
    /** 结果缓存键前缀：api:result:{code}:{paramsMd5}（TTL 按接口配置） */
    public static final String RESULT_KEY_PREFIX = IApiInvokeService.RESULT_KEY_PREFIX;
    /** 触发方式：手动调用/定时采集/测试运行 */
    public static final int TRIGGER_MANUAL = 1;
    public static final int TRIGGER_SCHEDULE = 2;
    public static final int TRIGGER_TEST = 3;

    private static final long HTTP_CONNECT_TIMEOUT_MS = 5000;
    private static final long HTTP_READ_TIMEOUT_MS = 15000;

    /** 已发布接口路由缓存 TTL（秒），原来是永久驻留 */
    @Value("${xuanchen.cache.api-route-ttl-seconds:3600}")
    private long routeTtlSeconds = 3600;
    /** 不存在 / 未发布接口的负缓存 TTL（秒） */
    @Value("${xuanchen.cache.api-route-negative-ttl-seconds:300}")
    private long routeNegativeTtlSeconds = 300;

    @Autowired
    private ApiMapper apiMapper;
    @Autowired
    private ApiDataMapper dataMapper;
    @Autowired
    private LogApiMapper logApiMapper;
    @Autowired
    private RedisUtil redisUtil;
    @Autowired
    private DataSource dataSource;
    @Autowired
    private DatasourceProvider datasourceProvider;
    @Autowired
    private DatasourceConnectionFactory connectionFactory;
    @Autowired
    private QueryLimits queryLimits;

    private final RestTemplate restTemplate;

    public ApiInvokeServiceImpl() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) HTTP_CONNECT_TIMEOUT_MS);
        factory.setReadTimeout((int) HTTP_READ_TIMEOUT_MS);
        this.restTemplate = new RestTemplate(factory);
    }

    @Override
    public Api getPublishedByCode(String apiCode) {
        String cacheKey = ROUTE_KEY_PREFIX + apiCode;
        // 先查 Redis 路由缓存（含负缓存）；Redis 异常一律降级回源，不让接口调用 500
        try {
            Object cached = redisUtil.get(cacheKey);
            if (cached instanceof String json && !json.isBlank()) {
                return CacheSupport.NULL_MARK.equals(json) ? null : JsonUtils.fromJson(json, Api.class);
            }
        } catch (Exception e) {
            log.warn("[API] 路由缓存读取失败 apiCode={}，降级回源", apiCode, e);
        }
        //回源（@TableLogic 自动过滤已删）
        Api api = apiMapper.selectOne(new QueryWrapper<Api>().eq("api_code", apiCode));
        boolean published = api != null && api.getStatus() != null && api.getStatus() == 1;
        try {
            // 补 TTL（原来 set 两参重载 = 永久缓存）+ 未发布/不存在接口负缓存
            redisUtil.set(cacheKey, published ? JsonUtils.toJson(api) : CacheSupport.NULL_MARK,
                    published ? routeTtlSeconds : routeNegativeTtlSeconds);
        } catch (Exception e) {
            log.warn("[API] 路由缓存写入失败 apiCode={}", apiCode, e);
        }
        return published ? api : null;
    }

    /**
     * 路由缓存失效（配置变更/停用/删除时调用）
     */
    @Override
    public void evictRouteCache(String apiCode) {
        try {
            redisUtil.del(ROUTE_KEY_PREFIX + apiCode);
        } catch (Exception e) {
            log.warn("[API] 路由缓存清除失败 apiCode={}", apiCode, e);
        }
    }

    /**
     * 结果缓存失效（配置变更/发布/停用/删除时调用）
     */
    @Override
    public void evictResultCache(String apiCode) {
        try {
            Set<String> keys = redisUtil.scanKeys(RESULT_KEY_PREFIX + apiCode + ":*");
            if (keys != null && !keys.isEmpty()) {
                redisUtil.del(keys.toArray(new String[0]));
            }
        } catch (Exception e) {
            log.warn("[API] 结果缓存清除失败 apiCode={}", apiCode, e);
        }
    }

    /**
     * 失败告警：按接口配置的告警用户（逗号分隔登录名）逐个 WebSocket 推送。
     * 测试运行不推送；推送失败只记日志，不影响调用结果本身。
     */
    private void pushAlert(Api api, String error, int triggerType) {
        if (triggerType == TRIGGER_TEST) {
            return;
        }
        String users = api.getAlertUsers();
        if (users == null || users.isBlank()) {
            return;
        }
        String title = "接口调用失败：" + (api.getApiName() == null ? "" : api.getApiName())
                + "（" + api.getApiCode() + "）";
        for (String user : users.split(",")) {
            String name = user.trim();
            if (name.isEmpty()) {
                continue;
            }
            try {
                Map<String, Object> message = new HashMap<>();
                message.put("type", "apiAlert");
                message.put("userName", name);
                message.put("title", title);
                message.put("error", error);
                WebSocketServer.sendMessage(name, JsonUtils.toJson(message));
            } catch (Exception e) {
                log.warn("[API-ALERT] 告警推送失败 user={} code={}", name, api.getApiCode(), e);
            }
        }
    }

    @Override
    public Map<String, Object> execute(Api api, Map<String, Object> params, int triggerType, boolean collect, String appKey) {
        return doExecute(api, params, triggerType, collect, appKey, 0);
    }

    /**
     * 执行主体。subflowDepth 为子流程嵌套深度（随调用链显式传参，而非存入上下文——
     * 子调用会新建独立上下文，存上下文会导致深度计数丢失、防环失效）
     */
    private Map<String, Object> doExecute(Api api, Map<String, Object> params, int triggerType,
                                          boolean collect, String appKey, int subflowDepth) {
        long start = System.currentTimeMillis();
        boolean success = true;
        String error = null;
        Object result = null;
        //结果缓存：仅对外分发（手动调用）路径生效；测试运行/定时采集/审批直调不缓存
        boolean cacheable = triggerType == TRIGGER_MANUAL
                && api.getCacheTtl() != null && api.getCacheTtl() > 0;
        String resultKey = null;
        if (cacheable) {
            resultKey = RESULT_KEY_PREFIX + api.getApiCode() + ":"
                    + DigestUtils.md5DigestAsHex(JsonUtils.toJson(params == null ? Map.of() : params)
                            .getBytes(StandardCharsets.UTF_8));
            try {
                Object cached = redisUtil.get(resultKey);
                if (cached instanceof String json && !json.isBlank()) {
                    log.info("[API-EXEC] code={} 命中结果缓存", api.getApiCode());
                    // 记录真实缓存查询耗时，避免固定 0 拉低平均耗时统计
                    writeLog(api.getApiCode(), appKey, triggerType, true, System.currentTimeMillis() - start, null);
                    Map<String, Object> cachedOut = JsonUtils.parseToMap(json);
                    cachedOut.put("cached", true);
                    return cachedOut;
                }
            } catch (Exception e) {
                log.warn("[API-EXEC] 结果缓存读取失败 code={}", api.getApiCode(), e);
            }
        }
        try {
            List<StepDef> steps = IApiInvokeService.parseSteps(api.getSteps());
            log.info("[API-EXEC] code={} steps={}", api.getApiCode(), steps.size());
            Map<String, Object> context = new HashMap<>();
            context.put("params", params == null ? Map.of() : params);
            context.put(SUBFLOW_DEPTH_KEY, subflowDepth);
            for (StepDef step : steps) {
                long stepStart = System.currentTimeMillis();
                Object out = execStep(step, context, api);
                long stepCost = System.currentTimeMillis() - stepStart;
                context.put(step.getName(), out);
                // save / collect / map 步骤属于副作用（落库/字段重组），不覆盖最终返回值；
                // sql / http 步骤是生产数据的源头，后者会覆盖前者
                if (!"save".equals(step.getType()) && !"collect".equals(step.getType())) {
                    result = out;
                }
                log.info("[API-EXEC] step={}({}) cost={}ms outType={} outPreview={}",
                        step.getName(), step.getType(), stepCost,
                        out == null ? "null" : out.getClass().getSimpleName(),
                        preview(out));
            }
            log.info("[API-EXEC] code={} finalResultType={}", api.getApiCode(),
                    result == null ? "null" : result.getClass().getSimpleName());
            //响应契约：schema 硬校验 + 敏感字段脱敏（校验针对原始返回，脱敏后才归档/缓存/响应）
            result = applyContract(api, result);
            if (collect && result != null) {
                saveCollect(api.getApiCode(), result);
            }
        } catch (Exception e) {
            success = false;
            error = truncate(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
            log.error("[API-EXEC] 接口执行失败 code={}", api.getApiCode(), e);
        }
        long cost = System.currentTimeMillis() - start;
        writeLog(api.getApiCode(), appKey, triggerType, success, cost, error);
        if (!success) {
            pushAlert(api, error, triggerType);
            throw new IllegalStateException(error);
        }
        Map<String, Object> out = new HashMap<>();
        out.put("data", result);
        out.put("costMs", cost);
        if (cacheable && resultKey != null) {
            try {
                redisUtil.set(resultKey, JsonUtils.toJson(out), api.getCacheTtl());
            } catch (Exception e) {
                log.warn("[API-EXEC] 结果缓存写入失败 code={}", api.getApiCode(), e);
            }
        }
        return out;
    }

    // ---------------- 步骤执行 ----------------

    private Object execStep(StepDef step, Map<String, Object> context, Api api) {
        Map<String, Object> config = step.getConfig();
        return switch (step.getType()) {
            case "sql" -> execSql(step, config, context);
            case "http" -> execHttp(step, config, context);
            case "map" -> execMap(step, config, context);
            case "save" -> execSave(step, config, context, api);
            case "collect" -> execCollect(step, config, context);
            case "switch" -> execSwitch(step, config, context, api);
            case "invoke" -> execInvoke(step, config, context);
            default -> throw new IllegalArgumentException("不支持的步骤类型：" + step.getType());
        };
    }

    /**
     * 子流程嵌套深度上限（防环：A 调 B、B 调 A 会在第 4 层被拒绝）
     */
    private static final int SUBFLOW_MAX_DEPTH = 3;
    private static final String SUBFLOW_DEPTH_KEY = "__subflowDepth";

    /**
     * invoke 步骤：子流程编排。调用另一个已发布接口，取其 data 作为本步骤输出；
     * 入参经模板求值（{{路径}} 引用当前上下文）；目标接口按子流程触发方式记日志；
     * 目标失败整体失败；嵌套深度上限 3 层。
     */
    private Object execInvoke(StepDef step, Map<String, Object> config, Map<String, Object> context) {
        String apiCode = String.valueOf(config.get("apiCode")).trim();
        if (!apiCode.matches("[a-zA-Z][a-zA-Z0-9_-]{1,63}")) {
            throw new IllegalArgumentException("invoke 步骤 [" + step.getName() + "] apiCode 不合法：" + apiCode);
        }
        int depth = context.get(SUBFLOW_DEPTH_KEY) instanceof Integer d ? d : 0;
        if (depth >= SUBFLOW_MAX_DEPTH) {
            throw new IllegalArgumentException("invoke 步骤 [" + step.getName()
                    + "] 子流程嵌套超过上限（" + SUBFLOW_MAX_DEPTH + " 层），疑似循环调用：" + apiCode);
        }
        Api sub = getPublishedByCode(apiCode);
        if (sub == null) {
            throw new IllegalArgumentException("invoke 步骤 [" + step.getName()
                    + "] 目标接口不存在或未发布：" + apiCode);
        }
        Map<String, Object> params = new HashMap<>();
        if (config.get("params") instanceof Map<?, ?> pm) {
            for (Map.Entry<?, ?> e : pm.entrySet()) {
                params.put(String.valueOf(e.getKey()),
                        coerceScalar(TemplateEval.evalDeep(e.getValue(), context)));
            }
        }
        log.info("[API-EXEC] invoke [{}] -> {} depth={}", step.getName(), apiCode, depth + 1);
        Map<String, Object> out = doExecute(sub, params, TRIGGER_SUBFLOW, false, null, depth + 1);
        return out == null ? null : out.get("data");
    }

    /**
     * switch 步骤：等值路由。expr 求值转字符串与 when 比较（空/求值失败视为 default）；
     * 命中分支的子步骤顺序执行，与主链同口径输出（save/collect 只产生副作用不覆盖，
     * 其余步骤后者覆盖前者）；未命中且无 default/else 时输出 null 不报错。
     */
    private Object execSwitch(StepDef step, Map<String, Object> config, Map<String, Object> context, Api api) {
        String exprVal;
        try {
            Object v = TemplateEval.evalDeep(config.get("expr"), context);
            exprVal = v == null ? "" : String.valueOf(v).trim();
        } catch (Exception e) {
            log.warn("[API-EXEC] switch [{}] expr 求值失败，按 default 路由", step.getName());
            exprVal = "";
        }
        if (exprVal.isEmpty()) {
            exprVal = "default";
        }
        List<?> cases = config.get("cases") instanceof List<?> l ? l : List.of();
        for (Object c : cases) {
            if (!(c instanceof Map<?, ?> cm)) {
                continue;
            }
            String when = String.valueOf(cm.get("when")).trim();
            if (!when.equals(exprVal) && !"default".equals(when)) {
                continue;
            }
            log.info("[API-EXEC] switch [{}] expr={} 命中分支 {}", step.getName(), exprVal, when);
            return execSubSteps(step, cm.get("steps"), context, api);
        }
        log.info("[API-EXEC] switch [{}] expr={} 未命中任何分支", step.getName(), exprVal);
        return execSubSteps(step, config.get("else"), context, api);
    }

    /**
     * switch 分支子步骤顺序执行（输出口径与主链一致，子步骤输出同样写入上下文）
     */
    private Object execSubSteps(StepDef parent, Object stepsObj, Map<String, Object> context, Api api) {
        if (!(stepsObj instanceof List<?> list) || list.isEmpty()) {
            return null;
        }
        Object out = null;
        for (Object s : list) {
            StepDef sub = toStepDef(s);
            long stepStart = System.currentTimeMillis();
            Object r = execStep(sub, context, api);
            long stepCost = System.currentTimeMillis() - stepStart;
            context.put(sub.getName(), r);
            if (!"save".equals(sub.getType()) && !"collect".equals(sub.getType())) {
                out = r;
            }
            log.info("[API-EXEC] {}.step={}({}) cost={}ms outPreview={}",
                    parent.getName(), sub.getName(), sub.getType(), stepCost, preview(r));
        }
        return out;
    }

    /**
     * Map → StepDef（子步骤运行期还原）
     */
    @SuppressWarnings("unchecked")
    private static StepDef toStepDef(Object o) {
        if (!(o instanceof Map<?, ?> m)) {
            throw new IllegalArgumentException("子步骤须为对象！");
        }
        StepDef def = new StepDef();
        def.setType((String) m.get("type"));
        def.setName((String) m.get("name"));
        def.setConfig((Map<String, Object>) m.get("config"));
        return def;
    }

    /**
     * sql 步骤：仅允许 SELECT，参数走 PreparedStatement 绑定，取数统一委托 QueryRunner。
     * 支持 :param 与 #{param} 两种占位符；数据源：config.datasource 为 null/"main" → 主库，
     * 其他值 → sys_datasource 表的外部数据源 id。
     */
    private Object execSql(StepDef step, Map<String, Object> config, Map<String, Object> context) {
        String sql = String.valueOf(config.get("sql")).trim();
        Object[] extracted = SqlGuard.extractParams(sql);
        String finalSql = SqlGuard.validateSelect((String) extracted[0], queryLimits.getMaxRows());
        String[] paramNames = (String[]) extracted[1];

        // 解析命名参数映射（用户配置的 params Map，value 支持 {{xxx}} 模板）
        Map<String, Object> namedParams = new HashMap<>();
        Object rawParams = config.get("params");
        if (rawParams instanceof Map<?, ?> params) {
            for (Map.Entry<?, ?> e : params.entrySet()) {
                Object val = coerceScalar(TemplateEval.evalDeep(e.getValue(), context));
                namedParams.put(String.valueOf(e.getKey()), val);
            }
        }
        List<Object> orderedParams = new ArrayList<>();
        for (String name : paramNames) {
            if (!namedParams.containsKey(name)) {
                throw new IllegalArgumentException("sql 步骤 [" + step.getName() + "] 缺少命名参数 :" + name);
            }
            orderedParams.add(namedParams.get(name));
        }

        Object dsField = config.get("datasource");
        String dsId = dsField == null ? null : String.valueOf(dsField);
        boolean isMain = dsId == null || dsId.isBlank() || "main".equalsIgnoreCase(dsId);

        log.info("[API-EXEC] sql step={} datasource={} finalSql={} params={}",
                step.getName(), isMain ? "main" : dsId, finalSql, orderedParams);

        try (Connection conn = resolveConnection(dsId, isMain)) {
            QueryRunner.QueryResult result = QueryRunner.run(conn, finalSql, orderedParams,
                    queryLimits.getMaxRows(), queryLimits.getTimeoutSeconds());
            log.info("[API-EXEC] sql rows={}", result.rows().size());
            return result.rows();
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("sql 步骤 [" + step.getName() + "] 执行失败：" + e.getMessage(), e);
        }
    }

    /**
     * 按数据源配置获取 JDBC 连接。
     */
    private Connection resolveConnection(String dsId, boolean isMain) throws Exception {
        if (isMain) {
            return dataSource.getConnection();
        }
        DatasourceInfo ds = datasourceProvider.get(dsId);
        log.info("[API-EXEC] sql step using external datasource={}({})", ds.getDsName(), ds.getJdbcUrl());
        return connectionFactory.getConnection(ds.getId(), ds);
    }

    /** 日志预览：Map/List 取首元素摘要 */
    private String preview(Object out) {
        if (out == null) return "null";
        if (out instanceof List<?> list) {
            if (list.isEmpty()) return "[]";
            String first = JsonUtils.toJson(list.get(0));
            return "[" + list.size() + "] first=" + (first.length() > 200 ? first.substring(0, 200) + "..." : first);
        }
        String s = JsonUtils.toJson(out);
        return s.length() > 200 ? s.substring(0, 200) + "..." : s;
    }

    /**
     * 标量纠偏：URL/表单入参恒为字符串，而 LIMIT/数值比较列需要数字——
     * 纯整数字符串转 Long，纯小数转 Double，其余保持原样
     */
    private static Object coerceScalar(Object v) {
        if (v instanceof String s) {
            String t = s.trim();
            if (t.matches("-?\\d{1,18}")) {
                try {
                    return Long.valueOf(t);
                } catch (NumberFormatException ignore) {
                    //超出 Long 范围则按字符串处理
                }
            }
            if (t.matches("-?\\d+\\.\\d+")) {
                try {
                    return Double.valueOf(t);
                } catch (NumberFormatException ignore) {
                    //忽略
                }
            }
        }
        return v;
    }

    /**
     * http 步骤：从第三方 API 拉取数据（GET query / POST JSON）
     */
    private Object execHttp(StepDef step, Map<String, Object> config, Map<String, Object> context) {
        String url = String.valueOf(TemplateEval.evalDeep(config.get("url"), context));
        String method = String.valueOf(config.get("method")).trim().toUpperCase();
        HttpHeaders headers = new HttpHeaders();
        Object rawHeaders = config.get("headers");
        if (rawHeaders instanceof Map<?, ?> headerMap) {
            for (Map.Entry<?, ?> e : headerMap.entrySet()) {
                headers.set(String.valueOf(e.getKey()), String.valueOf(TemplateEval.evalDeep(e.getValue(), context)));
            }
        }
        Object resultBody;
        if ("POST".equals(method)) {
            Object body = TemplateEval.evalDeep(config.get("body"), context);
            if (headers.getContentType() == null) {
                headers.set(HttpHeaders.CONTENT_TYPE, "application/json");
            }
            resultBody = exchange(url, HttpMethod.POST, new HttpEntity<>(body, headers));
        } else if ("GET".equals(method)) {
            UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(url);
            Object rawParams = config.get("params");
            if (rawParams instanceof Map<?, ?> paramMap) {
                for (Map.Entry<?, ?> e : paramMap.entrySet()) {
                    builder.queryParam(String.valueOf(e.getKey()), String.valueOf(TemplateEval.evalDeep(e.getValue(), context)));
                }
            }
            URI uri = builder.build().encode().toUri();
            resultBody = exchange(uri.toString(), HttpMethod.GET, new HttpEntity<>(headers));
        } else {
            throw new IllegalArgumentException("http 步骤 [" + step.getName() + "] 仅支持 GET/POST！");
        }
        return parseResponseBody(step.getName(), (String) resultBody);
    }

    private String exchange(String url, HttpMethod method, HttpEntity<?> entity) {
        ResponseEntity<String> resp = restTemplate.exchange(url, method, entity, new ParameterizedTypeReference<>() {
        });
        return resp.getBody() == null ? "" : resp.getBody();
    }

    /**
     * 响应体解析：JSON 则转 Map/List，否则原样字符串
     */
    private Object parseResponseBody(String stepName, String body) {
        String trimmed = body.trim();
        if (trimmed.isEmpty()) {
            return Map.of();
        }
        char first = trimmed.charAt(0);
        try {
            if (first == '{' || first == '[') {
                if (first == '{') {
                    return JsonUtils.fromJson(trimmed, new TypeReference<Map<String, Object>>() {
                    });
                }
                return JsonUtils.fromJson(trimmed, new TypeReference<List<Object>>() {
                });
            }
        } catch (Exception e) {
            log.warn("http 步骤 [{}] 响应非合法 JSON，按字符串返回", stepName);
        }
        return trimmed;
    }

    /**
     * map 步骤：字段映射/重组（源为数组则逐行映射，对象则单对象映射）
     */
    @SuppressWarnings("unchecked")
    private Object execMap(StepDef step, Map<String, Object> config, Map<String, Object> context) {
        String sourceName = String.valueOf(config.get("source"));
        Object source = TemplateEval.getByPath(context, sourceName);
        boolean keepSource = Boolean.TRUE.equals(config.get("keepSource"))
                || "true".equals(String.valueOf(config.get("keepSource")));
        List<Map<String, Object>> fields = extractFields(config.get("fields"));

        if (source instanceof List<?> list) {
            List<Object> out = new ArrayList<>();
            for (Object item : list) {
                out.add(mapOne(item, keepSource, fields, step.getName()));
            }
            return out;
        }
        return mapOne(source, keepSource, fields, step.getName());
    }

    private Object mapOne(Object item, boolean keepSource, List<Map<String, Object>> fields, String stepName) {
        if (!(item instanceof Map)) {
            return item;
        }
        Map<String, Object> out = new HashMap<>();
        if (keepSource) {
            out.putAll((Map<String, Object>) item);
        }
        for (Map<String, Object> field : fields) {
            String from = String.valueOf(field.get("from"));
            String to = String.valueOf(field.get("to"));
            out.put(to, TemplateEval.getByPath(item, from));
        }
        return out;
    }

    private List<Map<String, Object>> extractFields(Object raw) {
        List<Map<String, Object>> fields = new ArrayList<>();
        if (raw instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> m) {
                    Map<String, Object> f = new HashMap<>();
                    m.forEach((k, v) -> f.put(String.valueOf(k), v));
                    fields.add(f);
                }
            }
        }
        return fields;
    }

    /**
     * save 步骤：将源结果 JSON 逐条落 api_data（数据采集归档）
     */
    private Object execSave(StepDef step, Map<String, Object> config, Map<String, Object> context, Api api) {
        String sourceName = String.valueOf(config.get("source"));
        Object source = TemplateEval.getByPath(context, sourceName);
        int saved = saveCollect(api.getApiCode(), source);
        Map<String, Object> out = new HashMap<>();
        out.put("saved", saved);
        return out;
    }

    /**
     * 采集落库：数组逐条存，非空对象整条存；空 Map / null 跳过不存
     */
    private int saveCollect(String apiCode, Object result) {
        List<Object> records = new ArrayList<>();
        if (result instanceof List<?> list) {
            records.addAll(list);
        } else if (result instanceof Map<?, ?> map && !map.isEmpty()) {
            records.add(result);
        } else if (result != null && !(result instanceof Map<?, ?>)) {
            records.add(result);
        }
        if (records.isEmpty()) {
            return 0;
        }
        LocalDateTime now = LocalDateTime.now();
        for (Object record : records) {
            ApiData row = new ApiData();
            row.setApiCode(apiCode);
            row.setData(JsonUtils.toJson(record));
            row.setCreateTime(now);
            dataMapper.insert(row);
        }
        return records.size();
    }

    /**
     * collect 步骤：库表直连写入（数据采集落目标库表）。
     * config = { source: "步骤名", datasource: "main|外部数据源id", table: "目标表",
     *            mode: "insert|upsert（默认 insert）", keys: "主键列,逗号分隔（upsert 必填）" }
     * 源须为数组/对象；列名取自首行字段并做白名单校验（防注入面收敛）；
     * upsert 按实际连接的 JDBC URL 分派方言（MySQL ON DUPLICATE / PG ON CONFLICT / DM MERGE INTO）。
     */
    @SuppressWarnings("unchecked")
    private Object execCollect(StepDef step, Map<String, Object> config, Map<String, Object> context) {
        String sourceName = String.valueOf(config.get("source"));
        Object source = TemplateEval.getByPath(context, sourceName);
        List<Map<String, Object>> rows = new ArrayList<>();
        if (source instanceof List<?> list) {
            for (Object item : list) {
                if (!(item instanceof Map)) {
                    throw new IllegalArgumentException("collect 步骤 [" + step.getName() + "] 源数组元素须为对象！");
                }
                rows.add((Map<String, Object>) item);
            }
        } else if (source instanceof Map) {
            rows.add((Map<String, Object>) source);
        } else {
            throw new IllegalArgumentException("collect 步骤 [" + step.getName() + "] 缺少可写入的源数据（须为对象或对象数组）！");
        }
        if (rows.isEmpty()) {
            log.info("[API-EXEC] collect step={} 源数据为空，跳过写入", step.getName());
            Map<String, Object> empty = new HashMap<>();
            empty.put("collected", 0);
            return empty;
        }
        String table = String.valueOf(config.get("table")).trim();
        if (!table.matches("[a-zA-Z_][a-zA-Z0-9_]{0,127}")) {
            throw new IllegalArgumentException("collect 步骤 [" + step.getName() + "] 目标表名不合法：" + table);
        }
        String mode = String.valueOf(config.getOrDefault("mode", "insert")).trim().toLowerCase();
        boolean upsert;
        if ("insert".equals(mode)) {
            upsert = false;
        } else if ("upsert".equals(mode)) {
            upsert = true;
        } else {
            throw new IllegalArgumentException("collect 步骤 [" + step.getName() + "] mode 仅支持 insert/upsert：" + mode);
        }
        List<String> keys = new ArrayList<>();
        if (upsert) {
            Object rawKeys = config.get("keys");
            if (rawKeys == null || String.valueOf(rawKeys).isBlank()) {
                throw new IllegalArgumentException("collect 步骤 [" + step.getName() + "] upsert 模式必须配置 keys！");
            }
            for (String k : String.valueOf(rawKeys).split(",")) {
                String key = k.trim();
                if (key.isEmpty()) {
                    continue;
                }
                if (!key.matches("[a-zA-Z_][a-zA-Z0-9_]{0,63}")) {
                    throw new IllegalArgumentException("collect 步骤 [" + step.getName() + "] 主键列名不合法：" + key);
                }
                keys.add(key);
            }
            if (keys.isEmpty()) {
                throw new IllegalArgumentException("collect 步骤 [" + step.getName() + "] upsert 模式必须配置 keys！");
            }
        }
        //列名白名单：取所有行的列并集（保持首行顺序，后续行新列追加），缺失列按 null 写入。
        //若只取首行列，后续行独有的键会被静默丢弃造成数据丢失。
        List<String> columns = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            for (String col : row.keySet()) {
                String c = col == null ? "" : col.trim();
                if (c.isEmpty() || columns.contains(c)) {
                    continue;
                }
                if (!c.matches("[a-zA-Z_][a-zA-Z0-9_]{0,63}")) {
                    throw new IllegalArgumentException("collect 步骤 [" + step.getName() + "] 列名不合法：" + c);
                }
                columns.add(c);
            }
        }
        if (columns.isEmpty()) {
            throw new IllegalArgumentException("collect 步骤 [" + step.getName() + "] 源数据没有任何可写入字段！");
        }
        if (upsert) {
            for (String key : keys) {
                if (!columns.contains(key)) {
                    throw new IllegalArgumentException("collect 步骤 [" + step.getName() + "] keys 中的列 [" + key + "] 不在源数据字段中！");
                }
            }
            if (columns.size() == keys.size()) {
                throw new IllegalArgumentException("collect 步骤 [" + step.getName() + "] upsert 需要至少一个非主键更新列！");
            }
        }
        String placeholders = columns.stream().map(c -> "?").collect(java.util.stream.Collectors.joining(", "));
        Object dsField = config.get("datasource");
        String dsId = dsField == null ? null : String.valueOf(dsField);
        boolean isMain = dsId == null || dsId.isBlank() || "main".equalsIgnoreCase(dsId);
        int written = 0;
        try (Connection conn = resolveConnection(dsId, isMain)) {
            // 按实际连接的 JDBC URL 判定方言：主库与外部数据源共用同一套 upsert 规则
            DbVendor vendor = DbVendor.fromJdbcUrl(conn.getMetaData().getURL());
            DbDialect dialect = DbDialects.of(vendor == null ? DbVendor.MYSQL : vendor);
            String sqlText;
            if (upsert) {
                sqlText = dialect.upsert(table, columns, keys).sql();
            } else {
                String colList = columns.stream().map(dialect::quote)
                        .collect(java.util.stream.Collectors.joining(", "));
                sqlText = "INSERT INTO " + dialect.quote(table) + " (" + colList + ") VALUES ("
                        + placeholders + ")";
            }
            try (java.sql.PreparedStatement ps = conn.prepareStatement(sqlText)) {
                int pending = 0;
                for (Map<String, Object> row : rows) {
                    for (int i = 0; i < columns.size(); i++) {
                        ps.setObject(i + 1, row.get(columns.get(i)));
                    }
                    ps.addBatch();
                    pending++;
                    if (pending >= 500) {
                        written += java.util.Arrays.stream(ps.executeBatch()).sum();
                        pending = 0;
                    }
                }
                if (pending > 0) {
                    written += java.util.Arrays.stream(ps.executeBatch()).sum();
                }
            }
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("collect 步骤 [" + step.getName() + "] 写入失败：" + e.getMessage(), e);
        }
        log.info("[API-EXEC] collect step={} table={} mode={} rows={} written={}",
                step.getName(), table, mode, rows.size(), written);
        Map<String, Object> out = new HashMap<>();
        out.put("collected", written);
        return out;
    }

    private void writeLog(String apiCode, String appKey, int triggerType, boolean success, long costMs, String error) {
        try {
            LogApi row = new LogApi();
            row.setApiCode(apiCode);
            row.setAppKey(appKey);
            row.setTriggerType(triggerType);
            row.setSuccess(success ? 1 : 0);
            row.setCostMs((int) costMs);
            row.setErrorMsg(error);
            row.setCreateTime(LocalDateTime.now());
            logApiMapper.insert(row);
        } catch (Exception e) {
            log.warn("写接口调用日志失败 code={}", apiCode, e);
        }
    }

    private String truncate(String s) {
        return s.length() > 480 ? s.substring(0, 480) : s;
    }

    // ---------------- 响应契约 ----------------

    /**
     * 应用响应契约：1) response_schema 非空时对返回结构硬校验（不符合抛错，计入调用失败）；
     * 2) mask_fields 按路径脱敏（支持点路径与数组穿透）。校验针对原始返回，
     * 脱敏后的值才会进入归档/缓存/响应，敏感原文不落任何存储。
     */
    private Object applyContract(Api api, Object result) {
        String schemaJson = api.getResponseSchema();
        if (schemaJson != null && !schemaJson.isBlank()) {
            validateContract(schemaJson, result, 0);
        }
        String mask = api.getMaskFields();
        if (mask != null && !mask.isBlank()) {
            for (String path : mask.split(",")) {
                String t = path.trim();
                if (!t.isEmpty()) {
                    maskPath(result, t.split("\\."));
                }
            }
        }
        return result;
    }

    /**
     * 契约校验（JSON Schema 子集）：顶层 type=object|array；
     * object 支持 properties（字段类型）+ required（必填，嵌套最多 3 层）；
     * array 支持 items（元素 schema）
     */
    private void validateContract(String schemaJson, Object value, int depth) {
        if (depth > 3) {
            return;
        }
        Map<String, Object> schema = JsonUtils.parseToMap(schemaJson);
        String type = String.valueOf(schema.get("type"));
        if ("object".equals(type)) {
            if (!(value instanceof Map<?, ?> row)) {
                throw new IllegalArgumentException("契约校验失败：期望 object，实际 " + typeName(value));
            }
            checkProperties(schema, row, depth);
        } else if ("array".equals(type)) {
            if (!(value instanceof List<?> list)) {
                throw new IllegalArgumentException("契约校验失败：期望 array，实际 " + typeName(value));
            }
            if (schema.get("items") instanceof Map<?, ?> itemSchema) {
                int i = 0;
                for (Object row : list) {
                    if ("object".equals(String.valueOf(itemSchema.get("type")))) {
                        if (!(row instanceof Map<?, ?> rm)) {
                            throw new IllegalArgumentException("契约校验失败：items[" + i + "] 期望 object，实际 " + typeName(row));
                        }
                        checkProperties(itemSchema, rm, depth + 1);
                    } else if (!typeMatches(String.valueOf(itemSchema.get("type")), row)) {
                        throw new IllegalArgumentException("契约校验失败：items[" + i + "] 期望 "
                                + itemSchema.get("type") + "，实际 " + typeName(row));
                    }
                    i++;
                }
            }
        }
    }

    /**
     * 对象级校验：required 必填 + properties 字段类型（嵌套 object 递归）
     */
    private void checkProperties(Map<?, ?> schema, Map<?, ?> row, int depth) {
        if (depth > 3) {
            return;
        }
        if (schema.get("required") instanceof List<?> rl) {
            for (Object r : rl) {
                if (!row.containsKey(String.valueOf(r))) {
                    throw new IllegalArgumentException("契约校验失败：缺少必填字段 " + r);
                }
            }
        }
        if (!(schema.get("properties") instanceof Map<?, ?> pm)) {
            return;
        }
        for (Map.Entry<?, ?> e : pm.entrySet()) {
            String field = String.valueOf(e.getKey());
            Object fv = row.get(field);
            if (fv == null || !(e.getValue() instanceof Map<?, ?> fSchema)) {
                continue;
            }
            String ft = String.valueOf(fSchema.get("type"));
            if ("object".equals(ft)) {
                if (fv instanceof Map<?, ?> child) {
                    checkProperties(fSchema, child, depth + 1);
                } else {
                    throw new IllegalArgumentException("契约校验失败：字段 " + field + " 期望 object，实际 " + typeName(fv));
                }
            } else if (!"object".equals(ft) && !typeMatches(ft, fv)) {
                throw new IllegalArgumentException("契约校验失败：字段 " + field + " 期望 " + ft + "，实际 " + typeName(fv));
            }
        }
    }

    /**
     * 字段类型匹配（未声明 type 不校验）
     */
    private static boolean typeMatches(String type, Object value) {
        return switch (type) {
            case "string" -> value instanceof String;
            case "number" -> value instanceof Number;
            case "integer" -> value instanceof Long || value instanceof Integer || value instanceof Short
                    || (value instanceof java.math.BigDecimal bd && bd.scale() <= 0);
            case "boolean" -> value instanceof Boolean;
            case "array" -> value instanceof List;
            case "object" -> value instanceof Map;
            default -> true;
        };
    }

    private static String typeName(Object v) {
        return v == null ? "null" : v.getClass().getSimpleName();
    }

    /**
     * 按路径脱敏：点路径逐段下钻，数组穿透（每行都应用剩余路径）；仅脱敏字符串值
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void maskPath(Object node, String[] segs) {
        if (node instanceof Map<?, ?> m) {
            if (segs.length == 1) {
                Object v = m.get(segs[0]);
                if (v instanceof String s) {
                    ((Map) m).put(segs[0], maskScalar(s));
                }
                return;
            }
            Object child = m.get(segs[0]);
            if (child != null) {
                maskPath(child, Arrays.copyOfRange(segs, 1, segs.length));
            }
        } else if (node instanceof List<?> list) {
            for (Object item : list) {
                maskPath(item, segs);
            }
        }
    }

    /**
     * 脱敏规则：11 位数字（手机号）留前3后4；15/18 位（证件号）留前6后4；
     * 含 @（邮箱）留前2与域名；其余长度≥6 留前2后2；短串全遮
     */
    private static String maskScalar(String s) {
        if (s.matches("\\d{11}")) {
            return s.substring(0, 3) + "****" + s.substring(7);
        }
        if (s.matches("\\d{15}|\\d{17}[\\dXx]")) {
            return s.substring(0, 6) + "********" + s.substring(s.length() - 4);
        }
        int at = s.indexOf('@');
        if (at > 1) {
            return s.substring(0, 2) + "***" + s.substring(at);
        }
        if (s.length() >= 6) {
            return s.substring(0, 2) + "****" + s.substring(s.length() - 2);
        }
        return "*".repeat(s.length());
    }
}
