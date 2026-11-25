package com.xuanchen.ai.kb.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 实体类-->AI知识库协作成员
 * <p>知识库属主（ai_kb.create_by）之外的可访问人：permission 1=可编辑 2=只读。
 * 与 visibility 配合控制「谁可见/可检索/可管理」知识库。</p>
 *
 * @author XuanChen
 * @date 2026-11-21
 */
@Data
@TableName("ai_kb_collaborator")
public class AiKbCollaborator implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键（雪花，字符串存储）
     */
    private String id;

    /**
     * 知识库id（ai_kb.id）
     */
    private String kbId;

    /**
     * 协作者登录名
     */
    private String username;

    /**
     * 协作权限（1=可编辑，2=只读）
     */
    private Integer permission;

    /**
     * 创建者（知识库属主）
     */
    private String createBy;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
}
