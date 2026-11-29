package com.xuanchen.api.handler;

import com.xuanchen.api.entity.Api;
import com.xuanchen.api.service.IApiInvokeService;
import com.xuanchen.businessprocess.handler.BpmNodeContext;
import com.xuanchen.businessprocess.handler.BpmNodeHandler;
import com.xuanchen.businessprocess.handler.BpmParamSpec;
import com.xuanchen.common.utils.JsonUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 审批服务节点处理器-->调用接口管理中已发布的数据接口
 *
 * <p>让审批流在服务节点上直接触发接口管理配置好的步骤链（如审批通过后回写第三方系统、
 * 触发数据分发）。执行结果写入 bpm_node_execution.result；接口执行失败按节点失败策略处置。
 * 依赖方向：xuanchen-api → xuanchen-businessprocess（仅依赖 SPI 接口），无环。</p>
 *
 * @author XuanChen
 * @date 2026-11-14
 */
@Component
public class ApiInvokeBpmHandler implements BpmNodeHandler {

    @Autowired
    private IApiInvokeService invokeService;

    @Override
    public String code() {
        return "apiInvoke";
    }

    @Override
    public String name() {
        return "调用数据接口";
    }

    @Override
    public List<BpmParamSpec> params() {
        return List.of(new BpmParamSpec("apiCode", "接口编码（须已发布）", true),
                new BpmParamSpec("paramsJson", "入参 JSON（支持 ${form.xxx}）", false));
    }

    @Override
    public Map<String, Object> execute(BpmNodeContext ctx) throws Exception {
        String apiCode = ctx.paramStr("apiCode");
        if (apiCode == null || apiCode.isBlank()) {
            throw new IllegalArgumentException("apiInvoke 处理器缺少接口编码参数 apiCode！");
        }
        Api api = invokeService.getPublishedByCode(apiCode.trim());
        if (api == null) {
            throw new IllegalArgumentException("接口不存在或未发布：" + apiCode.trim());
        }
        Map<String, Object> params = new LinkedHashMap<>();
        String paramsJson = ctx.paramStr("paramsJson");
        if (paramsJson != null && !paramsJson.isBlank()) {
            Map<String, Object> parsed = JsonUtils.parseToMap(paramsJson);
            if (parsed != null) {
                params.putAll(parsed);
            }
        }
        //触发方式=手动调用、不落采集数据（审批联动的语义是"调用"而非"采集"）
        Map<String, Object> out = invokeService.execute(api, params, IApiInvokeService.TRIGGER_MANUAL, false);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("apiCode", api.getApiCode());
        result.put("costMs", out.get("costMs"));
        result.put("data", out.get("data"));
        return result;
    }
}
