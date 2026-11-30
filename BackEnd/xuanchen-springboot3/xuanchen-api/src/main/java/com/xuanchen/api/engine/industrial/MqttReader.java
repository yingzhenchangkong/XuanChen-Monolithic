package com.xuanchen.api.engine.industrial;

import com.xuanchen.api.entity.ApiPoint;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 读取器-->MQTT（Eclipse Paho 1.2.5，订阅 topic 取一轮最新值）
 * endpoint 为 broker 连接串（如 tcp://127.0.0.1:1883 / ssl://broker:8883）；
 * 每个位号的 address 即要订阅的 topic（如 factory/line1/temperature）。
 * <pre>
 * {"protocol":"mqtt","endpoint":"tcp://127.0.0.1:1883",
 *  "username":"u","password":"p","qos":0,"timeoutMs":2000}
 * </pre>
 * 采集周期短连接：订阅后等待 timeoutMs（或收齐全部 topic）即断开，取这段时间每个 topic 的最后一条消息。
 * payload 按位号 dataType 解析：bool=true/false/1/0，其余按十进制数值；解析失败会明确报错。
 *
 * @author XuanChen
 * @date 2026-11-30
 */
@Slf4j
@Component
public class MqttReader implements IndustrialReader {

    @Override
    public String protocol() {
        return PROTOCOL_MQTT;
    }

    @Override
    public Map<String, Object> read(Map<String, Object> config, List<ApiPoint> points) throws Exception {
        String broker = str(config.get("endpoint"));
        if (broker == null || broker.isBlank()) {
            throw new IllegalArgumentException("MQTT broker（endpoint）不能为空！");
        }
        int timeoutMs = intOf(config.get("timeoutMs"), 2000);
        int qos = intOf(config.get("qos"), 0);
        String clientId = str(config.get("clientId"));
        if (clientId == null || clientId.isBlank()) {
            clientId = "xc-collect-" + UUID.randomUUID().toString().substring(0, 8);
        }

        Map<String, String> latest = new ConcurrentHashMap<>();
        Set<String> topics = new HashSet<>();
        for (ApiPoint p : points) {
            String topic = p.getAddress() == null ? "" : p.getAddress().trim();
            if (topic.isEmpty()) {
                throw new IllegalArgumentException("位号 [" + p.getPointCode() + "] 缺少 MQTT topic！");
            }
            topics.add(topic);
        }

        MqttClient client = new MqttClient(broker.trim(), clientId, new MemoryPersistence());
        try {
            MqttConnectOptions opts = new MqttConnectOptions();
            opts.setCleanSession(true);
            opts.setConnectionTimeout(5);
            String username = str(config.get("username"));
            String password = str(config.get("password"));
            if (username != null && !username.isBlank()) {
                opts.setUserName(username);
            }
            if (password != null && !password.isBlank()) {
                opts.setPassword(password.toCharArray());
            }
            client.connect(opts);
            for (String topic : topics) {
                client.subscribe(topic, qos, (t, msg) -> latest.put(t, payload(msg)));
            }

            long deadline = System.currentTimeMillis() + timeoutMs;
            while (System.currentTimeMillis() < deadline && latest.size() < topics.size()) {
                Thread.sleep(Math.min(50, Math.max(1, deadline - System.currentTimeMillis())));
            }

            Map<String, Object> row = new HashMap<>();
            for (ApiPoint p : points) {
                String topic = p.getAddress().trim();
                row.put(p.getFieldKey(), IndustrialValues.scaled(p, convert(topic, latest.get(topic), p)));
            }
            return row;
        } finally {
            try {
                client.disconnect();
                client.close();
            } catch (MqttException e) {
                log.warn("[INDUSTRIAL] MQTT 断开失败 {}: {}", broker, e.getMessage());
            }
        }
    }

    private static String payload(MqttMessage msg) {
        return new String(msg.getPayload(), StandardCharsets.UTF_8).trim();
    }

    private static Object convert(String topic, String raw, ApiPoint p) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        String type = p.getDataType() == null ? "" : p.getDataType().trim().toLowerCase();
        if ("bool".equals(type)) {
            return switch (raw.toLowerCase()) {
                case "true", "1", "on" -> true;
                case "false", "0", "off" -> false;
                default -> throw new IllegalArgumentException("位号 [" + p.getPointCode()
                        + "] MQTT 消息不是合法 bool：" + raw);
            };
        }
        try {
            return new BigDecimal(raw);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("位号 [" + p.getPointCode() + "] topic [" + topic
                    + "] 的消息不是合法数值：" + raw);
        }
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private static int intOf(Object o, int def) {
        if (o instanceof Number n) {
            return n.intValue();
        }
        try {
            return o == null ? def : Integer.parseInt(String.valueOf(o).trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
