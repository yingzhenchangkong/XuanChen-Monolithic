package com.xuanchen.businessprocess.support.controller;

import com.xuanchen.businessprocess.handler.BpmHandlerRegistry;
import com.xuanchen.businessprocess.handler.BpmNodeHandler;
import com.xuanchen.common.entity.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 控制器-->节点后端处理器清单（登录即可，供流程设计器下拉选择）
 *
 * <p>只暴露已注册处理器的 code/name/参数定义，不下发实现类名，前端无法自由指定 Bean。</p>
 *
 * @author XuanChen
 * @date 2026-11-08
 */
@RestController
@RequestMapping("/businessprocess/handler")
public class BpmHandlerController {

    @Autowired
    private BpmHandlerRegistry handlerRegistry;

    /**
     * 可选节点处理器列表
     */
    @GetMapping("/list")
    public Result<List<Map<String, Object>>> list() {
        List<Map<String, Object>> data = new ArrayList<>();
        for (BpmNodeHandler handler : handlerRegistry.nodeHandlers()) {
            Map<String, Object> item = new HashMap<>();
            item.put("code", handler.code());
            item.put("name", handler.name());
            item.put("params", handler.params());
            data.add(item);
        }
        return Result.success(data);
    }
}
