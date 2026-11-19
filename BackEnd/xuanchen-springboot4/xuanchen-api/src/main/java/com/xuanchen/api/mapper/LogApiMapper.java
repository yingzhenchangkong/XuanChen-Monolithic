package com.xuanchen.api.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xuanchen.api.entity.LogApi;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

/**
 * Mapper-->数据接口服务-调用日志（含调用量统计聚合）
 *
 * <p>自定义 SQL 统一放在同包 {@code mapper/xml/LogApiMapper.xml}。</p>
 *
 * @author XuanChen
 * @date 2026-10-25
 */
@Repository
public interface LogApiMapper extends BaseMapper<LogApi> {

    /** 时间起点以来的汇总（调用量/成功数/平均耗时） */
    Map<String, Object> summarySince(@Param("begin") String begin);

    /** 按天趋势（调用量/失败数/平均耗时） */
    List<Map<String, Object>> trendSince(@Param("begin") String begin);

    /** 慢接口 TOP（按平均耗时倒序） */
    List<Map<String, Object>> slowTopSince(@Param("begin") String begin, @Param("limit") int limit);

    /** 失败 TOP（按失败次数倒序） */
    List<Map<String, Object>> failTopSince(@Param("begin") String begin, @Param("limit") int limit);

    /** 采集维度-按天趋势（仅定时采集 trigger_type=2） */
    List<Map<String, Object>> collectTrendSince(@Param("begin") String begin);

    /** 采集维度-慢接口 TOP（仅定时采集） */
    List<Map<String, Object>> collectSlowTopSince(@Param("begin") String begin, @Param("limit") int limit);

    /** 采集维度-失败 TOP（仅定时采集） */
    List<Map<String, Object>> collectFailTopSince(@Param("begin") String begin, @Param("limit") int limit);

    /** 开放平台-按应用汇总（调用量/成功数/平均耗时，含按接口明细的公共列结构） */
    List<Map<String, Object>> appSummarySince(@Param("begin") String begin);

    /** 开放平台-应用×接口 明细 */
    List<Map<String, Object>> appApiDetailSince(@Param("begin") String begin);
}
