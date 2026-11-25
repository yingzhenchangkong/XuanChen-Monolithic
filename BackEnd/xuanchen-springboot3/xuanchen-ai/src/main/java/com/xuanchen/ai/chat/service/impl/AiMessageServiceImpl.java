package com.xuanchen.ai.chat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.xuanchen.ai.chat.entity.AiMessage;
import com.xuanchen.ai.chat.mapper.AiMessageMapper;
import com.xuanchen.ai.chat.service.IAiMessageService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 问答消息服务实现
 *
 * @author XuanChen
 * @date 2026-10-29
 */
@Service
public class AiMessageServiceImpl extends ServiceImpl<AiMessageMapper, AiMessage> implements IAiMessageService {

    @Override
    public List<AiMessage> listBySession(String sessionId) {
        return list(new LambdaQueryWrapper<AiMessage>()
                .eq(AiMessage::getSessionId, sessionId)
                .orderByAsc(AiMessage::getCreateTime)
                .orderByAsc(AiMessage::getId));
    }

    @Override
    public List<AiMessage> recentMessages(String sessionId, int limit) {
        // 倒序取最近 limit 条后翻回正序，作为多轮上下文。
        // 用分页参数代替 last("LIMIT n")，由 MP 分页拦截器按方言生成取数语句
        List<AiMessage> latest = page(new Page<>(1, limit, false),
                new LambdaQueryWrapper<AiMessage>()
                        .eq(AiMessage::getSessionId, sessionId)
                        .orderByDesc(AiMessage::getCreateTime)
                        .orderByDesc(AiMessage::getId)).getRecords();
        java.util.Collections.reverse(latest);
        return latest;
    }

    @Override
    public Map<String, Object> feedbackStats(int days) {
        int range = days <= 0 || days > 90 ? 7 : days;
        String begin = LocalDate.now().minusDays(range - 1L).atStartOfDay()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        List<Map<String, Object>> summary = baseMapper.feedbackStatsSince(begin);
        Map<String, Object> stat = summary != null && !summary.isEmpty()
                ? summary.get(0) : Map.of();
        long total = toLong(stat.get("total"));
        long likes = toLong(stat.get("likes"));
        long dislikes = toLong(stat.get("dislikes"));
        long neutral = toLong(stat.get("neutral"));

        Map<String, Object> out = new HashMap<>();
        out.put("days", range);
        out.put("total", total);
        out.put("likes", likes);
        out.put("dislikes", dislikes);
        out.put("neutral", neutral);
        // 赞踩率 = likes / (likes + dislikes)，无评价不计入分母；无赞踩时置 null
        out.put("likeRate", likes + dislikes > 0 ? (double) likes / (likes + dislikes) : null);
        out.put("trend", baseMapper.feedbackTrendSince(begin));
        // TOP 截取在 Java 侧完成（SQL 不写 LIMIT，方言安全）；分组行数 ≤ 用户数，量级可控
        List<Map<String, Object>> userTop = baseMapper.feedbackUserTopSince(begin);
        out.put("userTop", userTop == null ? List.of() : userTop.subList(0, Math.min(10, userTop.size())));
        return out;
    }

    /** MySQL SUM 聚合结果可能是 Long/BigDecimal/BigInteger，统一转 long */
    private long toLong(Object v) {
        if (v instanceof Number n) {
            return n.longValue();
        }
        return v == null ? 0L : Long.parseLong(v.toString());
    }

    @Override
    public Map<String, Object> metricStats(int days) {
        int range = days <= 0 || days > 90 ? 7 : days;
        String begin = LocalDate.now().minusDays(range - 1L).atStartOfDay()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        List<Map<String, Object>> rows = baseMapper.metricStatsSince(begin);
        Map<String, Object> stat = rows != null && !rows.isEmpty() ? rows.get(0) : Map.of();
        long input = toLong(stat.get("inputTokens"));
        long output = toLong(stat.get("outputTokens"));

        Map<String, Object> out = new HashMap<>();
        out.put("days", range);
        out.put("calls", toLong(stat.get("calls")));
        out.put("inputTokens", input);
        out.put("outputTokens", output);
        out.put("totalTokens", input + output);
        out.put("avgFirstTokenMs", toDouble(stat.get("avgFirstTokenMs")));
        out.put("avgTotalMs", toDouble(stat.get("avgTotalMs")));
        out.put("trend", nonNull(baseMapper.metricTrendSince(begin)));
        out.put("modelTop", top10(baseMapper.metricModelTopSince(begin)));
        out.put("userTop", top10(baseMapper.metricUserTopSince(begin)));
        return out;
    }

    /** AVG 聚合结果为 BigDecimal/Double，无样本时为 null（看板展示「-」而非 0） */
    private Double toDouble(Object v) {
        if (v instanceof Number n) {
            return n.doubleValue();
        }
        return v == null ? null : Double.parseDouble(v.toString());
    }

    private List<Map<String, Object>> nonNull(List<Map<String, Object>> rows) {
        return rows == null ? List.of() : rows;
    }

    private List<Map<String, Object>> top10(List<Map<String, Object>> rows) {
        List<Map<String, Object>> safe = nonNull(rows);
        return safe.subList(0, Math.min(10, safe.size()));
    }
}
