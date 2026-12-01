package com.xuanchen.businessprocess.instance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.xuanchen.common.utils.JsonUtils;
import com.xuanchen.common.utils.StringUtil;
import com.xuanchen.businessprocess.definition.entity.BpmDefinition;
import com.xuanchen.businessprocess.definition.entity.BpmDefinitionVO;
import com.xuanchen.businessprocess.definition.service.BpmDefinitionCacheService;
import com.xuanchen.businessprocess.definition.service.IBpmDefinitionService;
import com.xuanchen.businessprocess.engine.BpmEngine;
import com.xuanchen.businessprocess.instance.dto.BpmSubmitDTO;
import com.xuanchen.businessprocess.instance.entity.BpmInstance;
import com.xuanchen.businessprocess.instance.mapper.BpmInstanceMapper;
import com.xuanchen.businessprocess.instance.service.IBpmInstanceService;
import com.xuanchen.businessprocess.record.entity.BpmRecord;
import com.xuanchen.businessprocess.record.mapper.BpmRecordMapper;
import com.xuanchen.businessprocess.support.mapper.BpmSupportMapper;
import com.xuanchen.businessprocess.task.entity.BpmTask;
import com.xuanchen.businessprocess.task.mapper.BpmTaskMapper;
import com.xuanchen.filemanage.office.OfficeEditService;
import com.xuanchen.filemanage.service.IFileInfoService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Service-->审批流程实例
 *
 * @author XuanChen
 * @date 2026-10-23
 */
