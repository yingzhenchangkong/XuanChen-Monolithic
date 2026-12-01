package com.xuanchen.api.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.IService;
import com.xuanchen.api.entity.Api;
import com.xuanchen.api.entity.ApiData;
import com.xuanchen.api.entity.ApiSchedule;
import com.xuanchen.api.entity.ApiVersion;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 服务-->数据接口服务-接口管理
 *
 * @author XuanChen
 * @date 2026-10-25
 */
public interface IApiService extends IService<Api> {

    /**
     * 分页查询（接口定义，按更新时间倒序）
     */
    Page<Api> pageList(long pageNo, long pageSize, String apiCode, String apiName, Integer status);

    /**
     * 详情
     */
    Api getDetail(String id);

    /**
     * 保存（新建/更新；api_code 唯一、steps JSON 合法性校验、响应契约/脱敏字段校验）
     */
    Api saveDoc(String id, String apiCode, String apiName, String apiKey, String steps, String remark,
                Integer cacheTtl, String alertUsers, String responseSchema, String maskFields, String username);

    /**
     * 删除（逻辑删，同时清理定时配置与路由缓存）
     */
    void deleteDoc(String id, String username);

    /**
     * 发布（草稿/停用 → 已发布；发布前校验步骤链）
     */
    void publish(String id, String username);

    /**
     * 停用（已发布 → 已停用）
     */
    void stop(String id, String username);

    // ---------------- 定时采集配置 ----------------

    /**
     * 定时配置分页（可按 apiCode 筛选）
     */
    Page<ApiSchedule> schedulePage(long pageNo, long pageSize, String apiCode);

    /**
     * 保存定时配置（cron 校验 + 推算下次执行时间）
     */
    ApiSchedule scheduleSave(String id, String apiCode, String cron, Integer enabled, String remark, String username);

    /**
     * 删除定时配置
     */
    void scheduleDelete(String id, String username);

    /**
     * 手动触发一次定时采集（立即执行引擎，仅记录 lastRunTime，不改 nextRunTime 节奏）
     */
    Map<String, Object> scheduleRun(String id, String username);

    /**
     * 预览 cron 的下一次执行时间（供配置弹窗确认节奏）
     */
    LocalDateTime scheduleNextTime(String cron);

    // ---------------- 采集数据 ----------------

    /**
     * 采集数据分页（可按 apiCode 筛选，按采集时间倒序）
     */
    Page<ApiData> dataPage(long pageNo, long pageSize, String apiCode);

    /**
     * 删除单条采集数据
     */
    void dataDelete(String id, String username);

    // ---------------- 配置版本快照 ----------------

    /**
     * 版本快照列表（按版本号倒序，最多 50 条）
     */
    List<ApiVersion> versionList(String apiId);

    /**
     * 回滚到指定版本：先为当前配置自动留快照，再按快照内容恢复
     * （steps/契约/脱敏/密钥），已发布接口沿用外部数据源密钥规则
     */
    void rollbackVersion(String versionId, String username);
}
