package com.xuanchen.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xuanchen.ai.entity.LogAiWebSearchAttempt;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 联网搜索审计明细 Mapper（仅基础 CRUD，统计不在此表）。
 *
 * @author XuanChen
 * @date 2026-11-28
 */
@Mapper
public interface LogAiWebSearchAttemptMapper extends BaseMapper<LogAiWebSearchAttempt> {
}
