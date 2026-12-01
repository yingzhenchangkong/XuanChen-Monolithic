package com.xuanchen.api.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.xuanchen.api.engine.StepDef;
import com.xuanchen.api.engine.TemplateEval;
import com.xuanchen.api.engine.industrial.IndustrialReader;
import com.xuanchen.api.engine.industrial.IndustrialValues;
import com.xuanchen.api.entity.Api;
import com.xuanchen.api.entity.ApiCollect;
import com.xuanchen.api.entity.ApiData;
import com.xuanchen.api.entity.ApiPoint;
import com.xuanchen.api.entity.LogApi;
import com.xuanchen.api.mapper.ApiCollectMapper;
import com.xuanchen.api.mapper.ApiDataMapper;
import com.xuanchen.api.mapper.ApiMapper;
import com.xuanchen.api.mapper.ApiPointMapper;
import com.xuanchen.api.mapper.LogApiMapper;
import com.xuanchen.api.service.IApiCollectService;
import com.xuanchen.api.service.IApiInvokeService;
import com.xuanchen.common.server.WebSocketServer;
import com.xuanchen.common.utils.JsonUtils;
import com.xuanchen.common.utils.RedisUtil;
import com.xuanchen.common.utils.StringUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 服务实现-->数据接口服务-采集任务
 * 执行链路：游标注入 params → 执行引擎（链上有 collect 步骤则库表直连，否则归档 api_data）
 * → 游标按结果最大值推进 → 成败状态/下次时间落库（失败按退避基数指数重试）。
 *
 * @author XuanChen
 * @date 2026-11-14
 */
@Slf4j
@Service
public class ApiCollectServiceImpl extends ServiceImpl<ApiCollectMapper, ApiCollect> implements IApiCollectService {

    @Autowired
    private IApiInvokeService invokeService;
    @Autowired
    private ApiDataMapper dataMapper;
    @Autowired
    private ApiMapper apiMapper;
    @Autowired
    private ApiCollectMapper collectMapper;
    @Autowired
    private LogApiMapper logApiMapper;
    @Autowired
    private RedisUtil redisUtil;
    @Autowired
    private ApiPointMapper pointMapper;
    @Autowired
    private com.xuanchen.api.job.ApiJobMirrorSync jobMirrorSync;

    /**
     * 工业协议读取器注册表（Spring 注入全部实现，protocol() 为键）
     */
    private Map<String, IndustrialReader> readers;

    @Autowired
    private void initReaders(List<IndustrialReader> list) {
        readers = list.stream().collect(Collectors.toMap(IndustrialReader::protocol, Function.identity()));
    }

    /**
     * 位号死区记忆（pointId → 上次工程值；重启后重建，仅影响抖动抑制）
     */
    private final Map<String, Object> pointLastValues = new ConcurrentHashMap<>();

    @Override
    public Page<ApiCollect> pageList(long pageNo, long pageSize, String name, String apiCode, Integer enabled) {
        QueryWrapper<ApiCollect> qw = new QueryWrapper<>();
        if (StringUtil.isNotEmpty(name)) {
            qw.like("name", name);
        }
        if (StringUtil.isNotEmpty(apiCode)) {
            qw.like("api_code", apiCode);
        }
        if (enabled != null) {
            qw.eq("enabled", enabled);
        }
        qw.orderByDesc("update_time", "create_time");
        return this.page(new Page<>(pageNo, pageSize), qw);
    }

