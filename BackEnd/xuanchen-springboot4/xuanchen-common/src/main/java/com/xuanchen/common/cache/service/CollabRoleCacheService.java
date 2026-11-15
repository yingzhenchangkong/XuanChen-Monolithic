package com.xuanchen.common.cache.service;

import com.xuanchen.common.cache.CacheDomains;
import com.xuanchen.common.cache.CacheSupport;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.function.Supplier;

/**
 * 在线协同文档协作者权限四态缓存。
 *
 * <p>OfficeEditService.roleOf 在 /office/config 每次开档都要判 -1/1/2/0；
 * 结果只是一个小整数，按 fileId + username 缓存即可。协作者增删、文档删除等写操作
 * 由 CacheInvalidationAspect 递增 COLLAB 域版本，撤权在下一次请求立即生效。
 *
 * @author XuanChen
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CollabRoleCacheService {

    private final CacheSupport cacheSupport;

    @Value("${xuanchen.cache.collab-ttl-seconds:600}")
    private long ttlSeconds = 600;

    public int role(String fileId, String username, Supplier<Integer> loader) {
        if (!cacheSupport.isEnabled()) {
            return loader.get();
        }
        String key = fileId + ":" + username;
        String raw = cacheSupport.read(CacheDomains.COLLAB, key);
        if (raw != null) {
            try {
                return Integer.parseInt(raw);
            } catch (Exception e) {
                log.warn("[CACHE] 协作者角色解析失败 key={}，降级回源", key, e);
            }
        }
        int role = loader.get();
        cacheSupport.write(CacheDomains.COLLAB, key, String.valueOf(role), ttlSeconds);
        return role;
    }
}
