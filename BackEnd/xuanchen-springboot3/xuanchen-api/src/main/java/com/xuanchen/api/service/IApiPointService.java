package com.xuanchen.api.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xuanchen.api.entity.ApiPoint;

/**
 * 服务-->数据接口服务-工业采集位号
 *
 * @author XuanChen
 * @date 2026-11-14
 */
public interface IApiPointService {

    /**
     * 位号分页（按任务）
     */
    Page<ApiPoint> pageList(String taskId, long pageNo, long pageSize);

    /**
     * 新建/编辑位号（point_code/field_key 任务内唯一，data_type 白名单）
     */
    ApiPoint savePoint(String id, String taskId, String pointCode, String pointName,
                       String address, String fieldKey, String dataType, String scale,
                       String offset, String deadZone, String unit, Integer enabled, String username);

    /**
     * 删除位号（逻辑删）
     */
    void deletePoint(String id, String username);
}
