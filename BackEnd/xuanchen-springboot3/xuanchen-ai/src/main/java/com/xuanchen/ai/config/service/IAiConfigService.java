package com.xuanchen.ai.config.service;

import java.util.Map;

/**
 * AI 运行时配置：页面覆盖 application-ai.yml，保存即生效。
 *
 * @author XuanChen
 * @date 2026-11-22
 */
public interface IAiConfigService {

    /** 生效配置 + 每个键的来源（db / yml），供管理页展示 */
    Map<String, Object> getConfig();

    /** 保存页面配置：写库 → 应用到运行时（模型清单重建 + 检索/联网参数热更新） */
    void saveConfig(Map<String, Object> body, String userName);

    /** 清空覆盖、恢复 yml 默认值并重新应用（启动自动调用一次） */
    void resetConfig(String userName);

    /** 启动时把库中已有覆盖应用到运行时（@PostConstruct 由实现类自行触发） */
    void applyOnStartup();
}
