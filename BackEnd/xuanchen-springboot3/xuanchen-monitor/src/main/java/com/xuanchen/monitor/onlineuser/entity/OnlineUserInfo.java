package com.xuanchen.monitor.onlineuser.entity;

import lombok.Data;

import java.io.Serializable;

/**
 * 实体类-->在线用户信息
 *
 * @author XuanChen
 * @date 2026-01-29
 */
@Data
public class OnlineUserInfo implements Serializable {
    private static final long serialVersionUID = 1L;
    /**
     * 主键
     */
    private String id;
    /**
     * 用户名
     */
    private String userName;
    /**
     * 昵称
     */
    private String nickName;
    /**
     * 手机
     */
    private String mobile;
    /**
     * 邮箱
     */
    private String email;
    /**
     * 头像
     */
    private String avatar;
    /**
     * 令牌
     */
    private String token;
    /**
     * 登录 IP
     */
    private String ip;
    /**
     * 会话 ID（贯穿该会话的访问令牌轮换，与"记住我"刷新令牌绑定）
     */
    private String sessionId;
    /**
     * 终端类型（PC / 移动端 / 未知）
     */
    private String deviceType;
}
