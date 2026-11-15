package com.xuanchen.ai.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.xuanchen.ai.entity.AiQuota;
import com.xuanchen.ai.mapper.AiQuotaMapper;
import com.xuanchen.ai.service.IAiQuotaService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AI 配额服务实现：按用户按日计数，对话前扣减。
 * <p>不限（dailyLimit<=0）直接放行；否则当日计数达上限返回 false。</p>
 *
 * @author XuanChen
 * @date 2026-11-02
 */
@Service
public class AiQuotaServiceImpl extends ServiceImpl<AiQuotaMapper, AiQuota> implements IAiQuotaService {

    /** 按用户粒度加锁，避免并发重复扣减（单实例内有效） */
    private final ConcurrentHashMap<String, Object> locks = new ConcurrentHashMap<>();

    @Override
    public boolean tryConsume(String username, int dailyLimit) {
        if (dailyLimit <= 0) {
            return true;
        }
        String today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
        Object lock = locks.computeIfAbsent(username, k -> new Object());
        synchronized (lock) {
            AiQuota q = getOne(new LambdaQueryWrapper<AiQuota>()
                    .eq(AiQuota::getUsername, username)
                    .eq(AiQuota::getQuotaDate, today), false);
            if (q == null) {
                q = new AiQuota();
                q.setUsername(username);
                q.setQuotaDate(today);
                q.setUsedCount(0);
                q.setLimitCount(dailyLimit);
                save(q);
            }
            if (q.getUsedCount() != null && q.getUsedCount() >= dailyLimit) {
                return false;
            }
            q.setUsedCount((q.getUsedCount() == null ? 0 : q.getUsedCount()) + 1);
            q.setLimitCount(dailyLimit);
            updateById(q);
            return true;
        }
    }
}