    @Override
    public ApiCollect saveTask(String id, String name, String apiCode, String cron, Integer enabled,
                               String cursorField, String cursorParam, String cursorValue,
                               Integer retryMax, Integer retryBackoff, Integer ttlDays, String remark,
                               String sourceType, String protocolConfig, String username) {
        if (StringUtil.isEmpty(name)) {
            throw new IllegalArgumentException("任务名称不能为空！");
        }
        if (name.length() > 100) {
            throw new IllegalArgumentException("任务名称过长（最长100字符）！");
        }
        boolean industrial = "industrial".equals(sourceType);
        String protocolCfg = null;
        if (industrial) {
            protocolCfg = validateProtocolConfig(protocolConfig);
            //工业直采无来源接口：apiCode 复用为统计标识标签（空则自动生成）
            if (StringUtil.isEmpty(apiCode)) {
                apiCode = "ind_" + Long.toString(System.currentTimeMillis(), 36);
            }
            apiCode = apiCode.trim();
        } else if (StringUtil.isEmpty(apiCode)) {
            throw new IllegalArgumentException("来源接口编码不能为空！");
        }
        if (StringUtil.isEmpty(cron)) {
            throw new IllegalArgumentException("cron 表达式不能为空！");
        }
        CronExpression expression;
        try {
            expression = CronExpression.parse(cron.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("cron 表达式不合法（Spring 6 位格式，如 0 0/30 * * * *）！");
        }
        checkCursorName(cursorField, "游标字段");
        checkCursorName(cursorParam, "游标入参名");
        if (!industrial) {
            Api api = apiMapper.selectOne(new QueryWrapper<Api>().eq("api_code", apiCode));
            if (api == null) {
                throw new IllegalArgumentException("来源接口不存在：" + apiCode);
            }
        }
        LocalDateTime now = LocalDateTime.now();
        ApiCollect row;
        if (StringUtil.isNotEmpty(id)) {
            row = this.getById(id);
            if (row == null) {
                throw new IllegalArgumentException("采集任务不存在或已被删除！");
            }
        } else {
            row = new ApiCollect();
            row.setCreateBy(username);
            row.setCreateTime(now);
            row.setFailCount(0);
        }
        row.setName(name);
        row.setApiCode(apiCode);
        row.setSourceType(industrial ? "industrial" : "api");
        row.setProtocolConfig(protocolCfg);
        row.setCron(cron.trim());
        row.setEnabled(enabled == null || enabled == 1 ? 1 : 0);
        row.setCursorField(blankToNull(cursorField));
        row.setCursorParam(blankToNull(cursorParam));
        row.setCursorValue(blankToNull(cursorValue));
        row.setRetryMax(retryMax == null ? 3 : Math.max(0, retryMax));
        row.setRetryBackoff(retryBackoff == null ? 60 : Math.max(1, retryBackoff));
        row.setTtlDays(ttlDays == null ? 0 : Math.max(0, ttlDays));
        row.setRemark(remark);
        row.setUpdateBy(username);
        row.setUpdateTime(now);
        row.setNextRunTime(expression.next(now));
        if (row.getId() == null) {
            this.save(row);
        } else {
            this.updateById(row);
        }
        // P2 双写：镜像模式下同步 sys_job 镜像行（cron/启停以业务表为准）
        jobMirrorSync.syncCollect(row);
        return row;
    }

    @Override
    public void deleteTask(String id, String username) {
        if (this.getById(id) == null) {
            throw new IllegalArgumentException("采集任务不存在或已被删除！");
        }
        this.removeById(id);
        // P2 双写：业务行已删，同步删除镜像行（无论开关，避免残留孤儿）
        jobMirrorSync.removeCollect(id);
    }

    @Override
    public Map<String, Object> runOnce(String id, String username) {
        ApiCollect task = this.getById(id);
        if (task == null) {
            throw new IllegalArgumentException("采集任务不存在或已被删除！");
        }
        return runTask(task, LocalDateTime.now());
    }

    @Override
    public Map<String, Object> runTask(ApiCollect task, LocalDateTime now) {
        if ("industrial".equals(task.getSourceType())) {
            return runIndustrialTask(task, now);
        }
        Api api = invokeService.getPublishedByCode(task.getApiCode());
        if (api == null) {
            markFailure(task, now, "来源接口不存在或未发布：" + task.getApiCode());
            throw new IllegalStateException("来源接口不存在或未发布：" + task.getApiCode());
        }
        Map<String, Object> params = new HashMap<>();
        String cursorField = task.getCursorField();
        if (StringUtil.isNotEmpty(cursorField) && StringUtil.isNotEmpty(task.getCursorValue())) {
            String paramName = StringUtil.isNotEmpty(task.getCursorParam()) ? task.getCursorParam() : cursorField;
            params.put(paramName, coerceScalar(task.getCursorValue()));
        }
        //链上有 collect 步骤时库表直连写入由步骤完成，不再重复归档 api_data
        boolean archive = !hasCollectStep(api.getSteps());
        try {
            Map<String, Object> out = invokeService.execute(api, params, IApiInvokeService.TRIGGER_SCHEDULE, archive);
            advanceCursor(task, out == null ? null : out.get("data"));
            markSuccess(task, now);
            writeLatestValue(task, out == null ? null : out.get("data"));
            log.info("[COLLECT] task={}({}) 执行成功", task.getName(), task.getApiCode());
            return out;
        } catch (Exception e) {
            String err = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            markFailure(task, now, err);
            throw new IllegalStateException(err, e);
        }
    }

    @Override
    public List<ApiCollect> listDueTasks(LocalDateTime now) {
        return this.list(new QueryWrapper<ApiCollect>()
                .eq("enabled", 1).eq("dead_flag", 0).le("next_run_time", now));
    }

    // ---------------- 工业直采 ----------------

    /**
     * 工业直采：按 protocol_config 选择读取器 → 读全部启用位号一行工程值
     * → 死区抑制 → 落 api_data + Redis 最新值层（与边缘上报同口径）。
     * cron 支持秒级（如 "0/5 * * * * ?"），无需单独的 fixedDelay 调度。
     */
    private Map<String, Object> runIndustrialTask(ApiCollect task, LocalDateTime now) {
        long start = System.currentTimeMillis();
        try {
            List<ApiPoint> points = pointMapper.selectList(new QueryWrapper<ApiPoint>()
                    .eq("task_id", task.getId()).eq("enabled", 1));
            if (points.isEmpty()) {
                throw new IllegalStateException("任务未配置启用的采集位号！");
            }
            Map<String, Object> cfg = parseProtocolConfig(task.getProtocolConfig());
            IndustrialReader reader = readers.get(String.valueOf(cfg.get("protocol")));
            if (reader == null) {
                throw new IllegalStateException("不支持的工业协议：" + cfg.get("protocol"));
            }
            Map<String, Object> rawRow = reader.read(cfg, points);
            Map<String, Object> row = new LinkedHashMap<>();
            for (ApiPoint p : points) {
                row.put(p.getFieldKey(),
                        IndustrialValues.deadZone(p, rawRow.get(p.getFieldKey()), pointLastValues));
            }
            List<Object> rows = List.of(row);
            // 内部已写 api:latest 与 log_api，勿再重复写；传入真实耗时供统计
            insertDataRows(task, rows, 2, System.currentTimeMillis() - start);
            markSuccess(task, now);
            log.info("[COLLECT] task={}({}) 工业直采成功 points={}", task.getName(), task.getApiCode(), points.size());
            Map<String, Object> out = new HashMap<>();
            out.put("data", rows);
            out.put("costMs", System.currentTimeMillis() - start);
            return out;
        } catch (Exception e) {
            String err = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            markFailure(task, now, err);
            throw new IllegalStateException(err, e);
        }
    }

    /**
     * 协议配置校验：合法 JSON、protocol ∈ 读取器白名单、endpoint 非空，长度≤1000
     */
    private String validateProtocolConfig(String protocolConfig) {
        if (StringUtil.isEmpty(protocolConfig)) {
            throw new IllegalArgumentException("工业直采任务须配置协议参数（protocol/endpoint）！");
        }
        Map<String, Object> cfg = parseProtocolConfig(protocolConfig);
        String protocol = String.valueOf(cfg.get("protocol"));
        if (readers == null || !readers.containsKey(protocol)) {
            throw new IllegalArgumentException("不支持的工业协议：" + protocol
                    + "（仅支持 opcua/modbus/s7/modbusrtu/mqtt/iec104）");
        }
        Object endpoint = cfg.get("endpoint");
        if (endpoint == null || String.valueOf(endpoint).isBlank()) {
            throw new IllegalArgumentException("协议配置缺少连接串 endpoint！");
        }
        if (protocolConfig.length() > 1000) {
            throw new IllegalArgumentException("协议配置过长（最长1000字符）！");
        }
        return protocolConfig.trim();
    }

    private Map<String, Object> parseProtocolConfig(String json) {
        try {
            return JsonUtils.parseToMap(json);
        } catch (Exception e) {
            throw new IllegalArgumentException("协议配置不是合法 JSON！");
        }
    }

    @Override
    public List<ApiCollect> listTtlTasks() {
        return this.list(new QueryWrapper<ApiCollect>().gt("ttl_days", 0));
    }

    @Override
    public Map<String, Object> stats(int days) {
        int window = Math.max(1, Math.min(days, 90));
        String begin = LocalDate.now().minusDays(window - 1L).atStartOfDay().toString();
        Map<String, Object> out = new HashMap<>();
        out.put("taskSummary", collectMapper.taskSummary());
        out.put("trend", logApiMapper.collectTrendSince(begin));
        out.put("slowTop", logApiMapper.collectSlowTopSince(begin, 5));
        out.put("failTop", logApiMapper.collectFailTopSince(begin, 5));
        return out;
    }

    @Override
    public Page<ApiCollect> deadPage(long pageNo, long pageSize, String name, String apiCode, Integer enabled) {
        QueryWrapper<ApiCollect> qw = new QueryWrapper<>();
        qw.eq("dead_flag", 1);
        if (StringUtil.isNotEmpty(name)) {
            qw.like("name", name);
        }
        if (StringUtil.isNotEmpty(apiCode)) {
            qw.like("api_code", apiCode);
        }
        if (enabled != null) {
            qw.eq("enabled", enabled);
        }
        qw.orderByDesc("dead_time", "update_time");
        return this.page(new Page<>(pageNo, pageSize), qw);
    }

    @Override
    public Map<String, Object> replay(String id, String username) {
        ApiCollect task = this.getById(id);
        if (task == null) {
            throw new IllegalArgumentException("采集任务不存在或已被删除！");
        }
        resetDeadState(task, username);
        return runOnce(id, username);
    }

    @Override
    public void revive(String id, String username) {
        ApiCollect task = this.getById(id);
        if (task == null) {
            throw new IllegalArgumentException("采集任务不存在或已被删除！");
        }
        resetDeadState(task, username);
    }

    /**
     * 重置死信状态：清死信标志/进入时间/失败计数/失败原因，下次执行时间交还 cron 节奏
     */
    private void resetDeadState(ApiCollect task, String username) {
        LambdaUpdateWrapper<ApiCollect> uw = new LambdaUpdateWrapper<>();
        uw.eq(ApiCollect::getId, task.getId())
                .set(ApiCollect::getDeadFlag, 0)
                .set(ApiCollect::getDeadTime, null)
                .set(ApiCollect::getFailCount, 0)
                .set(ApiCollect::getLastError, null)
                .set(ApiCollect::getNextRunTime, cronNext(task.getCron(), LocalDateTime.now()))
                .set(ApiCollect::getUpdateBy, username)
                .set(ApiCollect::getUpdateTime, LocalDateTime.now());
        this.update(uw);
        // P2 双写：业务层死信重置（replay/revive）后同步恢复镜像死信并立即排一次
        jobMirrorSync.reviveCollect(task.getId());
        log.info("[COLLECT] task={} 死信重置（操作人 {}）", task.getName(), username);
    }

    @Override
    public String resetIngestKey(String id, String username) {
        ApiCollect task = this.getById(id);
        if (task == null) {
            throw new IllegalArgumentException("采集任务不存在或已被删除！");
        }
        byte[] buf = new byte[16];
        new SecureRandom().nextBytes(buf);
        StringBuilder sb = new StringBuilder(32);
        for (byte b : buf) {
            sb.append(String.format("%02x", b));
        }
        String key = sb.toString();
        LambdaUpdateWrapper<ApiCollect> uw = new LambdaUpdateWrapper<>();
        uw.eq(ApiCollect::getId, task.getId())
                .set(ApiCollect::getIngestKey, key)
                .set(ApiCollect::getUpdateBy, username)
                .set(ApiCollect::getUpdateTime, LocalDateTime.now());
        this.update(uw);
        log.info("[COLLECT] task={} 边缘上报密钥已重置（操作人 {}）", task.getName(), username);
        return key;
    }

    @Override
    public Map<String, Object> ingest(String taskId, String ingestKey, List<Object> rows) {
        long start = System.currentTimeMillis();
        ApiCollect task = this.getById(taskId);
        if (task == null) {
            throw new IllegalArgumentException("采集任务不存在或已删除！");
        }
        if (task.getEnabled() == null || task.getEnabled() != 1) {
            throw new IllegalStateException("采集任务已停用，拒绝上报！");
        }
        String stored = task.getIngestKey();
        if (stored == null || stored.isBlank() || ingestKey == null || ingestKey.isBlank()
                || !MessageDigest.isEqual(stored.getBytes(StandardCharsets.UTF_8),
                        ingestKey.getBytes(StandardCharsets.UTF_8))) {
            throw new IllegalStateException("上报密钥校验失败！");
        }
        //任务级限流：固定窗口 120 次/分钟
        long window = System.currentTimeMillis() / 60_000;
        long cnt = redisUtil.incrWithExpire("api:ingest:" + task.getId() + ":" + window, 60);
        if (cnt > 120) {
            throw new IllegalStateException("上报过于频繁（每分钟上限 120 次）！");
        }
        if (rows == null || rows.isEmpty()) {
            throw new IllegalArgumentException("上报数据为空！");
        }
        if (rows.size() > 1000) {
            throw new IllegalArgumentException("单次上报最多 1000 行！");
        }
        //工业直采任务：上报字段须与位号 field_key 定义一致（子集允许，未知键拒绝，防边缘侧错位）
        for (Object row : rows) {
            if (!(row instanceof Map<?, ?>) || ((Map<?, ?>) row).isEmpty()) {
                throw new IllegalArgumentException("上报行须为非空 JSON 对象！");
            }
        }
        if ("industrial".equals(task.getSourceType())) {
            List<ApiPoint> points = pointMapper.selectList(new QueryWrapper<ApiPoint>()
                    .eq("task_id", task.getId()).eq("enabled", 1));
            if (!points.isEmpty()) {
                var allowed = points.stream().map(ApiPoint::getFieldKey).collect(java.util.stream.Collectors.toSet());
                for (Object row : rows) {
                    if (row instanceof Map<?, ?> m) {
                        for (Object k : m.keySet()) {
                            if (!allowed.contains(String.valueOf(k))) {
                                throw new IllegalArgumentException("上报字段与位号定义不符：" + k);
                            }
                        }
                    }
                }
            }
        }
        insertDataRows(task, rows, 4, System.currentTimeMillis() - start);
        Map<String, Object> out = new HashMap<>();
        out.put("accepted", rows.size());
        out.put("task", task.getName());
        return out;
    }

    /**
     * 行级落 api_data + Redis 最新值层 + 调用日志（工业直采 trigger_type=2，边缘推送=4）
     *
     * @param costMs 本次采集真实耗时，供统计口径使用（不能固定写 0，否则慢接口/平均耗时失真）
     */
    private void insertDataRows(ApiCollect task, List<Object> rows, int triggerType, long costMs) {
        LocalDateTime now = LocalDateTime.now();
        for (Object row : rows) {
            ApiData d = new ApiData();
            d.setApiCode(task.getApiCode());
            d.setData(JsonUtils.toJson(row));
            d.setCreateTime(now);
            dataMapper.insert(d);
        }
        writeLatestValue(task, rows);
        LogApi lg = new LogApi();
        lg.setApiCode(task.getApiCode());
        lg.setTriggerType(triggerType);
        lg.setSuccess(1);
        lg.setCostMs((int) Math.min(costMs, Integer.MAX_VALUE));
        lg.setCreateTime(now);
        logApiMapper.insert(lg);
    }

    /**
     * Redis 最新值层：api:latest:{taskCode} 存最近一次成功采集的结果 JSON
     * （超 64KB 放弃写入并告警，防大对象撑爆 Redis；TTL 24h，断更自然过期），
     * 供大屏/报表秒级读取；写入失败不影响采集主流程
     */
    private void writeLatestValue(ApiCollect task, Object data) {
        if (data == null) {
            return;
        }
        try {
            String json = JsonUtils.toJson(data);
            if (json.length() > 64 * 1024) {
                log.warn("[COLLECT] task={} 最新值超过 64KB，放弃写入最新值层", task.getName());
                return;
            }
            redisUtil.set("api:latest:" + task.getApiCode(), json, 86400);
        } catch (Exception e) {
            log.warn("[COLLECT] task={} 最新值层写入失败", task.getName(), e);
        }
    }

    // ---------------- 私有工具 ----------------

    /**
     * 成功：清零失败计数、清空失败原因、清除死信标志、推进到 cron 下一窗口
     */
    private void markSuccess(ApiCollect task, LocalDateTime now) {
        LambdaUpdateWrapper<ApiCollect> uw = new LambdaUpdateWrapper<>();
        uw.eq(ApiCollect::getId, task.getId())
                .set(ApiCollect::getLastRunTime, now)
                .set(ApiCollect::getNextRunTime, cronNext(task.getCron(), now))
                .set(ApiCollect::getFailCount, 0)
                .set(ApiCollect::getDeadFlag, 0)
                .set(ApiCollect::getLastError, null);
        this.update(uw);
    }

    /**
     * 失败：fail_count+1；未超重试上限则按退避基数指数顺延（backoff*2^(n-1)，上限1小时），
     * 超过后进入死信（dead_flag=1，调度跳过，需重放/恢复）；
     * 首次跨入死信时向任务创建人推送 WebSocket 告警
     */
    private void markFailure(ApiCollect task, LocalDateTime now, String error) {
        int failCount = (task.getFailCount() == null ? 0 : task.getFailCount()) + 1;
        int retryMax = task.getRetryMax() == null ? 3 : task.getRetryMax();
        int backoff = task.getRetryBackoff() == null ? 60 : task.getRetryBackoff();
        boolean dead = failCount > retryMax;
        boolean deadEntered = dead && failCount == retryMax + 1;
        LocalDateTime next;
        if (!dead) {
            long delay = Math.min((long) backoff * (1L << Math.min(failCount - 1, 10)), 3600L);
            next = now.plusSeconds(delay);
        } else {
            next = cronNext(task.getCron(), now);
        }
        LambdaUpdateWrapper<ApiCollect> uw = new LambdaUpdateWrapper<>();
        uw.eq(ApiCollect::getId, task.getId())
                .set(ApiCollect::getLastRunTime, now)
                .set(ApiCollect::getNextRunTime, next)
                .set(ApiCollect::getFailCount, failCount)
                .set(ApiCollect::getLastError, error.length() > 480 ? error.substring(0, 480) : error);
        if (dead) {
            uw.set(ApiCollect::getDeadFlag, 1);
            if (task.getDeadTime() == null) {
                uw.set(ApiCollect::getDeadTime, now);
            }
        }
        this.update(uw);
        log.warn("[COLLECT] task={}({}) 第 {} 次失败：{}", task.getName(), task.getApiCode(), failCount, error);
        if (deadEntered) {
            pushDeadAlert(task, error);
        }
    }

    /**
     * 死信告警：推送给任务创建人（仅首次跨入死信时）；推送失败不影响主流程
     */
    private void pushDeadAlert(ApiCollect task, String error) {
        String name = task.getCreateBy();
        if (StringUtil.isEmpty(name)) {
            return;
        }
        try {
            Map<String, Object> message = new HashMap<>();
            message.put("type", "collectAlert");
            message.put("userName", name);
            message.put("title", "采集任务已进入死信：" + task.getName() + "（" + task.getApiCode() + "）");
            message.put("error", error);
            WebSocketServer.sendMessage(name, JsonUtils.toJson(message));
        } catch (Exception e) {
            log.warn("[COLLECT] 死信告警推送失败 user={} task={}", name, task.getName(), e);
        }
    }

    /**
     * 游标推进：扫描结果行内 cursorField 的最大值（数值优先比较，否则字符串比较），
     * 大于当前游标才回写；解析异常静默跳过（游标只是优化项，不阻断采集）
     */
    private void advanceCursor(ApiCollect task, Object data) {
        if (StringUtil.isEmpty(task.getCursorField())) {
            return;
        }
        String max = null;
        if (data instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> row) {
                    Object v = TemplateEval.getByPath(row, task.getCursorField());
                    if (v == null) {
                        continue;
                    }
                    String s = String.valueOf(v).trim();
                    if (s.isEmpty()) {
                        continue;
                    }
                    max = max == null ? s : (compareValues(max, s) >= 0 ? max : s);
                }
            }
        } else if (data instanceof Map<?, ?> row) {
            Object v = TemplateEval.getByPath(row, task.getCursorField());
            if (v != null && !String.valueOf(v).isBlank()) {
                max = String.valueOf(v).trim();
            }
        }
        if (max == null) {
            return;
        }
        String old = task.getCursorValue();
        if (StringUtil.isNotEmpty(old) && compareValues(old, max) >= 0) {
            return;
        }
        LambdaUpdateWrapper<ApiCollect> uw = new LambdaUpdateWrapper<>();
        uw.eq(ApiCollect::getId, task.getId()).set(ApiCollect::getCursorValue, max);
        this.update(uw);
        task.setCursorValue(max);
        log.info("[COLLECT] task={} 游标推进 {} -> {}", task.getName(), old, max);
    }

    /**
     * 数值可解析则按数值比较（避免 "9" > "10" 的字符串陷阱），否则退化为字符串比较
     */
    private static int compareValues(String a, String b) {
        try {
            return new BigDecimal(a).compareTo(new BigDecimal(b));
        } catch (NumberFormatException e) {
            return a.compareTo(b);
        }
    }

    /**
     * 步骤链是否含 collect 步骤（库表直连写入；switch 子步骤递归探测）
     */
    private static boolean hasCollectStep(String stepsJson) {
        try {
            return containsCollect(IApiInvokeService.parseSteps(stepsJson));
        } catch (Exception e) {
            //步骤链非法由执行引擎报错，这里按无 collect 处理
        }
        return false;
    }

    /**
     * 递归探测步骤数组（含 switch 的 cases/else 子链）中的 collect 步骤
     */
    private static boolean containsCollect(List<StepDef> steps) {
        for (StepDef s : steps) {
            if ("collect".equals(s.getType())) {
                return true;
            }
            if ("switch".equals(s.getType()) && s.getConfig() != null) {
                Object cases = s.getConfig().get("cases");
                if (cases instanceof List<?> cl) {
                    for (Object c : cl) {
                        if (c instanceof Map<?, ?> cm && containsCollectRaw(cm.get("steps"))) {
                            return true;
                        }
                    }
                }
                if (containsCollectRaw(s.getConfig().get("else"))) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 子步骤原始结构（List<Map>）探测：转 JSON 后复用解析
     */
    private static boolean containsCollectRaw(Object rawSteps) {
        if (rawSteps == null) {
            return false;
        }
        try {
            return containsCollect(IApiInvokeService.parseSteps(JsonUtils.toJson(rawSteps)));
        } catch (Exception e) {
            return false;
        }
    }

    private LocalDateTime cronNext(String cron, LocalDateTime from) {
        try {
            LocalDateTime next = CronExpression.parse(cron).next(from);
            // 原实现 next==null 时 +100 年，等价于任务永久停摆；改为 1 小时后重试
            return next == null ? from.plusHours(1) : next;
        } catch (Exception e) {
            log.warn("[COLLECT] cron 解析失败，回退为 1 小时后重试 cron={}", cron, e);
            return from.plusHours(1);
        }
    }

    /**
     * 游标值标量纠偏：纯整数字符串转 Long，纯小数转 Double（与引擎入参纠偏口径一致）
     */
    private static Object coerceScalar(String v) {
        if (v != null) {
            String t = v.trim();
            if (t.matches("-?\\d{1,18}")) {
                try {
                    return Long.valueOf(t);
                } catch (NumberFormatException ignore) {
                    //按字符串处理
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

    private static void checkCursorName(String name, String label) {
        if (StringUtil.isEmpty(name)) {
            return;
        }
        if (!name.matches("[a-zA-Z_][a-zA-Z0-9_]{0,63}")) {
            throw new IllegalArgumentException(label + "须为合法字段名（字母数字下划线，最长64）：" + name);
        }
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }
}
