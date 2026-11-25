package com.xuanchen.common.utils;

import ch.qos.logback.core.PropertyDefinerBase;

/**
 * logback 日志根目录解析器（logback-spring.xml 中以 &lt;define name="LOG_HOME"&gt; 使用）。
 * <p>
 * 与上传目录（UploadPathUtil.resolve）同一规则：无根的目录名拼到「程序所在磁盘根目录」下——
 * 默认 {@code <盘符根>/xclogs}（如 D:\xclogs），程序放哪个盘日志就写哪个盘根下；
 * 环境变量 LOG_PATH 可覆盖（生产部署）：带根的值原样采用，相对值同样拼到程序盘根目录下。
 * <p>
 * 用 PropertyDefiner 而非普通 {@code <property>}：logback 无法在配置里表达
 * "user.dir 盘符根" 这种动态计算，且不能依赖 Spring 环境（日志先于容器初始化）。
 */
public class LogPathDefiner extends PropertyDefinerBase {

    /** 默认目录名（与 yml 中 xuanchen.path.upload 的 xcuploads 同风格） */
    private static final String DEFAULT_DIR = "xclogs";

    @Override
    public String getPropertyValue() {
        String env = System.getenv("LOG_PATH");
        String configured = (env == null || env.isBlank()) ? DEFAULT_DIR : env;
        //带根的绝对路径原样采用；相对目录名拼到程序所在磁盘根目录下
        return UploadPathUtil.resolve(configured).toString();
    }
}
