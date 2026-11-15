package com.xuanchen.api.engine.industrial;

import com.ghgande.j2mod.modbus.facade.ModbusTCPMaster;
import com.ghgande.j2mod.modbus.procimg.InputRegister;
import com.ghgande.j2mod.modbus.procimg.Register;
import com.ghgande.j2mod.modbus.util.BitVector;
import com.xuanchen.api.entity.ApiPoint;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 读取器-->Modbus TCP（j2mod 3.x，因 modbus4j 未发布到 Maven Central 改用）
 * address 语法：HR:100（保持寄存器，裸数字同义）/ IR:100（输入寄存器）/
 * CO:0（线圈）/ DI:0（离散输入）。
 * 数据类型：bool=CO/DI 位（HR/IR 上取 !=0）；int=1 个寄存器（16 位有符号）；
 * float=连续 2 个寄存器（IEEE 754 大端，Modbus 标准）；string 不支持。
 *
 * @author XuanChen
 * @date 2026-11-14
 */
@Slf4j
@Component
public class ModbusReader implements IndustrialReader {

    @Override
    public String protocol() {
        return PROTOCOL_MODBUS;
    }

    @Override
    public Map<String, Object> read(Map<String, Object> config, List<ApiPoint> points) throws Exception {
        String endpoint = str(config.get("endpoint"));
        if (endpoint == null || endpoint.isBlank()) {
            throw new IllegalArgumentException("Modbus 连接串（endpoint）不能为空！");
        }
        String host = endpoint;
        int port = 502;
        int colon = endpoint.lastIndexOf(':');
        if (colon > 0) {
            host = endpoint.substring(0, colon);
            port = Integer.parseInt(endpoint.substring(colon + 1).trim());
        }
        int unitId = intOf(config.get("unitId"), 1);

        ModbusTCPMaster master = new ModbusTCPMaster(host, port);
        try {
            master.connect();
            Map<String, Object> row = new HashMap<>();
            for (ApiPoint p : points) {
                row.put(p.getFieldKey(), IndustrialValues.scaled(p, readPoint(master, unitId, p)));
            }
            return row;
        } finally {
            try {
                master.disconnect();
            } catch (Exception e) {
                log.warn("[INDUSTRIAL] Modbus 断开连接失败 {}:{}", host, port, e);
            }
        }
    }

    private Object readPoint(ModbusTCPMaster master, int unitId, ApiPoint p) throws Exception {
        String addr = p.getAddress() == null ? "" : p.getAddress().trim().toUpperCase();
        if (addr.isEmpty()) {
            throw new IllegalArgumentException("位号 [" + p.getPointCode() + "] 缺少协议地址！");
        }
        String kind = "HR";
        int ref;
        int colon = addr.indexOf(':');
        if (colon > 0) {
            kind = addr.substring(0, colon);
            ref = Integer.parseInt(addr.substring(colon + 1).trim());
        } else {
            ref = Integer.parseInt(addr);
        }
        String type = p.getDataType() == null ? "float" : p.getDataType().trim().toLowerCase();
        switch (kind) {
            case "CO" -> {
                BitVector bv = master.readCoils(unitId, ref, 1);
                return bv.getBit(0);
            }
            case "DI" -> {
                BitVector bv = master.readInputDiscretes(unitId, ref, 1);
                return bv.getBit(0);
            }
            case "HR" -> {
                return registers(master.readMultipleRegisters(unitId, ref, regCount(p, type)), p, type);
            }
            case "IR" -> {
                return registers(master.readInputRegisters(unitId, ref, regCount(p, type)), p, type);
            }
            default -> throw new IllegalArgumentException("位号 [" + p.getPointCode()
                    + "] 地址前缀不合法：" + kind + "（仅支持 HR/IR/CO/DI）");
        }
    }

    private int regCount(ApiPoint p, String type) {
        return switch (type) {
            case "bool", "int" -> 1;
            case "float" -> 2;
            default -> throw new IllegalArgumentException("位号 [" + p.getPointCode()
                    + "] Modbus 暂不支持数据类型：" + type + "（仅 bool/int/float）");
        };
    }

    private Object registers(InputRegister[] regs, ApiPoint p, String type) {
        if ("bool" == type || "bool".equals(type)) {
            return regs[0].getValue() != 0;
        }
        if ("int".equals(type)) {
            return (short) regs[0].getValue();
        }
        //float：两个寄存器按大端拼接为 32 位 IEEE 754
        byte[] b0 = ((Register) regs[0]).toBytes();
        byte[] b1 = ((Register) regs[1]).toBytes();
        int bits = ((b0[0] & 0xFF) << 24) | ((b0[1] & 0xFF) << 16) | ((b1[0] & 0xFF) << 8) | (b1[1] & 0xFF);
        return BigDecimal.valueOf(Float.intBitsToFloat(bits));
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
