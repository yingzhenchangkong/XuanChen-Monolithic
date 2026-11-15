package com.xuanchen.businessprocess.handler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 业务回调注册中心-->收集全部业务回调与节点处理器 Bean
 *
 * <p>1) 流程级回调 {@link BpmBusinessHandler}：按 businessType 索引，流程发起/通过/驳回时触发；</p>
 * <p>2) 节点级处理器 {@link BpmNodeHandler}：按 code 索引，流程节点上配置后触发。
 * 设计器只能从 {@link #nodeHandlers()} 的清单里选择，避免任意 Bean 调用。</p>
 *
 * @author XuanChen
 * @date 2026-10-23
 */
@Component
public class BpmHandlerRegistry {

    private static final Logger log = LoggerFactory.getLogger(BpmHandlerRegistry.class);

    private final Map<String, BpmBusinessHandler> handlers = new LinkedHashMap<>();

    private final Map<String, BpmNodeHandler> nodeHandlerMap = new LinkedHashMap<>();

    public BpmHandlerRegistry(List<BpmBusinessHandler> beans, List<BpmNodeHandler> nodeBeans) {
        if (beans != null) {
            for (BpmBusinessHandler handler : beans) {
                handlers.put(handler.businessType(), handler);
            }
        }
        if (nodeBeans != null) {
            for (BpmNodeHandler handler : nodeBeans) {
                String code = handler.code();
                if (code == null || code.isBlank()) {
                    log.warn("节点处理器[{}]未提供 code，已忽略", handler.getClass().getName());
                    continue;
                }
                if (nodeHandlerMap.containsKey(code)) {
                    log.warn("节点处理器 code 重复：{}（{}）", code, handler.getClass().getName());
                }
                nodeHandlerMap.put(code, handler);
            }
        }
    }

    /**
     * 按业务类型取流程级回调，未注册返回 null（流程照常流转）
     */
    public BpmBusinessHandler get(String businessType) {
        return businessType == null ? null : handlers.get(businessType);
    }

    /**
     * 按 code 取节点处理器，未注册返回 null（执行时记日志并跳过，不阻断流程）
     */
    public BpmNodeHandler nodeHandler(String code) {
        return code == null ? null : nodeHandlerMap.get(code);
    }

    /**
     * 可选节点处理器清单（设计器下拉数据源，按名称排序）
     */
    public List<BpmNodeHandler> nodeHandlers() {
        List<BpmNodeHandler> list = new ArrayList<>(nodeHandlerMap.values());
        list.sort(Comparator.comparing(h -> h.name() == null ? "" : h.name()));
        return list;
    }
}
