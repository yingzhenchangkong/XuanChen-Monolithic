package com.xuanchen.common.job.config;

import com.xuanchen.common.job.JobProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

/**
 * 统一调度线程池配置。
 *
 * <p>两个池分工：dispatch 池只负责「领取任务 + 落库 + 投递 worker」，不执行业务；
 * worker 池才真正执行 JobHandler，并对超时任务做 future.get(timeout) 控制，
 * 二者分离避免「外层任务占满线程、内层任务拿不到线程」的死锁。
 * 优雅停机：等待在途任务最多 30s，避免 RUNNING 僵尸日志。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
@Configuration
public class JobConfiguration {

    @Bean("xcJobDispatchExecutor")
    public ThreadPoolTaskExecutor xcJobDispatchExecutor(JobProperties props) {
        ThreadPoolTaskExecutor e = new ThreadPoolTaskExecutor();
        e.setCorePoolSize(Math.max(2, props.getExecutorCore() / 2));
        e.setMaxPoolSize(Math.max(4, props.getExecutorMax() / 2));
        e.setQueueCapacity(props.getExecutorQueue());
        e.setThreadNamePrefix("xc-job-");
        e.setWaitForTasksToCompleteOnShutdown(true);
        e.setAwaitTerminationSeconds(30);
        e.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        e.setDaemon(true);
        e.initialize();
        return e;
    }

    @Bean("xcJobWorkerExecutor")
    public ThreadPoolTaskExecutor xcJobWorkerExecutor(JobProperties props) {
        ThreadPoolTaskExecutor e = new ThreadPoolTaskExecutor();
        e.setCorePoolSize(props.getExecutorCore());
        e.setMaxPoolSize(props.getExecutorMax());
        e.setQueueCapacity(props.getExecutorQueue());
        e.setThreadNamePrefix("xc-job-w-");
        e.setWaitForTasksToCompleteOnShutdown(true);
        e.setAwaitTerminationSeconds(30);
        e.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        e.setDaemon(true);
        e.initialize();
        return e;
    }
}
