package com.xuanchen.api.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xuanchen.api.entity.Api;
import com.xuanchen.api.entity.ApiConsumer;
import com.xuanchen.api.entity.ApiGrant;

import java.util.List;
import java.util.Map;

/**
 * 服务-->数据接口服务-开放接入方（接入方管理/授权/签名要素）
 *
 * @author XuanChen
 * @date 2026-11-14
 */
public interface IApiConsumerService {

    /**
     * 接入方分页列表
     */
    Page<ApiConsumer> pageList(long pageNo, long pageSize, String appName, String appKey, Integer status);

    /**
     * 新建/编辑接入方；新建时生成 appKey/appSecret（secret 仅本次响应返回），
     * 编辑不触碰密钥（轮换走 resetSecret）。
     *
     * @return 保存后的记录（新建含明文 secret，编辑 secret 为 null）
     */
    ApiConsumer saveConsumer(String id, String appName, Integer rateLimit, String remark, String username);

    /**
     * 删除接入方（物理删）并级联清理其全部授权
     */
    void deleteConsumer(String id, String username);

    /**
     * 重置应用密钥
     *
     * @return 新明文 secret（仅本次返回）
     */
    String resetSecret(String id, String username);

    /**
     * 启用/停用（status：0停用，1启用）
     */
    void changeStatus(String id, int status, String username);

    /**
     * 授权分页（按 appKey）
     */
    Page<ApiGrant> grantPage(long pageNo, long pageSize, String appKey);

    /**
     * 保存授权（id 空=新增，非空=仅改过期时间；app_key+api_code 唯一）
     */
    ApiGrant grantSave(String id, String appKey, String apiCode, String expireTime, String username);

    /**
     * 删除授权
     */
    void grantDelete(String id, String username);

    /**
     * 已发布接口列表（接口文档页数据源）
     */
    List<Api> docsList();

    /**
     * 按 appKey 取接入方（签名鉴权链路）
     */
    ApiConsumer getByAppKey(String appKey);

    /**
     * 授权是否有效（存在且未过期）
     */
    boolean grantValid(String appKey, String apiCode);

    /**
     * 开放平台调用统计：按应用汇总 + 应用×接口明细（appName 回填）
     */
    Map<String, Object> stats(int days);
}
