package com.xuanchen.api.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xuanchen.api.entity.LogApi;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

/**
 * Mapper-->数据接口服务-调用日志（含调用量统计聚合）
 *
 * @author XuanChen
 * @date 2026-10-25
 */
@Repository
public interface LogApiMapper extends BaseMapper<LogApi> {

    /**
     * 时间起点以来的汇总（调用量/成功数/平均耗时）
     */
    @Select("SELECT COUNT(*) AS calls, COALESCE(SUM(CASE WHEN success = 1 THEN 1 ELSE 0 END), 0) AS ok, "
            + "COALESCE(ROUND(AVG(cost_ms)), 0) AS avgCost "
            + "FROM log_api WHERE create_time >= #{begin}")
    Map<String, Object> summarySince(@Param("begin") String begin);

    /**
     * 按天趋势（调用量/失败数/平均耗时）
     */
    @Select("SELECT CAST(create_time AS DATE) AS date, COUNT(*) AS calls, "
            + "COALESCE(SUM(CASE WHEN success = 0 THEN 1 ELSE 0 END), 0) AS failed, COALESCE(ROUND(AVG(cost_ms)), 0) AS avgCost "
            + "FROM log_api WHERE create_time >= #{begin} "
            + "GROUP BY CAST(create_time AS DATE) ORDER BY date")
    List<Map<String, Object>> trendSince(@Param("begin") String begin);

    /**
     * 慢接口 TOP（按平均耗时倒序）
     */
    @Select("SELECT api_code, COUNT(*) AS calls, COALESCE(ROUND(AVG(cost_ms)), 0) AS avgCost, "
            + "COALESCE(MAX(cost_ms), 0) AS maxCost FROM log_api WHERE create_time >= #{begin} "
            + "GROUP BY api_code ORDER BY avgCost DESC LIMIT #{limit}")
    List<Map<String, Object>> slowTopSince(@Param("begin") String begin, @Param("limit") int limit);

    /**
     * 失败 TOP（按失败次数倒序）
     */
    @Select("SELECT api_code, COUNT(*) AS failed FROM log_api WHERE success = 0 AND create_time >= #{begin} "
            + "GROUP BY api_code ORDER BY failed DESC LIMIT #{limit}")
    List<Map<String, Object>> failTopSince(@Param("begin") String begin, @Param("limit") int limit);

    /**
     * 采集维度-按天趋势（仅定时采集 trigger_type=2）
     */
    @Select("SELECT CAST(create_time AS DATE) AS date, COUNT(*) AS calls, "
            + "COALESCE(SUM(CASE WHEN success = 0 THEN 1 ELSE 0 END), 0) AS failed, COALESCE(ROUND(AVG(cost_ms)), 0) AS avgCost "
            + "FROM log_api WHERE trigger_type = 2 AND create_time >= #{begin} "
            + "GROUP BY CAST(create_time AS DATE) ORDER BY date")
    List<Map<String, Object>> collectTrendSince(@Param("begin") String begin);

    /**
     * 采集维度-慢接口 TOP（仅定时采集）
     */
    @Select("SELECT api_code, COUNT(*) AS calls, COALESCE(ROUND(AVG(cost_ms)), 0) AS avgCost, "
            + "COALESCE(MAX(cost_ms), 0) AS maxCost FROM log_api WHERE trigger_type = 2 AND create_time >= #{begin} "
            + "GROUP BY api_code ORDER BY avgCost DESC LIMIT #{limit}")
    List<Map<String, Object>> collectSlowTopSince(@Param("begin") String begin, @Param("limit") int limit);

    /**
     * 采集维度-失败 TOP（仅定时采集）
     */
    @Select("SELECT api_code, COUNT(*) AS failed FROM log_api "
            + "WHERE trigger_type = 2 AND success = 0 AND create_time >= #{begin} "
            + "GROUP BY api_code ORDER BY failed DESC LIMIT #{limit}")
    List<Map<String, Object>> collectFailTopSince(@Param("begin") String begin, @Param("limit") int limit);

    /**
     * 开放平台-按应用汇总（调用量/成功数/平均耗时，含按接口明细的公共列结构）
     */
    @Select("SELECT app_key, COUNT(*) AS calls, COALESCE(SUM(CASE WHEN success = 1 THEN 1 ELSE 0 END), 0) AS ok, "
            + "COALESCE(SUM(CASE WHEN success = 0 THEN 1 ELSE 0 END), 0) AS failed, COALESCE(ROUND(AVG(cost_ms)), 0) AS avgCost "
            + "FROM log_api WHERE app_key IS NOT NULL AND app_key <> '' AND create_time >= #{begin} "
            + "GROUP BY app_key ORDER BY calls DESC LIMIT 50")
    List<Map<String, Object>> appSummarySince(@Param("begin") String begin);

    /**
     * 开放平台-应用×接口 明细
     */
    @Select("SELECT app_key, api_code, COUNT(*) AS calls, COALESCE(SUM(CASE WHEN success = 1 THEN 1 ELSE 0 END), 0) AS ok, "
            + "COALESCE(SUM(CASE WHEN success = 0 THEN 1 ELSE 0 END), 0) AS failed, COALESCE(ROUND(AVG(cost_ms)), 0) AS avgCost "
            + "FROM log_api WHERE app_key IS NOT NULL AND app_key <> '' AND create_time >= #{begin} "
            + "GROUP BY app_key, api_code ORDER BY calls DESC LIMIT 200")
    List<Map<String, Object>> appApiDetailSince(@Param("begin") String begin);
}
