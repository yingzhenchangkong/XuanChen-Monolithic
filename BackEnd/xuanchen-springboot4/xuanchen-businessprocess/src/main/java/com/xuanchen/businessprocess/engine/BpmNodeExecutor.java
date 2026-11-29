package com.xuanchen.businessprocess.engine;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xuanchen.businessprocess.definition.model.DiagramModel;
import com.xuanchen.businessprocess.handler.BpmHandlerRegistry;
import com.xuanchen.businessprocess.handler.BpmNodeContext;
import com.xuanchen.businessprocess.handler.BpmNodeHandler;
import com.xuanchen.businessprocess.handler.BpmNodePhase;
import com.xuanchen.businessprocess.instance.entity.BpmInstance;
import com.xuanchen.businessprocess.nodeexecution.entity.BpmNodeExecution;
import com.xuanchen.businessprocess.nodeexecution.mapper.BpmNodeExecutionMapper;
import com.xuanchen.common.exception.BusinessException;
import com.xuanchen.common.utils.JsonUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 节点后端联动执行器-->在流程节点上调用业务代码
 *
 * <p>1) 变量替换：参数值支持 ${form.xxx} / ${applyUser} / ${instanceId} / ${nodeKey} 等，
 * 仅做字符串替换，不解析表达式（无注入面）；整串为单个变量的保留原类型（数字/布尔）；</p>
 * <p>2) 事务：同步处理器与引擎同事务执行，抛异常即整笔审批回滚（异常转 BusinessException 提示用户）；
 * async=true 的处理器在事务提交后投递线程池执行，失败只记日志不影响流转；</p>
 * <p>3) 幂等：以 instance_id + node_key + handler_code + phase + enter_round 为键，
 * 已有日志记录即跳过（驳回重入时 enter_round 递增，允许再次执行）；</p>
 * <p>4) 失败策略：1中止 2重试三次后中止 3忽略（仅记日志）。</p>
 *
 * @author XuanChen
 * @date 2026-11-08
 */
@Service
@Slf4j
public class BpmNodeExecutor {

    /** 失败策略：中止 */
    public static final int FAIL_ABORT = 1;
    /** 失败策略：重试后中止 */
    public static final int FAIL_RETRY = 2;
    /** 失败策略：忽略 */
    public static final int FAIL_IGNORE = 3;

    /** 日志状态：待执行 */
    private static final int LOG_PENDING = 0;
    /** 日志状态：成功 */
    private static final int LOG_SUCCESS = 1;
    /** 日志状态：失败 */
    private static final int LOG_FAILED = 2;
    /** 日志状态：跳过（处理器未注册/幂等命中） */
    private static final int LOG_SKIPPED = 3;

    /** 变量占位符 */
    private static final Pattern VAR_PATTERN = Pattern.compile("\\$\\{([^}]+)}");
    /** 整串即单个变量（保留原类型） */
    private static final Pattern PURE_VAR_PATTERN = Pattern.compile("^\\s*\\$\\{([^}]+)}\\s*$");

    /** 重试次数（含首次） */
    private static final int MAX_ATTEMPTS = 3;

    /**
     * 异步执行线程池：核心 2 / 最大 8，队列 2000，满后由调用线程兜底执行（不丢任务）
     */
    private static final ExecutorService ASYNC_POOL = new ThreadPoolExecutor(
            2, 8, 60L, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(2000),
            new java.util.concurrent.ThreadFactory() {
                private final AtomicInteger index = new AtomicInteger(1);

                @Override
                public Thread newThread(Runnable runnable) {
                    Thread thread = new Thread(runnable, "bpm-node-handler-" + index.getAndIncrement());
                    thread.setDaemon(true);
                    return thread;
                }
            },
            new ThreadPoolExecutor.CallerRunsPolicy());

