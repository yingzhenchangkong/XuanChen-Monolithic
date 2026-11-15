package com.xuanchen.api.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xuanchen.api.entity.ApiPoint;
import org.apache.ibatis.annotations.Mapper;

/**
 * 数据层-->数据接口服务-工业采集位号
 *
 * @author XuanChen
 * @date 2026-11-14
 */
@Mapper
public interface ApiPointMapper extends BaseMapper<ApiPoint> {
}
