package com.xuanchen.common.guard;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 接口限流（固定窗口计数）。
 *
 * <p>标注在易被刷/成本高的接口上（邮件发送、导出、开放查询等）：以
 * {@code xc:ratelimit:<类#方法>:<身份>:<窗口>} 为键原子自增并设窗口 TTL，
 * 窗口内计数超过 {@link #limit()} 即拒绝。复用 RedisUtil#incrWithExpire 的
 * Lua「自增+首次设TTL」，Redis 故障时计数返回 0（fail-open），不阻断业务。
 *
 * @author XuanChen
 * @date 2026-11-12
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {

    /** 固定窗口长度（秒） */
    int windowSeconds() default 60;

    /** 窗口内允许的最大调用次数（按身份维度） */
    int limit() default 30;

    /** 作用维度，默认按来源 IP */
    GuardScope scope() default GuardScope.IP;

    /** 超限时的提示语 */
    String message() default "请求过于频繁，请稍后再试！";
}
