package com.xuanchen.ai.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.xuanchen.ai.config.AiProperties;
import com.xuanchen.ai.entity.AiQuota;
import com.xuanchen.ai.mapper.AiQuotaMapper;
import com.xuanchen.ai.service.IAiQuotaRuleService;
import com.xuanchen.ai.service.IAiQuotaService;
import com.xuanchen.common.utils.StringUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * AI 配额服务实现：按用户按日计数，对话前扣减。
 * <p>差异化额度由 IAiQuotaRuleService 决策后传入；不限（limit&lt;=0）不拒绝但仍然记录用量；
 * 扣减/退额均为单条条件 UPDATE，并发安全（多实例部署亦正确）。</p>
 *
 * @author XuanChen
 * @date 2026-11-02
 */
@Service
@RequiredArgsConstructor
public class AiQuotaServiceImpl extends ServiceImpl<AiQuotaMapper, AiQuota> implements IAiQuotaService {

    private final AiProperties aiProperties;
    private final IAiQuotaRuleService ruleService;

    @Override
    public boolean tryConsume(String username, int dailyLimit, String ruleScope) {
        String today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
        // 兜底行：当日无记录则补插（并发下由唯一键 uk_ai_quota_user_date 兜住，重复视为已存在）
        if (getOne(new LambdaQueryWrapper<AiQuota>()
                .eq(AiQuota::getUsername, username)
                .eq(AiQuota::getQuotaDate, today), false) == null) {
            AiQuota q = new AiQuota();
            q.setUsername(username);
            q.setQuotaDate(today);
            q.setUsedCount(0);
            q.setLimitCount(dailyLimit);
            q.setRuleScope(ruleScope);
            try {
                save(q);
            } catch (DuplicateKeyException ignore) {
                // 另一实例/线程已插入，直接走原子扣减
            }
        }
        return baseMapper.consumeAtomic(username, today, dailyLimit, ruleScope, LocalDateTime.now()) > 0;
    }

    @Override
    public boolean refund(String username) {
        String today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
        return baseMapper.refundAtomic(username, today, LocalDateTime.now()) > 0;
    }

    @Override
    public int resolveDailyLimit() {
        return ruleService.globalLimit();
    }

    @Override
    public Map<String, Object> configInfo() {
        Map<String, Object> out = new HashMap<>();
        int limit = ruleService.globalLimit();
        out.put("limit", limit);
        // GLOBAL 规则是否存在决定来源（globalLimit 命中 GLOBAL 规则时 scope=GLOBAL）
        boolean fromRule = "GLOBAL".equals(ruleService.resolve(null, false).scope());
        out.put("source", fromRule ? "db" : "yml");
        out.put("ymlDefault", aiProperties.getQuota().getDailyChatLimit());
        return out;
    }

    @Override
    public void saveDailyLimit(Integer limit, String operator) {
        ruleService.saveGlobalLimit(limit, operator);
    }

    @Override
    public IPage<AiQuota> pageQuery(AiQuota query, String beginDate, String endDate, Integer pageNo, Integer pageSize) {
        QueryWrapper<AiQuota> wrapper = new QueryWrapper<>();
        if (query != null) {
            if (StringUtil.isNotEmpty(query.getUsername())) {
                wrapper.like("username", query.getUsername().trim());
            }
        }
        if (StringUtil.isNotEmpty(beginDate)) {
            wrapper.ge("quota_date", beginDate.trim());
        }
        if (StringUtil.isNotEmpty(endDate)) {
            wrapper.le("quota_date", endDate.trim());
        }
        wrapper.orderByDesc("quota_date").orderByDesc("used_count");
        Page<AiQuota> page = new Page<>(pageNo == null || pageNo < 1 ? 1 : pageNo,
                pageSize == null || pageSize < 1 ? 10 : pageSize);
        return page(page, wrapper);
    }

    @Override
    public Map<String, Object> stats(int days) {
        int range = days <= 0 || days > 90 ? 7 : days;
        LocalDate today = LocalDate.now();
        String begin = today.minusDays(range - 1L).format(DateTimeFormatter.ISO_LOCAL_DATE);

        int limit = ruleService.globalLimit();
        Map<String, Object> out = new HashMap<>();
        out.put("days", range);
        out.put("limit", limit);
        out.put("limitEnabled", limit > 0);
        out.put("today", baseMapper.todaySummary(today.format(DateTimeFormatter.ISO_LOCAL_DATE)));
        out.put("range", baseMapper.summarySince(begin));
        out.put("trend", baseMapper.trendSince(begin));
        out.put("userTop", baseMapper.userTopSince(begin, 10));
        return out;
    }
}
