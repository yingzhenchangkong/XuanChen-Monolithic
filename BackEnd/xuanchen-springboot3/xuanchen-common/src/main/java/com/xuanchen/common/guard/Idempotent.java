package com.xuanchen.common.guard;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 幂等防重复提交。
 *
 * <p>标注在写接口方法上：方法进入时以 {@code xc:idempotent:<类#方法>:<身份>} 为键
 * SET NX EX 抢占幂等令牌——窗口期内同一用户/IP 的重复调用直接拒绝；业务抛异常时
 * 立即释放令牌允许修正后重试，业务成功则保留到窗口结束（防连点/防重放）。
 *
 * <p>语义边界：
 * <ul>
 *   <li>Redis 故障时 fail-open 放行（不阻断正常业务），多副本并发风险由业务侧
 *       状态校验/唯一约束兜底；</li>
 *   <li>只防「短时间内重复提交」，不替代业务幂等设计（如按单号判重）。</li>
 * </ul>
 *
 * @author XuanChen
 * @date 2026-11-12
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Idempotent {

    /** 幂等窗口（秒）：业务成功后该窗口内同身份重复调用被拒绝 */
    int windowSeconds() default 8;

    /** 作用维度，默认按当前登录用户 */
    GuardScope scope() default GuardScope.USER;

    /** 拒绝时的提示语 */
    String message() default "操作处理中，请勿重复提交！";
}
