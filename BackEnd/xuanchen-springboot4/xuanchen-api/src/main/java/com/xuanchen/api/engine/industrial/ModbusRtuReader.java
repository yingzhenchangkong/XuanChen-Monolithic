package com.xuanchen.api.engine.industrial;

import com.ghgande.j2mod.modbus.facade.AbstractModbusMaster;
import com.ghgande.j2mod.modbus.facade.ModbusSerialMaster;
import com.ghgande.j2mod.modbus.procimg.InputRegister;
import com.ghgande.j2mod.modbus.procimg.Register;
import com.ghgande.j2mod.modbus.util.BitVector;
import com.ghgande.j2mod.modbus.util.SerialParameters;
import com.xuanchen.api.entity.ApiPoint;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 读取器-->Modbus RTU（串口，j2mod 3.x + jSerialComm 2.10.4）
 * endpoint 为串口名（如 COM3 / /dev/ttyUSB0）；串口参数在 protocol_config 中：
 * <pre>
 * {"protocol":"modbusrtu","endpoint":"COM3","unitId":1,
 *  "baudRate":9600,"dataBits":8,"stopBits":1,"parity":"N","timeoutMs":1000}
 * </pre>
 * parity: N=无 / E=偶 / O=奇；stopBits: 1 或 2。
 * address 语法与 Modbus TCP 一致：HR:100 / IR:100 / CO:0 / DI:0（裸数字=HR）。
 *
 * @author XuanChen
 * @date 2026-11-30
 */
@Slf4j
@Component
public class ModbusRtuReader implements IndustrialReader {

    @Override
    public String protocol() {
        return PROTOCOL_MODBUSRTU;
    }

    @Override
    public Map<String, Object> read(Map<String, Object> config, List<ApiPoint> points) throws Exception {
        String port = str(config.get("endpoint"));
        if (port == null || port.isBlank()) {
            throw new IllegalArgumentException("Modbus RTU 串口（endpoint）不能为空！");
        }
        SerialParameters sp = new SerialParameters();
        sp.setPortName(port.trim());
        sp.setBaudRate(intOf(config.get("baudRate"), 9600));
        sp.setDatabits(intOf(config.get("dataBits"), 8));
        sp.setStopbits(intOf(config.get("stopBits"), 1));
        sp.setParity(parityOf(config.get("parity")));
        sp.setFlowControlIn(0);
        sp.setFlowControlOut(0);
        sp.setEncoding("UTF-8");

        int unitId = intOf(config.get("unitId"), 1);
        ModbusSerialMaster master = new ModbusSerialMaster(sp);
        master.setTimeout(intOf(config.get("timeoutMs"), 1000));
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
                log.warn("[INDUSTRIAL] Modbus RTU 断开串口失败 {}: {}", port, e.getMessage());
            }
        }
    }

    private Object readPoint(AbstractModbusMaster master, int unitId, ApiPoint p) throws Exception {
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
                    + "] Modbus RTU 暂不支持数据类型：" + type + "（仅 bool/int/float）");
        };
    }

    private Object registers(InputRegister[] regs, ApiPoint p, String type) {
        if ("bool".equals(type)) {
            return regs[0].getValue() != 0;
        }
        if ("int".equals(type)) {
            return (short) regs[0].getValue();
        }
        byte[] b0 = ((Register) regs[0]).toBytes();
        byte[] b1 = ((Register) regs[1]).toBytes();
        int bits = ((b0[0] & 0xFF) << 24) | ((b0[1] & 0xFF) << 16) | ((b1[0] & 0xFF) << 8) | (b1[1] & 0xFF);
        return BigDecimal.valueOf(Float.intBitsToFloat(bits));
    }

    /** j2mod 校验位编码：0=无 / 1=偶 / 2=奇（与 SerialParameters 内部常量一致） */
    private static int parityOf(Object o) {
        String p = o == null ? "N" : String.valueOf(o).trim().toUpperCase();
        return switch (p) {
            case "E", "EVEN" -> 1;
            case "O", "ODD" -> 2;
            default -> 0;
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
