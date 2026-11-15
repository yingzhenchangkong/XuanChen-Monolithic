package com.xuanchen.businessprocess.handler.demo;

import com.xuanchen.businessprocess.handler.BpmNodeContext;
import com.xuanchen.businessprocess.handler.BpmNodeHandler;
import com.xuanchen.businessprocess.handler.BpmParamSpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 节点处理器示例-->打印一条业务日志并回写入参
 *
 * <p>可作为业务模块接入审批流的模板：复制本类、改 code/name/params 与 execute 内的业务调用即可。
 * 执行记录见 log_bpm_node。</p>
 *
 * @author XuanChen
 * @date 2026-11-08
 */
@Component
public class DemoLogHandler implements BpmNodeHandler {

    private static final Logger log = LoggerFactory.getLogger(DemoLogHandler.class);

    @Override
    public String code() {
        return "demoLog";
    }

    @Override
    public String name() {
        return "示例：记录日志";
    }

    @Override
    public List<BpmParamSpec> params() {
        return List.of(new BpmParamSpec("message", "日志内容（支持 ${form.xxx}）", false),
                new BpmParamSpec("level", "级别（INFO/WARN）", false));
    }

    @Override
    public Map<String, Object> execute(BpmNodeContext ctx) {
        String message = ctx.paramStr("message");
        String level = ctx.paramStr("level");
        if ("WARN".equalsIgnoreCase(level)) {
            log.warn("[流程节点日志] 实例={} 节点={}({}) 操作人={} 内容={}",
                    ctx.getInstance().getId(), ctx.getNodeName(), ctx.getNodeKey(), ctx.getOperator(), message);
        } else {
            log.info("[流程节点日志] 实例={} 节点={}({}) 操作人={} 内容={}",
                    ctx.getInstance().getId(), ctx.getNodeName(), ctx.getNodeKey(), ctx.getOperator(), message);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", message);
        result.put("phase", ctx.getPhase());
        result.put("round", ctx.getRound());
        return result;
    }
}