    @Autowired
    private BpmHandlerRegistry handlerRegistry;
    @Autowired
    private BpmNodeExecutionMapper nodeExecutionMapper;
    @Autowired(required = false)
    private PlatformTransactionManager transactionManager;

    /**
     * 执行节点上指定阶段的全部处理器
     *
     * @param instance 流程实例
     * @param diagram  图模型（取节点 handlers 配置）
     * @param nodeKey  节点标识
     * @param phase    执行阶段，见 {@link BpmNodePhase}
     * @param operator 操作人
     * @param opinion  审批意见（服务节点/进入节点传 null）
     * @param result   审批结果（1同意 2驳回；服务节点/进入节点传 null）
     * @param round    节点轮次（同一节点第几次进入，从 1 开始）
     */
    public void execute(BpmInstance instance, DiagramModel diagram, String nodeKey, String phase,
                        String operator, String opinion, Integer result, int round) {
        DiagramModel.NodeModel node = diagram == null ? null : diagram.getNodes().stream()
                .filter(n -> nodeKey.equals(n.getKey())).findFirst().orElse(null);
        if (node == null || node.getHandlers() == null || node.getHandlers().isEmpty()) {
            return;
        }
        Map<String, Object> form = parseForm(instance);
        Map<String, Object> vars = buildVars(instance, form, node, operator, opinion);
        for (DiagramModel.HandlerModel handler : node.getHandlers()) {
            if (handler.getCode() == null || handler.getCode().isBlank()) {
                continue;
            }
            if (handler.getPhase() != null && !handler.getPhase().equalsIgnoreCase(phase)) {
                continue;
            }
            runOne(instance, node, handler, phase, operator, opinion, result, round, form, vars);
        }
    }

    // ==================== 单个处理器执行 ====================

    private void runOne(BpmInstance instance, DiagramModel.NodeModel node, DiagramModel.HandlerModel handler,
                        String phase, String operator, String opinion, Integer result, int round,
                        Map<String, Object> form, Map<String, Object> vars) {
        String code = handler.getCode();
        BpmNodeHandler bean = handlerRegistry.nodeHandler(code);
        if (bean == null) {
            log.warn("流程实例[{}]节点[{}]处理器[{}]未注册，已跳过", instance.getId(), node.getKey(), code);
            insertLog(instance, node, handler, phase, round, operator, null,
                    LOG_SKIPPED, null, "节点处理器未注册：" + code, null, 0);
            return;
        }
        if (existsLog(instance.getId(), node.getKey(), code, phase, round)) {
            log.debug("流程实例[{}]节点[{}]处理器[{}]阶段[{}]第{}轮已执行，跳过",
                    instance.getId(), node.getKey(), code, phase, round);
            return;
        }
        Map<String, Object> params = resolveParams(handler, vars);
        BpmNodeContext ctx = buildContext(instance, node, phase, operator, opinion, result, round, params, form, vars);
        String paramsJson = safeJson(params);

        if (Boolean.TRUE.equals(handler.getAsync())) {
            // 异步：先占位（事务提交后可见），提交后在线程池执行并回写状态
            String logId = insertLog(instance, node, handler, phase, round, operator, paramsJson,
                    LOG_PENDING, null, null, null, 0);
            dispatchAsync(instance.getId(), bean, ctx, logId, node, handler, phase, operator, paramsJson);
            return;
        }
        // 同步：与引擎同事务执行。这里不预写日志行——失败时事务整体回滚，
        // 日志改为独立事务（REQUIRES_NEW）补记，避免"失败无痕迹"
        long begin = System.currentTimeMillis();
        int attempts = 0;
        Exception last = null;
        int policy = handler.getFailPolicy() == null ? FAIL_ABORT : handler.getFailPolicy();
        int maxAttempts = policy == FAIL_RETRY ? MAX_ATTEMPTS : 1;
        while (attempts < maxAttempts) {
            attempts++;
            try {
                Map<String, Object> out = bean.execute(ctx);
                insertLog(instance, node, handler, phase, round, operator, paramsJson,
                        LOG_SUCCESS, safeJson(out), null, (int) (System.currentTimeMillis() - begin), attempts - 1);
                return;
            } catch (Exception e) {
                last = e;
                log.warn("流程实例[{}]节点[{}]处理器[{}]第{}次执行失败：{}",
                        instance.getId(), node.getKey(), handler.getCode(), attempts, e.getMessage());
                if (attempts < maxAttempts) {
                    sleepQuietly(200L * attempts);
                }
            }
        }
        String message = last == null ? "未知错误"
                : (last.getMessage() == null ? last.getClass().getSimpleName() : last.getMessage());
        int cost = (int) (System.currentTimeMillis() - begin);
        insertLogInNewTx(instance, node, handler, phase, round, operator, paramsJson,
                LOG_FAILED, null, message, cost, attempts - 1);
        if (policy == FAIL_IGNORE) {
            return;
        }
        // 中止：整笔审批回滚，给前端明确提示
        throw new BusinessException(400, "节点【" + nameOf(node) + "】后端处理失败：" + message);
    }

