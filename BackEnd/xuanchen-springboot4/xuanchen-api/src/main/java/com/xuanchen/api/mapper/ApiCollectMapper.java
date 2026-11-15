package com.xuanchen.api.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xuanchen.api.entity.ApiCollect;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;

import java.util.Map;

/**
 * Mapper-->数据接口服务-采集任务（含任务概览聚合）
 *
 * @author XuanChen
 * @date 2026-11-14
 */
@Repository
public interface ApiCollectMapper extends BaseMapper<ApiCollect> {

    /**
     * 任务概览：总数/启用数/连续失败中/死信数
     */
    @Select("SELECT COUNT(*) AS total, COALESCE(SUM(CASE WHEN enabled = 1 THEN 1 ELSE 0 END), 0) AS enabledCnt, "
            + "COALESCE(SUM(CASE WHEN enabled = 1 AND fail_count > 0 AND dead_flag = 0 THEN 1 ELSE 0 END), 0) AS failing, "
            + "COALESCE(SUM(CASE WHEN dead_flag = 1 THEN 1 ELSE 0 END), 0) AS dead FROM api_collect WHERE del_flag = 0")
    Map<String, Object> taskSummary();
}
