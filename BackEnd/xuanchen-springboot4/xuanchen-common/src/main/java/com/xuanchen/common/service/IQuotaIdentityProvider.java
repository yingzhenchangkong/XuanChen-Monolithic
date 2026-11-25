package com.xuanchen.common.service;

import java.util.List;

/**
 * 配额身份属性提供方（SPI）。
 * <p>ai 模块不依赖 system/masterdata，通过本接口以 ObjectProvider 收集所有实现；
 * 无任何实现时自动降级为「用户维度 + 全局维度」，不影响启动与基本配额功能。</p>
 *
 * @author XuanChen
 * @date 2026-11-22
 */
public interface IQuotaIdentityProvider {

    /**
     * 用户所属角色编码列表（如 admin / common）。
     *
     * @param username 登录名
     * @return 角色编码；用户不存在返回空列表（非 null）
     */
    List<String> roles(String username);

    /**
     * 用户所属部门编码列表（md_person_dept.dept_id 存的就是 dept_code）。
     *
     * @param username 登录名
     * @return 部门编码；用户不存在或未绑定人员档案返回空列表（非 null）
     */
    List<String> deptCodes(String username);
}
