package com.xuanchen.api.controller;

import com.xuanchen.common.entity.Result;
import com.xuanchen.common.utils.RedisUtil;
import com.xuanchen.api.entity.Api;
import com.xuanchen.api.entity.ApiConsumer;
import com.xuanchen.api.service.IApiConsumerService;
import com.xuanchen.api.service.IApiInvokeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 控制器-->数据接口服务-公开分发器
 * 统一入口 /open/api/{apiCode}（GET/POST），匿名放行（安全配置白名单）；
 * 接口级鉴权：api_key 非空时须带 X-Api-Key 头或 apiKey 参数。
 * 手动调用不落采集数据（采集由 save 步骤或定时任务负责）。
 *
 * @author XuanChen
 * @date 2026-10-25
 */
@Slf4j
@RestController
public class ApiInvokeController {

    @Autowired
    private IApiInvokeService invokeService;
    @Autowired
    private IApiConsumerService consumerService;
    @Autowired
    private RedisUtil redisUtil;

    /** 签名时间戳允许偏差（毫秒，±5 分钟） */
    private static final long SIGN_TIMESTAMP_TOLERANCE_MS = 5 * 60_000L;
    /** 防重放 nonce 占位时长（秒），与时间窗对齐 */
    private static final long NONCE_TTL_SECONDS = 300;

    /** 单个接口每分钟最大调用次数，0=不限（xuanchen.api.invoke-rate-limit） */
    @Value("${xuanchen.api.invoke-rate-limit:120}")
    private long rateLimit;

    @GetMapping("/open/api/{apiCode}")
    public Result<Object> invokeGet(@PathVariable("apiCode") String apiCode, HttpServletRequest request) {
        return doInvoke(apiCode, request);
    }

    @PostMapping("/open/api/{apiCode}")
    public Result<Object> invokePost(@PathVariable("apiCode") String apiCode, HttpServletRequest request) {
        return doInvoke(apiCode, request);
    }

    private Result<Object> doInvoke(String apiCode, HttpServletRequest request) {
        // 匿名入口的兜底限流：按接口编码 + 分钟固定窗口计数，防止被刷导致外部数据源被打爆
        if (rateLimit > 0) {
            long window = System.currentTimeMillis() / 60000L;
            long count = redisUtil.incrWithExpire("api:invoke:" + apiCode + ":" + window, 60);
            if (count > rateLimit) {
                return Result.error("接口调用过于频繁，请稍后再试！");
            }
        }
        Api api = invokeService.getPublishedByCode(apiCode);
        if (api == null) {
            return Result.badRequest("接口不存在或未发布：" + apiCode);
        }
        //开放平台应用鉴权：带 X-App-Key（或 appKey 参数）时走 HMAC 签名校验
        String appKey = request.getHeader("X-App-Key");
        if (appKey == null || appKey.isBlank()) {
            appKey = request.getParameter("appKey");
        }
        if (appKey != null && !appKey.isBlank()) {
            Result<Object> authError = verifyAppSignature(apiCode, appKey.trim(), request);
            if (authError != null) {
                return authError;
            }
        } else if (api.getApiKey() != null && !api.getApiKey().isBlank()) {
            //接口级密钥校验（匿名/站内直调模式）
            String provided = request.getHeader("X-Api-Key");
            if (provided == null || provided.isBlank()) {
                provided = request.getParameter("apiKey");
            }
            if (!api.getApiKey().equals(provided)) {
                return Result.error("接口密钥校验失败！");
            }
        }
        //入参：query/form 全量进上下文 params
        Map<String, Object> params = new HashMap<>();
        request.getParameterMap().forEach((k, v) -> {
            if (v != null && v.length > 0) {
                params.put(k, v[0]);
            }
        });
        try {
            Map<String, Object> out = invokeService.execute(api, params, IApiInvokeService.TRIGGER_MANUAL, false, appKey);
            return Result.success(out);
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Result.badRequest(e.getMessage());
        } catch (Exception e) {
            log.error("接口调用失败 code={}", apiCode, e);
            return Result.error("接口调用失败，请稍后重试！");
        }
    }