    /**
     * 事务提交后异步执行（失败只记日志，不影响流程流转）
     */
    private void dispatchAsync(String instanceId, BpmNodeHandler bean, BpmNodeContext ctx, String logId,
                               DiagramModel.NodeModel node, DiagramModel.HandlerModel handler,
                               String phase, String operator, String paramsJson) {
        Runnable task = () -> {
            long begin = System.currentTimeMillis();
            try {
                Map<String, Object> out = bean.execute(ctx);
                updateLog(logId, LOG_SUCCESS, safeJson(out), null, (int) (System.currentTimeMillis() - begin), 0);
            } catch (Exception e) {
                log.error("流程实例[{}]节点[{}]处理器[{}]异步执行失败：{}",
                        instanceId, node.getKey(), handler.getCode(), e.getMessage(), e);
                updateLog(logId, LOG_FAILED, null, e.getMessage(), (int) (System.currentTimeMillis() - begin), 0);
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    ASYNC_POOL.execute(task);
                }
            });
        } else {
            ASYNC_POOL.execute(task);
        }
    }

    // ==================== 变量与参数 ====================

    private BpmNodeContext buildContext(BpmInstance instance, DiagramModel.NodeModel node, String phase,
                                        String operator, String opinion, Integer result, int round,
                                        Map<String, Object> params, Map<String, Object> form,
                                        Map<String, Object> vars) {
        BpmNodeContext ctx = new BpmNodeContext();
        ctx.setInstance(instance);
        ctx.setNodeKey(node.getKey());
        ctx.setNodeName(node.getName());
        ctx.setPhase(phase);
        ctx.setOperator(operator);
        ctx.setOpinion(opinion);
        ctx.setResult(result);
        ctx.setRound(round);
        ctx.setParams(params);
        ctx.setForm(form);
        ctx.setVars(vars);
        return ctx;
    }

    /**
     * 参数解析：字符串值做 ${变量} 替换；整串为单个变量时保留原类型
     */
    private Map<String, Object> resolveParams(DiagramModel.HandlerModel handler, Map<String, Object> vars) {
        Map<String, Object> resolved = new LinkedHashMap<>();
        String raw = handler.getParams();
        if (raw == null || raw.isBlank()) {
            return resolved;
        }
        Map<String, Object> config;
        try {
            config = JsonUtils.parseToMap(raw);
        } catch (Exception e) {
            throw new BusinessException(400, "节点处理器参数格式错误（应为 JSON 对象）：" + e.getMessage());
        }
        if (config == null) {
            return resolved;
        }
        for (Map.Entry<String, Object> entry : config.entrySet()) {
            Object value = entry.getValue();
            if (value instanceof String text) {
                Matcher pure = PURE_VAR_PATTERN.matcher(text);
                if (pure.matches()) {
                    Object direct = lookup(vars, pure.group(1).trim());
                    resolved.put(entry.getKey(), direct == null ? "" : direct);
                } else {
                    resolved.put(entry.getKey(), render(text, vars));
                }
            } else if (value instanceof Map || value instanceof Collection) {
                // 嵌套结构：整体序列化后替换字符串中的变量（替换后仍为 JSON 字符串，处理器自行解析）
                resolved.put(entry.getKey(), render(safeJson(value), vars));
            } else {
                resolved.put(entry.getKey(), value);
            }
        }
        return resolved;
    }

    /** 字符串变量替换；未知变量替换为空串并告警 */
    private String render(String template, Map<String, Object> vars) {
        if (template == null || template.indexOf("${") < 0) {
            return template;
        }
        Matcher matcher = VAR_PATTERN.matcher(template);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String path = matcher.group(1).trim();
            Object value = lookup(vars, path);
            if (value == null) {
                log.warn("节点处理器参数引用变量不存在，已置空：${{{}}}", path);
            }
            matcher.appendReplacement(sb, Matcher.quoteReplacement(stringify(value)));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    /** 按 a.b.c 路径取值（先整体命中，再逐级下钻 Map） */
    private Object lookup(Map<String, Object> vars, String path) {
        Object direct = vars.get(path);
        if (direct != null) {
            return direct;
        }
        String[] parts = path.split("\\.");
        Object current = vars.get(parts[0]);
        for (int i = 1; i < parts.length && current != null; i++) {
            if (current instanceof Map<?, ?> map) {
                current = map.get(parts[i]);
            } else {
                return null;
            }
        }
        return current;
    }

    private String stringify(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof String text) {
            return text;
        }
        if (value instanceof Number || value instanceof Boolean) {
            return String.valueOf(value);
        }
        return safeJson(value);
    }

    /** 构建变量表：表单铺平 + form 整体 + 流程内置变量 */
    private Map<String, Object> buildVars(BpmInstance instance, Map<String, Object> form,
                                          DiagramModel.NodeModel node, String operator, String opinion) {
        Map<String, Object> vars = new HashMap<>();
        if (form != null && !form.isEmpty()) {
            vars.putAll(form);
        }
        vars.put("form", form == null ? new HashMap<String, Object>() : form);
        vars.put("instanceId", instance.getId());
        vars.put("definitionId", instance.getDefinitionId());
        vars.put("definitionName", instance.getDefinitionName());
        vars.put("businessType", instance.getBusinessType());
        vars.put("businessId", instance.getBusinessId());
        vars.put("applyUser", instance.getApplyUser());
        vars.put("nodeKey", node.getKey());
        vars.put("nodeName", node.getName());
        vars.put("operator", operator);
        vars.put("opinion", opinion);
        return vars;
    }

    private Map<String, Object> parseForm(BpmInstance instance) {
        if (instance.getFormData() == null || instance.getFormData().isBlank()) {
            return new HashMap<>();
        }
        try {
            Map<String, Object> form = JsonUtils.parseToMap(instance.getFormData());
            return form == null ? new HashMap<>() : form;
        } catch (Exception e) {
            log.warn("流程实例[{}]表单快照解析失败：{}", instance.getId(), e.getMessage());
            return new HashMap<>();
        }
    }

    // ==================== 执行记录（幂等依据） ====================

    private boolean existsLog(String instanceId, String nodeKey, String handlerCode, String phase, int round) {
        try {
            Long count = nodeExecutionMapper.selectCount(new LambdaQueryWrapper<BpmNodeExecution>()
                    .eq(BpmNodeExecution::getInstanceId, instanceId)
                    .eq(BpmNodeExecution::getNodeKey, nodeKey)
                    .eq(BpmNodeExecution::getHandlerCode, handlerCode)
                    .eq(BpmNodeExecution::getPhase, phase)
                    .eq(BpmNodeExecution::getEnterRound, round));
            return count != null && count > 0;
        } catch (Exception e) {
            // 日志表缺失/异常时不阻断流程，退化为不幂等
            log.warn("节点执行记录查询失败（可能未执行升级脚本）：{}", e.getMessage());
            return false;
        }
    }

    /** 写日志（参与当前事务）；失败只告警不阻断业务（表未建时流程仍可流转） */
    private String insertLog(BpmInstance instance, DiagramModel.NodeModel node,
                             DiagramModel.HandlerModel handler, String phase, int round,
                             String operator, String paramsJson, int status,
                             String result, String error, Integer costMs, int retryCount) {
        try {
            BpmNodeExecution entity = new BpmNodeExecution();
            // 主键交给 MP ASSIGN_ID（雪花）自动生成，与全库主键策略统一（原先手动塞 UUID）
            entity.setInstanceId(instance.getId());
            entity.setNodeKey(node.getKey());
            entity.setNodeName(node.getName());
            entity.setHandlerCode(handler.getCode());
            entity.setPhase(phase);
            entity.setEnterRound(round);
            entity.setStatus(status);
            entity.setParams(paramsJson);
            entity.setResult(result);
            entity.setError(truncate(error));
            entity.setCostMs(costMs);
            entity.setRetryCount(retryCount);
            entity.setCreateBy(operator);
            entity.setCreateTime(LocalDateTime.now());
            entity.setUpdateTime(LocalDateTime.now());
            nodeExecutionMapper.insert(entity);
            return entity.getId();
        } catch (Exception e) {
            log.warn("节点执行记录写入失败（可能未执行升级脚本）：{}", e.getMessage());
            return null;
        }
    }

    /**
     * 写日志（独立事务）：同步处理器失败时主事务即将回滚，失败记录必须在新事务里补记
     */
    private void insertLogInNewTx(BpmInstance instance, DiagramModel.NodeModel node,
                                  DiagramModel.HandlerModel handler, String phase, int round,
                                  String operator, String paramsJson, int status,
                                  String result, String error, Integer costMs, int retryCount) {
        if (transactionManager == null) {
            insertLog(instance, node, handler, phase, round, operator, paramsJson,
                    status, result, error, costMs, retryCount);
            return;
        }
        try {
            TransactionTemplate template = new TransactionTemplate(transactionManager);
            template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            template.executeWithoutResult((txStatus) -> insertLog(instance, node, handler, phase, round,
                    operator, paramsJson, status, result, error, costMs, retryCount));
        } catch (Exception e) {
            log.warn("节点处理器失败日志补记失败：{}", e.getMessage());
        }
    }

    private void updateLog(String logId, int status, String result, String error, int costMs, int retryCount) {
        if (logId == null) {
            return;
        }
        try {
            nodeExecutionMapper.update(null, new LambdaUpdateWrapper<BpmNodeExecution>()
                    .eq(BpmNodeExecution::getId, logId)
                    .set(BpmNodeExecution::getStatus, status)
                    .set(BpmNodeExecution::getResult, result)
                    .set(BpmNodeExecution::getError, truncate(error))
                    .set(BpmNodeExecution::getCostMs, costMs)
                    .set(BpmNodeExecution::getRetryCount, retryCount)
                    .set(BpmNodeExecution::getUpdateTime, LocalDateTime.now()));
        } catch (Exception e) {
            log.warn("节点执行记录更新失败：{}", e.getMessage());
        }
    }

    // ==================== 工具 ====================

    private String safeJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return JsonUtils.toJson(value);
        } catch (Exception e) {
            return String.valueOf(value);
        }
    }

    private String truncate(String text) {
        if (text == null) {
            return null;
        }
        return text.length() > 900 ? text.substring(0, 900) : text;
    }

    private String nameOf(DiagramModel.NodeModel node) {
        return node.getName() == null || node.getName().isBlank() ? node.getKey() : node.getName();
    }

    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
