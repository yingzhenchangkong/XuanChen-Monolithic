package com.xuanchen.ai.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.xuanchen.ai.config.AiProperties;
import com.xuanchen.ai.entity.LogAiWebSearch;
import com.xuanchen.ai.entity.LogAiWebSearchAttempt;
import com.xuanchen.ai.kb.rag.WebSearchAuditContext;
import com.xuanchen.ai.kb.rag.WebSearchOutcome;
import com.xuanchen.ai.mapper.LogAiWebSearchAttemptMapper;
import com.xuanchen.ai.mapper.LogAiWebSearchMapper;
import com.xuanchen.ai.service.ILogAiWebSearchService;
import com.xuanchen.common.utils.JsonUtils;
import com.xuanchen.common.utils.StringUtil;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 联网搜索审计服务实现。
 * <p>写入失败仅记日志，审计不阻塞问答；URL 默认脱敏（去 query/fragment）。</p>
 *
 * @author XuanChen
 * @date 2026-11-28
 */
@Slf4j
@Service
public class LogAiWebSearchServiceImpl extends ServiceImpl<LogAiWebSearchMapper, LogAiWebSearch>
        implements ILogAiWebSearchService {

    private static final int TEXT_MAX = 500;
    private static final String TRACE_ID = "traceId";

    @Autowired
    private LogAiWebSearchAttemptMapper attemptMapper;

    @Autowired
    private AiProperties aiProperties;

    @Override
    public void log(WebSearchAuditContext ctx, WebSearchOutcome outcome) {
        if (outcome == null) {
            return;
        }
        try {
            AiProperties.Audit auditCfg = aiProperties.getWebSearch().getAudit();
            if (auditCfg == null || !Boolean.TRUE.equals(auditCfg.getEnabled())) {
                return;
            }
            LocalDateTime now = LocalDateTime.now();
            LogAiWebSearch main = new LogAiWebSearch();
            if (ctx != null) {
                main.setUsername(cut(ctx.username()));
                main.setSessionId(cut(ctx.sessionId()));
                main.setQuestion(cut(ctx.question()));
                main.setClientIp(cut(ctx.clientIp()));
                main.setTraceId(cut(ctx.traceId() != null ? ctx.traceId() : MDC.get(TRACE_ID)));
            } else {
                main.setTraceId(cut(MDC.get(TRACE_ID)));
            }
            // 改写后的检索词（实际发给 SearXNG），与原始 problem 分开留存
            main.setSearchQuery(cut(ctx != null ? ctx.searchQuery() : null));
            main.setCacheHit(outcome.cacheHit());
            main.setSuccess(outcome.success());
            main.setResultCount(outcome.refs() == null ? 0 : outcome.refs().size());
            main.setTotalMs((int) Math.min(Integer.MAX_VALUE, outcome.totalMs()));
            main.setErrorMsg(cut(outcome.errorMsg()));
            main.setCreateTime(now);

            List<WebSearchOutcome.Attempt> attempts = outcome.attempts() == null
                    ? List.of() : outcome.attempts();
            int engineCount = 0;
            int failCount = 0;
            List<LogAiWebSearchAttempt> rows = new ArrayList<>();
            for (WebSearchOutcome.Attempt a : attempts) {
                if ("cooldown_skip".equals(a.status())) {
                    continue; // 熔断跳过未真正访问引擎，不计数但保留明细
                }
                engineCount++;
                if ("fail".equals(a.status())) {
                    failCount++;
                }
                LogAiWebSearchAttempt row = new LogAiWebSearchAttempt();
                row.setLogId(main.getId());
                row.setEngine(cut(a.engine()));
                row.setStatus(cut(a.status()));
                row.setHttpStatus(a.httpStatus());
                row.setResultCount(a.resultCount());
                row.setCostMs((int) Math.min(Integer.MAX_VALUE, a.costMs()));
                row.setErrorMsg(cut(a.errorMsg()));
                row.setTopUrls(JsonUtils.toJson(maskUrls(a.urls(), auditCfg)));
                row.setCreateTime(now);
                rows.add(row);
            }
            main.setEngineCount(engineCount);
            main.setFailCount(failCount);
            save(main); // ASSIGN_ID 回填 main.id
            // save 后回填 logId 再批量写明细
            for (LogAiWebSearchAttempt row : rows) {
                row.setLogId(main.getId());
            }
            if (!rows.isEmpty()) {
                attemptMapper.insert(rows.get(0));
                // 逐条写：明细量小（<= 引擎数），避免依赖 MP 批量插件
                for (int i = 1; i < rows.size(); i++) {
                    attemptMapper.insert(rows.get(i));
                }
            }
        } catch (Exception e) {
            log.warn("联网搜索审计写入失败：{}", e.getMessage());
        }
    }

    @Override
    public IPage<LogAiWebSearch> pageQuery(LogAiWebSearch query, String beginTime, String endTime,
                                           Integer pageNo, Integer pageSize) {
        QueryWrapper<LogAiWebSearch> wrapper = new QueryWrapper<>();
        if (query != null) {
            if (StringUtil.isNotEmpty(query.getUsername())) {
                // 前端操作人是输入框（非下拉），按模糊匹配；精确 eq 会让输入部分用户名永远查不到
                wrapper.like("username", query.getUsername().trim());
            }
            if (query.getSuccess() != null) {
                wrapper.eq("success", query.getSuccess());
            }
            if (StringUtil.isNotEmpty(query.getEngine())) {
                // engine 在明细表，主表用 EXISTS 子查询过滤；apply 的 {0} 做参数绑定防注入
                wrapper.apply("EXISTS (SELECT 1 FROM log_ai_web_search_attempt a"
                        + " WHERE a.log_id = log_ai_web_search.id AND a.engine = {0})", query.getEngine().trim());
            }
        }
        if (StringUtil.isNotEmpty(beginTime)) {
            wrapper.ge("create_time", beginTime.trim());
        }
        if (StringUtil.isNotEmpty(endTime)) {
            wrapper.le("create_time", endTime.trim());
        }
        wrapper.orderByDesc("create_time");
        Page<LogAiWebSearch> page = new Page<>(pageNo == null || pageNo < 1 ? 1 : pageNo,
                pageSize == null || pageSize < 1 ? 10 : pageSize);
        return page(page, wrapper);
    }

    @Override
    public List<LogAiWebSearchAttempt> attempts(String logId) {
        if (StringUtil.isEmpty(logId)) {
            return List.of();
        }
        return attemptMapper.selectList(new LambdaQueryWrapper<LogAiWebSearchAttempt>()
                .eq(LogAiWebSearchAttempt::getLogId, logId)
                .orderByAsc(LogAiWebSearchAttempt::getCreateTime));
    }

    @Override
    public Map<String, Object> stats(int days) {
        int range = days <= 0 || days > 90 ? 7 : days;
        String begin = LocalDate.now().minusDays(range - 1L).atStartOfDay()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        String today = LocalDate.now().atStartOfDay()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("days", range);
        out.put("today", baseMapper.countSince(today));
        out.put("range", baseMapper.countSince(begin));
        List<Map<String, Object>> trend = baseMapper.trendSince(begin);
        // CAST(create_time AS DATE) 经 JDBC 返回 java.sql.Date，Jackson 会按 UTC 序列化成
        // "2026-11-28T16:00:00.000Z"（带 T 且显示少一天）。这里统一格式化为 yyyy-MM-dd 字符串。
        for (Map<String, Object> row : trend) {
            row.put("date", formatStatDate(row.get("date")));
        }
        out.put("trend", trend);
        out.put("userTop", baseMapper.userTopSince(begin, 10));
        out.put("engineStats", engineStats(begin));
        return out;
    }

    /** 统计日期统一为 yyyy-MM-dd 字符串，兼容各库 JDBC 返回的 Date/LocalDate/字符串 */
    private String formatStatDate(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof java.sql.Date sd) {
            return sd.toLocalDate().toString();
        }
        if (value instanceof LocalDate ld) {
            return ld.toString();
        }
        if (value instanceof LocalDateTime ldt) {
            return ldt.toLocalDate().toString();
        }
        if (value instanceof java.util.Date ud) {
            return new java.text.SimpleDateFormat("yyyy-MM-dd").format(ud);
        }
        String s = value.toString();
        int t = s.indexOf('T');
        return t > 0 ? s.substring(0, t) : s;
    }

    /** 引擎成功率 / 失败数 / 平均耗时（明细表聚合） */
    private List<Map<String, Object>> engineStats(String begin) {
        return baseMapper.engineStatsSince(begin);
    }

    /** URL 脱敏：默认只保留 scheme://host/path，去 query 与 fragment */
    private List<String> maskUrls(List<String> urls, AiProperties.Audit cfg) {
        if (urls == null || urls.isEmpty()) {
            return List.of();
        }
        boolean mask = cfg == null || !Boolean.FALSE.equals(cfg.getMaskUrlQuery());
        List<String> out = new ArrayList<>();
        for (String u : urls) {
            if (u == null || u.isBlank()) {
                continue;
            }
            if (!mask) {
                out.add(cut(u));
                continue;
            }
            try {
                URI uri = URI.create(u);
                StringBuilder sb = new StringBuilder();
                if (uri.getScheme() != null) {
                    sb.append(uri.getScheme()).append("://");
                }
                if (uri.getHost() != null) {
                    sb.append(uri.getHost());
                }
                if (uri.getPort() > 0) {
                    sb.append(':').append(uri.getPort());
                }
                if (uri.getPath() != null) {
                    sb.append(uri.getPath());
                }
                out.add(cut(sb.length() == 0 ? u : sb.toString()));
            } catch (Exception e) {
                out.add(cut(u));
            }
        }
        return out;
    }

    private static String cut(String s) {
        if (s == null) {
            return null;
        }
        return s.length() > TEXT_MAX ? s.substring(0, TEXT_MAX) : s;
    }
}
