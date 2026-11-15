package com.xuanchen.api.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 实体类-->数据接口服务-接入方授权
 * 应用可调用的接口白名单（app_key + api_code 唯一），expire_time 空=永久授权。
 *
 * @author XuanChen
 * @date 2026-11-14
 */
@Data
@TableName("api_grant")
public class ApiGrant implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键（雪花，字符串存储）
     */
    private String id;

    /**
     * 应用Key
     */
    private String appKey;

    /**
     * 接口编码
     */
    private String apiCode;

    /**
     * 过期时间（空=永久）
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime expireTime;

    /**
     * 创建人
     */
    private String createBy;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
}
