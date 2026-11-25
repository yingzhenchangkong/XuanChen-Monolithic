package com.xuanchen.ai.config.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xuanchen.ai.config.entity.AiConfig;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 运行时配置 Mapper（无自定义 SQL，全部走 MyBatis-Plus BaseMapper）。
 *
 * @author XuanChen
 * @date 2026-11-22
 */
@Mapper
public interface AiConfigMapper extends BaseMapper<AiConfig> {
}
