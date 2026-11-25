package com.xuanchen.system.sysrole.controller;

import org.apache.fesod.sheet.FesodSheet;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xuanchen.common.constant.CommonConst;
import com.xuanchen.common.constant.TipConst;
import com.xuanchen.common.entity.Result;
import com.xuanchen.common.excel.FesodSheetListener;
import com.xuanchen.common.excel.FesodSheetExportUtil;
import com.xuanchen.common.utils.StringUtil;
import com.xuanchen.system.sysrole.entity.SysRole;
import com.xuanchen.system.sysrole.service.ISysRoleService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.shiro.authz.annotation.RequiresRoles;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 控制器-->角色
 *
 * @author XuanChen
 * @date 2025-04-06
 */
@RestController
@RequiresRoles("admin")
@RequestMapping("/system/role")
public class SysRoleController {
    @Autowired
    private ISysRoleService sysRoleService;

    /**
     * 分页列表查询
     *
     * @param sysRole
     * @param pageNo
     * @param pageSize
     * @param req
     * @return
     */
    @GetMapping("/list")
    public Result<IPage<SysRole>> list(SysRole sysRole,
                       @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                       @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                       HttpServletRequest req) {
        QueryWrapper<SysRole> queryWrapper = new QueryWrapper<>();
        if (StringUtil.isNotEmpty(sysRole.getRoleName())) {
            queryWrapper.like("role_name", sysRole.getRoleName());
        }
        if (StringUtil.isNotEmpty(sysRole.getRoleDescription())) {
            queryWrapper.like("role_description", sysRole.getRoleDescription());
        }
        queryWrapper.orderByAsc("order_no");
        Page<SysRole> page = new Page<>(pageNo, pageSize);
        IPage<SysRole> pageList = sysRoleService.page(page, queryWrapper);
        return Result.success(pageList);
    }

    /**
     * 添加
     *
     * @param sysRole
     * @return
     */
    @PostMapping(value = "/add")
    public Result<String> add(@RequestBody SysRole sysRole) {
        sysRoleService.save(sysRole);
        return Result.success(TipConst.ADD_SUCC);
    }