@Slf4j
@Service
public class BpmInstanceServiceImpl extends ServiceImpl<BpmInstanceMapper, BpmInstance>
        implements IBpmInstanceService {

    @Autowired
    private BpmEngine engine;
    @Autowired
    private IBpmDefinitionService definitionService;
    @Autowired
    private BpmDefinitionCacheService definitionCacheService;
    @Autowired
    private BpmRecordMapper recordMapper;
    @Autowired
    private BpmTaskMapper taskMapper;
    @Autowired
    private BpmSupportMapper supportMapper;
    @Autowired
    private IFileInfoService fileInfoService;
    @Autowired
    private OfficeEditService officeEditService;

    @Override
    public String submit(String userName, BpmSubmitDTO dto) {
        if (StringUtil.isEmpty(dto.getDefinitionId())) {
            return "缺少流程定义ID！";
        }
        if (StringUtil.isEmpty(dto.getBusinessSummary())) {
            return "申请摘要不能为空！";
        }
        BpmDefinitionVO definition = definitionCacheService.get(dto.getDefinitionId());
        if (definition == null) {
            return "流程定义不存在或已被删除！";
        }
        if (definition.getStatus() == null || definition.getStatus() != 1) {
            return "该流程未启用，不能发起申请！";
        }
        BpmInstance instance = new BpmInstance();
        instance.setDefinitionId(definition.getId());
        instance.setDefinitionCode(definition.getCode());
        instance.setDefinitionName(definition.getName());
        instance.setVersion(definition.getVersion() == null ? 1 : definition.getVersion());
        instance.setBusinessType(definition.getBusinessType());
        instance.setBusinessId(dto.getBusinessId());
        instance.setBusinessSummary(dto.getBusinessSummary());
        instance.setFormData(dto.getFormData() == null ? null : JsonUtils.toJson(dto.getFormData()));
        engine.createAndStart(instance, definition.getBpmnXml(), userName, dto.getChosenAssignees());
        return null;
    }

    @Override
    public IPage<BpmInstance> listMine(IPage<BpmInstance> page, String userName, Integer status,
                                       String summary, String definitionName) {
        LambdaQueryWrapper<BpmInstance> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BpmInstance::getApplyUser, userName);
        if (status != null) {
            wrapper.eq(BpmInstance::getStatus, status);
        }
        if (StringUtil.isNotEmpty(summary)) {
            wrapper.like(BpmInstance::getBusinessSummary, summary);
        }
        if (StringUtil.isNotEmpty(definitionName)) {
            wrapper.like(BpmInstance::getDefinitionName, definitionName);
        }
        wrapper.orderByDesc(BpmInstance::getCreateTime);
        // 列表不返回大字段
        wrapper.select(BpmInstance.class,
                i -> !"form_data".equals(i.getColumn()) && !"graph_snapshot".equals(i.getColumn()));
        IPage<BpmInstance> result = this.page(page, wrapper);
        fillNickNames(result.getRecords().stream().map(BpmInstance::getApplyUser).distinct().toList(),
                result.getRecords(), BpmInstance::getApplyUser, BpmInstance::setApplyUserName);
        return result;
    }

    @Override
    public Map<String, Object> records(String instanceId) {
        BpmInstance instance = this.getById(instanceId);
        if (instance == null) {
            throw new IllegalArgumentException("流程实例不存在！");
        }
        List<BpmRecord> records = recordMapper.selectList(new LambdaQueryWrapper<BpmRecord>()
                .eq(BpmRecord::getInstanceId, instanceId).orderByAsc(BpmRecord::getCreateTime));
        List<BpmRecord> safeRecords = records == null ? new ArrayList<>() : records;
        fillNickNames(safeRecords.stream().map(BpmRecord::getOperator).distinct().toList(),
                safeRecords, BpmRecord::getOperator, BpmRecord::setOperatorName);
        Map<String, Object> data = new HashMap<>();
        data.put("instance", instance);
        data.put("records", safeRecords);
        return data;
    }

    @Override
    public Map<String, Object> diagramState(String instanceId) {
        BpmInstance instance = this.getById(instanceId);
        if (instance == null) {
            throw new IllegalArgumentException("流程实例不存在！");
        }
        BpmDefinitionVO definition = definitionCacheService.get(instance.getDefinitionId());
        // 已走节点 = 产生过记录的节点；当前节点 = 实例 current_node_key
        List<BpmRecord> records = recordMapper.selectList(new LambdaQueryWrapper<BpmRecord>()
                .eq(BpmRecord::getInstanceId, instanceId));
        Set<String> passedNodes = new HashSet<>();
        if (records != null) {
            for (BpmRecord record : records) {
                if (StringUtil.isNotEmpty(record.getNodeKey())) {
                    passedNodes.add(record.getNodeKey());
                }
            }
        }
        List<BpmTask> tasks = taskMapper.selectList(new LambdaQueryWrapper<BpmTask>()
                .eq(BpmTask::getInstanceId, instanceId).eq(BpmTask::getStatus, BpmEngine.TASK_PENDING));
        Map<String, Object> data = new HashMap<>();
        data.put("bpmnXml", definition == null ? null : definition.getBpmnXml());
        data.put("currentNodeKey", instance.getCurrentNodeKey());
        data.put("passedNodeKeys", passedNodes);
        data.put("pendingNodeKeys", tasks == null ? new ArrayList<>()
                : tasks.stream().map(BpmTask::getNodeKey).distinct().toList());
        data.put("status", instance.getStatus());
        return data;
    }

    @Override
    public String revoke(String userName, String instanceId) {
        return engine.revoke(userName, instanceId);
    }

    @Override
    public String urge(String userName, String instanceId) {
        return engine.urge(userName, instanceId);
    }

    // ---------- 审批附件预览：业务侧鉴权 + 文件中心内部通道 ----------

    /** 文本预览单次最大读取字节（与文件中心 /fileinfo/text 口径一致） */
    private static final int FILE_TEXT_MAX_BYTES = 512 * 1024;

    @Override
    public String fileViewUrl(String instanceId, String fileId, String username, boolean isAdmin, boolean inline) {
        checkFileAccess(instanceId, fileId, username, isAdmin);
        log.info("审批附件预览 username={} instanceId={} fileId={} action=viewUrl", username, instanceId, fileId);
        return fileInfoService.getUrlInternal(fileId, inline);
    }

    @Override
    public Map<String, Object> fileText(String instanceId, String fileId, String username, boolean isAdmin,
                                        String charset) {
        checkFileAccess(instanceId, fileId, username, isAdmin);
        log.info("审批附件预览 username={} instanceId={} fileId={} action=text", username, instanceId, fileId);
        return fileInfoService.textContentInternal(fileId, charset, FILE_TEXT_MAX_BYTES);
    }

    @Override
    public Map<String, Object> fileOfficeConfig(String instanceId, String fileId, String username, boolean isAdmin,
                                                String theme) {
        checkFileAccess(instanceId, fileId, username, isAdmin);
        log.info("审批附件预览 username={} instanceId={} fileId={} action=officeConfig", username, instanceId, fileId);
        return officeEditService.buildConfigInternal(fileId, username, true, theme);
    }

    /**
     * 附件预览统一鉴权，两道防线缺一不可：
     * <ol>
     *   <li>文件 ID 白名单：必须出现在本实例 form_data 的附件字段里（防止内部通道变成任意文件读取）；</li>
     *   <li>身份：admin / 发起人 / 任务审批人（含已处理、已作废）/ 历史审批记录操作人。</li>
     * </ol>
     */
    private void checkFileAccess(String instanceId, String fileId, String username, boolean isAdmin) {
        if (StringUtil.isEmpty(username)) {
            throw new IllegalArgumentException("请先登录！");
        }
        BpmInstance instance = this.getById(instanceId);
        if (instance == null || (instance.getDelFlag() != null && instance.getDelFlag() == 1)) {
            throw new IllegalArgumentException("流程实例不存在！");
        }
        if (StringUtil.isEmpty(fileId) || !collectAttachmentIds(instance.getFormData()).contains(fileId)) {
            throw new IllegalArgumentException("该文件不在本流程的申请附件中！");
        }
        if (isAdmin || username.equals(instance.getApplyUser())) {
            return;
        }
        Long taskCount = taskMapper.selectCount(new LambdaQueryWrapper<BpmTask>()
                .eq(BpmTask::getInstanceId, instanceId).eq(BpmTask::getAssignee, username));
        if (taskCount != null && taskCount > 0) {
            return;
        }
        Long recordCount = recordMapper.selectCount(new LambdaQueryWrapper<BpmRecord>()
                .eq(BpmRecord::getInstanceId, instanceId).eq(BpmRecord::getOperator, username));
        if (recordCount != null && recordCount > 0) {
            return;
        }
        throw new IllegalArgumentException("无权查看该流程的申请附件！");
    }

    /**
     * 从表单快照里收集附件文件 ID：凡是形如 {id,name} 的对象（数组元素或单值）都算附件，
     * 只认雪花 ID 形态，避免把其他业务字段误当文件。属性层级做深度上限，防御异常大 JSON。
     */
    private Set<String> collectAttachmentIds(String formDataJson) {
        Set<String> ids = new HashSet<>();
        if (StringUtil.isEmpty(formDataJson)) {
            return ids;
        }
        try {
            collectAttachmentIds(JsonUtils.fromJson(formDataJson, Object.class), ids, 0);
        } catch (Exception e) {
            log.warn("解析流程表单附件白名单失败 instanceFormData={}", formDataJson, e);
        }
        return ids;
    }

    private void collectAttachmentIds(Object node, Set<String> ids, int depth) {
        if (node == null || depth > 6) {
            return;
        }
        if (node instanceof Map<?, ?> map) {
            Object id = map.get("id");
            Object name = map.get("name");
            if (id != null && name != null) {
                String fileId = String.valueOf(id);
                if (fileId.matches("\\d{10,}")) {
                    ids.add(fileId);
                }
                return;
            }
            for (Object value : map.values()) {
                collectAttachmentIds(value, ids, depth + 1);
            }
        } else if (node instanceof Iterable<?> iterable) {
            for (Object item : iterable) {
                collectAttachmentIds(item, ids, depth + 1);
            }
        }
    }

    /** 登录名 → 昵称回填（通用反射取值方法引用写法） */
    private <T> void fillNickNames(List<String> userNames, List<T> records,
                                   java.util.function.Function<T, String> getter,
                                   java.util.function.BiConsumer<T, String> setter) {
        if (records == null || records.isEmpty() || userNames == null || userNames.isEmpty()) {
            return;
        }
        List<Map<String, Object>> pairs = supportMapper.mapNickNames(new ArrayList<>(new HashSet<>(userNames)));
        Map<String, String> nameMap = new HashMap<>();
        if (pairs != null) {
            for (Map<String, Object> pair : pairs) {
                Object userName = pair.get("userName");
                Object nickName = pair.get("nickName");
                if (userName != null) {
                    nameMap.put(userName.toString(),
                            nickName == null ? userName.toString() : nickName.toString());
                }
            }
        }
        for (T record : records) {
            String userName = getter.apply(record);
            if (userName != null && nameMap.containsKey(userName)) {
                setter.accept(record, nameMap.get(userName));
            }
        }
    }
}
