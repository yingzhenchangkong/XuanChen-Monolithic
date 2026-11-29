package com.xuanchen.businessprocess.handler;

import java.util.List;
import java.util.Map;

/**
 * 节点处理器 SPI-->业务模块在流程节点上挂接后端代码
 *
 * <p>实现类注册为 Spring Bean 即被 {@link BpmHandlerRegistry} 收集，
 * 设计器通过 /businessprocess/handler/list 拉取可选处理器（白名单，不允许自由填类名）。
 * 默认与引擎同一事务执行，抛出异常即整笔审批回滚；异步执行时异常只记日志。</p>
 *
 * <p>示例：</p>
 * <pre>
 * &#64;Component
 * public class DeductStockHandler implements BpmNodeHandler {
 *     public String code() { return "deductStock"; }
 *     public String name() { return "扣减库存"; }
 *     public List&lt;BpmParamSpec&gt; params() {
 *         return List.of(new BpmParamSpec("orderId", "订单ID", true));
 *     }
 *     public Map&lt;String, Object&gt; execute(BpmNodeContext ctx) {
 *         // 调本模块 Service；抛异常 = 回滚
 *         return Map.of("ok", true);
 *     }
 * }
 * </pre>
 *
 * @author XuanChen
 * @date 2026-11-08
 */
public interface BpmNodeHandler {

    /**
     * 处理器标识（流程设计器中的唯一编码，建议小驼峰）
     */
    String code();

    /**
     * 处理器中文名称（设计器下拉展示）
     */
    String name();

    /**
     * 参数定义（设计器据此生成输入框；无参数返回空集合）
     */
    default List<BpmParamSpec> params() {
        return List.of();
    }

    /**
     * 执行处理器
     *
     * @param ctx 上下文（表单/变量/节点/操作人/参数）
     * @return 执行结果（写入 bpm_node_execution.result，可为 null）
     * @throws Exception 抛异常表示失败，按节点配置的失败策略处置
     */
    Map<String, Object> execute(BpmNodeContext ctx) throws Exception;
}
