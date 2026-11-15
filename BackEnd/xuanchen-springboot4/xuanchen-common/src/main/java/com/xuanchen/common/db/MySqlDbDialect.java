package com.xuanchen.common.db;

import com.baomidou.mybatisplus.annotation.DbType;

import java.util.List;
import java.util.stream.Collectors;

/**
 * MySQL / MariaDB 运行期方言。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
public class MySqlDbDialect implements DbDialect {

    @Override
    public DbVendor vendor() {
        return DbVendor.MYSQL;
    }

    @Override
    public DbType mpDbType() {
        return DbType.MYSQL;
    }

    @Override
    public String validationQuery() {
        return "SELECT 1";
    }

    @Override
    public String quote(String identifier) {
        return "`" + identifier + "`";
    }

    @Override
    public String dateToStr(String columnExpr) {
        return "DATE_FORMAT(" + columnExpr + ", '%Y-%m-%d')";
    }

    @Override
    public String stringAgg(String columnExpr, String separator, String orderByExpr) {
        String order = orderByExpr == null || orderByExpr.isBlank() ? "" : " ORDER BY " + orderByExpr;
        return "GROUP_CONCAT(" + columnExpr + order + " SEPARATOR '" + separator + "')";
    }

    @Override
    public String pageSuffix(long offset, long size) {
        return offset > 0 ? " LIMIT " + offset + ", " + size : " LIMIT " + size;
    }

    @Override
    public UpsertPlan upsert(String table, List<String> columns, List<String> keyColumns) {
        String cols = columns.stream().map(this::quote).collect(Collectors.joining(", "));
        String marks = columns.stream().map(c -> "?").collect(Collectors.joining(", "));
        List<String> valueCols = columns.stream()
                .filter(c -> !keyColumns.contains(c))
                .collect(Collectors.toList());
        String update;
        if (valueCols.isEmpty()) {
            String key = quote(keyColumns.get(0));
            update = key + " = " + key;
        } else {
            update = valueCols.stream()
                    .map(c -> quote(c) + " = VALUES(" + quote(c) + ")")
                    .collect(Collectors.joining(", "));
        }
        String sql = "INSERT INTO " + quote(table) + " (" + cols + ") VALUES (" + marks + ")"
                + " ON DUPLICATE KEY UPDATE " + update;
        return new UpsertPlan(sql, 1);
    }

    @Override
    public String buildUrl(String host, String port, String dbName) {
        return "jdbc:mysql://" + host + ":" + port + "/" + dbName
                + "?serverTimezone=GMT%2B8&characterEncoding=utf-8&useSSL=false&allowPublicKeyRetrieval=true";
    }
}
