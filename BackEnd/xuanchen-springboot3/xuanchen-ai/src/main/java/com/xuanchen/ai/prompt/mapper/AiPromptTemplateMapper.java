package com.xuanchen.ai.prompt.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xuanchen.ai.prompt.entity.AiPromptTemplate;
import org.apache.ibatis.annotations.Mapper;

/**
 * Mapper接口-->AI提示词模板（纯 BaseMapper，无自定义 SQL）
 *
 * @author XuanChen
 * @date 2026-11-21
 */
@Mapper
public interface AiPromptTemplateMapper extends BaseMapper<AiPromptTemplate> {
}
