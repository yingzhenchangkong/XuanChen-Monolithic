package com.xuanchen.generator.dialect;

import com.xuanchen.common.exception.BusinessException;

/**
 * 方言工厂：按 sys_datasource.ds_type 取对应实现。
 *
 * @author XuanChen
 * @date 2026-10-19
 */
public final class Dialects {

    private static final DatabaseDialect MYSQL = new MySqlDialect();
    private static final DatabaseDialect POSTGRESQL = new PostgresDialect();
    private static final DatabaseDialect DM = new DmDialect();
    private static final DatabaseDialect SQLSERVER = new SqlServerDialect();
    private static final DatabaseDialect ORACLE = new OracleDialect();
    private static final DatabaseDialect KINGBASE = new KingbaseDialect();
    private static final DatabaseDialect H2 = new H2Dialect();

    private Dialects() {
    }

    /**
     * 按连接类型取方言；空值按 MySQL 处理（兼容历史数据）。
     *
     * @param connType 连接类型（mysql / mariadb / postgresql / postgres / pg / dm / dameng / dm8 /
     *                 sqlserver / mssql / oracle / kingbase / kingbase8 / kingbasees / h2）
     * @return 方言实现
     */
    public static DatabaseDialect of(String connType) {
        String key = connType == null ? "" : connType.trim().toLowerCase();
        if (key.isEmpty() || "mysql".equals(key) || "mariadb".equals(key)) {
            return MYSQL;
        }
        if ("postgresql".equals(key) || "postgres".equals(key) || "pg".equals(key)) {
            return POSTGRESQL;
        }
        if ("dm".equals(key) || "dameng".equals(key) || "dm8".equals(key)) {
            return DM;
        }
        if ("sqlserver".equals(key) || "mssql".equals(key)) {
            return SQLSERVER;
        }
        if ("oracle".equals(key)) {
            return ORACLE;
        }
        if ("kingbase".equals(key) || "kingbase8".equals(key) || "kingbasees".equals(key)) {
            return KINGBASE;
        }
        if ("h2".equals(key)) {
            return H2;
        }
        throw new BusinessException(400, "暂不支持的数据库类型：" + connType
                + "（当前支持 mysql / mariadb / postgresql / dm / sqlserver / oracle / kingbase / h2）");
    }

    public static DatabaseDialect mysql() {
        return MYSQL;
    }
}
