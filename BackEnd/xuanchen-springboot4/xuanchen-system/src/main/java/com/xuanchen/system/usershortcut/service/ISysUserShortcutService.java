package com.xuanchen.system.usershortcut.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.xuanchen.system.usershortcut.entity.SysUserShortcut;

import java.util.List;

/**
 * Service-->用户自定义快捷菜单
 *
 * @author XuanChen
 * @date 2026-11-09
 */
public interface ISysUserShortcutService extends IService<SysUserShortcut> {

    /**
     * 查询用户快捷菜单（按 sort_no 升序）
     *
     * @param userName 用户名
     * @return 快捷菜单记录列表
     */
    List<SysUserShortcut> listByUser(String userName);

    /**
     * 保存用户快捷菜单（整集覆盖：先删后插，菜单顺序即数组顺序）
     *
     * @param userName 用户名
     * @param menuIds  菜单 id 列表（去重、上限 32）
     */
    void saveForUser(String userName, List<String> menuIds);
}
