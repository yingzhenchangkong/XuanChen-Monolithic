package com.xuanchen.auth.loglogin.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xuanchen.common.aspect.annotation.DictMethod;
import com.xuanchen.common.entity.Result;
import com.xuanchen.common.excel.FesodSheetExportUtil;
import com.xuanchen.common.utils.StringUtil;
import com.xuanchen.auth.loglogin.entity.LogLogin;
import com.xuanchen.auth.loglogin.service.ILogLoginService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.shiro.authz.annotation.RequiresRoles;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

/**
 * 控制器-->日志 登录
 *
 * @author XuanChen
 * @date 2026-02-04
 */
@RestController
@RequiresRoles("admin")
@RequestMapping("/auth/log/login")
public class LogLoginController {
    @Autowired
    private ILogLoginService logLoginService;

    /**
     * 分页列表查询
     *
     * @param logLogin
     * @param pageNo
     * @param pageSize
     * @param req
     * @return
     */
    @DictMethod
    @GetMapping("/list")
    public Result<IPage<LogLogin>> list(LogLogin logLogin,
                       @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                       @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                       HttpServletRequest req) {
        QueryWrapper<LogLogin> queryWrapper = buildQueryWrapper(logLogin);
        queryWrapper.orderByDesc("login_time");
        Page<LogLogin> page = new Page<>(pageNo, pageSize);
        IPage<LogLogin> pageList = logLoginService.page(page, queryWrapper);
        return Result.success(pageList);
    }

    /**
     * 构造与列表页一致的过滤条件（列表与导出共用，保证「所见即所得」）。
     * endTime 为纯日期（yyyy-MM-dd）时按当天 23:59:59 截止——否则当天日志会被 00:00:00 边界整体排除。
     */
    private QueryWrapper<LogLogin> buildQueryWrapper(LogLogin logLogin) {
        QueryWrapper<LogLogin> queryWrapper = new QueryWrapper<>();
        // 用户名精确查询
        if (StringUtil.isNotEmpty(logLogin.getUserName())) {
            queryWrapper.eq("user_name", logLogin.getUserName());
        }
        // 登录状态精确查询
        if (StringUtil.isNotEmpty(logLogin.getStatus())) {
            queryWrapper.eq("status", logLogin.getStatus());
        }
        // 时间区间查询
        if (StringUtil.isNotEmpty(logLogin.getBeginTime())) {
            queryWrapper.ge("login_time", logLogin.getBeginTime().trim());
        }
        if (StringUtil.isNotEmpty(logLogin.getEndTime())) {
            String endTime = logLogin.getEndTime().trim();
            if (endTime.length() == 10) {
                endTime = endTime + " 23:59:59";
            }
            queryWrapper.le("login_time", endTime);
        }
        return queryWrapper;
    }

    /**
     * 导出excel（与列表页共用同一套查询条件，导出内容跟随筛选）
     *
     * @param response
     * @throws IOException
     */
    @GetMapping(value = "/exportExcel")
    public void exportExcel(LogLogin logLogin, HttpServletResponse response) throws IOException {
        // 主键游标分批查询 + 分批写入，避免 list() 全量加载导致 OOM
        FesodSheetExportUtil.export(response, "登录日志", LogLogin.class, LogLogin::getId, (lastId, batchSize) -> {
            QueryWrapper<LogLogin> queryWrapper = buildQueryWrapper(logLogin);
            if (StringUtil.isNotEmpty(lastId)) {
                queryWrapper.gt("id", lastId);
            }
            queryWrapper.orderByAsc("id");
            return logLoginService.page(FesodSheetExportUtil.cursorPage(batchSize), queryWrapper).getRecords();
        });
    }
}

