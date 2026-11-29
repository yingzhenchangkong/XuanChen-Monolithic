package com.xuanchen.ai.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.spring.service.IService;
import com.xuanchen.ai.entity.LogAiWebSearch;
import com.xuanchen.ai.entity.LogAiWebSearchAttempt;
import com.xuanchen.ai.kb.rag.WebSearchAuditContext;
import com.xuanchen.ai.kb.rag.WebSearchOutcome;

import java.util.List;
import java.util.Map;

/**
 * AI 联网搜索审计服务。
 *
 * @author XuanChen
 * @date 2026-11-28
 */
public interface ILogAiWebSearchService extends IService<LogAiWebSearch> {

    /**
     * 记录一次联网检索（主表 + 引擎明细）。写入失败仅记日志、不影响问答主链路。
     *
     * @param ctx    审计上下文
     * @param outcome Provider 返回的检索结果 + 过程明细
     */
    void log(WebSearchAuditContext ctx, WebSearchOutcome outcome);

    /** 分页查询（用户 / 成功状态 / 时间范围） */
    IPage<LogAiWebSearch> pageQuery(LogAiWebSearch query, String beginTime, String endTime,
                                    Integer pageNo, Integer pageSize);

    /** 某次检索的引擎明细 */
    List<LogAiWebSearchAttempt> attempts(String logId);

    /** 统计：今日次数 / 成功率 / 平均耗时 / 趋势 / 活跃用户 / 引擎失败 TOP */
    Map<String, Object> stats(int days);
}
