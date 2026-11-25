package com.xuanchen.ai.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xuanchen.ai.chat.entity.AiMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * AI 问答消息 Mapper
 *
 * <p>自定义聚合 SQL 一律放同包 {@code mapper/xml/AiMessageMapper.xml}（项目铁律：Mapper
 * Java 禁止写 @Select 等注解 SQL）。按用户统计必须 JOIN ai_session（ai_message 无 username 列）。</p>
 *
 * @author XuanChen
 * @date 2026-10-29
 */
@Mapper
public interface AiMessageMapper extends BaseMapper<AiMessage> {

    /** 反馈汇总：只统计 assistant 消息，返回 total/likes/dislikes/neutral */
    List<Map<String, Object>> feedbackStatsSince(@Param("begin") String begin);

    /** 反馈按天趋势：date/total/likes/dislikes */
    List<Map<String, Object>> feedbackTrendSince(@Param("begin") String begin);

    /** 用户反馈 TOP：JOIN ai_session 取 user_name，username/likes/dislikes/total（行数截取在 Java 侧） */
    List<Map<String, Object>> feedbackUserTopSince(@Param("begin") String begin);

    /** Token / 耗时汇总：calls/inputTokens/outputTokens/avgFirstTokenMs/avgTotalMs */
    List<Map<String, Object>> metricStatsSince(@Param("begin") String begin);

    /** Token / 耗时按天趋势：date/calls/inputTokens/outputTokens/avgTotalMs */
    List<Map<String, Object>> metricTrendSince(@Param("begin") String begin);

    /** 模型 TOP：modelId/calls/inputTokens/outputTokens/avgTotalMs */
    List<Map<String, Object>> metricModelTopSince(@Param("begin") String begin);

    /** 用户 TOP：JOIN ai_session 取 user_name，username/calls/inputTokens/outputTokens */
    List<Map<String, Object>> metricUserTopSince(@Param("begin") String begin);
}
