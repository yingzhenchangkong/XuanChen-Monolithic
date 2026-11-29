package com.xuanchen.auth.loglogin.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.xuanchen.auth.loglogin.entity.LogLogin;
import com.xuanchen.auth.loglogin.mapper.LogLoginMapper;
import com.xuanchen.auth.loglogin.service.ILogLoginService;
import com.xuanchen.common.constant.CommonConst;
import com.xuanchen.common.utils.IPUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Service接口实现类-->登录日志
 *
 * @author XuanChen
 * @date 2026-02-04
 */
@Service
public class LogLoginServiceImpl extends ServiceImpl<LogLoginMapper, LogLogin> implements ILogLoginService {

    @Override
    public void recordLoginLog(String username, Boolean status, String description, HttpServletRequest request) {
        LogLogin log = new LogLogin();
        log.setUserName(username);
        log.setLoginTime(LocalDateTime.now());
        log.setIpAddress(IPUtil.getClientIpAddress(request));
        log.setStatus(Boolean.TRUE.equals(status) ? CommonConst.STATUS_ENABLED : CommonConst.STATUS_DISABLED);
        log.setDescription(description);
        save(log);
    }
}
