package com.xuanchen.system.sysnotice.service;

import com.xuanchen.system.sysnotice.dto.NoticeIssueDTO;

/**
 * Service --> 通知发布（立即 / 定时 / 定向范围）。
 * <p>发布主流程、范围解析、到点发布、撤销恢复全部收敛在此，
 * Controller 与定时任务共用同一套逻辑，避免两处实现漂移。</p>
 *
 * @author XuanChen
 * @date 2026-11-10
 */
public interface ISysNoticePublishService {

    /**
     * 创建通知：立即发布时同步生成接收人状态行并推送；定时发布只落主表与范围表，
     * 状态置为「待发布」，由 NoticeScheduleTask 到点后再展开接收人。
     *
     * @param dto 发布入参
     * @return 给前端展示的结果文案
     */
    String issue(NoticeIssueDTO dto);

    /**
     * 定时任务调用：发布一条到点的待发布通知（非到期或非待发布状态静默跳过）。
     *
     * @param noticeId 通知ID
     */
    void publishDue(String noticeId);

    /**
     * 管理员手动「立即发布」：忽略定时时间，立即发布待发布通知。
     *
     * @param noticeId 通知ID
     */
    void publishNow(String noticeId);

    /**
     * 取消定时发布（待发布 -> 已取消定时），不生成任何接收人状态行。
     *
     * @param noticeId 通知ID
     */
    void cancelSchedule(String noticeId);

    /**
     * 撤销已发布通知（已发布 -> 已撤销）。
     *
     * @param noticeId 通知ID
     */
    void revoke(String noticeId);

    /**
     * 恢复已撤销通知（已撤销 -> 已发布）。
     *
     * @param noticeId 通知ID
     */
    void restore(String noticeId);

    /**
     * 拼接某条通知的接收范围显示文本。
     *
     * @param noticeId 通知ID
     * @return 如「全部人员」「研发部、管理员、张三」
     */
    String targetSummary(String noticeId);
}
