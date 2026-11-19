package com.xuanchen.system.sysnotice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xuanchen.system.sysnotice.entity.SysNoticeTarget;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

/**
 * Mapper --> 通知接收范围 + 范围展开查询。
 *
 * <p>跨模块只读联查（sys_account / sys_role / md_person_dept）集中在此，
 * 全部过滤「账号启用且未删除」，避免把冻结或已删除账号写进接收人。</p>
 * <p>md_person_dept.dept_id 存的是 md_dept.dept_code 而非部门主键；部门编码
 * 为层级前缀式（XC001 / XC001001），故用 LIKE '编码%' 同时覆盖下级部门。</p>
 * <p>自定义 SQL 统一放在同包 {@code mapper/xml/SysNoticeTargetMapper.xml}。</p>
 *
 * @author XuanChen
 * @date 2026-11-10
 */
@Repository
public interface SysNoticeTargetMapper extends BaseMapper<SysNoticeTarget> {

    /** 全部启用账号登录名 */
    List<String> listAllEnabledUserNames();

    /** 按部门编码（含下级部门）查启用账号登录名；codes 由调用方保证非空 */
    List<String> listUserNamesByDeptCodes(@Param("codes") List<String> codes);

    /** 按角色ID查启用账号登录名；ids 由调用方保证非空 */
    List<String> listUserNamesByRoleIds(@Param("ids") List<String> ids);

    /** 按登录名集合回查有效账号，顺带过滤前端伪造/已失效的用户名 */
    List<String> listEnabledUserNames(@Param("names") List<String> names);

    /** 部门编码 -> 部门名称（用于范围显示名快照） */
    List<Map<String, Object>> mapDeptNames(@Param("codes") List<String> codes);

    /** 角色ID -> 角色名称 */
    List<Map<String, Object>> mapRoleNames(@Param("ids") List<String> ids);

    /** 登录名 -> 昵称 */
    List<Map<String, Object>> mapUserNames(@Param("names") List<String> names);

    /** 某条通知的范围显示名（用于列表 / 详情展示） */
    List<String> listTargetNames(@Param("noticeId") String noticeId);
}
