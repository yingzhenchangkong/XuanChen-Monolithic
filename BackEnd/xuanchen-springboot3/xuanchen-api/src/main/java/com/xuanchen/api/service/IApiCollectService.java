package com.xuanchen.api.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xuanchen.api.entity.ApiCollect;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 服务-->数据接口服务-采集任务（游标/重试/TTL 增强采集）
 *
 * @author XuanChen
 * @date 2026-11-14
 */
public interface IApiCollectService {

    /**
     * 任务分页列表
     */
    Page<ApiCollect> pageList(long pageNo, long pageSize, String name, String apiCode, Integer enabled);

    /**
     * 新建/编辑采集任务（保存时按 cron 计算下次执行时间）
     *
     * @param sourceType     采集来源（api=接口链路 / industrial=工业直采）
     * @param protocolConfig 工业协议配置 JSON（industrial 必填）
     */
    ApiCollect saveTask(String id, String name, String apiCode, String cron, Integer enabled,
                        String cursorField, String cursorParam, String cursorValue,
                        Integer retryMax, Integer retryBackoff, Integer ttlDays, String remark,
                        String sourceType, String protocolConfig, String username);

    /**
     * 删除任务（逻辑删）
     */
    void deleteTask(String id, String username);

    /**
     * 手动执行一次（与调度共用执行与状态推进逻辑）
     */
    Map<String, Object> runOnce(String id, String username);

    /**
     * 执行单个任务：游标注入 → 调用执行引擎 → 游标推进 → 成败状态落库。
     * 失败抛 IllegalStateException（状态已落库，调用方按需捕获）。
     */
    Map<String, Object> runTask(ApiCollect task, LocalDateTime now);

    /**
     * 供调度器批量取到期任务（enabled=1 且 next_run_time<=now）
     */
    List<ApiCollect> listDueTasks(LocalDateTime now);

    /**
     * 配置了 TTL 的任务清单（每日清理用）
     */
    List<ApiCollect> listTtlTasks();

    /**
     * 采集统计（任务概览 + 指定天数内采集执行趋势/慢接口/失败TOP）
     */
    Map<String, Object> stats(int days);

    /**
     * 死信任务分页（连续失败超过重试上限，调度已跳过）
     */
    Page<ApiCollect> deadPage(long pageNo, long pageSize, String name, String apiCode, Integer enabled);

    /**
     * 死信重放：重置死信标志与失败计数并立即执行一次（失败会按退避重新计数）
     */
    Map<String, Object> replay(String id, String username);

    /**
     * 恢复调度：仅重置死信标志与失败计数，等待 cron 到点自然执行
     */
    void revive(String id, String username);

    /**
     * 重置边缘上报密钥（明文仅此一次返回；空=未启用）
     */
    String resetIngestKey(String id, String username);

    /**
     * 边缘网关上报：密钥校验（常时比较）→ 限流 → 行级落 api_data
     * → Redis 最新值层；返回写入行数等摘要
     */
    Map<String, Object> ingest(String taskId, String ingestKey, List<Object> rows);
}
