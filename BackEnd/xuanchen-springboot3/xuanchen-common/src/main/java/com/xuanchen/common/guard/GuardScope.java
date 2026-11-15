package com.xuanchen.common.guard;

/**
 * 防护类注解（幂等/限流）的作用维度。
 *
 * @author XuanChen
 * @date 2026-11-12
 */
public enum GuardScope {
    /** 按当前登录用户（未登录回退到来源 IP） */
    USER,
    /** 按来源 IP */
    IP
}
