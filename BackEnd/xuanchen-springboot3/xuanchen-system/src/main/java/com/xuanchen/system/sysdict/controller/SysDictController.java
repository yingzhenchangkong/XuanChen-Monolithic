package com.xuanchen.system.sysdict.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xuanchen.common.api.DictApi.entity.DictItemVO;
import com.xuanchen.common.api.DictApi.service.DictCacheService;
import com.xuanchen.common.constant.TipConst;
import com.xuanchen.common.entity.Result;
import com.xuanchen.common.utils.StringUtil;
import com.xuanchen.system.sysdict.entity.SysDict;
import com.xuanchen.system.sysdict.entity.SysDictItem;
import com.xuanchen.system.sysdict.service.ISysDictItemService;
import com.xuanchen.system.sysdict.service.ISysDictService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 控制器-->字典
 * <p>
 * 缓存约定：管理页的 list / listItem / validate 直接读库（实时性、分页与唯一性校验不能被缓存干扰）；
 * 运行时下拉 select 走 Redis 缓存；所有写操作在事务提交后刷新缓存（见 DictCacheService）。
 *
 * @author XuanChen
 * @date 2025-06-03
 */
@RestController
@RequestMapping("/system/dict")
public class SysDictController {
    @Autowired
    private ISysDictService sysDictService;
    @Autowired
    private ISysDictItemService sysDictItemService;
    @Autowired
    private DictCacheService dictCacheService;

    /**
     * 分页列表查询（管理页，直查库）
     */
    @GetMapping("/list")
    public Result<IPage<SysDict>> list(SysDict sysDict,
                       @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                       @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                       HttpServletRequest req) {
        QueryWrapper<SysDict> queryWrapper = new QueryWrapper<>();
        if (StringUtil.isNotEmpty(sysDict.getDictName())) {
            queryWrapper.like("dict_name", sysDict.getDictName());
        }
        queryWrapper.orderByAsc("order_no");
        Page<SysDict> page = new Page<>(pageNo, pageSize);
        IPage<SysDict> pageList = sysDictService.page(page, queryWrapper);
        return Result.success(pageList);
    }

    /**
     * 添加
     */
    @PostMapping("/add")
    public Result<String> add(@RequestBody SysDict sysDict) {
        sysDictService.save(sysDict);
        dictCacheService.refreshAfterCommit(sysDict.getDictCode());
        return Result.success(TipConst.ADD_SUCC);
    }

    /**
     * 修改
     * <p>
     * 字典编码允许变更：同事务迁移子表 dict_code，并同时刷新新旧两个编码的缓存，
     * 避免旧编码下的字典项变成孤儿、以及旧缓存键残留。
     */
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    @Transactional(rollbackFor = Exception.class)
    public Result<String> edit(@RequestBody SysDict sysDict) {
        if (StringUtil.isEmpty(sysDict.getId())) {
            return Result.badRequest("缺少字典ID！");
        }
        SysDict old = sysDictService.getById(sysDict.getId());
        if (old == null) {
            return Result.badRequest("字典不存在或已被删除！");
        }
        String oldCode = old.getDictCode();
        String newCode = sysDict.getDictCode();
        // 影响行数为 0（id 不存在或已被删除）必须返回失败，避免前端误判成功
        if (!sysDictService.updateById(sysDict)) {
            return Result.badRequest("字典不存在或已被删除！");
        }
        if (StringUtil.isNotEmpty(newCode) && !Objects.equals(oldCode, newCode)) {
            UpdateWrapper<SysDictItem> codeWrapper = new UpdateWrapper<>();
            codeWrapper.set("dict_code", newCode).eq("dict_code", oldCode);
            sysDictItemService.update(codeWrapper);
        }
        dictCacheService.refreshAfterCommit(oldCode, newCode);
        return Result.success(TipConst.EDIT_SUCC);
    }

    /**
     * 通过id删除
     * 事务约束：字典项与字典主表必须同一事务删除，字典项已删而主表删除失败会留下
     * "查不到字典但字典项残留"的不一致数据。
     * 删除后走全量重建，以便清掉已不存在的编码对应的缓存键。
     */
    @DeleteMapping(value = "/delete")
    @Transactional(rollbackFor = Exception.class)
    public Result<String> delete(@RequestParam(name = "id", required = true) String id) {
        SysDict sysDict = sysDictService.getById(id);
        if (sysDict == null) {
            return Result.badRequest("字典不存在或已被删除！");
        }
        QueryWrapper<SysDictItem> queryWrapperItem = new QueryWrapper<>();
        queryWrapperItem.eq("dict_code", sysDict.getDictCode());
        sysDictItemService.remove(queryWrapperItem);
        sysDictService.removeById(id);
        dictCacheService.refreshAfterCommit();
        return Result.success(TipConst.DEL_SUCC);
    }

    /**
     * 子项分页列表查询（管理页，直查库）
     */
    @GetMapping("/listItem")
    public Result<IPage<SysDictItem>> listItem(SysDictItem sysDictItem,
                           @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                           @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                           HttpServletRequest req) {
        QueryWrapper<SysDictItem> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("dict_code", sysDictItem.getDictCode());
        Page<SysDictItem> page = new Page<>(pageNo, pageSize);
        IPage<SysDictItem> pageList = sysDictItemService.page(page, queryWrapper);
        return Result.success(pageList);
    }

