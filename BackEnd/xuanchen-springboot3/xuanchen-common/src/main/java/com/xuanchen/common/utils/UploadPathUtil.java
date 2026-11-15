package com.xuanchen.common.utils;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 文件上传根目录解析（xuanchen.path.upload，单配置项三种写法，默认值由 yml 提供）：
 *
 * 1. yml 默认值 xcuploads：落到「程序所在磁盘的根目录 / xcuploads」——取应用工作目录
 *    （user.dir）的盘符根，程序放在哪个盘就存到哪个盘的根下，避免不同机器/
 *    部署方式下路径漂移；
 * 2. 只写目录名（不带盘符，如 myuploads 或 data/files）：拼到程序所在磁盘根目录下；
 * 3. 完整路径（带盘符/根，如 D:/data/upFiles 或 /data/upFiles）：原样使用，
 *    容器挂载卷等场景用环境变量 XUANCHEN_UPLOAD_PATH 覆盖。
 * 配置被显式置空时文件直接落在程序盘根目录（yml 已兜底默认名，一般不会走到）。
 */
public final class UploadPathUtil {

    private UploadPathUtil() {
    }

    /**
     * 解析上传根目录：无盘符/根的配置值视为目录名（拼到程序所在磁盘根目录下），
     * 带根的配置值视为完整路径原样采用（绝对化 + 规范化），留空即程序盘根目录。
     */
    public static Path resolve(String configured) {
        Path cwd = Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath();
        Path root = cwd.getRoot();
        //user.dir 无盘符根（如 Linux 下以 / 开头时 getRoot 返回 /）时退回工作目录本身
        Path base = root != null ? root : cwd;
        //留空等价于 Paths.get("")：根为 null，最终落到 base（程序盘根目录）本身
        Path p = (configured == null || configured.isBlank())
                ? Paths.get("") : Paths.get(configured);
        if (p.getRoot() == null) {
            //相对值（如 xcuploads、data/files）：程序所在磁盘根目录下
            return base.resolve(p).normalize();
        }
        return p.toAbsolutePath().normalize();
    }
}
