package com.xuanchen.generator.dialect;

/**
 * 人大金仓 KingbaseES 代码生成方言。
 * <p>
 * KingbaseES 基于 PostgreSQL，元数据查询（information_schema）、类型映射、小写标识符、
 * COMMENT ON 注释、CREATE TABLE IF NOT EXISTS 全部与 PG 一致，故直接复用 {@link PostgresDialect}，
 * 仅覆盖 key 与 JDBC URL。两种兼容模式（oracle / pg）均支持这套 PG 元数据与建表写法。
 *
 * @author XuanChen
 * @date 2026-11-17
 */
public class KingbaseDialect extends PostgresDialect {

    @Override
    public String key() {
        return "kingbase";
    }

    @Override
    public String buildUrl(String host, String port, String dbName) {
        return "jdbc:kingbase8://" + host + ":" + port + "/" + dbName;
    }
}
