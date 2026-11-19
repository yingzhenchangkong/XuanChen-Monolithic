package com.xuanchen.api.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xuanchen.api.entity.ApiCollect;
import org.springframework.stereotype.Repository;

import java.util.Map;

/**
 * Mapper-->数据接口服务-采集任务（含任务概览聚合）
 *
 * <p>自定义 SQL 统一放在同包 {@code mapper/xml/ApiCollectMapper.xml}。</p>
 *
 * @author XuanChen
 * @date 2026-11-14
 */
@Repository
public interface ApiCollectMapper extends BaseMapper<ApiCollect> {

    /** 任务概览：总数/启用数/连续失败中/死信数 */
    Map<String, Object> taskSummary();
}
