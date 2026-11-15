package com.xuanchen.system.usershortcut.controller;

import com.xuanchen.common.entity.Result;
import com.xuanchen.common.service.IAuthServiceCommon;
import com.xuanchen.common.utils.StringUtil;
import com.xuanchen.system.usershortcut.dto.ShortcutSaveDTO;
import com.xuanchen.system.usershortcut.service.ISysUserShortcutService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 控制器-->用户自定义快捷菜单
 *
 * <p>数据全部按当前登录用户隔离：无自定义记录时前端回退为
 * "按菜单树自动生成"，保存空列表即恢复默认。</p>
 *
 * @author XuanChen
 * @date 2026-11-09
 */
@RestController
@RequestMapping("/system/shortcut")
public class SysUserShortcutController {

    @Autowired
    private ISysUserShortcutService sysUserShortcutService;
    @Autowired
    private IAuthServiceCommon authServiceCommon;

    /**
     * 我的快捷菜单（按展示顺序返回菜单 id 列表）
     *
     * @param request 请求
     * @return 菜单 id 列表（无自定义时为空数组）
     */
    @GetMapping("/list")
    public Result<List<String>> list(HttpServletRequest request) {
        String userName = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        if (StringUtil.isEmpty(userName)) {
            return Result.unauthorized("未登录或登录已过期，请重新登录！");
        }
        List<String> menuIds = sysUserShortcutService.listByUser(userName).stream()
                .map(item -> item.getMenuId())
                .collect(Collectors.toList());
        return Result.success(menuIds);
    }

    /**
     * 保存我的快捷菜单（整集覆盖；空列表 = 恢复默认）
     *
     * @param dto     入参
     * @param request 请求
     * @return 结果
     */
    @PostMapping("/save")
    public Result<String> save(@RequestBody ShortcutSaveDTO dto, HttpServletRequest request) {
        String userName = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        if (StringUtil.isEmpty(userName)) {
            return Result.unauthorized("未登录或登录已过期，请重新登录！");
        }
        sysUserShortcutService.saveForUser(userName, dto.getMenuIds());
        return Result.success("保存成功！");
    }
}
