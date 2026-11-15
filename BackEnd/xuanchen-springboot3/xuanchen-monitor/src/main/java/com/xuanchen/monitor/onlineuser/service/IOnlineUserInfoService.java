package com.xuanchen.monitor.onlineuser.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.IService;
import com.xuanchen.monitor.onlineuser.entity.OnlineUserInfo;
import com.xuanchen.monitor.onlineuser.entity.OnlineUserStat;

/**
 * Service接口-->在线用户
 *
 * @author XuanChen
 * @date 2026-01-29
 */
public interface IOnlineUserInfoService extends IService<OnlineUserInfo> {
    /**
     * 分页列表
     *
     * @param page     分页参数
     * @param userName 用户名/昵称模糊搜索关键字，可为空
     * @return 分页结果
     */
    IPage<OnlineUserInfo> list(Page<OnlineUserInfo> page, String userName);

    /**
     * 在线会话概览统计（总数 / PC / 移动端 / 未知）
     *
     * @return 统计结果
     */
    OnlineUserStat stat();
}
