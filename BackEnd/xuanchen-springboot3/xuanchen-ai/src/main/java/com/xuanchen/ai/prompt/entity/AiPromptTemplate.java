package com.xuanchen.ai.prompt.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 实体类-->AI提示词模板（助手角色设定）
 * <p>prompt_content 只覆盖系统提示词的「角色设定」首段；
 * RAG 引用规则（编号标注、网络/知识库来源说明、防编造）由后端拼接，不接受模板覆盖，
 * 保证 [n] 引用编号与落库 refs 始终一致。</p>
 *
 * @author XuanChen
 * @date 2026-11-21
 */
@Data
@TableName("ai_prompt_template")
public class AiPromptTemplate implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键（雪花，字符串存储） */
    private String id;

    /** 模板名称 */
    private String templateName;

    /** 用途说明 */
    private String templateDesc;

    /** 角色设定文本（覆盖系统提示词首段） */
    private String promptContent;

    /** 是否默认（1是 0否；全局最多一条，助手未选模板时使用） */
    private Integer isDefault;

    /** 状态（1启用 0停用） */
    private Integer status;

    /** 删除标志（0正常 1删除） */
    @TableLogic
    private Integer delFlag;

    private String createBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    private String updateBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;
}
