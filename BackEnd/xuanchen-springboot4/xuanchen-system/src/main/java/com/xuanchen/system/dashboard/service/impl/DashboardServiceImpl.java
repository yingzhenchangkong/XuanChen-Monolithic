package com.xuanchen.system.dashboard.service.impl;

import com.xuanchen.common.utils.JsonUtils;
import com.xuanchen.common.utils.RedisUtil;
import com.xuanchen.common.utils.StringUtil;
import com.xuanchen.system.dashboard.mapper.DashboardMapper;
import com.xuanchen.system.dashboard.service.IDashboardService;
import com.xuanchen.system.dashboard.vo.DashboardCalendarVO;
import com.xuanchen.system.dashboard.vo.DashboardNoticeVO;
import com.xuanchen.system.dashboard.vo.DashboardTodoVO;
import com.xuanchen.system.dashboard.vo.LoginTrendVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Service-->工作台聚合数据
 *
 * <p>工作台数据为高频只读聚合，接入短 TTL 缓存：summary 按用户名隔离 60 秒、
 * 登录趋势全系统口径 120 秒。纯 TTL 自然过期、不做写失效（数据可容忍分钟级延迟）；
 * Redis 故障或 JSON 解析失败一律降级直查数据库，不影响可用性。</p>
 *
 * @author XuanChen
 * @date 2026-10-23
 */
@Slf4j
@Service
public class DashboardServiceImpl implements IDashboardService {

    private static final int TREND_DAYS = 7;
    private static final DateTimeFormatter DAY_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /** 汇总缓存：按用户名隔离（公告/待办为本人数据） */
    private static final String CACHE_KEY_SUMMARY = "xc:dashboard:summary:";
    /** 登录趋势缓存：全系统口径，全局一份 */
    private static final String CACHE_KEY_TREND = "xc:dashboard:logintrend";
    /** 短缓存 TTL：纯 TTL 自然过期，不做写失效（工作台数据可容忍分钟级延迟） */
    private static final long SUMMARY_TTL_SECONDS = 60;
    private static final long TREND_TTL_SECONDS = 120;

    private static final TypeReference<Map<String, Object>> SUMMARY_TYPE =
            new TypeReference<Map<String, Object>>() {
            };
    private static final TypeReference<List<LoginTrendVO>> TREND_TYPE =
            new TypeReference<List<LoginTrendVO>>() {
            };

    @Autowired
    private DashboardMapper dashboardMapper;
    @Autowired
    private RedisUtil redisUtil;

    @Override
    public Map<String, Object> summary(String userName, boolean forceRefresh) {
        String cacheKey = CACHE_KEY_SUMMARY + userName;
        // 工作台内的标记已读 / 待办增删改会带 refresh=1，此时跳过读缓存并重建，
        // 否则 60 秒内列表仍是旧数据（数量与列表条数会和实际操作不一致）
        if (!forceRefresh) {
            Map<String, Object> cached = readCache(cacheKey, SUMMARY_TYPE);
            if (cached != null) {
                return cached;
            }
        }
        Map<String, Object> data = buildSummary(userName);
        writeCache(cacheKey, data, SUMMARY_TTL_SECONDS);
        return data;
    }

    @Override
    public List<LoginTrendVO> loginTrend() {
        List<LoginTrendVO> cached = readCache(CACHE_KEY_TREND, TREND_TYPE);
        if (cached != null) {
            return cached;
        }
        List<LoginTrendVO> data = buildLoginTrend();
        writeCache(CACHE_KEY_TREND, data, TREND_TTL_SECONDS);
        return data;
    }

    @Override
    public List<DashboardCalendarVO> calendar(String userName, String month) {
        // month 由 controller 校验为 yyyy-MM；日历数据随完成/恢复即时变化，不做缓存
        LocalDate monthBegin = LocalDate.parse(month + "-01");
        LocalDateTime beginTime = monthBegin.atStartOfDay();
        LocalDateTime endTime = monthBegin.plusMonths(1L).atStartOfDay();
        List<DashboardCalendarVO> todos = dashboardMapper.listCalendarTodo(userName, beginTime, endTime);
        List<DashboardCalendarVO> approves = dashboardMapper.listCalendarApprove(userName, beginTime, endTime);
        List<DashboardCalendarVO> notices = dashboardMapper.listCalendarNotice(userName, beginTime, endTime);
        List<DashboardCalendarVO> result = new ArrayList<>();
        if (todos != null) {
            result.addAll(todos);
        }
        if (approves != null) {
            result.addAll(approves);
        }
        if (notices != null) {
            result.addAll(notices);
        }
        return result;
    }

    private Map<String, Object> buildSummary(String userName) {
        LocalDateTime todayBegin = LocalDate.now().atStartOfDay();
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("unreadNoticeCount", dashboardMapper.countUnreadNotice(userName));
        map.put("pendingTodoCount", dashboardMapper.countPendingTodo(userName));
        map.put("todayLoginCount", dashboardMapper.countTodayLogin(todayBegin));

        // 不再截断条数：面板标题数量 = 列表条数，超出面板高度由前端滚动
        List<DashboardNoticeVO> notices = dashboardMapper.listUnreadNotice(userName);
        map.put("notices", notices == null ? new ArrayList<>() : notices);

        List<DashboardTodoVO> todos = dashboardMapper.listPendingTodo(userName);
        map.put("todos", todos == null ? new ArrayList<>() : todos);
        return map;
    }

    private List<LoginTrendVO> buildLoginTrend() {
        LocalDate today = LocalDate.now();
        LocalDateTime beginTime = today.minusDays(TREND_DAYS - 1L).atStartOfDay();
        LocalDateTime endTime = today.plusDays(1L).atStartOfDay();
        List<LoginTrendVO> listDb = dashboardMapper.countLoginGroupByDay(beginTime, endTime);

        // 按天补零：数据库无登录记录的日期也要有数据点，保证前端折线连续
        Map<String, Long> countByDay = new LinkedHashMap<>();
        if (listDb != null) {
            for (LoginTrendVO item : listDb) {
                countByDay.put(item.getDate(), item.getCount() == null ? 0L : item.getCount());
            }
        }
        List<LoginTrendVO> result = new ArrayList<>(TREND_DAYS);
        for (int i = 0; i < TREND_DAYS; i++) {
            LocalDate day = today.minusDays(TREND_DAYS - 1L - i);
            LoginTrendVO vo = new LoginTrendVO();
            vo.setDate(day.format(DAY_FORMATTER));
            vo.setCount(countByDay.getOrDefault(vo.getDate(), 0L));
            result.add(vo);
        }
        return result;
    }

    /**
     * 读缓存：Redis 故障或 JSON 解析失败一律按未命中处理，降级直查 DB。
     */
    private <T> T readCache(String key, TypeReference<T> type) {
        try {
            Object value = redisUtil.get(key);
            if (value instanceof String json && StringUtil.isNotEmpty(json)) {
                return JsonUtils.fromJson(json, type);
            }
        } catch (Exception e) {
            log.warn("[DASHBOARD] 读取工作台缓存失败，降级直查数据库 key={}", key);
        }
        return null;
    }

    /**
     * 写缓存：RedisUtil.set 内部已吞异常，这里不再包装。
     */
    private void writeCache(String key, Object data, long ttlSeconds) {
        try {
            redisUtil.set(key, JsonUtils.toJson(data), ttlSeconds);
        } catch (Exception e) {
            log.warn("[DASHBOARD] 写入工作台缓存失败 key={}", key);
        }
    }
}
