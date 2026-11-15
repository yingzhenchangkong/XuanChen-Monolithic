package com.xuanchen.common.job.core;

/**
 * 任务执行器 SPI。
 *
 * <p>所有被 {@link com.xuanchen.common.job.annotation.XcJob} 标注的 Bean 实现本接口，
 * 由统一调度器（{@code JobDispatcher} + {@code JobRunner}）在到期时调用。
 * 实现类只需关心业务动作，加锁 / 记日志 / 超时 / 重试 / 死信 / 告警由框架统一完成。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
public interface JobHandler {

    /**
     * 执行任务。
     *
     * @param ctx 执行上下文（含 jobCode、triggerType、params、sysJob 快照等）
     * @throws Exception 任何异常都视为本次执行失败，由框架决定重试 / 死信
     */
    void execute(JobExecutionContext ctx) throws Exception;
}
