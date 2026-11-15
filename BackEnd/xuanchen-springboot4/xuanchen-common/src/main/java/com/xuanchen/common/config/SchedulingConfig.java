package com.xuanchen.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 全局定时任务开关。
 *
 * <p>原先声明在 xuanchen-filemanage 的 ScheduleConfig 里，导致 common 层的
 * CacheSupport 等调度任务必须依赖业务模块才能生效（一旦裁剪 filemanage，
 * 所有 @Scheduled 会静默失效且无任何告警）。调度属于基础设施，统一收敛到 common。
 *
 * <p>调度线程池大小由 spring.task.scheduling.pool.size 配置（见 application-common.yml），
 * 默认 4，避免 Spring Boot 默认单线程池让多个任务串行相互阻塞。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
