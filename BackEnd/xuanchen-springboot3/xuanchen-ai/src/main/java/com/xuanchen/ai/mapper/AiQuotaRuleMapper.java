package com.xuanchen.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xuanchen.ai.entity.AiQuotaRule;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 差异化配额规则 Mapper（全部使用 BaseMapper 方法，无自定义 SQL）。
 *
 * @author XuanChen
 * @date 2026-11-22
 */
@Mapper
public interface AiQuotaRuleMapper extends BaseMapper<AiQuotaRule> {
}
