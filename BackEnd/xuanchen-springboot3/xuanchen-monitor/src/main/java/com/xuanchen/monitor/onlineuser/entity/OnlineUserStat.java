package com.xuanchen.monitor.onlineuser.entity;

import lombok.Data;

import java.io.Serializable;

/**
 * 在线用户统计-->概览卡片
 * 口径为「全局在线会话数」，与列表的筛选条件无关
 *
 * @author XuanChen
 * @date 2026-11-13
 */
@Data
public class OnlineUserStat implements Serializable {
    private static final long serialVersionUID = 1L;
    /**
     * 当前在线总数（会话数，非去重人数）
     */
    private long total;
    /**
     * PC 终端会话数
     */
    private long pc;
    /**
     * 移动端会话数
     */
    private long mobile;
    /**
     * 终端类型未知（历史会话无元数据）的会话数
     */
    private long unknown;
}
