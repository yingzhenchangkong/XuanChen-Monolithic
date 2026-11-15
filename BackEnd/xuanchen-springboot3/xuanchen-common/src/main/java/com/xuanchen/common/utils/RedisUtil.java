package com.xuanchen.common.utils;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 工具类-->Redis
 *
 * @author XuanChen
 * @date 2025-03-24
 */
@Slf4j
@Component
public class RedisUtil {
    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 固定窗口原子计数 Lua：
     * INCR 与"首次计数时 EXPIRE"在同一脚本内原子完成。
     * 不能拆成 Java 侧 get-then-set/incr+expire 两条命令——并发请求会互相覆盖计数，
     * 且每次都续期 TTL 会让窗口被无限顺延，限流形同虚设。
     * KEYS[1]=计数键，ARGV[1]=窗口秒数；返回自增后的计数
     */
    private static final DefaultRedisScript<Long> INCR_FIXED_WINDOW_SCRIPT;

    static {
        INCR_FIXED_WINDOW_SCRIPT = new DefaultRedisScript<>();
        INCR_FIXED_WINDOW_SCRIPT.setScriptText(
                "local current = redis.call('INCR', KEYS[1]); "
                + "if current == 1 then redis.call('EXPIRE', KEYS[1], ARGV[1]) end; "
                + "return current;");
        INCR_FIXED_WINDOW_SCRIPT.setResultType(Long.class);
    }

    /**
     * 获取缓存。
     * 异常保护：Redis 故障时返回 null 而非抛出，调用方按「缓存未命中」降级回源，
     * 避免登录/鉴权等强依赖链路直接 500。注意返回 null 与「键不存在」不可区分，
     * 需要区分的场景（如会话校验 fail-close）由调用方自行决定语义。
     *
     * @param key 键
     * @return 值；键不存在或 Redis 异常均返回 null
     */
    public Object get(String key) {
        if (key == null) {
            return null;
        }
        try {
            return stringRedisTemplate.opsForValue().get(key);
        } catch (Exception ex) {
            log.error("Redis读取缓存失败, key:{}", key, ex);
            return null;
        }
    }

    /**
     * 放入缓存
     *
     * @param key   键
     * @param value 值
     * @return true 成功 false 失败
     */
    public boolean set(String key, String value) {
        try {
            stringRedisTemplate.opsForValue().set(key, value);
            return true;
        } catch (Exception ex) {
            log.error("Redis写入缓存失败, key:{}", key, ex);
            return false;
        }
    }

    /**
     * 放入缓存并设置时间
     *
     * @param key   键
     * @param value 值
     * @param time  时间(秒) time要大于0 如果time小于等于0 将设置无限期
     * @return true 成功 false 失败
     */
    public boolean set(String key, String value, long time) {
        try {
            if (time > 0) {
                stringRedisTemplate.opsForValue().set(key, value, time, TimeUnit.SECONDS);
            } else {
                set(key, value);
            }
            return true;
        } catch (Exception ex) {
            log.error("Redis写入缓存(带过期)失败, key:{}, time:{}秒", key, time, ex);
            return false;
        }
    }

    /**
     * 删除缓存。
     * 异常保护：删除失败仅记日志，业务写操作（库已提交）不能因缓存清理失败而回滚。
     *
     * @param key 可以传一个值或多个
     */
    public void del(String... key) {
        if (key != null && key.length > 0) {
            try {
                if (key.length == 1) {
                    stringRedisTemplate.delete(key[0]);
                } else {
                    stringRedisTemplate.delete(Arrays.asList(key));
                }
            } catch (Exception ex) {
                log.error("Redis删除缓存失败, keys:{}", Arrays.toString(key), ex);
            }
        }
    }

    /**
     * 原子性 setIfAbsent（分布式锁 / 防重放 nonce 占位）。
     * 仅当键不存在时写入并设置过期时间，返回是否写入成功。
     * 注意：Redis 异常时返回 false（获取锁语义下视为"未抢到"，fail-safe）。
     *
     * @param key     键
     * @param value   值
     * @param seconds 过期秒数（>0）
     * @return true=写入成功（原先不存在）false=键已存在或 Redis 异常
     */
    public boolean setIfAbsent(String key, String value, long seconds) {
        try {
            Boolean ok = stringRedisTemplate.opsForValue()
                    .setIfAbsent(key, value, seconds, TimeUnit.SECONDS);
            return Boolean.TRUE.equals(ok);
        } catch (Exception ex) {
            log.error("Redis setIfAbsent 失败, key:{}, seconds:{}", key, seconds, ex);
            return false;
        }
    }

    /**
     * 固定窗口原子自增；键首次出现（自增结果为 1）时在同一 Lua 脚本内设置过期时间，
     * 窗口长度固定，后续计数不再续期。用于滑块验证限流等并发场景。
     *
     * @param key     键
     * @param seconds 固定窗口长度（秒），仅首次计数时生效
     * @return 自增后的值；异常返回 0
     */
    public long incrWithExpire(String key, long seconds) {
        try {
            Long value = stringRedisTemplate.execute(
                    INCR_FIXED_WINDOW_SCRIPT, List.of(key), String.valueOf(seconds));
            return value == null ? 0L : value;
        } catch (Exception ex) {
            log.error("Redis固定窗口计数失败, key:{}, seconds:{}", key, seconds, ex);
            return 0L;
        }
    }

    /**
     * SCAN 单批建议返回数量（仅为游标迭代提示值，非硬限制）
     */
    private static final long SCAN_BATCH_SIZE = 500L;

    /**
     * 游标分批迭代获取匹配的键。
     * <p>
     * 生产环境禁止使用 KEYS 命令：KEYS 是 O(N) 阻塞命令，键量大时会长时间占用 Redis 主线程，
     * 导致全实例命令排队、业务请求级联超时；SCAN 采用游标分批迭代，每次只扫描少量键，
     * 对线上流量无明显冲击（代价是迭代期间结果集可能包含过期/重复的弱一致性视图，
     * 本类调用方均为会话清理等场景，可接受）。
     *
     * @param pattern 匹配模式（如 "prefix:*"）
     * @return 匹配的键集合；pattern 为空或执行异常时返回空集合（不返回 null）
     */
    public Set<String> scanKeys(String pattern) {
        if (pattern == null || pattern.isBlank()) {
            return Collections.emptySet();
        }
        ScanOptions options = ScanOptions.scanOptions().match(pattern).count(SCAN_BATCH_SIZE).build();
        try {
            return stringRedisTemplate.execute((RedisCallback<Set<String>>) connection -> {
                Set<String> keys = new HashSet<>();
                //游标必须在连接回调内消费完毕并关闭：连接归还后再遍历游标会失效
                try (Cursor<byte[]> cursor = connection.scan(options)) {
                    while (cursor.hasNext()) {
                        keys.add(new String(cursor.next(), StandardCharsets.UTF_8));
                    }
                }
                return keys;
            });
        } catch (Exception ex) {
            log.error("Redis游标扫描键失败, pattern:{}", pattern, ex);
            return Collections.emptySet();
        }
    }
}