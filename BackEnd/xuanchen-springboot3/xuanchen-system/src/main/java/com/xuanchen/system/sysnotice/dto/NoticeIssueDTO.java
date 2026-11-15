package com.xuanchen.system.sysnotice.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 通知发布入参。
 * <p>publishTime 特意用 String 而非 LocalDateTime：前端 a-date-picker 的
 * value-format 产出 "yyyy-MM-dd HH:mm:ss"，由服务端用固定 DateTimeFormatter
 * 解析，可给出明确报错，也避免 Jackson 2 / Jackson 3 对 LocalDateTime
 * 反序列化默认格式的差异。</p>
 * <p>接收范围四类可任意组合，最终按登录名去重；listUser 保留旧的「指定人员」
 * 字段名，存量调用方无需改造。</p>
 *
 * @author XuanChen
 * @date 2026-11-10
 */
@Data
public class NoticeIssueDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 通知标题 */
    private String title;
    /** 权威正文：Tiptap JSON */
    private String contentJson;
    /** 发布方式：1立即发布 2定时发布（空值按立即处理） */
    private Integer publishType;
    /** 定时发布时间，格式 yyyy-MM-dd HH:mm:ss */
    private String publishTime;
    /** 是否发送给全部启用账号 */
    private Boolean scopeAll;
    /** 指定部门编码集合（md_dept.dept_code，含下级部门） */
    private List<String> deptCodes;
    /** 指定角色ID集合（sys_role.id） */
    private List<String> roleIds;
    /** 指定人员登录名集合（sys_account.user_name，兼容旧字段） */
    private List<String> listUser;
}
