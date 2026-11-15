package com.xuanchen.api.engine.industrial;

import com.xuanchen.api.entity.ApiPoint;

import java.util.List;
import java.util.Map;

/**
 * SPI-->数据接口服务-工业协议读取器
 * 一次 read 产生一行：所有启用位号的 field_key → 工程值（已应用 scale/offset）。
 * 连接按读取周期建立并关闭（采集频率为分钟/秒级，短连接换取零连接泄漏风险）。
 *
 * <p>protocol_config 约定：
 * <pre>
 * opcua ：{"protocol":"opcua","endpoint":"opc.tcp://127.0.0.1:4840"}
 * modbus：{"protocol":"modbus","endpoint":"127.0.0.1:502","unitId":1}
 * s7    ：{"protocol":"s7","endpoint":"192.168.0.1","port":102,"rack":0,"slot":1}
 * </pre>
 *
 * @author XuanChen
 * @date 2026-11-14
 */
public interface IndustrialReader {

    String PROTOCOL_OPCUA = "opcua";
    String PROTOCOL_MODBUS = "modbus";
    String PROTOCOL_S7 = "s7";

    /**
     * 协议标识（opcua/modbus/s7）
     */
    String protocol();

    /**
     * 读取一个轮次，返回单行（field_key → 工程值）
     *
     * @param config 协议配置（protocol/endpoint/…）
     * @param points 启用位号列表（任务内）
     */
    Map<String, Object> read(Map<String, Object> config, List<ApiPoint> points) throws Exception;
}
