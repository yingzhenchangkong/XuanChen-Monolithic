package com.xuanchen.ai.chat.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.xuanchen.ai.chat.entity.AiMessage;

import java.util.List;
import java.util.Map;

/**
 * AI 问答消息服务
 *
 * @author XuanChen
 * @date 2026-10-29
 */
public interface IAiMessageService extends IService<AiMessage> {

    /**
     * 查询会话消息（按时间正序）
     */
    List<AiMessage> listBySession(String sessionId);

    /**
     * 取最近 N 条历史消息（时间正序返回），用于多轮上下文
     */
    List<AiMessage> recentMessages(String sessionId, int limit);

    /**
     * 反馈质量统计（用量看板）：近 N 日赞/踩/总数/赞踩率 + 按天趋势 + 用户 TOP。
     * 只统计 assistant 消息；days 钳制 1~90，非法回退 7。
     */
    Map<String, Object> feedbackStats(int days);

    /**
     * Token / 耗时指标统计（用量看板）：近 N 日 token 总量、平均首 token 延迟/总耗时、
     * 按天趋势、模型 TOP、用户 TOP。只统计 assistant 消息；days 钳制 1~90。
     */
    Map<String, Object> metricStats(int days);
}
