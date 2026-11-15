package com.xuanchen.system.dashboard.mapper;

import com.xuanchen.system.dashboard.vo.DashboardCalendarVO;
import com.xuanchen.system.dashboard.vo.DashboardNoticeVO;
import com.xuanchen.system.dashboard.vo.DashboardTodoVO;
import com.xuanchen.system.dashboard.vo.LoginTrendVO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Mapper-->工作台聚合查询
 *
 * <p>聚合涉及多模块表（sys_notice / sys_todo / log_login），单库直查，
 * 不引入模块间 Java 依赖；各 SQL 语义与来源模块保持一致：</p>
 * <ul>
 *     <li>未读公告：同 SysNoticeStatusMapper.getNoticeCountByUserName（status=1 且 read_status=0）</li>
 *     <li>登录统计：同 log_login 的成功登录（status=1）口径</li>
 * </ul>
 *
 * @author XuanChen
 * @date 2026-10-23
 */
public interface DashboardMapper {

    /**
     * 未读公告数
     *
     * @param userName 登录名
     * @return 未读数量
     */
    Integer countUnreadNotice(@Param("userName") String userName);

    /**
     * 未完成待办数
     *
     * @param userName 登录名
     * @return 数量
     */
    Integer countPendingTodo(@Param("userName") String userName);

    /**
     * 今日成功登录次数（全系统）
     *
     * @param beginTime 今日零点
     * @return 次数
     */
    Integer countTodayLogin(@Param("beginTime") LocalDateTime beginTime);

    /**
     * 全部未读公告（按发布时间倒序，不截断；工作台面板固定高度滚动展示）
     *
     * @param userName 登录名
     * @return 通知列表
     */
    List<DashboardNoticeVO> listUnreadNotice(@Param("userName") String userName);

    /**
     * 全部未完成待办（逾期置顶，其次按优先级 / 截止时间升序，不截断）
     *
     * @param userName 登录名
     * @return 待办列表
     */
    List<DashboardTodoVO> listPendingTodo(@Param("userName") String userName);

    /**
     * 区间内按天成功登录次数（缺日由 service 层补零）
     *
     * @param beginTime 起始时间（含）
     * @param endTime   结束时间（含）
     * @return 按天统计
     */
    List<LoginTrendVO> countLoginGroupByDay(@Param("beginTime") LocalDateTime beginTime,
                                            @Param("endTime") LocalDateTime endTime);

    /**
     * 区间内按截止日期标点的个人待办（含已完成，日历展示 + 勾选操作）
     *
     * @param userName  登录名
     * @param beginTime 起始时间（含）
     * @param endTime   结束时间（不含）
     * @return 日历事项
     */
    List<DashboardCalendarVO> listCalendarTodo(@Param("userName") String userName,
                                               @Param("beginTime") LocalDateTime beginTime,
                                               @Param("endTime") LocalDateTime endTime);

    /**
     * 区间内按任务生成时间标点的待我审批（bpm_task.status=1）
     *
     * @param userName  登录名
     * @param beginTime 起始时间（含）
     * @param endTime   结束时间（不含）
     * @return 日历事项
     */
    List<DashboardCalendarVO> listCalendarApprove(@Param("userName") String userName,
                                                  @Param("beginTime") LocalDateTime beginTime,
                                                  @Param("endTime") LocalDateTime endTime);

    /**
     * 区间内按发布时间标点的已发布公告（本人可见范围，含阅读状态）
     *
     * @param userName  登录名
     * @param beginTime 起始时间（含）
     * @param endTime   结束时间（不含）
     * @return 日历事项
     */
    List<DashboardCalendarVO> listCalendarNotice(@Param("userName") String userName,
                                                 @Param("beginTime") LocalDateTime beginTime,
                                                 @Param("endTime") LocalDateTime endTime);
}
