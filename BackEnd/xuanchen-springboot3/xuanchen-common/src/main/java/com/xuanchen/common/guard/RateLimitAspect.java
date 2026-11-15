package com.xuanchen.common.guard;

import com.xuanchen.common.exception.BusinessException;
import com.xuanchen.common.utils.RedisUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

/**
 * {@link RateLimit} 切面：复用 RedisUtil#incrWithExpire 的 Lua 固定窗口计数。
 *
 * <p>窗口键含窗口长度（{@code ...:<窗口>}），同一方法不同窗口配置互不干扰；
 * Redis 故障时计数返回 0（fail-open），放行请求。
 *
 * @author XuanChen
 * @date 2026-11-12
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class RateLimitAspect {

    private final RedisUtil redisUtil;
    private final GuardIdentityResolver identityResolver;

    @Around("@annotation(rateLimit)")
    public Object around(ProceedingJoinPoint pjp, RateLimit rateLimit) throws Throwable {
        String window = String.valueOf(rateLimit.windowSeconds());
        String key = "xc:ratelimit:" + signature(pjp)
                + ":" + identityResolver.resolve(rateLimit.scope())
                + ":" + window;
        long count = redisUtil.incrWithExpire(key, rateLimit.windowSeconds());
        if (count > rateLimit.limit()) {
            log.info("限流拦截：{} key={} count={}/{}", rateLimit.message(), key, count, rateLimit.limit());
            throw new BusinessException(429, rateLimit.message());
        }
        return pjp.proceed();
    }

    private String signature(ProceedingJoinPoint pjp) {
        return pjp.getSignature().getDeclaringType().getSimpleName()
                + "#" + pjp.getSignature().getName();
    }
}
