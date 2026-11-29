package com.xuanchen.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xuanchen.ai.entity.LogAiWebSearch;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * AI 联网搜索审计 Mapper。
 *
 * @author XuanChen
 * @date 2026-11-28
 */
@Mapper
public interface LogAiWebSearchMapper extends BaseMapper<LogAiWebSearch> {

    /** 今日联网检索次数 */
    Long countSince(@Param("begin") String begin);

    /** 按天趋势 */
    List<Map<String, Object>> trendSince(@Param("begin") String begin);

    /** 活跃用户 TOP */
    List<Map<String, Object>> userTopSince(@Param("begin") String begin, @Param("limit") int limit);

    /** 引擎成功率 / 失败数 / 平均耗时（明细表聚合） */
    List<Map<String, Object>> engineStatsSince(@Param("begin") String begin);
}
