package com.xuanchen.system.dashboard.service;

import com.xuanchen.system.dashboard.vo.DashboardCalendarVO;
import com.xuanchen.system.dashboard.vo.LoginTrendVO;

import java.util.List;
import java.util.Map;

/**
 * Service接口-->工作台聚合数据
 *
 * @author XuanChen
 * @date 2026-10-23
 */
public interface IDashboardService {

    /**
     * 工作台汇总：未读公告数、待办数、今日登录数、全部未读公告、全部未完成待办
     * （列表不截断，由前端面板固定高度滚动承载）
     *
     * @param userName      登录名
     * @param forceRefresh  true=跳过读缓存并重建（标记已读 / 待办变更后前端主动刷新时用）
     * @return 汇总数据
     */
    Map<String, Object> summary(String userName, boolean forceRefresh);

    /**
     * 近 7 日登录趋势（缺日补零）
     *
     * @return 按天升序
     */
    List<LoginTrendVO> loginTrend();

    /**
     * 工作台日历事项（指定月份：个人待办按截止日期 + 待我审批按任务生成时间）
     *
     * @param userName 登录名
     * @param month    月份（yyyy-MM）
     * @return 事项列表
     */
    List<DashboardCalendarVO> calendar(String userName, String month);
}
