package com.xuanchen.api.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 实体类-->数据接口服务-工业采集位号
 * 任务内唯一（uk_point_task_code）；address 为协议地址：
 * OPC UA NodeId（ns=2;s=xxx）/ Modbus（HR:100、IR:100、CO:0、DI:0，裸数字=保持寄存器）/
 * S7（DB1.DBX0.3、DB1.DBW2、MW12、I0.0 等）；field_key 决定输出行 JSON 的键名。
 *
 * @author XuanChen
 * @date 2026-11-14
 */
@Data
@TableName("api_point")
public class ApiPoint implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键（雪花，字符串存储）
     */
    private String id;

    /**
     * 所属采集任务（api_collect.id）
     */
    private String taskId;

    /**
     * 位号编码（任务内唯一，如 TIC_101.PV）
     */
    private String pointCode;

    /**
     * 位号名称
     */
    private String pointName;

    /**
     * 协议地址
     */
    private String address;

    /**
     * 映射到采集行 JSON 的字段名
     */
    private String fieldKey;

    /**
     * 数据类型（bool/int/float/string）
     */
    private String dataType;

    /**
     * 线性缩放系数（原始值×scale）
     */
    private BigDecimal scale;

    /**
     * 线性偏移（结果+offset）
     */
    private BigDecimal offset;

    /**
     * 死区（与上次值偏差≤dead_zone 时沿用上次值上报，抑制抖动）
     */
    private BigDecimal deadZone;

    /**
     * 工程单位（℃/MPa/kW…）
     */
    private String unit;

    /**
     * 是否启用（0停用，1启用）
     */
    private Integer enabled;

    /**
     * 删除状态（0正常，1已删除）
     */
    @TableLogic
    private Integer delFlag;

    /**
     * 创建人
     */
    private String createBy;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    /**
     * 更新人
     */
    private String updateBy;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;
}
