package com.xuanchen.api.engine.industrial;

import com.github.s7connector.api.DaveArea;
import com.github.s7connector.api.S7Connector;
import com.github.s7connector.api.factory.S7ConnectorFactory;
import com.xuanchen.api.entity.ApiPoint;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 读取器-->西门子 S7（s7connector 2.1，TCP 102 端口）
 * address 语法（不区分大小写）：
 * <pre>
 * DB块 ：DB1.DBX0.3（位）/ DB1.DBB1（字节）/ DB1.DBW2（字）/ DB1.DBD4（双字）
 * Merker：M10.0 / MB10 / MW12 / MD14
 * 输入 ：I0.0 / IB0 / IW64 / ID68
 * 输出 ：Q0.0 / QB0 / QW66 / QD72
 * </pre>
 * 数据类型：bool 须位地址；int 按地址宽度解析（B/W/D）；float 须 4 字节地址（DBD/MD/ID/QD）；
 * string 不支持。endpoint 配置 host（可含 ":port"），rack/slot 默认 0/1。
 *
 * @author XuanChen
 * @date 2026-11-14
 */
@Slf4j
@Component
public class S7Reader implements IndustrialReader {

    /** DB1.DBX0.3 / DB1.DBD4 */
    private static final Pattern P_DB = Pattern.compile(
            "(?i)^DB(\\d+)\\.DB([XBWD])(\\d+)(?:\\.(\\d+))?$");
    /** M10.0 / MB10 / MW12 / MD14（I/Q 同构） */
    private static final Pattern P_AREA = Pattern.compile(
            "(?i)^([IMQ])([BWD]?)((?:\\d+))(?:\\.(\\d+))?$");

    @Override
    public String protocol() {
        return PROTOCOL_S7;
    }

    @Override
    public Map<String, Object> read(Map<String, Object> config, List<ApiPoint> points) throws Exception {
        String endpoint = str(config.get("endpoint"));
        if (endpoint == null || endpoint.isBlank()) {
            throw new IllegalArgumentException("S7 连接串（endpoint）不能为空！");
        }
        String host = endpoint;
        int port = intOf(config.get("port"), 102);
        int colon = endpoint.lastIndexOf(':');
        if (colon > 0) {
            host = endpoint.substring(0, colon);
            port = Integer.parseInt(endpoint.substring(colon + 1).trim());
        }
        int rack = intOf(config.get("rack"), 0);
        int slot = intOf(config.get("slot"), 1);

        S7Connector connector = S7ConnectorFactory.buildTCPConnector()
                .withHost(host).withPort(port).withRack(rack).withSlot(slot).build();
        try {
            Map<String, Object> row = new HashMap<>();
            for (ApiPoint p : points) {
                row.put(p.getFieldKey(), IndustrialValues.scaled(p, readPoint(connector, p)));
            }
            return row;
        } finally {
            try {
                connector.close();
            } catch (Exception e) {
                log.warn("[INDUSTRIAL] S7 断开连接失败 {}", endpoint, e);
            }
        }
    }

    private Object readPoint(S7Connector connector, ApiPoint p) throws Exception {
        String addr = p.getAddress() == null ? "" : p.getAddress().trim();
        if (addr.isEmpty()) {
            throw new IllegalArgumentException("位号 [" + p.getPointCode() + "] 缺少协议地址！");
        }
        DaveArea area;
        int areaNumber = 0;
        int size;
        int offset;
        Integer bit = null;

        Matcher m = P_DB.matcher(addr);
        if (m.matches()) {
            areaNumber = Integer.parseInt(m.group(1));
            area = DaveArea.DB;
            char w = Character.toUpperCase(m.group(2).charAt(0));
            offset = Integer.parseInt(m.group(3));
            bit = m.group(4) == null ? null : Integer.parseInt(m.group(4));
            size = switch (w) {
                case 'X' -> 1;
                case 'B' -> 1;
                case 'W' -> 2;
                default -> 4;
            };
        } else {
            m = P_AREA.matcher(addr);
            if (!m.matches()) {
                throw new IllegalArgumentException("位号 [" + p.getPointCode()
                        + "] S7 地址不合法：" + addr + "（示例 DB1.DBW2 / MW12 / I0.0）");
            }
            area = switch (Character.toUpperCase(m.group(1).charAt(0))) {
                case 'M' -> DaveArea.FLAGS;
                case 'I' -> DaveArea.INPUTS;
                default -> DaveArea.OUTPUTS;
            };
            String width = m.group(2).isBlank() ? "" : m.group(2).toUpperCase();
            offset = Integer.parseInt(m.group(3));
            bit = m.group(4) == null ? null : Integer.parseInt(m.group(4));
            size = switch (width) {
                case "B" -> 1;
                case "W" -> 2;
                case "D" -> 4;
                default -> bit == null ? 2 : 1;
            };
        }
        String type = p.getDataType() == null ? "float" : p.getDataType().trim().toLowerCase();
        byte[] data = connector.read(area, areaNumber, size, offset);
        if (data == null || data.length < size) {
            throw new IllegalStateException("位号 [" + p.getPointCode() + "] S7 读取字节数不足："
                    + (data == null ? 0 : data.length) + "/" + size);
        }
        if ("bool".equals(type)) {
            if (bit == null) {
                throw new IllegalArgumentException("位号 [" + p.getPointCode() + "] bool 类型须使用位地址（如 DB1.DBX0.3 / M10.1）！");
            }
            return (data[0] & (1 << bit)) != 0;
        }
        if (bit != null) {
            throw new IllegalArgumentException("位号 [" + p.getPointCode() + "] 位地址仅支持 bool 类型！");
        }
        return switch (type) {
            case "int" -> switch (size) {
                case 1 -> (int) data[0];
                case 2 -> (int) ((short) (((data[0] & 0xFF) << 8) | (data[1] & 0xFF)));
                default -> ((data[0] & 0xFF) << 24) | ((data[1] & 0xFF) << 16)
                        | ((data[2] & 0xFF) << 8) | (data[3] & 0xFF);
            };
            case "float" -> {
                if (size != 4) {
                    throw new IllegalArgumentException("位号 [" + p.getPointCode() + "] float 须 4 字节地址（DBD/MD/ID/QD）！");
                }
                int bits = ((data[0] & 0xFF) << 24) | ((data[1] & 0xFF) << 16)
                        | ((data[2] & 0xFF) << 8) | (data[3] & 0xFF);
                yield BigDecimal.valueOf(Float.intBitsToFloat(bits));
            }
            default -> throw new IllegalArgumentException("位号 [" + p.getPointCode()
                    + "] S7 暂不支持数据类型：" + type + "（仅 bool/int/float）");
        };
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
