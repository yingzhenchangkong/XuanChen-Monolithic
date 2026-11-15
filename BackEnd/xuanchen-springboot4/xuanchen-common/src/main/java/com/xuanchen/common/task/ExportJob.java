package com.xuanchen.common.task;

import java.nio.file.Path;
import java.util.function.LongConsumer;

/**
 * 导出任务作业：把数据写入指定的临时文件（由框架创建），过程中通过 rows 回调汇报已处理行数。
 *
 * <p>作业在后台线程执行，不要在其中读写 HttpServletRequest；MyBatis mapper/service
 * 均可在工作线程安全调用（无事务上下文时按 SQL 自动提交）。</p>
 *
 * @author XuanChen
 * @date 2026-11-12
 */
@FunctionalInterface
public interface ExportJob {

    /**
     * 执行导出
     *
     * @param tempFile 目标临时文件（框架保证目录存在，任务结束后由框架删除）
     * @param rows     已处理行数汇报回调（每批调用一次）
     */
    void produce(Path tempFile, LongConsumer rows) throws Exception;
}
