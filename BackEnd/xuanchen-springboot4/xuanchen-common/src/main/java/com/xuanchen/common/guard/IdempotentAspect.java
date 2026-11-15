package com.xuanchen.common.guard;

import com.xuanchen.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;
import java.util.UUID;

/**
 * {@link Idempotent} 切面：SET NX EX 抢占幂等令牌，重复提交直接拒绝。
 *
 * <p>拒绝方式抛 {@link BusinessException}（code=429），由全局异常处理器统一转成
 * 错误响应；业务异常时立即释放令牌允许修正后重试，业务成功则保留到窗口结束。
 *
 * @author XuanChen
 * @date 2026-11-12
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class IdempotentAspect {

    private final StringRedisTemplate stringRedisTemplate;
    private final GuardIdentityResolver identityResolver;

    @Around("@annotation(idempotent)")
    public Object around(ProceedingJoinPoint pjp, Idempotent idempotent) throws Throwable {
        String key = "xc:idempotent:" + signature(pjp) + ":" + identityResolver.resolve(idempotent.scope());
        String holder = UUID.randomUUID().toString();

        Boolean ok;
        try {
            ok = stringRedisTemplate.opsForValue()
                    .setIfAbsent(key, holder, idempotent.windowSeconds(), TimeUnit.SECONDS);
        } catch (Exception e) {
            // Redis 故障 fail-open：放行本次请求，并发风险由业务侧状态校验/唯一约束兜底
            log.error("幂等令牌写入失败，放行请求 key={}", key, e);
            return pjp.proceed();
        }
        if (!Boolean.TRUE.equals(ok)) {
            log.info("幂等拦截：{} key={}", idempotent.message(), key);
            throw new BusinessException(429, idempotent.message());
        }

        try {
            return pjp.proceed();
        } catch (Throwable t) {
            // 业务异常：立即释放，允许用户修正参数后马上重试；成功则保留到窗口结束防连点
            try {
                stringRedisTemplate.delete(key);
            } catch (Exception e) {
                log.warn("幂等令牌释放失败，将于 {} 秒后自然过期 key={}", idempotent.windowSeconds(), key, e);
            }
            throw t;
        }
    }

    private String signature(ProceedingJoinPoint pjp) {
        return pjp.getSignature().getDeclaringType().getSimpleName()
                + "#" + pjp.getSignature().getName();
    }
}
