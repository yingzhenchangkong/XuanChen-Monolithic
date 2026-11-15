package com.xuanchen.businessprocess.definition.entity;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 流程定义缓存快照。
 *
 * <p>只保留读路径需要的字段：定义基本信息、BPMN XML、节点 key→名称映射、
 * 「发起人自选审批人」节点 key 列表。刻意不缓存 BpmDefinition 实体本身
 * （含 LocalDateTime，sb3/sb4 的 Jackson 反序列化行为不同），也不缓存
 * bpm_instance / bpm_task 运行时状态（行锁强一致）。
 *
 * @author XuanChen
 */
@Data
public class BpmDefinitionVO implements Serializable {
    private String id;
    private String name;
    private String code;
    private String businessType;
    private String remark;
    /** 0 草稿 / 1 启用 / 2 停用 */
    private Integer status;
    private Integer version;
    private String bpmnXml;
    private String onlineFormId;
    /** nodeKey -> nodeName */
    private Map<String, String> nodeNames = new LinkedHashMap<>();
    /** ruleType = 3（发起人自选审批人）的节点 key */
    private List<String> selfSelectNodeKeys = new ArrayList<>();

    public boolean isEnabled() {
        return status != null && status == 1;
    }
}
