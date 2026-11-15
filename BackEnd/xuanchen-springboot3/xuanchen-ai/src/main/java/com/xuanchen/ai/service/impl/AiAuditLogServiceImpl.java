package com.xuanchen.ai.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.xuanchen.ai.entity.AiAuditLog;
import com.xuanchen.ai.mapper.AiAuditLogMapper;
import com.xuanchen.ai.service.IAiAuditService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * AI 审计日志服务实现。
 * <p>写入失败仅记日志、不影响主业务（审计不应阻塞正常问答/解析）。</p>
 *
 * @author XuanChen
 * @date 2026-11-02
 */
@Slf4j
@Service
public class AiAuditLogServiceImpl extends ServiceImpl<AiAuditLogMapper, AiAuditLog> implements IAiAuditService {

    /** 详情最大长度，避免大文本撑爆审计表 */
    private static final int DETAIL_MAX = 500;

    @Override
    public void log(String username, String action, String module, String bizId, String detail, String ip) {
        try {
            AiAuditLog record = new AiAuditLog();
            record.setUsername(username);
            record.setAction(action);
            record.setModule(module);
            record.setBizId(bizId);
            if (detail != null && detail.length() > DETAIL_MAX) {
                detail = detail.substring(0, DETAIL_MAX);
            }
            record.setDetail(detail);
            record.setIp(ip);
            save(record);
        } catch (Exception e) {
            log.warn("AI 审计日志写入失败：{}", e.getMessage());
        }
    }
}
