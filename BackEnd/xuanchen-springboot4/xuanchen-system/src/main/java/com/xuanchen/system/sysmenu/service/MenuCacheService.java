package com.xuanchen.system.sysmenu.service;

import com.xuanchen.common.cache.CacheDomains;
import com.xuanchen.common.cache.CacheSupport;
import com.xuanchen.common.utils.JsonUtils;
import com.xuanchen.system.sysmenu.entity.SysMenuTree;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

/**
 * 用户菜单树缓存。
 *
 * <p>SysMenuController.authList 在前端每次冷启动都会拉一次，原实现是 4 表联查 + 内存递归组树。
 * 缓存整个树 JSON（SysMenuTree 无 LocalDateTime、有无参构造器，sb3/sb4 序列化一致），
 * 菜单/角色/账号关系写操作由 CacheInvalidationAspect 递增 MENU 域版本即时失效。
 *
 * <p>树对象字段完整保留（含 component 大小写），前端 permission.ts 的 import.meta.glob
 * 精确匹配不受影响。
 *
 * @author XuanChen
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MenuCacheService {

    private final CacheSupport cacheSupport;

    @Value("${xuanchen.cache.menu-ttl-seconds:1800}")
    private long ttlSeconds = 1800;

    public List<SysMenuTree> tree(String userName, Supplier<List<SysMenuTree>> loader) {
        if (!cacheSupport.isEnabled()) {
            return loader.get();
        }
        String key = "tree:" + userName;
        String raw = cacheSupport.read(CacheDomains.MENU, key);
        if (raw != null) {
            try {
                SysMenuTree[] array = JsonUtils.fromJson(raw, SysMenuTree[].class);
                return array == null ? new ArrayList<>() : new ArrayList<>(Arrays.asList(array));
            } catch (Exception e) {
                log.warn("[CACHE] 菜单树反序列化失败 username={}，降级回源", userName, e);
            }
        }
        List<SysMenuTree> tree = loader.get();
        List<SysMenuTree> safe = tree == null ? new ArrayList<>() : tree;
        cacheSupport.write(CacheDomains.MENU, key,
                JsonUtils.toJson(safe.toArray(new SysMenuTree[0])), ttlSeconds);
        return safe;
    }
}
