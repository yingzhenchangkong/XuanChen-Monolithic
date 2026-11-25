package com.xuanchen.system.sysconfig.controller;

import org.apache.fesod.sheet.FesodSheet;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xuanchen.common.aspect.annotation.LogOperation;
import com.xuanchen.common.cache.entity.ConfigItemVO;
import com.xuanchen.common.cache.service.ConfigCacheService;
import com.xuanchen.common.constant.CommonConst;
import com.xuanchen.common.constant.TipConst;
import com.xuanchen.common.entity.Result;
import com.xuanchen.common.excel.FesodSheetListener;
import com.xuanchen.common.excel.FesodSheetExportUtil;
import com.xuanchen.common.utils.StringUtil;
import com.xuanchen.system.sysconfig.entity.SysConfig;
import com.xuanchen.system.sysconfig.service.ISysConfigService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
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
import java.util.stream.Collectors;
import java.util.Set;

/**
 * 控制器-->参数配置
 *
 * @author XuanChen
 * @date 2026-01-10
 */
@RestController
@RequestMapping("/system/config")
public class SysConfigController {
    /**
     * 允许匿名访问（登录页等公开场景）的系统参数 key 白名单；
     * 其余 key 一律不允许通过 getConfigKeyValue 枚举，必须走管理员鉴权接口
     */
    private static final Set<String> PUBLIC_CONFIG_KEYS = Set.of("captchaEnabled");

    @Autowired
    private ISysConfigService sysConfigService;

    @Autowired
    private ConfigCacheService configCacheService;

    /**
     * 分页列表查询
     *
     * @param sysConfig
     * @param pageNo
     * @param pageSize
     * @param req
     * @return
     */
    @LogOperation(type = "列表", module = "system")
    @GetMapping("/list")
    public Result<IPage<SysConfig>> list(SysConfig sysConfig,
                       @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                       @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                       HttpServletRequest req) {
        QueryWrapper<SysConfig> queryWrapper = new QueryWrapper<>();
        if (StringUtil.isNotEmpty(sysConfig.getConfigName())) {
            queryWrapper.like("config_name", sysConfig.getConfigName());
        }
        if (StringUtil.isNotEmpty(sysConfig.getConfigDescription())) {
            queryWrapper.like("config_description", sysConfig.getConfigDescription());
        }
        queryWrapper.orderByAsc("order_no");
        Page<SysConfig> page = new Page<>(pageNo, pageSize);
        IPage<SysConfig> pageList = sysConfigService.page(page, queryWrapper);
        return Result.success(pageList);
    }

    /**
     * 添加
     *
     * @param sysConfig
     * @return
     */
    @LogOperation(type = "新增", module = "system")
    @PostMapping(value = "/add")
    public Result<String> add(@RequestBody SysConfig sysConfig) {
        sysConfigService.save(sysConfig);
        return Result.success(TipConst.ADD_SUCC);
    }

