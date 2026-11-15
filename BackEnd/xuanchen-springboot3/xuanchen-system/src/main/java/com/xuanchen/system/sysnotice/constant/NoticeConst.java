package com.xuanchen.system.sysnotice.constant;

/**
 * 通知发布状态 / 接收范围常量。
 * <p>两版后端（springboot3 / springboot4）共用同一套取值，数据库列语义见
 * Documents/migrations/2026-11-10_sys_notice_schedule_target.sql。</p>
 *
 * @author XuanChen
 * @date 2026-11-10
 */
public final class NoticeConst {

    private NoticeConst() {
    }

    /** 立即发布 */
    public static final int PUBLISH_TYPE_IMMEDIATE = 1;
    /** 定时发布 */
    public static final int PUBLISH_TYPE_SCHEDULED = 2;

    /** 待发布（定时未到，用户侧完全不可见） */
    public static final int STATUS_PENDING = 0;
    /** 已发布 */
    public static final int STATUS_PUBLISHED = 1;
    /** 已撤销 */
    public static final int STATUS_REVOKED = 2;
    /** 已取消定时 */
    public static final int STATUS_CANCELED = 3;

    /** 全部启用账号 */
    public static final int TARGET_ALL = 1;
    /** 指定部门（target_id 存 md_dept.dept_code，含下级部门） */
    public static final int TARGET_DEPT = 2;
    /** 指定角色（target_id 存 sys_role.id） */
    public static final int TARGET_ROLE = 3;
    /** 指定人员（target_id 存 sys_account.user_name） */
    public static final int TARGET_USER = 4;

    /** 前后端约定的时间字符串格式 */
    public static final String TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";
}
