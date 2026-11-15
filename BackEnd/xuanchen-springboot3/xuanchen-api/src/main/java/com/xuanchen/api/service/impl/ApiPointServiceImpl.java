package com.xuanchen.api.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.xuanchen.api.entity.ApiCollect;
import com.xuanchen.api.entity.ApiPoint;
import com.xuanchen.api.mapper.ApiCollectMapper;
import com.xuanchen.api.mapper.ApiPointMapper;
import com.xuanchen.api.service.IApiPointService;
import com.xuanchen.common.utils.StringUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 服务实现-->数据接口服务-工业采集位号
 *
 * @author XuanChen
 * @date 2026-11-14
 */
@Slf4j
@Service
public class ApiPointServiceImpl extends ServiceImpl<ApiPointMapper, ApiPoint> implements IApiPointService {

    private static final List<String> DATA_TYPES = List.of("bool", "int", "float", "string");

    @Autowired
    private ApiCollectMapper collectMapper;

    @Override
    public Page<ApiPoint> pageList(String taskId, long pageNo, long pageSize) {
        QueryWrapper<ApiPoint> qw = new QueryWrapper<>();
        qw.eq("task_id", taskId);
        qw.orderByAsc("point_code");
        return this.page(new Page<>(pageNo, pageSize), qw);
    }

    @Override
    public ApiPoint savePoint(String id, String taskId, String pointCode, String pointName,
                              String address, String fieldKey, String dataType, String scale,
                              String offset, String deadZone, String unit, Integer enabled, String username) {
        if (StringUtil.isEmpty(taskId)) {
            throw new IllegalArgumentException("所属采集任务不能为空！");
        }
        if (StringUtil.isEmpty(pointCode) || !pointCode.matches("[a-zA-Z][a-zA-Z0-9_.\\-]{0,63}")) {
            throw new IllegalArgumentException("位号编码须以字母开头，仅含字母数字_.-，最长64字符！");
        }
        if (StringUtil.isEmpty(address)) {
            throw new IllegalArgumentException("协议地址不能为空！");
        }
        if (StringUtil.isEmpty(fieldKey) || !fieldKey.matches("[a-zA-Z][a-zA-Z0-9_]{0,63}")) {
            throw new IllegalArgumentException("字段名须以字母开头，仅含字母数字下划线，最长64字符！");
        }
        String type = StringUtil.isEmpty(dataType) ? "float" : dataType.trim().toLowerCase();
        if (!DATA_TYPES.contains(type)) {
            throw new IllegalArgumentException("数据类型仅支持 bool/int/float/string！");
        }
        if (collectMapper.selectById(taskId) == null) {
            throw new IllegalArgumentException("所属采集任务不存在或已被删除！");
        }
        LocalDateTime now = LocalDateTime.now();
        ApiPoint row;
        if (StringUtil.isNotEmpty(id)) {
            row = this.getById(id);
            if (row == null) {
                throw new IllegalArgumentException("位号不存在或已被删除！");
            }
        } else {
            row = new ApiPoint();
            row.setTaskId(taskId);
            row.setCreateBy(username);
            row.setCreateTime(now);
        }
        //唯一性：point_code / field_key 任务内唯一
        checkUnique(taskId, pointCode, fieldKey, id);
        row.setPointCode(pointCode.trim());
        row.setPointName(pointName);
        row.setAddress(address.trim());
        row.setFieldKey(fieldKey.trim());
        row.setDataType(type);
        row.setScale(parseDecimal(scale, "缩放系数", BigDecimal.ONE));
        row.setOffset(parseDecimal(offset, "偏移", BigDecimal.ZERO));
        row.setDeadZone(parseDecimal(deadZone, "死区", null));
        row.setUnit(unit);
        row.setEnabled(enabled == null || enabled == 1 ? 1 : 0);
        row.setUpdateBy(username);
        row.setUpdateTime(now);
        if (row.getId() == null) {
            this.save(row);
        } else {
            this.updateById(row);
        }
        return row;
    }

    @Override
    public void deletePoint(String id, String username) {
        ApiPoint row = this.getById(id);
        if (row == null) {
            throw new IllegalArgumentException("位号不存在或已被删除！");
        }
        this.removeById(id);
        log.info("[POINT] 位号 {}({}) 已删除（操作人 {}）", row.getPointCode(), row.getId(), username);
    }

    private void checkUnique(String taskId, String pointCode, String fieldKey, String excludeId) {
        QueryWrapper<ApiPoint> qw = new QueryWrapper<ApiPoint>().eq("task_id", taskId);
        qw.and(w -> w.eq("point_code", pointCode).or().eq("field_key", fieldKey));
        List<ApiPoint> hits = this.list(qw);
        for (ApiPoint hit : hits) {
            if (hit.getId().equals(excludeId)) {
                continue;
            }
            if (hit.getPointCode().equals(pointCode)) {
                throw new IllegalArgumentException("位号编码在任务内已存在：" + pointCode);
            }
            throw new IllegalArgumentException("字段名在任务内已存在：" + fieldKey);
        }
    }

    private BigDecimal parseDecimal(String value, String label, BigDecimal def) {
        if (StringUtil.isEmpty(value)) {
            return def;
        }
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(label + "须为数字：" + value);
        }
    }
}
