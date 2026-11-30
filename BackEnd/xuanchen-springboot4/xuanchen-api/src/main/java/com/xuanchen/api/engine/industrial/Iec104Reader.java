package com.xuanchen.api.engine.industrial;

import com.xuanchen.api.entity.ApiPoint;
import lombok.extern.slf4j.Slf4j;
import org.openmuc.j60870.ASdu;
import org.openmuc.j60870.ASduType;
import org.openmuc.j60870.CauseOfTransmission;
import org.openmuc.j60870.ClientConnectionBuilder;
import org.openmuc.j60870.Connection;
import org.openmuc.j60870.ConnectionEventListener;
import org.openmuc.j60870.ie.IeBinaryCounterReading;
import org.openmuc.j60870.ie.IeDoublePointWithQuality;
import org.openmuc.j60870.ie.IeNormalizedValue;
import org.openmuc.j60870.ie.IeQualifierOfInterrogation;
import org.openmuc.j60870.ie.IeScaledValue;
import org.openmuc.j60870.ie.IeShortFloat;
import org.openmuc.j60870.ie.IeSinglePointWithQuality;
import org.openmuc.j60870.ie.InformationElement;
import org.openmuc.j60870.ie.InformationObject;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * 读取器-->IEC 60870-5-104（j60870 1.8.0，电力规约）
 * endpoint 为主机（可含 ":port"，默认 2404）；位号 address 为信息对象地址 IOA（十进制整数）。
 * <pre>
 * {"protocol":"iec104","endpoint":"192.168.1.10:2404","commonAddress":1,"timeoutMs":3000}
 * </pre>
 * 每轮短连接：建链 → 启动数据传输 → 总召唤 C_IC_NA_1 → 收集 timeoutMs 内的遥测/遥信 ASDU
 * → 按 IOA 匹配位号 → 断开。支持 M_ME_NC_1(浮点)/M_ME_NB_1(标度化)/M_ME_NA_1(归一化)/
 * M_SP_NA_1(单点)/M_DP_NA_1(双点)/M_IT_NA_1(电度)。
 *
 * @author XuanChen
 * @date 2026-11-30
 */
@Slf4j
@Component
public class Iec104Reader implements IndustrialReader {

    @Override
    public String protocol() {
        return PROTOCOL_IEC104;
    }

    @Override
    public Map<String, Object> read(Map<String, Object> config, List<ApiPoint> points) throws Exception {
        String endpoint = str(config.get("endpoint"));
        if (endpoint == null || endpoint.isBlank()) {
            throw new IllegalArgumentException("IEC 104 连接串（endpoint）不能为空！");
        }
        String ep = endpoint.trim();
        String host = ep;
        int port = 2404;
        int colon = ep.lastIndexOf(':');
        if (colon > 0) {
            host = ep.substring(0, colon);
            port = Integer.parseInt(ep.substring(colon + 1).trim());
        }
        int commonAddress = intOf(config.get("commonAddress"), 1);
        int timeoutMs = intOf(config.get("timeoutMs"), 3000);

        Map<Integer, Object> values = new ConcurrentHashMap<>();
        CountDownLatch closed = new CountDownLatch(1);
        ClientConnectionBuilder builder = new ClientConnectionBuilder(host);
        builder.setPort(port);
        builder.setConnectionTimeout(Math.max(1000, timeoutMs));
        builder.setConnectionEventListener(new ConnectionEventListener() {
            @Override
            public void newASdu(Connection connection, ASdu asdu) {
                for (InformationObject io : asdu.getInformationObjects()) {
                    Object value = extract(io);
                    if (value != null) {
                        values.put(io.getInformationObjectAddress(), value);
                    }
                }
            }

            @Override
            public void connectionClosed(Connection connection, IOException e) {
                closed.countDown();
            }

            @Override
            public void dataTransferStateChanged(Connection connection, boolean started) {
                // 不处理：采集只依赖总召唤返回的 ASDU
            }
        });

        Connection connection = builder.build();
        try {
            connection.startDataTransfer();
            connection.send(new ASdu(ASduType.C_IC_NA_1, false, CauseOfTransmission.ACTIVATION,
                    false, false, 0, commonAddress,
                    new InformationObject(0, new IeQualifierOfInterrogation(20))));
            closed.await(timeoutMs, TimeUnit.MILLISECONDS);
        } finally {
            connection.close();
        }

        Map<String, Object> row = new HashMap<>();
        for (ApiPoint p : points) {
            String addr = p.getAddress() == null ? "" : p.getAddress().trim();
            if (addr.isEmpty()) {
                throw new IllegalArgumentException("位号 [" + p.getPointCode() + "] 缺少 IEC 104 信息对象地址！");
            }
            int ioa = Integer.parseInt(addr);
            row.put(p.getFieldKey(), IndustrialValues.scaled(p, values.get(ioa)));
        }
        return row;
    }

    /** 按信息元素类型取值，避免依赖 ASDU 类型枚举的穷举 */
    private static Object extract(InformationObject io) {
        InformationElement[][] groups = io.getInformationElements();
        if (groups == null) {
            return null;
        }
        for (InformationElement[] group : groups) {
            if (group == null) {
                continue;
            }
            for (InformationElement ie : group) {
                Object value = valueOf(ie);
                if (value != null) {
                    return value;
                }
            }
        }
        return null;
    }

    private static Object valueOf(InformationElement ie) {
        if (ie instanceof IeShortFloat f) {
            return BigDecimal.valueOf(f.getValue());
        }
        // IeScaledValue 继承 IeNormalizedValue，必须先判子类
        if (ie instanceof IeScaledValue s) {
            return s.getUnnormalizedValue();
        }
        if (ie instanceof IeNormalizedValue n) {
            return BigDecimal.valueOf(n.getNormalizedValue());
        }
        if (ie instanceof IeSinglePointWithQuality s) {
            return s.isOn();
        }
        if (ie instanceof IeDoublePointWithQuality d) {
            IeDoublePointWithQuality.DoublePointInformation v = d.getDoublePointInformation();
            return v == IeDoublePointWithQuality.DoublePointInformation.ON
                    ? Boolean.TRUE
                    : (v == IeDoublePointWithQuality.DoublePointInformation.OFF ? Boolean.FALSE : null);
        }
        if (ie instanceof IeBinaryCounterReading c) {
            return c.getCounterReading();
        }
        return null;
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
