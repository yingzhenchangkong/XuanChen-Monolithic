package com.xuanchen.system.usershortcut.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.xuanchen.system.usershortcut.entity.SysUserShortcut;
import com.xuanchen.system.usershortcut.mapper.SysUserShortcutMapper;
import com.xuanchen.system.usershortcut.service.ISysUserShortcutService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Service impl-->用户自定义快捷菜单
 *
 * <p>防越权（IDOR）约定：查询/保存都强制以 user_name = 当前登录用户为条件；
 * 保存为整集覆盖（先删本人记录再批量插入），清空保存即恢复"自动生成"默认。</p>
 *
 * @author XuanChen
 * @date 2026-11-09
 */
@Service
public class SysUserShortcutServiceImpl extends ServiceImpl<SysUserShortcutMapper, SysUserShortcut> implements ISysUserShortcutService {

    /**
     * 快捷菜单上限（与前端工作台展示容量一致）
     */
    private static final int MAX_SHORTCUTS = 32;

    @Override
    public List<SysUserShortcut> listByUser(String userName) {
        LambdaQueryWrapper<SysUserShortcut> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysUserShortcut::getUserName, userName)
                .orderByAsc(SysUserShortcut::getSortNo);
        return this.list(queryWrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveForUser(String userName, List<String> menuIds) {
        // 整集覆盖：先清空本人记录
        LambdaQueryWrapper<SysUserShortcut> deleteWrapper = new LambdaQueryWrapper<>();
        deleteWrapper.eq(SysUserShortcut::getUserName, userName);
        this.remove(deleteWrapper);

        if (menuIds == null || menuIds.isEmpty()) {
            // 空列表 = 恢复默认（自动生成），不写记录
            return;
        }

        // 去重保序 + 截断上限
        List<String> distinctIds = new ArrayList<>(new LinkedHashSet<>(menuIds));
        if (distinctIds.size() > MAX_SHORTCUTS) {
            distinctIds = distinctIds.subList(0, MAX_SHORTCUTS);
        }

        List<SysUserShortcut> records = new ArrayList<>(distinctIds.size());
        for (int i = 0; i < distinctIds.size(); i++) {
            SysUserShortcut shortcut = new SysUserShortcut();
            shortcut.setUserName(userName);
            shortcut.setMenuId(distinctIds.get(i));
            shortcut.setSortNo(i);
            records.add(shortcut);
        }
        this.saveBatch(records);
    }
}
