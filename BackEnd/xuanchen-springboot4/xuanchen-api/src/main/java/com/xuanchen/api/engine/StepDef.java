package com.xuanchen.api.engine;

import lombok.Data;

import java.io.Serializable;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 步骤定义（api.steps JSON 数组的元素）
 *
 * 六类步骤：
 * - sql  ：config = { sql: "SELECT ... WHERE x = :pName", params: { pName: "{{params.x}}" } }
 *          强制命名参数预编译，sql 必须以 SELECT 开头（防注入面收敛为只读）
 * - http ：config = { url, method(GET/POST), headers: {...}, params: {...}, body: {...} }
 *          url/headers/params/body 中均可用 {{路径}} 取上下文值
 * - map  ：config = { source: "步骤名", keepSource: true, fields: [{ from: "a.b", to: "c" }] }
 *          源为数组则逐行映射，源为对象则单对象映射
 * - save ：config = { source: "步骤名" }
 *          将源（数组/对象）JSON 序列化后逐条落 api_data
 * - collect ：config = { source: "步骤名", datasource: "main|外部数据源id", table: "目标表",
 *            mode: "insert|upsert", keys: "主键列,逗号分隔（upsert 必填）" }
 *          源（数组/对象）批量写入目标库表；列名取自首行字段并做白名单校验
 * - switch ：config = { expr: "{{q.total}}", cases: [{ when: "0", steps: [...子步骤...] },
 *            { when: "default", steps: [...] }], else: [...] }
 *          等值路由：expr 求值转字符串与 when 比较；命中分支子步骤顺序执行，
 *          首个 sql/http/map 输出作为本步骤输出；子步骤可再嵌 switch（最多两层）
 * - invoke ：config = { apiCode: "目标接口编码", params: { 入参名: "{{路径}}" } }
 *          子流程编排：调用另一个已发布接口并取其 data 作为输出；
 *          嵌套深度上限 3 层（防环），日志按子流程触发方式记录
 *
 * 每个步骤输出写入上下文 context[step.name]，后续步骤可用 {{stepName.路径}} 引用。
 *
 * @author XuanChen
 * @date 2026-10-25
 */
@Data
public class StepDef implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 步骤类型（sql/http/map/save/collect/switch/invoke）
     */
    private String type;

    /**
     * 步骤名（上下文键，字母数字下划线）
     */
    private String name;

    /**
     * 步骤配置（按 type 不同结构）
     */
    private Map<String, Object> config;

    /**
     * 校验步骤定义合法性（保存配置时调用）
     */
    public void validate() {
        validate(0);
    }

    /**
     * 带嵌套深度的校验（switch 子步骤递归；depth=已处于的 switch 层，最多两层）
     */
    @SuppressWarnings("unchecked")
    void validate(int depth) {
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("步骤类型不能为空！");
        }
        if (!List.of("sql", "http", "map", "save", "collect", "switch", "invoke").contains(type)) {
            throw new IllegalArgumentException("不支持的步骤类型：" + type + "（仅支持 sql/http/map/save/collect/switch/invoke）");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("步骤名不能为空！");
        }
        if (!name.matches("[a-zA-Z][a-zA-Z0-9_]{0,31}")) {
            throw new IllegalArgumentException("步骤名须以字母开头，仅含字母数字下划线，最长32字符：" + name);
        }
        if (config == null) {
            throw new IllegalArgumentException("步骤 [" + name + "] 缺少 config 配置！");
        }
        switch (type) {
            case "sql" -> requireConfigKeys(name, config, "sql");
            case "http" -> requireConfigKeys(name, config, "url", "method");
            case "map" -> requireConfigKeys(name, config, "source");
            case "save" -> requireConfigKeys(name, config, "source");
            case "collect" -> requireConfigKeys(name, config, "source", "table");
            case "switch" -> validateSwitchConfig(name, config, depth);
            case "invoke" -> {
                requireConfigKeys(name, config, "apiCode");
                if (config.get("params") != null && !(config.get("params") instanceof Map)) {
                    throw new IllegalArgumentException("步骤 [" + name + "] params 须为对象！");
                }
            }
            default -> throw new IllegalArgumentException("不支持的步骤类型：" + type);
        }
    }

    /**
     * switch 分支校验：expr/cases 必填；cases 1~8 个、when 唯一且至多一个 default；
     * 分支 steps 为合法步骤数组（递归校验，嵌套深度封顶两层）
     */
    private static void validateSwitchConfig(String stepName, Map<String, Object> config, int depth) {
        if (depth >= 2) {
            throw new IllegalArgumentException("步骤 [" + stepName + "] switch 嵌套层级过深（最多两层）！");
        }
        requireConfigKeys(stepName, config, "expr", "cases");
        if (!(config.get("cases") instanceof List<?> cases) || cases.isEmpty() || cases.size() > 8) {
            throw new IllegalArgumentException("步骤 [" + stepName + "] cases 须为 1~8 个分支的数组！");
        }
        Set<String> whens = new HashSet<>();
        for (Object c : cases) {
            if (!(c instanceof Map<?, ?> cm)) {
                throw new IllegalArgumentException("步骤 [" + stepName + "] cases 元素须为对象（when/steps）！");
            }
            Object when = cm.get("when");
            if (when == null || String.valueOf(when).isBlank()) {
                throw new IllegalArgumentException("步骤 [" + stepName + "] 存在缺少 when 的分支！");
            }
            if (!whens.add(String.valueOf(when))) {
                throw new IllegalArgumentException("步骤 [" + stepName + "] 分支 when 重复：" + when);
            }
            validateSubSteps(stepName, cm.get("steps"), depth + 1);
        }
        validateSubSteps(stepName, config.get("else"), depth + 1);
    }

    /**
     * 子步骤数组校验（递归）
     */
    @SuppressWarnings("unchecked")
    private static void validateSubSteps(String stepName, Object steps, int depth) {
        if (steps == null) {
            return;
        }
        if (!(steps instanceof List<?> list)) {
            throw new IllegalArgumentException("步骤 [" + stepName + "] 分支 steps 须为数组！");
        }
        for (Object s : list) {
            if (!(s instanceof Map<?, ?> sm)) {
                throw new IllegalArgumentException("步骤 [" + stepName + "] 分 steps 元素须为对象！");
            }
            StepDef sub = new StepDef();
            sub.setType((String) sm.get("type"));
            sub.setName((String) sm.get("name"));
            sub.setConfig((Map<String, Object>) sm.get("config"));
            try {
                sub.validate(depth);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("步骤 [" + stepName + "] 子步骤校验失败：" + e.getMessage());
            }
        }
    }

    private static void requireConfigKeys(String stepName, Map<String, Object> config, String... keys) {
        for (String key : keys) {
            if (config.get(key) == null || String.valueOf(config.get(key)).isBlank()) {
                throw new IllegalArgumentException("步骤 [" + stepName + "]（" + key + "）配置不完整！");
            }
        }
    }
}
