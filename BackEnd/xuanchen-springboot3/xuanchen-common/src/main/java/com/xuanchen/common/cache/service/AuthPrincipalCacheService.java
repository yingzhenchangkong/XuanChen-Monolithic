package com.xuanchen.common.cache.service;

import com.xuanchen.common.cache.CacheDomains;
import com.xuanchen.common.cache.CacheSupport;
import com.xuanchen.common.cache.entity.AuthPrincipalVO;
import com.xuanchen.common.utils.JsonUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.function.Supplier;

/**
 * 账号 / 角色 / perms 鉴权主体缓存。
 *
 * <p>sb4 的 JwtAuthenticationFilter 每个带 token 的请求都会调 loadUserByUsername，
 * 内部串行三次查库（账号、角色、perms 多表联查）；sb3 的 ShiroRealm 授权判定同样每次查两次。
 * 本服务缓存最小鉴权 DTO（不含任何凭证字段），把每请求 3 次 DB 降为 1 次 Redis GET。
 *
 * <p>失效由 CacheInvalidationAspect 在账号/角色/角色菜单/菜单等写端点提交后递增 AUTH 域版本；
 * 版本号变更后所有旧键同时失效，撤权/冻结在下一次请求即生效，不存在 TTL 窗口。
 *
 * @author XuanChen
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthPrincipalCacheService {

    private final CacheSupport cacheSupport;

    @Value("${xuanchen.cache.auth-ttl-seconds:900}")
    private long ttlSeconds = 900;

    /**
     * @param loader 回源加载器：仅在缓存未命中 / 开关关闭 / Redis 异常时执行
     * @return 用户不存在时返回 null（并写入空值标记，避免反复回源）
     */
    public AuthPrincipalVO get(String username, Supplier<AuthPrincipalVO> loader) {
        if (!cacheSupport.isEnabled()) {
            return loader.get();
        }
        String key = "u:" + username;
        String raw = cacheSupport.read(CacheDomains.AUTH, key);
        if (raw != null) {
            if (CacheSupport.NULL_MARK.equals(raw)) {
                return null;
            }
            try {
                return JsonUtils.fromJson(raw, AuthPrincipalVO.class);
            } catch (Exception e) {
                log.warn("[CACHE] 鉴权主体反序列化失败 username={}，降级回源", username, e);
            }
        }
        AuthPrincipalVO value = loader.get();
        cacheSupport.write(CacheDomains.AUTH, key,
                value == null ? CacheSupport.NULL_MARK : JsonUtils.toJson(value), ttlSeconds);
        return value;
    }
}
