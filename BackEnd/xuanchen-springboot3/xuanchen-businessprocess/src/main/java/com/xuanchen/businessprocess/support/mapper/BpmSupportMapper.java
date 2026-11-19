package com.xuanchen.businessprocess.support.mapper;

import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * Mapper-->工作流支撑查询（跨 system 表的只读联查）
 *
 * <p>注意模块边界：仅做只读 SELECT，不修改 system 数据。
 * SQL 统一放在同包 mapper/xml/BpmSupportMapper.xml。</p>
 *
 * @author XuanChen
 * @date 2026-10-23
 */
public interface BpmSupportMapper {

    /** 按角色编码查启用账号的登录名 */
    List<String> listUserNamesByRoleCode(@Param("roleCode") String roleCode);

    /** 按登录名集合查 映射 userName -> nickName */
    List<Map<String, Object>> mapNickNames(@Param("userNames") List<String> userNames);

    /** 启用账号下拉（userName + nickName，发起人自选审批人用，登录级） */
    List<Map<String, Object>> listEnabledAccounts();

    /** 校验账号存在且启用（转办/委托目标校验用） */
    int countEnabledAccount(@Param("userName") String userName);

    /** 查部门负责人（md_dept.leader_user，存登录名；部门不存在/已删除返回 null） */
    String findDeptLeaderUser(@Param("deptCode") String deptCode);

    /** 全量启用部门（dept_code / parent_dept_code / leader_user），引擎内存中沿部门树上溯找负责人 */
    List<Map<String, Object>> listAllDepts();

    /** 登录账号（经绑定人员）所属部门编码集合（md_person_dept.dept_id 存 dept_code；未绑定人员返回空） */
    List<String> listPersonDeptCodes(@Param("userName") String userName);
}
