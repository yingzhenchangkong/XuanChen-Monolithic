package com.xuanchen.common.db;

import com.baomidou.mybatisplus.annotation.DbType;

import java.util.List;
import java.util.stream.Collectors;

/**
 * PostgreSQL 运行期方言。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
public class PostgreSqlDbDialect implements DbDialect {

    @Override
    public DbVendor vendor() {
        return DbVendor.POSTGRESQL;
    }

    @Override
    public DbType mpDbType() {
        return DbType.POSTGRE_SQL;
    }

    @Override
    public String validationQuery() {
        return "SELECT 1";
    }

    /** PG 默认折叠为小写，双引号小写与 DDL 的小写裸标识符一致 */
    @Override
    public String quote(String identifier) {
        return "\"" + identifier + "\"";
    }

    @Override
    public String dateToStr(String columnExpr) {
        return "TO_CHAR(" + columnExpr + ", 'YYYY-MM-DD')";
    }

    @Override
    public String stringAgg(String columnExpr, String separator, String orderByExpr) {
        String order = orderByExpr == null || orderByExpr.isBlank() ? "" : " ORDER BY " + orderByExpr;
        return "STRING_AGG(" + columnExpr + ", '" + separator + "'" + order + ")";
    }

    @Override
    public String pageSuffix(long offset, long size) {
        return " LIMIT " + size + " OFFSET " + offset;
    }

    @Override
    public UpsertPlan upsert(String table, List<String> columns, List<String> keyColumns) {
        String cols = columns.stream().map(this::quote).collect(Collectors.joining(", "));
        String marks = columns.stream().map(c -> "?").collect(Collectors.joining(", "));
        String keys = keyColumns.stream().map(this::quote).collect(Collectors.joining(", "));
        List<String> valueCols = columns.stream()
                .filter(c -> !keyColumns.contains(c))
                .collect(Collectors.toList());
        String conflictAction;
        if (valueCols.isEmpty()) {
            conflictAction = "DO NOTHING";
        } else {
            conflictAction = "DO UPDATE SET " + valueCols.stream()
                    .map(c -> quote(c) + " = EXCLUDED." + quote(c))
                    .collect(Collectors.joining(", "));
        }
        String sql = "INSERT INTO " + quote(table) + " (" + cols + ") VALUES (" + marks + ")"
                + " ON CONFLICT (" + keys + ") " + conflictAction;
        return new UpsertPlan(sql, 1);
    }

    @Override
    public String buildUrl(String host, String port, String dbName) {
        return "jdbc:postgresql://" + host + ":" + port + "/" + dbName + "?currentSchema=public";
    }
}
