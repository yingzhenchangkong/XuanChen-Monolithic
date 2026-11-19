package com.xuanchen.auth.utils;

import org.apache.shiro.crypto.hash.AbstractCryptHash;
import org.apache.shiro.crypto.hash.DefaultHashService;
import org.apache.shiro.crypto.hash.Hash;
import org.apache.shiro.crypto.hash.HashProvider;
import org.apache.shiro.crypto.hash.HashRequest;
import org.apache.shiro.crypto.hash.HashService;
import org.apache.shiro.crypto.hash.HashSpi;
import org.apache.shiro.lang.util.ByteSource;
import org.springframework.stereotype.Component;

/**
 * 口令编解码器：BCrypt 慢哈希（单栈，无历史兼容）。
 * <p>
 * 口令一律使用 BCrypt（cost=10，自带随机盐，输出 $2a$ 前缀、60 字符）；
 * BCrypt 能力来自 Shiro 密码学扩展 shiro-hashes-bcrypt（HashSpi SPI 自动发现，
 * 底层 BouncyCastle OpenBSDBCrypt），与 spring-security-crypto 的
 * BCryptPasswordEncoder 输出格式互通。
 *
 * @author XuanChen
 * @date 2026-09-30
 */
@Component
public class PasswordCodec {

    /**
     * BCrypt 算法名（Shiro HashSpi 注册名）：2a 版本与 Spring BCryptPasswordEncoder
     * 的输出前缀保持一致；cost=10
     */
    private static final String BCRYPT_ALGORITHM = "bcrypt2a";

    private final HashService hashService = new DefaultHashService();

    /**
     * 使用 BCrypt 对明文口令做单向哈希（每次调用内置随机盐，同一明文输出不同）
     *
     * @param rawPassword 明文口令
     * @return $2a$ 开头的 BCrypt 哈希
     */
    public String encode(String rawPassword) {
        Hash hash = hashService.computeHash(
                new HashRequest.Builder()
                        .setSource(rawPassword)
                        // 请求级算法名：不依赖 ConfigurableHashService 的 setter，
                        // 对 HashService 接口类型即可调用
                        .setAlgorithmName(BCRYPT_ALGORITHM)
                        .build());
        if (hash == null) {
            throw new IllegalArgumentException("口令哈希失败：输入为空");
        }
        return ((AbstractCryptHash) hash).formatToCryptString();
    }

    /**
     * 校验明文口令与库内 BCrypt 哈希是否匹配（常量时间比较，防计时侧信道）。
     *
     * @param rawPassword 明文口令
     * @param storedHash  库内 BCrypt 哈希
     * @return true 匹配
     */
    public boolean matches(String rawPassword, String storedHash) {
        if (rawPassword == null || storedHash == null || storedHash.isEmpty()) {
            return false;
        }
        // 按 BCrypt 前缀解析存量哈希（$2a$/$2b$/$2y$ 均受支持），
        // 版本/盐/cost 全部取自哈希串本身，不依赖当前默认配置
        HashSpi spi = HashProvider.getByAlgorithmName(BCRYPT_ALGORITHM)
                .orElseThrow(() -> new IllegalStateException(
                        "BCrypt 支持模块 shiro-hashes-bcrypt 未在 classpath 上"));
        try {
            Hash stored = spi.fromString(storedHash);
            return stored.matchesPassword(ByteSource.Util.bytes(rawPassword));
        } catch (IllegalArgumentException e) {
            // 库内哈希不是合法的 BCrypt crypt 串：按不匹配处理，避免脏数据导致登录报 500
            return false;
        }
    }
}
