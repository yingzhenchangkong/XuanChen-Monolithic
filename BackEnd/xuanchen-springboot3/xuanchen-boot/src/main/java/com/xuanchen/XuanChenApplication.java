package com.xuanchen;

import com.xuanchen.common.utils.LogPathUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@Slf4j
@SpringBootApplication
public class XuanChenApplication {
    public static void main(String[] args) {
        // 预留 Log4j2 切换：log4j2-spring.xml 经 ${sys:xc.log.home} 取日志目录；
        // 与 logback 共用 LogPathUtil 单一事实源（程序所在盘符根/xclogs，LOG_PATH 可覆盖）。
        // 必须在任何日志调用前执行；logback 模式下该属性冗余，无副作用。
        System.setProperty("xc.log.home", LogPathUtil.resolve());
        SpringApplication.run(XuanChenApplication.class, args);
        // 必须走日志框架：System.out 会绕过 logback，app.log 里收不到这条启动标识
        log.info("====== ====== ====== 萱晨管理系统 启动成功 ====== ====== ======");
    }
}
