package com.xuanchen.system.sysnotice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xuanchen.system.sysnotice.entity.SysNoticeTarget;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

/**
 * Mapper --> 通知接收范围 + 范围展开查询。
 * <p>跨模块只读联查（sys_account / sys_role / md_person_dept）集中在此，
 * 全部过滤「账号启用且未删除」，避免把冻结或已删除账号写进接收人。</p>
 * <p>md_person_dept.dept_id 存的是 md_dept.dept_code 而非部门主键；部门编码
 * 为层级前缀式（XC001 / XC001001），故用 LIKE '编码%' 同时覆盖下级部门。</p>
 *
 * @author XuanChen
 * @date 2026-11-10
 */
@Repository
public interface SysNoticeTargetMapper extends BaseMapper<SysNoticeTarget> {

    /** 全部启用账号登录名 */
    @Select("SELECT user_name FROM sys_account WHERE del_flag = 0 AND status = 1 ORDER BY user_name")
    List<String> listAllEnabledUserNames();

    /** 按部门编码（含下级部门）查启用账号登录名；codes 由调用方保证非空 */
    @Select("<script>"
            + "SELECT DISTINCT a.user_name FROM sys_account a "
            + "JOIN md_person_dept pd ON pd.person_id = a.person_id "
            + "WHERE a.del_flag = 0 AND a.status = 1 AND ("
            + "<foreach collection='codes' item='c' separator=' OR '> pd.dept_id LIKE CONCAT(#{c}, '%') </foreach>"
            + ")</script>")
    List<String> listUserNamesByDeptCodes(@Param("codes") List<String> codes);

    /** 按角色ID查启用账号登录名；ids 由调用方保证非空 */
    @Select("<script>"
            + "SELECT DISTINCT a.user_name FROM sys_account a "
            + "JOIN sys_account_role ar ON ar.account_id = a.id "
            + "JOIN sys_role r ON r.id = ar.role_id "
            + "WHERE a.del_flag = 0 AND a.status = 1 AND r.del_flag = 0 AND r.status = 1 "
            + "AND r.id IN <foreach collection='ids' item='i' open='(' separator=',' close=')'>#{i}</foreach>"
            + "</script>")
    List<String> listUserNamesByRoleIds(@Param("ids") List<String> ids);

    /** 按登录名集合回查有效账号，顺带过滤前端伪造/已失效的用户名 */
    @Select("<script>"
            + "SELECT user_name FROM sys_account "
            + "WHERE del_flag = 0 AND status = 1 "
            + "AND user_name IN <foreach collection='names' item='n' open='(' separator=',' close=')'>#{n}</foreach>"
            + "</script>")
    List<String> listEnabledUserNames(@Param("names") List<String> names);

    /** 部门编码 -> 部门名称（用于范围显示名快照） */
    @Select("<script>"
            + "SELECT dept_code AS k, dept_name AS v FROM md_dept WHERE del_flag = 0 "
            + "AND dept_code IN <foreach collection='codes' item='c' open='(' separator=',' close=')'>#{c}</foreach>"
            + "</script>")
    List<Map<String, Object>> mapDeptNames(@Param("codes") List<String> codes);

    /** 角色ID -> 角色名称 */
    @Select("<script>"
            + "SELECT id AS k, role_name AS v FROM sys_role WHERE del_flag = 0 "
            + "AND id IN <foreach collection='ids' item='i' open='(' separator=',' close=')'>#{i}</foreach>"
            + "</script>")
    List<Map<String, Object>> mapRoleNames(@Param("ids") List<String> ids);

    /** 登录名 -> 昵称 */
    @Select("<script>"
            + "SELECT user_name AS k, COALESCE(NULLIF(nick_name, ''), user_name) AS v FROM sys_account "
            + "WHERE user_name IN <foreach collection='names' item='n' open='(' separator=',' close=')'>#{n}</foreach>"
            + "</script>")
    List<Map<String, Object>> mapUserNames(@Param("names") List<String> names);

    /** 某条通知的范围显示名（用于列表 / 详情展示） */
    @Select("SELECT target_name FROM sys_notice_target "
            + "WHERE notice_id = #{noticeId} AND target_name IS NOT NULL ORDER BY target_type, id")
    List<String> listTargetNames(@Param("noticeId") String noticeId);
}