    /**
     * 添加
     */
    @PostMapping("/addItem")
    public Result<String> addItem(@RequestBody SysDictItem sysDictItem) {
        sysDictItemService.save(sysDictItem);
        dictCacheService.refreshAfterCommit(sysDictItem.getDictCode());
        return Result.success(TipConst.ADD_SUCC);
    }

    /**
     * 修改（子项的 dictCode 也可能被改，新旧编码缓存都要刷新）
     */
    @RequestMapping(value = "/editItem", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> editItem(@RequestBody SysDictItem sysDictItem) {
        if (StringUtil.isEmpty(sysDictItem.getId())) {
            return Result.badRequest("缺少字典子项ID！");
        }
        SysDictItem old = sysDictItemService.getById(sysDictItem.getId());
        String oldCode = old == null ? null : old.getDictCode();
        String newCode = StringUtil.isEmpty(sysDictItem.getDictCode()) ? oldCode : sysDictItem.getDictCode();
        // 影响行数为 0（id 不存在或已被删除）必须返回失败，避免前端误判成功
        if (!sysDictItemService.updateById(sysDictItem)) {
            return Result.badRequest("字典子项不存在或已被删除！");
        }
        dictCacheService.refreshAfterCommit(oldCode, newCode);
        return Result.success(TipConst.EDIT_SUCC);
    }

    /**
     * 通过id删除
     */
    @DeleteMapping(value = "/deleteItem")
    public Result<String> deleteItem(@RequestParam(name = "id", required = true) String id) {
        String dictCode = itemDictCodeOf(id);
        sysDictItemService.removeById(id);
        dictCacheService.refreshAfterCommit(dictCode);
        return Result.success(TipConst.DEL_SUCC);
    }

    /**
     * 下拉框（运行时高频读，走 Redis 缓存）
     * 字段名与 SysDictItem 一致（dictItemText / dictItemValue 等），前端下拉契约不变。
     */
    @GetMapping("/select")
    public Result<List<DictItemVO>> select(@RequestParam(name = "dictCode") String dictCode) {
        List<DictItemVO> list = StringUtil.isEmpty(dictCode)
                ? new ArrayList<>()
                : dictCacheService.getItems(dictCode);
        return Result.success(list);
    }

    /**
     * 状态修改（主表状态影响 sys:dict:meta，走全量重建）
     */
    @RequestMapping(value = "/changeStatus", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> changeStatus(@RequestBody SysDict sysDict, HttpServletRequest request) {
        if (StringUtil.isEmpty(sysDict.getId())) {
            return Result.badRequest("缺少字典ID！");
        }
        UpdateWrapper<SysDict> updateWrapper = new UpdateWrapper<>();
        updateWrapper.set("status", sysDict.getStatus()).eq("id", sysDict.getId());
        // 影响行数为 0（id 不存在或已被删除）必须返回失败，避免前端误判成功
        if (!sysDictService.update(updateWrapper)) {
            return Result.badRequest("字典不存在或已被删除！");
        }
        dictCacheService.refreshAfterCommit();
        return Result.success("状态修改成功！");
    }

    /**
     * 状态修改
     */
    @RequestMapping(value = "/changeStatusItem", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> changeStatusItem(@RequestBody SysDictItem sysDictItem, HttpServletRequest request) {
        if (StringUtil.isEmpty(sysDictItem.getId())) {
            return Result.badRequest("缺少字典子项ID！");
        }
        String dictCode = itemDictCodeOf(sysDictItem.getId());
        UpdateWrapper<SysDictItem> updateWrapper = new UpdateWrapper<>();
        updateWrapper.set("status", sysDictItem.getStatus()).eq("id", sysDictItem.getId());
        // 影响行数为 0（id 不存在或已被删除）必须返回失败，避免前端误判成功
        if (!sysDictItemService.update(updateWrapper)) {
            return Result.badRequest("字典子项不存在或已被删除！");
        }
        dictCacheService.refreshAfterCommit(dictCode);
        return Result.success("状态修改成功！");
    }

    /**
     * 手工全量重建字典缓存（管理员运维入口，用于 DBA 直改库后立即生效）
     */
    @PostMapping("/refreshCache")
    public Result<Map<String, Object>> refreshCache() {
        return Result.success("字典缓存已刷新！", dictCacheService.refreshAllWithStats());
    }

    /**
     * 校验 DICT参数 是否已存在（直查库）
     */
    @GetMapping("/validate")
    public Result<Void> validate(SysDict sysDict) {
        boolean exists = StringUtil.isEmpty(sysDict.getId())
                ? sysDictService.ifExistsNoId(sysDict)
                : sysDictService.ifExistsId(sysDict);
        return exists
                ? Result.error()
                : Result.success();
    }

    /**
     * 校验 ITEM参数 是否已存在（直查库）
     */
    @GetMapping("/validateItem")
    public Result<Void> validateItem(SysDictItem sysDictItem) {
        boolean exists = StringUtil.isEmpty(sysDictItem.getId())
                ? sysDictItemService.ifExistsNoId(sysDictItem)
                : sysDictItemService.ifExistsId(sysDictItem);
        return exists
                ? Result.error()
                : Result.success();
    }

    /** 按子项 id 反查所属字典编码，用于删除/改状态后精确失效缓存 */
    private String itemDictCodeOf(String id) {
        if (StringUtil.isEmpty(id)) {
            return null;
        }
        SysDictItem item = sysDictItemService.getById(id);
        return item == null ? null : item.getDictCode();
    }
}