    /**
     * 修改
     *
     * @param sysConfig
     * @return
     */
    @LogOperation(type = "修改", module = "system")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody SysConfig sysConfig) {
        if (StringUtil.isEmpty(sysConfig.getId())) {
            return Result.badRequest("缺少参数ID！");
        }
        // 影响行数为 0（id 不存在或已被删除）必须返回失败，避免前端误判成功
        if (!sysConfigService.updateById(sysConfig)) {
            return Result.badRequest("参数不存在或已被删除！");
        }
        return Result.success(TipConst.EDIT_SUCC);
    }

    /**
     * 通过id删除
     *
     * @param id
     * @return
     */
    @LogOperation(type = "删除", module = "system")
    @DeleteMapping(value = "/delete")
    public Result<String> delete(@RequestParam(name = "id", required = true) String id) {
        sysConfigService.removeById(id);
        return Result.success(TipConst.DEL_SUCC);
    }

    /**
     * 通过id批量删除
     *
     * @param ids
     * @return
     */
    @LogOperation(type = "批量删除", module = "system")
    @DeleteMapping(value = "/deleteBatch")
    public Result<String> deleteBatch(@RequestParam(name = "ids", required = true) String ids) {
        sysConfigService.removeByIds(Arrays.asList(ids.split(",")));
        return Result.success(TipConst.DEL_BATCH_SUCC);
    }

    /**
     * 导出excel
     *
     * @param response
     * @throws IOException
     */
    @LogOperation(type = "导出excel", module = "system")
    @GetMapping(value = "/exportExcel")
    public void exportExcel(HttpServletResponse response) throws IOException {
        // 主键游标分批查询 + 分批写入，避免 list() 全量加载导致 OOM
        FesodSheetExportUtil.export(response, "参数配置", SysConfig.class, SysConfig::getId, (lastId, batchSize) -> {
            QueryWrapper<SysConfig> queryWrapper = new QueryWrapper<>();
            if (StringUtil.isNotEmpty(lastId)) {
                queryWrapper.gt("id", lastId);
            }
            queryWrapper.orderByAsc("id");
            return sysConfigService.page(FesodSheetExportUtil.cursorPage(batchSize), queryWrapper).getRecords();
        });
    }

    /**
     * 通过excel导入数据
     *
     * @param request
     * @param response
     * @return
     */
    @LogOperation(type = "导入excel", module = "system")
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<String> importExcel(HttpServletRequest request, HttpServletResponse response) throws IOException {
        MultipartHttpServletRequest multipartRequest = (MultipartHttpServletRequest) request;
        Map<String, MultipartFile> fileMap = multipartRequest.getFileMap();
        String message = "";
        for (Map.Entry<String, MultipartFile> entity : fileMap.entrySet()) {
            MultipartFile multipartFile = entity.getValue();
            InputStream inputStream = multipartFile.getInputStream();
            FesodSheetListener<SysConfig> listener = new FesodSheetListener<>();
            FesodSheet.read(inputStream, SysConfig.class, listener)
                    .sheet()
                    .headRowNumber(1)
                    .doRead();
            List<SysConfig> dataList = listener.getDataList();
            List<SysConfig> listSysConfig = new ArrayList<>();
            // 批量预取已存在的config_key，避免逐行 getOne 造成 N+1 查询
            Set<String> configkeySet = dataList.stream()
                    .map(SysConfig::getConfigKey)
                    .filter(code -> code != null && !code.isBlank())
                    .collect(Collectors.toSet());
            Set<String> existSysConfigSet = configkeySet.isEmpty() ? java.util.Collections.emptySet()
                    : sysConfigService.list(new QueryWrapper<SysConfig>().in("config_key", configkeySet)).stream()
                    .map(SysConfig::getConfigKey)
                    .collect(Collectors.toSet());
            for (SysConfig sysConfig : dataList) {
                if (existSysConfigSet.contains(sysConfig.getConfigKey())) {
                    continue;
                }
                listSysConfig.add(sysConfig);
            }
            sysConfigService.saveBatch(listSysConfig);
            Integer total = dataList.size();
            Integer success = listSysConfig.size();
            Integer fail = total - success;
            message = "共" + total + "条数据,成功：" + success + "条数据，失败：" + fail + "条数据";
        }
        return Result.success(message);
    }

    /**
     * 回收站 列表
     *
     * @param sysConfig
     * @param pageNo
     * @param pageSize
     * @param req
     * @return
     */
    @LogOperation(type = "回收站 列表", module = "system")
    @GetMapping("/listRecycleBin")
    public Result<IPage<SysConfig>> listRecycleBin(SysConfig sysConfig,
                                 @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                 @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                 HttpServletRequest req) {
        Page<SysConfig> page = new Page<>(pageNo, pageSize);
        IPage<SysConfig> pageList = sysConfigService.listRecycleBin(page, sysConfig);
        return Result.success(pageList);
    }

    /**
     * 回收站 彻底删除 单条
     *
     * @param id
     * @return
     */
    @LogOperation(type = "回收站 彻底删除 单条", module = "system")
    @DeleteMapping("/deleteRecycleBin")
    public Result<String> deleteRecycleBin(@RequestParam("id") String id) {
        sysConfigService.deleteRecycleBin(id);
        return Result.success(TipConst.DEL_SUCC);
    }

    /**
     * 回收站 彻底删除 多条
     *
     * @param ids
     * @return
     */
    @LogOperation(type = "回收站 彻底删除 多条", module = "system")
    @DeleteMapping("/deleteRecycleBinBatch")
    public Result<String> deleteRecycleBinBatch(@RequestParam("ids") String ids) {
        sysConfigService.deleteRecycleBin(ids);
        return Result.success(TipConst.DEL_SUCC);
    }

    /**
     * 回收站 还原 单条
     *
     * @param map
     * @return
     */
    @LogOperation(type = "回收站 还原 单条", module = "system")
    @PutMapping("/revertRecycleBin")
    public Result<String> revertRecycleBin(@RequestBody Map<String, String> map) {
        String id = map.get("id");
        sysConfigService.revertRecycleBin(id);
        return Result.success(TipConst.REVERT_SUCC);
    }

    /**
     * 回收站 还原 多条
     *
     * @param map
     * @return
     */
    @LogOperation(type = "回收站 还原 多条", module = "system")
    @PutMapping("/revertRecycleBinBatch")
    public Result<String> revertRecycleBinBatch(@RequestBody Map<String, String> map) {
        String ids = map.get("ids");
        sysConfigService.revertRecycleBin(ids);
        return Result.success(TipConst.REVERT_SUCC);
    }

    /**
     * 下拉框
     *
     * @return
     */
    @GetMapping("/select")
    public Result<List<SysConfig>> select() {
        QueryWrapper<SysConfig> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("del_flag", CommonConst.DEL_FLAG_NORMAL).eq("status", CommonConst.STATUS_ENABLED).orderByAsc("order_no");
        List<SysConfig> list = sysConfigService.list(queryWrapper);
        return Result.success(list);
    }

    /**
     * 状态修改
     *
     * @param sysConfig
     * @param request
     * @return
     */
    @LogOperation(type = "状态修改", module = "system")
    @RequestMapping(value = "/changeStatus", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> changeStatus(@RequestBody SysConfig sysConfig, HttpServletRequest request) {
        if (StringUtil.isEmpty(sysConfig.getId())) {
            return Result.badRequest("缺少参数ID！");
        }
        UpdateWrapper<SysConfig> updateWrapper = new UpdateWrapper<>();
        updateWrapper.set("status", sysConfig.getStatus()).eq("id", sysConfig.getId());
        // 影响行数为 0（id 不存在或已被删除）必须返回失败，避免前端误判成功
        if (!sysConfigService.update(updateWrapper)) {
            return Result.badRequest("参数不存在或已被删除！");
        }
        return Result.success("状态修改成功！");
    }

    /**
     * 校验 参数 是否已存在
     *
     * @param sysConfig
     * @return
     */
    @GetMapping("/validate")
    public Result<Void> validate(SysConfig sysConfig) {
        boolean exists = StringUtil.isEmpty(sysConfig.getId())
                ? sysConfigService.ifExistsNoId(sysConfig)
                : sysConfigService.ifExistsId(sysConfig);
        return exists
                ? Result.conflict(TipConst.PARAM_EXISTS)
                : Result.success(TipConst.PARAM_AVAILABLE);
    }

    /**
     * 通过键获取值
     * 匿名接口（Shiro 过滤链对该路径放行）：仅允许读取白名单内的公开参数，
     * 防止未登录者枚举 SMTP 账号、JWT 配置等敏感系统参数
     *
     * @param sysConfig
     * @return
     */
    @GetMapping("/getConfigKeyValue")
    public Result<SysConfig> getConfigKeyValue(SysConfig sysConfig) {
        String configKey = sysConfig == null ? null : sysConfig.getConfigKey();
        if (StringUtil.isEmpty(configKey) || !PUBLIC_CONFIG_KEYS.contains(configKey.trim())) {
            return Result.forbidden("该配置项不允许匿名访问！");
        }
        // 登录页/注册页/APP 冷启动都会调这个匿名接口，改走本地快照；
        // 缓存写入、参数变更失效由 ConfigCacheService + CacheInvalidationAspect 统一处理。
        ConfigItemVO item = configCacheService.get(configKey.trim());
        SysConfig sysConfigResult = new SysConfig();
        if (item != null) {
            sysConfigResult.setId(item.getId());
            sysConfigResult.setConfigName(item.getConfigName());
            sysConfigResult.setConfigDescription(item.getConfigDescription());
            sysConfigResult.setConfigKey(item.getConfigKey());
            sysConfigResult.setConfigValue(item.getConfigValue());
            sysConfigResult.setConfigType(item.getConfigType());
            sysConfigResult.setOrderNo(item.getOrderNo());
            sysConfigResult.setStatus(item.getStatus());
            sysConfigResult.setDelFlag(item.getDelFlag());
        }
        return Result.success(sysConfigResult);
    }

    /**
     * 通过键设置值
     *
     * @param sysConfig
     * @return
     */
    @LogOperation(type = "键值修改", module = "system")
    @PostMapping("setConfigKeyValue")
    public Result<String> setConfigKeyValue(@RequestBody SysConfig sysConfig) {
        QueryWrapper<SysConfig> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("config_key", sysConfig.getConfigKey());
        SysConfig sysConfigResult = sysConfigService.getOne(queryWrapper);
        if (sysConfigResult == null) {
            return Result.notFound(TipConst.PARAM_NOT_EXISTS);
        }
        sysConfigResult.setConfigValue(sysConfig.getConfigValue());
        sysConfigService.updateById(sysConfigResult);
        return Result.success("修改成功");
    }
}
