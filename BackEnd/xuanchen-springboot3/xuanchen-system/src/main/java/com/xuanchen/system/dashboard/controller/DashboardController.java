package com.xuanchen.system.dashboard.controller;

import com.xuanchen.common.entity.Result;
import com.xuanchen.common.service.IAuthServiceCommon;
import com.xuanchen.common.utils.StringUtil;
import com.xuanchen.system.dashboard.service.IDashboardService;
import com.xuanchen.system.dashboard.vo.DashboardCalendarVO;
import com.xuanchen.system.dashboard.vo.LoginTrendVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * 控制器-->工作台聚合数据
 *
 * <p>数据按当前登录用户裁剪：公告/待办为本人数据，登录趋势为全系统口径
 * （与"系统监控→登录日志"一致，普通用户可看次数、看不到他人明细）。</p>
 *
 * @author XuanChen
 * @date 2026-10-23
 */
@RestController
@RequestMapping("/dashboard")
public class DashboardController {

    @Autowired
    private IDashboardService dashboardService;
    @Autowired
    private IAuthServiceCommon authServiceCommon;

    /**
     * 工作台汇总
     *
     * @param refresh 是否跳过 60 秒缓存并重建（工作台内标记已读 / 待办变更后传 1）
     * @param request 请求
     * @return 汇总数据
     */
    @GetMapping("/summary")
    public Result<Map<String, Object>> summary(
            @RequestParam(name = "refresh", required = false, defaultValue = "false") boolean refresh,
            HttpServletRequest request) {
        String userName = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        if (StringUtil.isEmpty(userName)) {
            return Result.unauthorized("未登录或登录已过期，请重新登录！");
        }
        return Result.success(dashboardService.summary(userName, refresh));
    }

    /**
     * 近 7 日登录趋势
     *
     * @return 按天升序
     */
    @GetMapping("/loginTrend")
    public Result<List<LoginTrendVO>> loginTrend() {
        return Result.success(dashboardService.loginTrend());
    }

    /**
     * 工作台日历事项（指定月份）
     *
     * @param month   月份（yyyy-MM，缺省当月）
     * @param request 请求
     * @return 事项列表
     */
    @GetMapping("/calendar")
    public Result<List<DashboardCalendarVO>> calendar(
            @RequestParam(name = "month", required = false) String month,
            HttpServletRequest request) {
        String userName = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        if (StringUtil.isEmpty(userName)) {
            return Result.unauthorized("未登录或登录已过期，请重新登录！");
        }
        // 缺省当月；格式非法也回退当月，避免 parse 异常
        if (StringUtil.isEmpty(month) || !month.matches("\\d{4}-\\d{2}")) {
            month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
        }
        return Result.success(dashboardService.calendar(userName, month));
    }
}
