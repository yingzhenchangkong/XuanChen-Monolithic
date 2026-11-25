package com.xuanchen.ai.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.spring.service.IService;
import com.xuanchen.ai.entity.AiQuota;

import java.util.Map;

/**
 * AI 配额服务（按用户按日计数 + 额度扣减/退额）。差异化规则由 {@link IAiQuotaRuleService} 负责。
 *
 * @author XuanChen
 * @date 2026-11-02
 */
public interface IAiQuotaService extends IService<AiQuota> {

    /**
     * 尝试扣减一次当日对话额度（原子条件 UPDATE，多实例安全）。
     *
     * @param username    用户
     * @param dailyLimit  本次决策的当日上限（&lt;=0 表示不限量，但仍然记录用量）
     * @param ruleScope   额度来源维度：USER/ROLE/DEPT/GLOBAL/ADMIN/YML
     * @return true=放行；false=已达上限，应拒绝本次对话
     */
    boolean tryConsume(String username, int dailyLimit, String ruleScope);

    /**
     * 失败退额：本次对话未能产生任何回答时，将当日 used_count 原子减一（不小于 0）。
     *
     * @return true=退额成功；false=当日无记录（无需退）
     */
    boolean refund(String username);

    /** 旧接口兼容：返回全局维度上限（等价于规则服务的 globalLimit） */
    int resolveDailyLimit();

    /** 管理页读取全局上限配置：{limit 生效值, source db|yml, ymlDefault yml 默认值} */
    Map<String, Object> configInfo();

    /** 管理页保存全局上限（GLOBAL 规则），保存即热生效 */
    void saveDailyLimit(Integer limit, String operator);

    /** 管理页分页查询（按用户 / 日期范围筛选） */
    IPage<AiQuota> pageQuery(AiQuota query, String beginDate, String endDate, Integer pageNo, Integer pageSize);

    /** 管理页统计：今日概览 + 近 N 日趋势 + 用户用量 TOP + 生效限额 */
    Map<String, Object> stats(int days);
}
