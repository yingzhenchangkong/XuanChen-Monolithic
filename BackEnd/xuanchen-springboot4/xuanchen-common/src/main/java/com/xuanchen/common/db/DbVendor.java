package com.xuanchen.common.db;

import java.util.Locale;

/**
 * 数据库厂商标识：多数据库适配的单一事实来源。
 * <p>
 * 主库、外部数据源、代码生成器、DDL 生成脚本共用本枚举的 key，
 * 避免各处再按 JDBC URL 字符串猜方言。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
public enum DbVendor {

    MYSQL("mysql"),
    MARIADB("mariadb"),
    POSTGRESQL("postgresql"),
    DM("dm"),
    KINGBASE("kingbase"),
    ORACLE("oracle"),
    SQLSERVER("sqlserver"),
    H2("h2");

    private final String key;

    DbVendor(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }

    public boolean mysqlLike() {
        return this == MYSQL || this == MARIADB;
    }

    public boolean postgresLike() {
        return this == POSTGRESQL;
    }

    /** 达梦 / Oracle / 金仓：走 MERGE、TO_CHAR、LISTAGG 等 Oracle 风格方言 */
    public boolean oracleLike() {
        return this == DM || this == ORACLE || this == KINGBASE;
    }

    /** 归一化配置值 / dsType；未知类型返回 null，由调用方决定是拒绝还是降级 */
    public static DbVendor of(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String value = raw.trim().toLowerCase(Locale.ROOT);
        return switch (value) {
            case "mysql" -> MYSQL;
            case "mariadb" -> MARIADB;
            case "postgresql", "postgres", "pg" -> POSTGRESQL;
            case "dm", "dameng", "dm8" -> DM;
            case "kingbase", "kingbase8", "kingbasees" -> KINGBASE;
            case "oracle" -> ORACLE;
            case "sqlserver", "mssql" -> SQLSERVER;
            case "h2" -> H2;
            default -> null;
        };
    }

    /** 从 JDBC URL 推断厂商，仅作配置缺省时的兜底 */
    public static DbVendor fromJdbcUrl(String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        String value = url.trim().toLowerCase(Locale.ROOT);
        if (value.startsWith("jdbc:mysql:")) {
            return MYSQL;
        }
        if (value.startsWith("jdbc:mariadb:")) {
            return MARIADB;
        }
        if (value.startsWith("jdbc:postgresql:")) {
            return POSTGRESQL;
        }
        if (value.startsWith("jdbc:dm")) {
            return DM;
        }
        if (value.startsWith("jdbc:kingbase")) {
            return KINGBASE;
        }
        if (value.startsWith("jdbc:oracle:")) {
            return ORACLE;
        }
        if (value.startsWith("jdbc:sqlserver:")) {
            return SQLSERVER;
        }
        if (value.startsWith("jdbc:h2:")) {
            return H2;
        }
        return null;
    }
}
