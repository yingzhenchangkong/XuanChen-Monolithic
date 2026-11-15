package com.xuanchen.businessprocess.definition.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xuanchen.businessprocess.definition.entity.BpmDefinition;
import com.xuanchen.businessprocess.definition.entity.BpmDefinitionVO;
import com.xuanchen.businessprocess.definition.entity.BpmNode;
import com.xuanchen.businessprocess.definition.entity.BpmNodeRule;
import com.xuanchen.businessprocess.definition.mapper.BpmNodeMapper;
import com.xuanchen.businessprocess.definition.mapper.BpmNodeRuleMapper;
import com.xuanchen.common.cache.CacheDomains;
import com.xuanchen.common.cache.CacheSupport;
import com.xuanchen.common.utils.JsonUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 流程定义聚合缓存。
 *
 * <p>原 chooserNodes 一次请求连查 bpm_definition + bpm_node + bpm_node_rule 三张表，
 * 发起流程 / 进度图还要再读 bpm_definition.bpmn_xml。这里把「定义 + 节点名 + 自选审批人节点」
 * 聚合成一个快照按 definitionId 缓存，命中时这些读点零 SQL。
 *
 * <p>失效由 CacheInvalidationAspect 在 BpmDefinitionController 的
 * add / edit / delete / changeStatus / saveDiagram / bindForm 等写端点提交后递增 BPM 域版本。
 * 定义启用后仍可编辑（无状态锁），因此写端点覆盖必须完整 —— 这也是采用统一切面而非
 * 逐个埋点的主要原因。
 *
 * <p>运行期审批推进读的是 bpm_instance.graph_snapshot 冻结快照，不经过本缓存。
 *
 * @author XuanChen
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BpmDefinitionCacheService {

    @Autowired
    private CacheSupport cacheSupport;
    @Autowired
    private IBpmDefinitionService definitionService;
    @Autowired
    private BpmNodeMapper nodeMapper;
    @Autowired
    private BpmNodeRuleMapper ruleMapper;

    @Value("${xuanchen.cache.bpm-ttl-seconds:3600}")
    private long ttlSeconds = 3600;

    public BpmDefinitionVO get(String definitionId) {
        if (definitionId == null || definitionId.isBlank()) {
            return null;
        }
        if (!cacheSupport.isEnabled()) {
            return load(definitionId);
        }
        String key = "def:" + definitionId;
        String raw = cacheSupport.read(CacheDomains.BPM, key);
        if (raw != null) {
            if (CacheSupport.NULL_MARK.equals(raw)) {
                return null;
            }
            try {
                return JsonUtils.fromJson(raw, BpmDefinitionVO.class);
            } catch (Exception e) {
                log.warn("[CACHE] 流程定义反序列化失败 id={}，降级回源", definitionId, e);
            }
        }
        BpmDefinitionVO value = load(definitionId);
        cacheSupport.write(CacheDomains.BPM, key,
                value == null ? CacheSupport.NULL_MARK : JsonUtils.toJson(value), ttlSeconds);
        return value;
    }

    private BpmDefinitionVO load(String definitionId) {
        BpmDefinition definition = definitionService.getById(definitionId);
        if (definition == null) {
            return null;
        }
        BpmDefinitionVO vo = new BpmDefinitionVO();
        vo.setId(definition.getId());
        vo.setName(definition.getName());
        vo.setCode(definition.getCode());
        vo.setBusinessType(definition.getBusinessType());
        vo.setRemark(definition.getRemark());
        vo.setStatus(definition.getStatus());
        vo.setVersion(definition.getVersion());
        vo.setBpmnXml(definition.getBpmnXml());
        vo.setOnlineFormId(definition.getOnlineFormId());

        Map<String, String> names = new LinkedHashMap<>();
        List<BpmNode> nodes = nodeMapper.selectList(new LambdaQueryWrapper<BpmNode>()
                .eq(BpmNode::getDefinitionId, definitionId));
        if (nodes != null) {
            for (BpmNode node : nodes) {
                if (node != null && node.getNodeKey() != null) {
                    names.put(node.getNodeKey(), node.getNodeName());
                }
            }
        }
        vo.setNodeNames(names);

        List<String> keys = new ArrayList<>();
        List<BpmNodeRule> rules = ruleMapper.selectList(new LambdaQueryWrapper<BpmNodeRule>()
                .eq(BpmNodeRule::getDefinitionId, definitionId)
                .eq(BpmNodeRule::getRuleType, 3));
        if (rules != null) {
            for (BpmNodeRule rule : rules) {
                if (rule != null && rule.getNodeKey() != null) {
                    keys.add(rule.getNodeKey());
                }
            }
        }
        vo.setSelfSelectNodeKeys(keys);
        return vo;
    }
}
