package com.xuanchen.system.cache;

import com.xuanchen.common.cache.CacheDomains;
import com.xuanchen.common.cache.CacheSupport;
import com.xuanchen.common.utils.JsonUtils;
import com.xuanchen.system.systodo.dto.TodoCountVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.function.Supplier;

/**
 * 顶栏计数缓存（通知未读数 / 我的待办数）。
 *
 * <p>前端 Notice.vue 在 setup 阶段连调三个计数接口，还每 60 秒轮询 todo/count；
 * 这些是纯展示数据，允许 30 秒内短暂陈旧。写端点（setRead*、issue、publishNow、
 * 待办增删改）由 CacheInvalidationAspect 递增对应域版本，撤下角标也会即时刷新。
 *
 * @author XuanChen
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CountCacheService {

    private final CacheSupport cacheSupport;

    @Value("${xuanchen.cache.notice-ttl-seconds:30}")
    private long noticeTtlSeconds = 30;

    @Value("${xuanchen.cache.todo-ttl-seconds:30}")
    private long todoTtlSeconds = 30;

    public Integer noticeCount(String userName, Supplier<Integer> loader) {
        if (!cacheSupport.isEnabled()) {
            return loader.get();
        }
        String key = "notice:" + userName;
        String raw = cacheSupport.read(CacheDomains.NOTICE, key);
        if (raw != null) {
            try {
                return Integer.parseInt(raw);
            } catch (Exception e) {
                log.warn("[CACHE] 通知计数解析失败 username={}，降级回源", userName, e);
            }
        }
        Integer count = loader.get();
        cacheSupport.write(CacheDomains.NOTICE, key, String.valueOf(count == null ? 0 : count), noticeTtlSeconds);
        return count;
    }

    public TodoCountVO todoCount(String userName, Supplier<TodoCountVO> loader) {
        if (!cacheSupport.isEnabled()) {
            return loader.get();
        }
        String key = "todo:" + userName;
        String raw = cacheSupport.read(CacheDomains.TODO, key);
        if (raw != null) {
            try {
                return JsonUtils.fromJson(raw, TodoCountVO.class);
            } catch (Exception e) {
                log.warn("[CACHE] 待办计数反序列化失败 username={}，降级回源", userName, e);
            }
        }
        TodoCountVO value = loader.get();
        cacheSupport.write(CacheDomains.TODO, key, value == null
                ? CacheSupport.NULL_MARK : JsonUtils.toJson(value), todoTtlSeconds);
        return value;
    }
}
