package com.xuanchen.auth.loglogin.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.xuanchen.auth.loglogin.entity.LogLogin;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Service接口-->登录日志
 *
 * @author XuanChen
 * @date 2026-02-04
 */
public interface ILogLoginService extends IService<LogLogin> {

    /**
     * 记录登录日志（认证模块直接调用）
     *
     * @param username    用户名
     * @param status      登录状态（true: 成功, false: 失败）
     * @param description 描述信息
     * @param request     HTTP 请求对象
     */
    void recordLoginLog(String username, Boolean status, String description, HttpServletRequest request);
}
