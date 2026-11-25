package com.xuanchen.system.quota;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xuanchen.common.service.IQuotaIdentityProvider;
import com.xuanchen.common.utils.StringUtil;
import com.xuanchen.masterdata.mdpersondept.entity.MdPersonDept;
import com.xuanchen.masterdata.mdpersondept.mapper.MdPersonDeptMapper;
import com.xuanchen.system.sysaccount.entity.SysAccount;
import com.xuanchen.system.sysaccount.mapper.SysAccountMapper;
import com.xuanchen.system.sysaccountrole.entity.SysAccountRole;
import com.xuanchen.system.sysaccountrole.mapper.SysAccountRoleMapper;
import com.xuanchen.system.sysrole.entity.SysRole;
import com.xuanchen.system.sysrole.mapper.SysRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 配额身份属性提供方（system 实现）：从账号/角色关系与人员部门关系取用户的角色编码、部门编码。
 * <p>ai 模块通过 ObjectProvider 收集本实现；未引入 system 模块时自动降级为仅用户/全局维度。</p>
 *
 * @author XuanChen
 * @date 2026-11-22
 */
@Service
@RequiredArgsConstructor
public class QuotaIdentityProviderImpl implements IQuotaIdentityProvider {

    private final SysAccountMapper accountMapper;
    private final SysAccountRoleMapper accountRoleMapper;
    private final SysRoleMapper roleMapper;
    private final MdPersonDeptMapper personDeptMapper;

    @Override
    public List<String> roles(String username) {
        SysAccount account = account(username);
        if (account == null) {
            return List.of();
        }
        List<SysAccountRole> links = accountRoleMapper.selectList(
                new LambdaQueryWrapper<SysAccountRole>().eq(SysAccountRole::getAccountId, account.getId()));
        if (links.isEmpty()) {
            return List.of();
        }
        List<String> roleIds = links.stream().map(SysAccountRole::getRoleId)
                .filter(StringUtil::isNotEmpty).distinct().toList();
        if (roleIds.isEmpty()) {
            return List.of();
        }
        // 仅启用角色；SysRole 带 @TableLogic，自动过滤 del_flag
        List<SysRole> roles = roleMapper.selectList(new LambdaQueryWrapper<SysRole>()
                .in(SysRole::getId, roleIds).eq(SysRole::getStatus, 1));
        return roles.stream().map(SysRole::getRoleCode)
                .filter(StringUtil::isNotEmpty).distinct().toList();
    }

    @Override
    public List<String> deptCodes(String username) {
        SysAccount account = account(username);
        if (account == null || StringUtil.isEmpty(account.getPersonId())) {
            return List.of();
        }
        // md_person_dept.dept_id 存的就是 dept_code
        List<MdPersonDept> links = personDeptMapper.selectList(
                new LambdaQueryWrapper<MdPersonDept>().eq(MdPersonDept::getPersonId, account.getPersonId()));
        return links.stream().map(MdPersonDept::getDeptId)
                .filter(StringUtil::isNotEmpty).distinct().toList();
    }

    private SysAccount account(String username) {
        if (StringUtil.isEmpty(username)) {
            return null;
        }
        // 不用 selectOne（多条会抛异常），取首条即可；避免 .last("LIMIT 1") 的方言残留
        List<SysAccount> list = accountMapper.selectList(
                new LambdaQueryWrapper<SysAccount>().eq(SysAccount::getUserName, username.trim()));
        return list.isEmpty() ? null : list.get(0);
    }
}
