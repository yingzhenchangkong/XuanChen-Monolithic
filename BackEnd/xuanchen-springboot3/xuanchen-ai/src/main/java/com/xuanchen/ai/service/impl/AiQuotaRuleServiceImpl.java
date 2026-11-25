package com.xuanchen.ai.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.xuanchen.ai.config.AiProperties;
import com.xuanchen.ai.entity.AiQuota;
import com.xuanchen.ai.entity.AiQuotaRule;
import com.xuanchen.ai.mapper.AiQuotaMapper;
import com.xuanchen.ai.mapper.AiQuotaRuleMapper;
import com.xuanchen.ai.service.IAiQuotaRuleService;
import com.xuanchen.common.service.IQuotaIdentityProvider;
import com.xuanchen.common.utils.StringUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * AI 差异化配额规则服务实现。
 * <p>决策链 USER &gt; ROLE &gt; DEPT &gt; GLOBAL &gt; yml；同维度多条命中取最严格。
 * 规则本地缓存 30s（保存/启停/删除即清），身份属性缓存 5min；
 * 身份属性经 SPI 收集，无 system 模块实现时自动降级为仅 USER + GLOBAL 维度。</p>
 *
 * @author XuanChen
 * @date 2026-11-22
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiQuotaRuleServiceImpl extends ServiceImpl<AiQuotaRuleMapper, AiQuotaRule>
        implements IAiQuotaRuleService {

    private static final long RULE_CACHE_TTL_MS = 30_000L;
    private static final long IDENTITY_CACHE_TTL_MS = 5 * 60_000L;
    private static final int LIMIT_MAX = 100_000;

    /** 维度编码（与 DDL 注释一致） */
    private static final int SCOPE_USER = 1;
    private static final int SCOPE_ROLE = 2;
    private static final int SCOPE_DEPT = 3;
    private static final int SCOPE_GLOBAL = 99;
    private static final String GLOBAL_KEY = "GLOBAL";

    private final AiProperties aiProperties;
    private final ObjectProvider<IQuotaIdentityProvider> identityProviders;
    private final AiQuotaMapper quotaMapper;

    /** 规则缓存 */
    private volatile List<AiQuotaRule> cachedRules;
    private volatile long cachedRulesAt;

    /** 身份属性缓存（用户名 -> 角色/部门集合 + 时间戳） */
    private final Map<String, Identity> identityCache = Collections.synchronizedMap(new HashMap<>());

    private record Decision(int limit, String scope, String ruleId, String scopeValue)
            implements IAiQuotaRuleService.Decision {
    }

    private record Identity(List<String> roles, List<String> deptCodes, long at) {
    }

    @Override
    public IAiQuotaRuleService.Decision resolve(String username, boolean isAdmin) {
        List<AiQuotaRule> rules = enabledRules();
        Identity identity = identity(username);

        // 0、admin 无条件豁免（拍板：默认豁免；置于决策链最顶端，
        //    避免 admin 命中其他角色/部门的严格规则而被限额）。SQL 另建 USER=admin=0 规则供页面可见维护。
        if (isAdmin || (username != null && "admin".equalsIgnoreCase(username))) {
            return new Decision(0, "ADMIN", null, username);
        }
        // 1、用户维度（最高优先级）；globalLimit() 以 null 用户名调用，跳过该维度
        AiQuotaRule hit = strictest(match(rules, SCOPE_USER,
                StringUtil.isEmpty(username) ? List.of() : List.of(username)));
        if (hit != null) {
            return fromRule(hit, "USER");
        }
        // 2、角色维度：用户命中多个角色时，在同维度内取最严格
        hit = strictest(match(rules, SCOPE_ROLE, identity.roles()));
        if (hit != null) {
            return fromRule(hit, "ROLE");
        }
        // 3、部门维度
        hit = strictest(match(rules, SCOPE_DEPT, identity.deptCodes()));
        if (hit != null) {
            return fromRule(hit, "DEPT");
        }
        // 4、全局维度
        hit = strictest(match(rules, SCOPE_GLOBAL, List.of(GLOBAL_KEY)));
        if (hit != null) {
            return fromRule(hit, "GLOBAL");
        }
        // 5、全部未命中 → yml 默认（admin 已在步骤 0 豁免，不会走到这里）
        return new Decision(Math.max(0, aiProperties.getQuota().getDailyChatLimit()), "YML", null, null);
    }

    @Override
    public List<AiQuotaRule> listRules(Integer scopeType, Integer status, String keyword) {
        LambdaQueryWrapper<AiQuotaRule> w = new LambdaQueryWrapper<>();
        if (scopeType != null) {
            w.eq(AiQuotaRule::getScopeType, scopeType);
        }
        if (status != null) {
            w.eq(AiQuotaRule::getStatus, status);
        }
        if (StringUtil.isNotEmpty(keyword)) {
            w.like(AiQuotaRule::getScopeValue, keyword.trim());
        }
        w.orderByAsc(AiQuotaRule::getScopeType).orderByAsc(AiQuotaRule::getPriority)
                .orderByDesc(AiQuotaRule::getCreateTime);
        return list(w);
    }

    @Override
    public void saveRule(AiQuotaRule rule, String operator) {
        if (rule == null) {
            throw new IllegalArgumentException("规则不能为空");
        }
        int scope = rule.getScopeType() == null ? -1 : rule.getScopeType();
        if (scope != SCOPE_USER && scope != SCOPE_ROLE && scope != SCOPE_DEPT && scope != SCOPE_GLOBAL) {
            throw new IllegalArgumentException("维度不合法（1用户/2角色/3部门/99全局）");
        }
        if (StringUtil.isEmpty(rule.getScopeValue())) {
            throw new IllegalArgumentException("对象值不能为空");
        }
        if (scope == SCOPE_GLOBAL) {
            rule.setScopeValue(GLOBAL_KEY);
        }
        int limit = rule.getDailyLimit() == null ? -1 : rule.getDailyLimit();
        if (limit < 0 || limit > LIMIT_MAX) {
            throw new IllegalArgumentException("每日上限须为 0~" + LIMIT_MAX + " 之间的整数");
        }
        if (rule.getStatus() == null) {
            rule.setStatus(1);
        }
        if (rule.getPriority() == null) {
            rule.setPriority(0);
        }
        LocalDateTime now = LocalDateTime.now();
        // 唯一键冲突检查：(scope_type, scope_value)
        LambdaQueryWrapper<AiQuotaRule> exist = new LambdaQueryWrapper<AiQuotaRule>()
                .eq(AiQuotaRule::getScopeType, scope)
                .eq(AiQuotaRule::getScopeValue, rule.getScopeValue().trim());
        if (StringUtil.isNotEmpty(rule.getId())) {
            exist.ne(AiQuotaRule::getId, rule.getId());
        }
        if (count(exist) > 0) {
            throw new IllegalArgumentException("该维度下的对象已配置规则，请勿重复添加");
        }
        rule.setScopeValue(rule.getScopeValue().trim());
        if (StringUtil.isEmpty(rule.getId())) {
            rule.setId(null);
            rule.setCreateBy(operator);
            rule.setCreateTime(now);
            rule.setUpdateBy(operator);
            rule.setUpdateTime(now);
            save(rule);
        } else {
            rule.setUpdateBy(operator);
            rule.setUpdateTime(now);
            updateById(rule);
        }
        evictCache();
    }

    @Override
    public void deleteRule(String id) {
        if (StringUtil.isEmpty(id)) {
            return;
        }
        removeById(id);
        evictCache();
    }

    @Override
    public void toggleRule(String id, Integer status, String operator) {
        if (StringUtil.isEmpty(id) || status == null) {
            return;
        }
        AiQuotaRule rule = getById(id);
        if (rule == null) {
            return;
        }
        rule.setStatus(status == 1 ? 1 : 0);
        rule.setUpdateBy(operator);
        rule.setUpdateTime(LocalDateTime.now());
        updateById(rule);
        evictCache();
    }

    @Override
    public List<String> rolesOf(String username) {
        return identity(username).roles();
    }

    @Override
    public Map<String, Object> mine(String username, boolean isAdmin) {
        IAiQuotaRuleService.Decision d = resolve(username, isAdmin);
        Map<String, Object> out = new HashMap<>();
        out.put("limit", d.limit());
        out.put("scope", d.scope());
        out.put("scopeValue", d.scopeValue());
        out.put("ruleId", d.ruleId());
        // 当日已用（未开始对话时无行，按 0 计）
        int used = 0;
        if (StringUtil.isNotEmpty(username)) {
            String today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
            AiQuota quota = quotaMapper.selectOne(new LambdaQueryWrapper<AiQuota>()
                    .eq(AiQuota::getUsername, username).eq(AiQuota::getQuotaDate, today), false);
            if (quota != null && quota.getUsedCount() != null) {
                used = quota.getUsedCount();
            }
        }
        out.put("used", used);
        out.put("remaining", d.limit() > 0 ? Math.max(0, d.limit() - used) : -1);
        return out;
    }

    @Override
    public int globalLimit() {
        IAiQuotaRuleService.Decision d = resolve(null, false);
        // 只取 GLOBAL 或 yml 兜底（传入 null 用户不会命中 USER/角色/部门）
        return d.limit();
    }

    @Override
    public void saveGlobalLimit(Integer limit, String operator) {
        AiQuotaRule rule = new AiQuotaRule();
        rule.setScopeType(SCOPE_GLOBAL);
        rule.setScopeValue(GLOBAL_KEY);
        rule.setDailyLimit(limit);
        rule.setStatus(1);
        AiQuotaRule exist = getOne(new LambdaQueryWrapper<AiQuotaRule>()
                .eq(AiQuotaRule::getScopeType, SCOPE_GLOBAL)
                .eq(AiQuotaRule::getScopeValue, GLOBAL_KEY), false);
        if (exist != null) {
            rule.setId(exist.getId());
        }
        saveRule(rule, operator);
    }

    @Override
    public void evictCache() {
        cachedRules = null;
        cachedRulesAt = 0L;
        identityCache.clear();
    }

    // ---------------- 内部方法 ----------------

    private List<AiQuotaRule> enabledRules() {
        List<AiQuotaRule> cached = cachedRules;
        long now = System.currentTimeMillis();
        if (cached != null && now - cachedRulesAt < RULE_CACHE_TTL_MS) {
            return cached;
        }
        synchronized (this) {
            if (cachedRules != null && System.currentTimeMillis() - cachedRulesAt < RULE_CACHE_TTL_MS) {
                return cachedRules;
            }
            List<AiQuotaRule> list = list(new LambdaQueryWrapper<AiQuotaRule>()
                    .eq(AiQuotaRule::getStatus, 1));
            cachedRules = list == null ? List.of() : List.copyOf(list);
            cachedRulesAt = System.currentTimeMillis();
            return cachedRules;
        }
    }

    private Identity identity(String username) {
        if (StringUtil.isEmpty(username)) {
            return new Identity(List.of(), List.of(), System.currentTimeMillis());
        }
        Identity cached = identityCache.get(username);
        long now = System.currentTimeMillis();
        if (cached != null && now - cached.at < IDENTITY_CACHE_TTL_MS) {
            return cached;
        }
        List<String> roles = new ArrayList<>();
        List<String> depts = new ArrayList<>();
        for (IQuotaIdentityProvider provider : identityProviders.orderedStream().toList()) {
            try {
                List<String> r = provider.roles(username);
                if (r != null) {
                    roles.addAll(r);
                }
            } catch (Exception e) {
                log.warn("配额身份属性-角色读取失败 provider={} username={}: {}",
                        provider.getClass().getSimpleName(), username, e.getMessage());
            }
            try {
                List<String> d = provider.deptCodes(username);
                if (d != null) {
                    depts.addAll(d);
                }
            } catch (Exception e) {
                log.warn("配额身份属性-部门读取失败 provider={} username={}: {}",
                        provider.getClass().getSimpleName(), username, e.getMessage());
            }
        }
        Identity fresh = new Identity(List.copyOf(roles), List.copyOf(depts), now);
        identityCache.put(username, fresh);
        return fresh;
    }

    /** 命中指定维度且对象值在候选集合内的全部启用规则 */
    private List<AiQuotaRule> match(List<AiQuotaRule> rules, int scopeType, List<String> values) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }
        Set<String> valueSet = new HashSet<>(values);
        List<AiQuotaRule> out = new ArrayList<>();
        for (AiQuotaRule r : rules) {
            if (r.getScopeType() != null && r.getScopeType() == scopeType
                    && valueSet.contains(r.getScopeValue())) {
                out.add(r);
            }
        }
        return out;
    }

    /**
     * 同维度多条命中取最严格：最小正数；0=不限视为无穷大（被任意正数覆盖）；全是 0 则取 0。
     */
    private AiQuotaRule strictest(List<AiQuotaRule> matched) {
        AiQuotaRule best = null;
        int bestLimit = Integer.MAX_VALUE;
        AiQuotaRule zero = null;
        for (AiQuotaRule r : matched) {
            int limit = Math.max(0, r.getDailyLimit() == null ? 0 : r.getDailyLimit());
            if (limit == 0) {
                if (zero == null) {
                    zero = r;
                }
                continue;
            }
            if (limit < bestLimit || (limit == bestLimit && best != null
                    && r.getPriority() != null && best.getPriority() != null
                    && r.getPriority() > best.getPriority())) {
                best = r;
                bestLimit = limit;
            }
        }
        return best != null ? best : zero;
    }

    private Decision fromRule(AiQuotaRule rule, String scope) {
        return new Decision(Math.max(0, rule.getDailyLimit() == null ? 0 : rule.getDailyLimit()),
                scope, rule.getId(), rule.getScopeValue());
    }
}
