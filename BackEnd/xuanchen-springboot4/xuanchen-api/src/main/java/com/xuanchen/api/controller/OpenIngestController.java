package com.xuanchen.api.controller;

import com.xuanchen.api.entity.ApiCollect;
import com.xuanchen.api.service.IApiCollectService;
import com.xuanchen.common.entity.Result;
import com.xuanchen.common.utils.JsonUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * 控制器-->数据接口服务-边缘网关上报（公开入口）
 * POST /open/ingest/{taskId}，请求头 X-Ingest-Key（采集任务的重置密钥）；
 * body 为 JSON 对象数组或 {data:[...]}，单次最多 1000 行，行须为非空对象。
 * 密钥常时比较 + 任务级限流（120 次/分钟）+ 落 api_data + Redis 最新值层。
 *
 * @author XuanChen
 * @date 2026-11-14
 */
@Slf4j
@RestController
public class OpenIngestController {

    /** 单次上报请求体上限 4MB（1000 行 × 约 4KB 的宽松上限），防超大 body 打爆内存 */
    private static final long MAX_BODY_BYTES = 4L * 1024 * 1024;

    @Autowired
    private IApiCollectService collectService;

    @PostMapping("/open/ingest/{taskId}")
    public Result<Map<String, Object>> ingest(@PathVariable("taskId") String taskId,
                                              HttpServletRequest request) {
        try {
            String key = request.getHeader("X-Ingest-Key");
            // 前置 Content-Length 校验 + 实际字节数兜底，避免超大 body 一次性读入内存
            long declared = request.getContentLengthLong();
            if (declared > MAX_BODY_BYTES) {
                return Result.badRequest("上报数据过大（单次上限 4MB）！");
            }
            byte[] raw = request.getInputStream().readAllBytes();
            if (raw.length > MAX_BODY_BYTES) {
                return Result.badRequest("上报数据过大（单次上限 4MB）！");
            }
            String payload = new String(raw, StandardCharsets.UTF_8);
            Object body = JsonUtils.fromJson(payload, Object.class);
            List<Object> rows;
            if (body instanceof List<?> list) {
                rows = (List<Object>) list;
            } else if (body instanceof Map<?, ?> m && m.get("data") instanceof List<?> list2) {
                rows = (List<Object>) list2;
            } else {
                return Result.badRequest("上报数据须为 JSON 数组或 {data:[...]}！");
            }
            return Result.success("上报成功!", collectService.ingest(taskId, key, rows));
        } catch (IllegalArgumentException e) {
            return Result.badRequest(e.getMessage());
        } catch (IllegalStateException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            log.error("边缘上报处理失败 taskId={}", taskId, e);
            return Result.error("上报失败，请检查数据格式！");
        }
    }
}
