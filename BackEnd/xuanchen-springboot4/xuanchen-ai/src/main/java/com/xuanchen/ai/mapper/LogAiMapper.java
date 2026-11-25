package com.xuanchen.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xuanchen.ai.entity.LogAi;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * AI 审计日志 Mapper。
 *
 * @author XuanChen
 * @date 2026-11-02
 */
@Mapper
public interface LogAiMapper extends BaseMapper<LogAi> {

    /** 按动作分组统计 */
    List<Map<String, Object>> actionStatsSince(@Param("begin") String begin);

    /** 按模块分组统计 */
    List<Map<String, Object>> moduleStatsSince(@Param("begin") String begin);

    /** 按天趋势 */
    List<Map<String, Object>> trendSince(@Param("begin") String begin, @Param("username") String username);

    /** 活跃用户 TOP */
    List<Map<String, Object>> userTopSince(@Param("begin") String begin, @Param("limit") int limit);
}
