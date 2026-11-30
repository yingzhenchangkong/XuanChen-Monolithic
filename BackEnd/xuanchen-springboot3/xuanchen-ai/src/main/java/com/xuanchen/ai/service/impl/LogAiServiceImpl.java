package com.xuanchen.ai.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.xuanchen.ai.entity.LogAi;
import com.xuanchen.ai.mapper.LogAiMapper;
import com.xuanchen.ai.service.ILogAiService;
import com.xuanchen.common.utils.StringUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * AI 审计日志服务实现。
 * <p>写入失败仅记日志、不影响主业务（审计不应阻塞正常问答/解析）。</p>
 *
 * @author XuanChen
 * @date 2026-11-02
 */
@Slf4j
@Service
public class LogAiServiceImpl extends ServiceImpl<LogAiMapper, LogAi> implements ILogAiService {

    /** 详情最大长度，避免大文本撑爆审计表 */
    private static final int DETAIL_MAX = 500;

    @Override
    public void log(String username, String action, String module, String bizId, String detail, String ip) {
        try {
            LogAi record = new LogAi();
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

    @Override
    public IPage<LogAi> pageQuery(LogAi query, String beginTime, String endTime, Integer pageNo, Integer pageSize) {
        QueryWrapper<LogAi> wrapper = new QueryWrapper<>();
        if (query != null) {
            if (StringUtil.isNotEmpty(query.getUsername())) {
                // 前端操作人是输入框（非下拉），按模糊匹配；精确 eq 会让输入部分用户名永远查不到
                wrapper.like("username", query.getUsername().trim());
            }
            if (StringUtil.isNotEmpty(query.getAction())) {
                wrapper.eq("action", query.getAction().trim());
            }
            if (StringUtil.isNotEmpty(query.getModule())) {
                wrapper.eq("module", query.getModule().trim());
            }
        }
        if (StringUtil.isNotEmpty(beginTime)) {
            wrapper.ge("create_time", beginTime.trim());
        }
        if (StringUtil.isNotEmpty(endTime)) {
            wrapper.le("create_time", endTime.trim());
        }
        wrapper.orderByDesc("create_time");
        Page<LogAi> page = new Page<>(pageNo == null || pageNo < 1 ? 1 : pageNo,
                pageSize == null || pageSize < 1 ? 10 : pageSize);
        return page(page, wrapper);
    }

    @Override
    public Map<String, Object> stats(int days) {
        int range = days <= 0 || days > 90 ? 7 : days;
        String begin = LocalDate.now().minusDays(range - 1L).atStartOfDay()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        Map<String, Object> out = new HashMap<>();
        out.put("days", range);
        out.put("actionStats", baseMapper.actionStatsSince(begin));
        out.put("moduleStats", baseMapper.moduleStatsSince(begin));
        out.put("trend", baseMapper.trendSince(begin, null));
        out.put("userTop", baseMapper.userTopSince(begin, 10));
        return out;
    }
}
