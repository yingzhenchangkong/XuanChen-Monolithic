package com.xuanchen.system.sysnotice.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 实体类 --> 通知
 *
 * @author XuanChen
 * @date 2025-10-21
 */
@Data
public class SysNotice implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private String id;

    /**
     * 通知标题
     */
    private String title;

    /**
     * 通知内容（兼容列）：服务端派生的净化 HTML，供旧客户端 / 导出 / 全文检索使用
     */
    private String content;

    /**
     * 权威副本：schema v1 的 Tiptap JSON，仅服务端可写
     */
    private String contentJson;

    /**
     * 纯文本摘要：列表 / 检索用，服务端派生，最长 500 字
     */
    private String contentText;

    /**
     * 内容格式：1=存量 Quill HTML，2=Tiptap JSON
     */
    private Integer contentFormat;

    /**
     * 发布方式：1=立即发布，2=定时发布
     */
    private Integer publishType;

    /**
     * 定时发布时间（publishType=2 时有值）
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime publishTime;

    /**
     * 状态：0=待发布 1=已发布 2=已撤销 3=已取消定时
     */
    private Integer status;
    @TableField(exist = false)
    private String statusName;
    /** 发布方式显示名（管理列表 SQL 派生） */
    @TableField(exist = false)
    private String publishTypeName;
    /** 接收范围显示名汇总（管理列表子查询派生） */
    @TableField(exist = false)
    private String targetSummary;

    /**
     * 创建人
     */
    private String createBy;
    @TableField(exist = false)
    private String createName;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    /**
     * 更新人
     */
    private String updateBy;
    @TableField(exist = false)
    private String updateName;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;

    /**
     * 接收用户(单)
     */
    @TableField(exist = false)
    private String userId;
    @TableField(exist = false)
    private String userName;

    /**
     * 接收用户(多)
     */
    @TableField(exist = false)
    private List<String> listUser;

    /**
     * 阅读状态
     */
    @TableField(exist = false)
    private String noticeStatusId;
    @TableField(exist = false)
    private Integer readStatus;
    @TableField(exist = false)
    private String readStatusName;

    /**
     * 阅读时间
     */
    @TableField(exist = false)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private String readTime;
}
