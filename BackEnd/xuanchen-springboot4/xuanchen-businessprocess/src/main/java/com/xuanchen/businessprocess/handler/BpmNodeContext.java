package com.xuanchen.businessprocess.handler;

import com.xuanchen.businessprocess.instance.entity.BpmInstance;
import lombok.Data;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * 节点处理器上下文-->处理器执行时可读取的流程数据
 *
 * <p>params 为设计器配置并已完成 ${变量} 替换的参数值；
 * form 为发起时的表单快照；vars 为流程变量（表单 + 发起人/业务标识等内置变量）。</p>
 *
 * @author XuanChen
 * @date 2026-11-08
 */
@Data
public class BpmNodeContext implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 流程实例（可读取 businessType / businessId / applyUser / formData 等）
     */
    private BpmInstance instance;

    /**
     * 当前节点标识（BPMN id）
     */
    private String nodeKey;

    /**
     * 当前节点名称
     */
    private String nodeName;

    /**
     * 执行阶段，见 {@link BpmNodePhase}
     */
    private String phase;

    /**
     * 操作人（当前审批人或发起人）
     */
    private String operator;

    /**
     * 审批意见（服务节点/进入节点时为空）
     */
    private String opinion;

    /**
     * 审批结果（1同意 2驳回；服务节点/进入节点时为空）
     */
    private Integer result;

    /**
     * 节点轮次（同一节点被驳回重入时递增，处理器可据此做幂等）
     */
    private int round;

    /**
     * 设计器配置的参数（已完成 ${变量} 替换）
     */
    private Map<String, Object> params = new HashMap<>();

    /**
     * 表单快照（扁平 Map，键为表单字段标识）
     */
    private Map<String, Object> form = new HashMap<>();

    /**
     * 流程变量（表单 + applyUser / businessType / businessId 等）
     */
    private Map<String, Object> vars = new HashMap<>();

    /**
     * 取参数值（不存在返回 null）
     */
    public Object param(String name) {
        return params == null ? null : params.get(name);
    }

    /**
     * 取参数值并转为字符串（不存在返回 null；非字符串值按 JSON 或 toString 转换）
     */
    public String paramStr(String name) {
        Object value = param(name);
        if (value == null) {
            return null;
        }
        return value instanceof String ? (String) value : String.valueOf(value);
    }

    /**
     * 取表单字段值
     */
    public Object formValue(String fieldKey) {
        return form == null ? null : form.get(fieldKey);
    }
}
