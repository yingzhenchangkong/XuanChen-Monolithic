package com.xuanchen.system.sysnotice.entity;

import lombok.Data;

import java.io.Serializable;

/**
 * 实体类 --> 通知接收范围明细。
 * <p>定时发布不预先生成 sys_notice_status 行，到点时按本表记录的范围
 * 重新解析组织成员，因此范围必须持久化。表名按 MyBatis-Plus 约定映射
 * 为 sys_notice_target，主键默认 ASSIGN_ID（雪花字符串）。</p>
 * <p>本表刻意不带审计字段：MybatisInterceptor 只在实体存在对应属性时填充，
 * 不会给它拼出非法列。</p>
 *
 * @author XuanChen
 * @date 2026-11-10
 */
@Data
public class SysNoticeTarget implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private String id;
    /** 通知ID */
    private String noticeId;
    /** 范围类型：1全部人员 2部门 3角色 4人员 */
    private Integer targetType;
    /** 部门编码 / 角色ID / 登录名；全部人员为 null */
    private String targetId;
    /** 范围显示名（发布时快照，用于列表与详情展示） */
    private String targetName;
}