    /**
     * 开放平台应用签名校验：
     * sign = HMAC-SHA256(appSecret, appKey + timestamp + nonce) 的十六进制小写；
     * 时间窗 ±5 分钟；nonce 时间窗内幂等防重放；应用启用 + 应用级限流 + 接口授权校验。
     *
     * @return null=校验通过；非 null=直接返回给调用方的错误响应
     */
    private Result<Object> verifyAppSignature(String apiCode, String appKey, HttpServletRequest request) {
        ApiConsumer consumer = consumerService.getByAppKey(appKey);
        if (consumer == null) {
            return Result.error("应用不存在：" + appKey);
        }
        if (consumer.getStatus() == null || consumer.getStatus() != 1) {
            return Result.error("应用已停用：" + consumer.getAppName());
        }
        String timestamp = request.getHeader("X-Timestamp");
        String nonce = request.getHeader("X-Nonce");
        String sign = request.getHeader("X-Sign");
        if (timestamp == null || timestamp.isBlank() || nonce == null || nonce.isBlank() || sign == null || sign.isBlank()) {
            return Result.error("缺少签名要素（X-Timestamp / X-Nonce / X-Sign）！");
        }
        timestamp = timestamp.trim();
        nonce = nonce.trim();
        sign = sign.trim().toLowerCase();
        long ts;
        try {
            ts = Long.parseLong(timestamp);
        } catch (NumberFormatException e) {
            return Result.error("X-Timestamp 须为毫秒级时间戳！");
        }
        if (Math.abs(System.currentTimeMillis() - ts) > SIGN_TIMESTAMP_TOLERANCE_MS) {
            return Result.error("签名已过期（时间偏差超过5分钟），请校准服务器时间后重试！");
        }
        if (nonce.length() > 64 || !nonce.matches("[a-zA-Z0-9_-]+")) {
            return Result.error("X-Nonce 须为 64 位内字母数字-_ 组合！");
        }
        String expected = hmacSha256Hex(consumer.getAppSecret(), appKey + timestamp + nonce);
        if (expected == null || !java.security.MessageDigest.isEqual(
                expected.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                sign.getBytes(java.nio.charset.StandardCharsets.UTF_8))) {
            return Result.error("签名校验失败！");
        }
        //防重放：签名通过后占用 nonce，同一应用同一 nonce 在时间窗内只允许一次
        if (!redisUtil.setIfAbsent("api:nonce:" + appKey + ":" + nonce, "1", NONCE_TTL_SECONDS)) {
            return Result.error("重复请求（nonce 已使用），请更换 X-Nonce 后重试！");
        }
        //应用级限流（0=不限）
        int limit = consumer.getRateLimit() == null ? 0 : consumer.getRateLimit();
        if (limit > 0) {
            long window = System.currentTimeMillis() / 60000L;
            long count = redisUtil.incrWithExpire("api:app:" + appKey + ":" + window, 60);
            if (count > limit) {
                return Result.error("应用调用过于频繁（每分钟上限 " + limit + " 次）！");
            }
        }
        //接口授权校验（存在且未过期）
        if (!consumerService.grantValid(appKey, apiCode)) {
            return Result.error("应用未被授权调用该接口：" + apiCode);
        }
        return null;
    }

    /**
     * HMAC-SHA256 十六进制小写摘要；失败返回 null（调用方按验签失败处理）
     */
    private static String hmacSha256Hex(String secret, String data) {
        try {
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
            mac.init(new javax.crypto.spec.SecretKeySpec(
                    secret.getBytes(java.nio.charset.StandardCharsets.UTF_8), "HmacSHA256"));
            return java.util.HexFormat.of().formatHex(
                    mac.doFinal(data.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return null;
        }
    }
}
