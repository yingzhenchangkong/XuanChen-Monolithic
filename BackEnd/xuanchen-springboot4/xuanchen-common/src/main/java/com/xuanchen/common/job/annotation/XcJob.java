package com.xuanchen.common.job.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 代码侧任务注册注解。
 *
 * <p>标注在 {@link com.xuanchen.common.job.core.JobHandler} 实现类上，应用启动后由
 * {@code JobRegistry} 扫描并写入 {@code sys_job}（仅补缺失，不覆盖 DBA 在页面改过的 cron）。
 * 调度策略默认值（超时 / 重试 / 退避 / 锁 TTL 等）在此声明，页面可覆盖。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface XcJob {

    /** 任务编码（唯一，如 fileClean / noticePublish） */
    String code();

    /** 任务名称 */
    String name();

    /**
     * 是否注册为独立 sys_job 行（默认 true）。
     * P2 业务镜像通用 handler（apiScheduleTask / apiCollectTask）设为 false：
     * 它们只作为镜像行（job_code=apiSchedule:&lt;id&gt; 等）的 handler 回退解析目标，
     * 自身不注册、不调度。
     */
    boolean register() default true;

    /** 分组：system / business / file / api / cache */
    String group() default "system";

    /** 1 系统运维任务，2 业务配置任务 */
    int type() default 1;

    /** Spring 6 位 cron；与 fixedDelayMs 二选一 */
    String cron() default "";

    /** 固定间隔（毫秒）；cron 为空时生效 */
    long fixedDelayMs() default 0;

    /** 是否启用 */
    boolean enabled() default true;

    /** 是否允许同任务并发（默认否） */
    boolean allowConcurrent() default false;

    /** 分布式锁 TTL（秒） */
    int lockTtlSeconds() default 300;

    /** 单次执行超时（秒） */
    int timeoutSeconds() default 300;

    /** 连续失败重试上限 */
    int retryMax() default 3;

    /** 退避基数（秒，指数，上限 1h） */
    int retryBackoffSeconds() default 60;

    /** 1 立即补跑 2 跳过本次 3 按最后时间顺延 */
    int misfirePolicy() default 1;

    /** 任务参数 JSON（如 {"taskId":"..."}） */
    String params() default "";

    /** 负责人（告警接收人） */
    String owner() default "";

    /** 备注 */
    String remark() default "";
}
