package com.xuanchen.api.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 实体类-->数据接口服务-开放接入方
 * 外部系统以 appKey + HMAC 签名调用 /open/api/{apiCode}；
 * app_secret 仅在创建/重置时明文返回一次，库中存明文（内网低代码平台，加密收益有限，重置即可轮换）。
 *
 * @author XuanChen
 * @date 2026-11-14
 */
@Data
@TableName("api_consumer")
public class ApiConsumer implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键（雪花，字符串存储）
     */
    private String id;

    /**
     * 应用Key（公开标识，请求头 X-App-Key）
     */
    private String appKey;

    /**
     * 应用密钥（HMAC-SHA256 签名密钥）
     */
    private String appSecret;

    /**
     * 应用名称
     */
    private String appName;

    /**
     * 状态（0停用，1启用）
     */
    private Integer status;

    /**
     * 每分钟最大调用次数（0=不限）
     */
    private Integer rateLimit;

    /**
     * 备注
     */
    private String remark;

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