    /**
     * 修改
     *
     * @param sysRole
     * @return
     */
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody SysRole sysRole) {
        if (StringUtil.isEmpty(sysRole.getId())) {
            return Result.badRequest("缺少角色ID！");
        }
        // 影响行数为 0（id 不存在或已被删除）必须返回失败，避免前端误判成功
        if (!sysRoleService.updateById(sysRole)) {
            return Result.badRequest("角色不存在或已被删除！");
        }
        return Result.success(TipConst.EDIT_SUCC);
    }

    /**
     * 通过id删除
     *
     * @param id
     * @return
     */
    @DeleteMapping(value = "/delete")
    public Result<String> delete(@RequestParam(name = "id", required = true) String id) {
        sysRoleService.removeById(id);
        return Result.success(TipConst.DEL_SUCC);
    }

    /**
     * 通过id批量删除
     *
     * @param ids
     * @return
     */
    @DeleteMapping(value = "/deleteBatch")
    public Result<String> deleteBatch(@RequestParam(name = "ids", required = true) String ids) {
        sysRoleService.removeByIds(Arrays.asList(ids.split(",")));
        return Result.success(TipConst.DEL_BATCH_SUCC);
    }

    /**
     * 导出excel
     *
     * @param response
     * @throws IOException
     */
    @GetMapping(value = "/exportExcel")
    public void exportExcel(HttpServletResponse response) throws IOException {
        // 主键游标分批查询 + 分批写入，避免 list() 全量加载导致 OOM
        FesodSheetExportUtil.export(response, "角色管理", SysRole.class, SysRole::getId, (lastId, batchSize) -> {
            QueryWrapper<SysRole> queryWrapper = new QueryWrapper<>();
            if (StringUtil.isNotEmpty(lastId)) {
                queryWrapper.gt("id", lastId);
            }
            queryWrapper.orderByAsc("id");
            return sysRoleService.page(FesodSheetExportUtil.cursorPage(batchSize), queryWrapper).getRecords();
        });
    }

    /**
     * 通过excel导入数据
     *
     * @param request
     * @param response
     * @return
     */
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<String> importExcel(HttpServletRequest request, HttpServletResponse response) throws IOException {
        MultipartHttpServletRequest multipartRequest = (MultipartHttpServletRequest) request;
        Map<String, MultipartFile> fileMap = multipartRequest.getFileMap();
        String message = "";
        for (Map.Entry<String, MultipartFile> entity : fileMap.entrySet()) {
            MultipartFile multipartFile = entity.getValue();
            InputStream inputStream = multipartFile.getInputStream();
            FesodSheetListener<SysRole> listener = new FesodSheetListener<>();
            FesodSheet.read(inputStream, SysRole.class, listener)
                    .sheet()
                    .headRowNumber(1)
                    .doRead();
            List<SysRole> dataList = listener.getDataList();
            List<SysRole> listSysRole = new ArrayList<>();
            // 批量预取已存在的role_code，避免逐行 getOne 造成 N+1 查询
            Set<String> rolecodeSet = dataList.stream()
                    .map(SysRole::getRoleCode)
                    .filter(code -> code != null && !code.isBlank())
                    .collect(Collectors.toSet());
            Set<String> existSysRoleSet = rolecodeSet.isEmpty() ? java.util.Collections.emptySet()
                    : sysRoleService.list(new QueryWrapper<SysRole>().in("role_code", rolecodeSet)).stream()
                    .map(SysRole::getRoleCode)
                    .collect(Collectors.toSet());
            for (SysRole sysRole : dataList) {
                if (existSysRoleSet.contains(sysRole.getRoleCode())) {
                    continue;
                }
                listSysRole.add(sysRole);
            }
            sysRoleService.saveBatch(listSysRole);
            Integer total = dataList.size();
            Integer success = listSysRole.size();
            Integer fail = total - success;
            message = "共" + total + "条数据,成功：" + success + "条数据，失败：" + fail + "条数据";
        }
        return Result.success(message);
    }

    /**
     * 回收站 列表
     *
     * @param sysRole
     * @param pageNo
     * @param pageSize
     * @param req
     * @return
     */
    @GetMapping("/listRecycleBin")
    public Result<IPage<SysRole>> listRecycleBin(SysRole sysRole,
                                 @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                 @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                 HttpServletRequest req) {
        Page<SysRole> page = new Page<>(pageNo, pageSize);
        IPage<SysRole> pageList = sysRoleService.listRecycleBin(page, sysRole);
        return Result.success(pageList);
    }

    /**
     * 回收站 彻底删除 单条
     *
     * @param id
     * @return
     */
    @DeleteMapping("/deleteRecycleBin")
    public Result<String> deleteRecycleBin(@RequestParam("id") String id) {
        sysRoleService.deleteRecycleBin(id);
        return Result.success(TipConst.DEL_SUCC);
    }

    /**
     * 回收站 彻底删除 多条
     *
     * @param ids
     * @return
     */
    @DeleteMapping("/deleteRecycleBinBatch")
    public Result<String> deleteRecycleBinBatch(@RequestParam("ids") String ids) {
        sysRoleService.deleteRecycleBin(ids);
        return Result.success(TipConst.DEL_SUCC);
    }

    /**
     * 回收站 还原 单条
     *
     * @param map
     * @return
     */
    @PutMapping("/revertRecycleBin")
    public Result<String> revertRecycleBin(@RequestBody Map<String, String> map) {
        String id = map.get("id");
        sysRoleService.revertRecycleBin(id);
        return Result.success(TipConst.REVERT_SUCC);
    }

    /**
     * 回收站 还原 多条
     *
     * @param map
     * @return
     */
    @PutMapping("/revertRecycleBinBatch")
    public Result<String> revertRecycleBinBatch(@RequestBody Map<String, String> map) {
        String ids = map.get("ids");
        sysRoleService.revertRecycleBin(ids);
        return Result.success(TipConst.REVERT_SUCC);
    }

    /**
     * 下拉框
     *
     * @return
     */
    @GetMapping("/select")
    public Result<List<SysRole>> select() {
        QueryWrapper<SysRole> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("del_flag", CommonConst.DEL_FLAG_NORMAL).eq("status", CommonConst.STATUS_ENABLED).orderByAsc("order_no");
        List<SysRole> list = sysRoleService.list(queryWrapper);
        return Result.success(list);
    }

    /**
     * 状态修改
     *
     * @param sysRole
     * @param request
     * @return
     */
    @RequestMapping(value = "/changeStatus", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> changeStatus(@RequestBody SysRole sysRole, HttpServletRequest request) {
        if (StringUtil.isEmpty(sysRole.getId())) {
            return Result.badRequest("缺少角色ID！");
        }
        UpdateWrapper<SysRole> updateWrapper = new UpdateWrapper<>();
        updateWrapper.set("status", sysRole.getStatus()).eq("id", sysRole.getId());
        // 影响行数为 0（id 不存在或已被删除）必须返回失败，避免前端误判成功
        if (!sysRoleService.update(updateWrapper)) {
            return Result.badRequest("角色不存在或已被删除！");
        }
        return Result.success("状态修改成功！");
    }

    /**
     * 校验 参数 是否已存在
     *
     * @param sysRole
     * @return
     */
    @GetMapping("/validate")
    public Result<Void> validate(SysRole sysRole) {
        boolean exists = StringUtil.isEmpty(sysRole.getId())
                ? sysRoleService.ifExistsNoId(sysRole)
                : sysRoleService.ifExistsId(sysRole);
        return exists
                ? Result.error()
                : Result.success();
    }
}