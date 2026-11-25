package com.xuanchen;

import com.xuanchen.common.utils.UploadPathUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@Slf4j
@SpringBootApplication
public class XuanChenApplication {
    public static void main(String[] args) {
        // 预留 Log4j2 切换：log4j2-spring.xml 经 ${sys:xc.log.home} 取日志目录，
        // 与 logback 的 LogPathDefiner 同一规则（程序所在盘符根/xclogs，LOG_PATH 环境变量可覆盖）。
        // 必须在任何日志调用前执行；logback 模式下该属性冗余，无副作用。
        String logPathEnv = System.getenv("LOG_PATH");
        System.setProperty("xc.log.home", UploadPathUtil.resolve(
                (logPathEnv == null || logPathEnv.isBlank()) ? "xclogs" : logPathEnv).toString());
        SpringApplication.run(XuanChenApplication.class, args);
        // 必须走日志框架：System.out 会绕过 logback，app.log 里收不到这条启动标识
        log.info("====== ====== ====== 萱晨管理系统 启动成功 ====== ====== ======");
    }
}
