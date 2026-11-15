package com.xuanchen.api.engine.industrial;

import com.xuanchen.api.entity.ApiPoint;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
import org.eclipse.milo.opcua.stack.core.security.SecurityPolicy;
import org.eclipse.milo.opcua.stack.core.types.builtin.DataValue;
import org.eclipse.milo.opcua.stack.core.types.builtin.NodeId;
import org.eclipse.milo.opcua.stack.core.types.enumerated.TimestampsToReturn;
import org.eclipse.milo.opcua.stack.core.types.structured.EndpointDescription;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 读取器-->OPC UA（Eclipse Milo 0.6.x，SecurityPolicy.None 匿名优先）
 * address = NodeId 字符串（如 ns=2;s=Temperature / ns=2;i=1001）
 *
 * @author XuanChen
 * @date 2026-11-14
 */
@Slf4j
@Component
public class OpcUaReader implements IndustrialReader {

    @Override
    public String protocol() {
        return PROTOCOL_OPCUA;
    }

    @Override
    public Map<String, Object> read(Map<String, Object> config, List<ApiPoint> points) throws Exception {
        String endpointUrl = str(config.get("endpoint"));
        if (endpointUrl == null || endpointUrl.isBlank()) {
            throw new IllegalArgumentException("OPC UA 连接串（endpoint）不能为空！");
        }
        //优先选 None 安全策略端点（免证书）；无 None 再取首个端点
        OpcUaClient client = OpcUaClient.create(endpointUrl,
                endpoints -> endpoints.stream()
                        .filter(e -> e.getSecurityPolicyUri().equals(SecurityPolicy.None.getUri()))
                        .findFirst()
                        .or(() -> endpoints.stream().findFirst()),
                c -> c.build());
        try {
            client.connect().get();
            List<NodeId> ids = new ArrayList<>();
            for (ApiPoint p : points) {
                if (p.getAddress() == null || p.getAddress().isBlank()) {
                    throw new IllegalArgumentException("位号 [" + p.getPointCode() + "] 缺少协议地址！");
                }
                NodeId nid = NodeId.parse(p.getAddress().trim());
                ids.add(nid);
            }
            List<DataValue> values = client.readValues(0.0, TimestampsToReturn.Both, ids).get();
            if (values.size() != points.size()) {
                throw new IllegalStateException("OPC UA 读取返回数量与位号数不一致：" + values.size() + "/" + points.size());
            }
            Map<String, Object> row = new HashMap<>();
            for (int i = 0; i < points.size(); i++) {
                ApiPoint p = points.get(i);
                DataValue dv = values.get(i);
                if (dv == null || dv.getValue() == null || !dv.getStatusCode().isGood()) {
                    throw new IllegalStateException("位号 [" + p.getPointCode() + "] 读取失败或质量非 GOOD："
                            + (dv == null ? "无返回" : dv.getStatusCode()));
                }
                row.put(p.getFieldKey(), IndustrialValues.scaled(p, dv.getValue().getValue()));
            }
            return row;
        } finally {
            try {
                client.disconnect().get();
            } catch (Exception e) {
                log.warn("[INDUSTRIAL] OPC UA 断开连接失败 {}", endpointUrl, e);
            }
        }
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }
}
