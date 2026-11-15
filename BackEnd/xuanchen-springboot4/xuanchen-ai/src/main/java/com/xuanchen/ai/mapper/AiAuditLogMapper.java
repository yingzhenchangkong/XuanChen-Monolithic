package com.xuanchen.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xuanchen.ai.entity.AiAuditLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 审计日志 Mapper。
 *
 * @author XuanChen
 * @date 2026-11-02
 */
@Mapper
public interface AiAuditLogMapper extends BaseMapper<AiAuditLog> {
}
