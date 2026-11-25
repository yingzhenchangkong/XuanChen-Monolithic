package com.xuanchen.ai.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.xuanchen.ai.entity.AiQuotaRule;

import java.util.List;
import java.util.Map;

/**
 * AI 差异化配额规则服务。
 *
 * @author XuanChen
 * @date 2026-11-22
 */
public interface IAiQuotaRuleService extends IService<AiQuotaRule> {

    /** 配额决策结果：命中规则后取到的上限与来源 */
    interface Decision {
        /** 生效上限（0=不限量） */
        int limit();
        /** 来源：USER / ROLE / DEPT / GLOBAL / YML */
        String scope();
        /** 命中的规则 id（YML 兜底时为 null） */
        String ruleId();
        /** 命中的对象值（用户名 / 角色编码 / 部门编码 / GLOBAL） */
        String scopeValue();
    }

    /**
     * 解析用户当日生效的每日上限：USER &gt; ROLE &gt; DEPT &gt; GLOBAL &gt; yml，
     * 同一维度多条命中取最严格（最小正数；0=不限视为无穷大）。admin 走豁免规则。
     */
    Decision resolve(String username, boolean isAdmin);

    /** 管理页列表（按维度/状态/对象筛选） */
    List<AiQuotaRule> listRules(Integer scopeType, Integer status, String keyword);

    /** 新增或更新规则（校验维度/对象/上限），保存后清缓存 */
    void saveRule(AiQuotaRule rule, String operator);

    /** 删除规则（物理删除，纯配置数据），清缓存 */
    void deleteRule(String id);

    /** 启停规则，清缓存 */
    void toggleRule(String id, Integer status, String operator);

    /**
     * 当前登录用户的配额详情（供 AI 助手面板展示）：
     * {limit 上限, used 今日已用, remaining 剩余(-1=不限), scope 来源, scopeValue 命中对象}
     */
    Map<String, Object> mine(String username, boolean isAdmin);

    /** 当前用户的角色编码（供 admin 判定；无 SPI 实现时返回空列表） */
    List<String> rolesOf(String username);

    /** 保留旧接口：全局 GLOBAL 规则对应的上限（无规则则回退 yml） */
    int globalLimit();

    /** 保留旧接口：保存全局 GLOBAL 规则，兼容原「每日上限」配置 */
    void saveGlobalLimit(Integer limit, String operator);

    /** 清空决策/身份缓存 */
    void evictCache();
}
