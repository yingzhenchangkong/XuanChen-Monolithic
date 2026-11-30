package com.xuanchen.system.systodo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.xuanchen.common.utils.StringUtil;
import com.xuanchen.system.cache.CountCacheService;
import com.xuanchen.system.systodo.dto.TodoCountVO;
import com.xuanchen.system.systodo.entity.SysTodo;
import com.xuanchen.system.systodo.mapper.SysTodoMapper;
import com.xuanchen.system.systodo.service.ISysTodoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Service-->系统待办
 *
 * @author XuanChen
 * @date 2026-10-23
 */
@Service
public class SysTodoServiceImpl extends ServiceImpl<SysTodoMapper, SysTodo> implements ISysTodoService {

    @Autowired
    private CountCacheService countCacheService;

    @Override
    public IPage<SysTodo> listMine(IPage<SysTodo> page, SysTodo sysTodo) {
        LambdaQueryWrapper<SysTodo> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysTodo::getUserName, sysTodo.getUserName());
        if (StringUtil.isNotEmpty(sysTodo.getTitle())) {
            queryWrapper.like(SysTodo::getTitle, sysTodo.getTitle());
        }
        if (sysTodo.getStatus() != null) {
            queryWrapper.eq(SysTodo::getStatus, sysTodo.getStatus());
        }
        if (StringUtil.isNotEmpty(sysTodo.getTodoType())) {
            queryWrapper.eq(SysTodo::getTodoType, sysTodo.getTodoType());
        }
        // 优先级筛选：前端查询表单有「优先级」下拉，漏拼会导致选择后结果不变
        if (sysTodo.getPriority() != null) {
            queryWrapper.eq(SysTodo::getPriority, sysTodo.getPriority());
        }
        // 未完成在前（置顶），同级按优先级升序、创建时间倒序
        queryWrapper.orderByAsc(SysTodo::getStatus)
                .orderByAsc(SysTodo::getPriority)
                .orderByDesc(SysTodo::getCreateTime);
        IPage<SysTodo> result = this.page(page, queryWrapper);
        // overdue 为服务端派生字段（不落库），前端据此把逾期待办与正常待办区分开
        LocalDateTime now = LocalDateTime.now();
        result.getRecords().forEach(todo -> todo.setOverdue(isOverdue(todo, now)));
        return result;
    }

    @Override
    public TodoCountVO countMine(String userName) {
        // 顶栏 60 秒轮询 + 面板展开时连调，纯展示数据走 30 秒短 TTL 缓存；
        // 待办增删改写端点提交后会递增 TODO 域版本，角标即时刷新。
        return countCacheService.todoCount(userName, () -> {
            LocalDateTime now = LocalDateTime.now();
            Long pending = baseMapper.selectCount(new LambdaQueryWrapper<SysTodo>()
                    .eq(SysTodo::getUserName, userName)
                    .eq(SysTodo::getStatus, 0));
            Long overdue = baseMapper.selectCount(new LambdaQueryWrapper<SysTodo>()
                    .eq(SysTodo::getUserName, userName)
                    .eq(SysTodo::getStatus, 0)
                    .isNotNull(SysTodo::getDueDate)
                    .lt(SysTodo::getDueDate, now));
            TodoCountVO vo = new TodoCountVO();
            vo.setPending(pending == null ? 0 : pending.intValue());
            vo.setOverdue(overdue == null ? 0 : overdue.intValue());
            return vo;
        });
    }

    /** 逾期 = 未完成 + 截止时间非空 + 截止时间早于当前时间；已完成待办不再标逾期 */
    private boolean isOverdue(SysTodo todo, LocalDateTime now) {
        return todo.getStatus() != null && todo.getStatus() == 0
                && todo.getDueDate() != null && todo.getDueDate().isBefore(now);
    }
}
