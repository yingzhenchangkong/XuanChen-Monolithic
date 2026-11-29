package com.xuanchen.common.utils;

import ch.qos.logback.core.PropertyDefinerBase;

/**
 * logback 日志根目录解析器（logback-spring.xml 中以 &lt;define name="LOG_HOME"&gt; 使用）。
 * <p>
 * 与上传目录（UploadPathUtil.resolve）同一规则：无根的目录名拼到「程序所在磁盘根目录」下——
 * 默认 {@code <盘符根>/xclogs}（如 D:\xclogs），程序放哪个盘日志就写哪个盘根下；
 * 环境变量 LOG_PATH 可覆盖（生产部署）：带根的值原样采用，相对值同样拼到程序盘根目录下。
 * 规则与默认值的唯一事实源是 {@link LogPathUtil}，log4j2 切换时主类也调同一方法。
 * <p>
 * 用 PropertyDefiner 而非普通 {@code <property>}：logback 无法在配置里表达
 * "user.dir 盘符根" 这种动态计算，且不能依赖 Spring 环境（日志先于容器初始化）。
 */
public class LogPathDefiner extends PropertyDefinerBase {

    @Override
    public String getPropertyValue() {
        // 目录规则与默认值统一由 LogPathUtil 提供（Log4j2 预留配置也调同一方法）
        return LogPathUtil.resolve();
    }
}
