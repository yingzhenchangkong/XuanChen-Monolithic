package com.xuanchen.ai.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.xuanchen.ai.entity.AiQuota;

/**
 * AI 配额服务。
 *
 * @author XuanChen
 * @date 2026-11-02
 */
public interface IAiQuotaService extends IService<AiQuota> {

    /**
     * 尝试扣减一次当日对话额度。
     *
     * @param username    用户
     * @param dailyLimit  当日上限（<=0 表示不限制）
     * @return true=放行（不限或额度充足）；false=已达上限，应拒绝本次对话
     */
    boolean tryConsume(String username, int dailyLimit);
}
