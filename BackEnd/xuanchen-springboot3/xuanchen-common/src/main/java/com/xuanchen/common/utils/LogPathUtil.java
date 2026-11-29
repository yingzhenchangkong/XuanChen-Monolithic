package com.xuanchen.common.utils;

/**
 * 日志目录解析的唯一事实源（logback PropertyDefiner 与 log4j2 系统属性共用）。
 * <p>
 * 与上传目录（UploadPathUtil.resolve）同一规则：无根的目录名拼到「程序所在磁盘根目录」下——
 * 默认 {@code <盘符根>/xclogs}（如 D:\xclogs），程序放哪个盘日志就写哪个盘根下；
 * 环境变量 LOG_PATH 可覆盖（生产部署）：带根的值原样采用，相对值同样拼到程序盘根目录下。
 * <p>
 * 不依赖 logback / log4j2 任何类：日志初始化早于 Spring 容器，本类只做纯路径计算，
 * 两端（logback 的 LogPathDefiner、log4j2 的 xc.log.home 系统属性）均调用 {@link #resolve()}。
 */
public final class LogPathUtil {

    /** 默认日志目录名（唯一事实源；与 yml 中 xuanchen.path.upload 的 xcuploads 同风格） */
    public static final String DEFAULT_DIR = "xclogs";

    /** 覆盖日志目录的环境变量（生产部署用） */
    public static final String ENV_LOG_PATH = "LOG_PATH";

    private LogPathUtil() {
    }

    /**
     * 解析日志根目录：LOG_PATH 非空则采用，否则用 DEFAULT_DIR；
     * 带根的绝对路径原样采用，相对目录名拼到程序所在磁盘根目录下。
     */
    public static String resolve() {
        String env = System.getenv(ENV_LOG_PATH);
        String configured = (env == null || env.isBlank()) ? DEFAULT_DIR : env;
        return UploadPathUtil.resolve(configured).toString();
    }
}
