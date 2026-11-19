package com.xuanchen.common.db;

import com.baomidou.mybatisplus.annotation.DbType;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * 人大金仓 KingbaseES 运行期方言（Oracle 兼容模式 / PG 模式双模式）。
 * <p>
 * KingbaseES 基于 PostgreSQL，两种兼容模式共用 PG 内核能力：
 * <ul>
 *     <li>分页：LIMIT/OFFSET（MyBatis-Plus 用 DbType.POSTGRE_SQL）；</li>
 *     <li>标识符：小写双引号与 DDL 的小写裸标识符一致（与 PG 相同）；</li>
 *     <li>探活 SELECT 1；连接串 {@code jdbc:kingbase8://host:port/db}。</li>
 * </ul>
 * 模式差异只影响两处「两种模式写法不同但都可用」的能力：
 * <ul>
 *     <li>字符串聚合：oracle 模式 LISTAGG ... WITHIN GROUP；pg 模式 STRING_AGG(... ORDER BY ...)；</li>
 *     <li>upsert：oracle 模式 MERGE ... USING (SELECT ... FROM DUAL)；pg 模式 ON CONFLICT。</li>
 * </ul>
 * 日期统一 TO_CHAR（两种模式都支持），DateToStr 无差异。
 *
 * @author XuanChen
 * @date 2026-11-17
 */
public class KingbaseDbDialect implements DbDialect {

    /** true=Oracle 兼容模式，false=PG 模式（默认 Oracle 兼容，与历史 DmDialect 风格一致） */
    private final boolean oracleMode;

    public KingbaseDbDialect(String mode) {
        String normalized = mode == null ? "" : mode.trim().toLowerCase(Locale.ROOT);
        this.oracleMode = !normalized.startsWith("pg");
    }

    @Override
    public DbVendor vendor() {
        return DbVendor.KINGBASE;
    }

    @Override
    public DbType mpDbType() {
        // KingbaseES 是 PG 内核，LIMIT/OFFSET 分页两种模式都支持
        return DbType.POSTGRE_SQL;
    }

    @Override
    public String validationQuery() {
        return "SELECT 1";
    }

    @Override
    public String quote(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            return identifier;
        }
        String value = identifier.trim();
        if (value.startsWith("\"") && value.endsWith("\"")) {
            return value;
        }
        if (value.contains(".")) {
            return java.util.Arrays.stream(value.split("\\.", -1))
                    .map(this::quote)
                    .collect(Collectors.joining("."));
        }
        return "\"" + value + "\"";
    }

    @Override
    public String dateToStr(String columnExpr) {
        return "TO_CHAR(" + columnExpr + ", 'YYYY-MM-DD')";
    }

    @Override
    public String stringAgg(String columnExpr, String separator, String orderByExpr) {
        if (oracleMode) {
            String order = orderByExpr == null || orderByExpr.isBlank() ? "1" : orderByExpr;
            return "LISTAGG(" + columnExpr + ", '" + separator + "') WITHIN GROUP (ORDER BY " + order + ")";
        }
        String order = orderByExpr == null || orderByExpr.isBlank() ? "" : " ORDER BY " + orderByExpr;
        return "STRING_AGG(" + columnExpr + ", '" + separator + "'" + order + ")";
    }

    @Override
    public String pageSuffix(long offset, long size) {
        return " LIMIT " + size + " OFFSET " + offset;
    }

    @Override
    public UpsertPlan upsert(String table, List<String> columns, List<String> keyColumns) {
        if (oracleMode) {
            String target = quote(table);
            String selectItems = columns.stream()
                    .map(c -> "? AS " + quote(c))
                    .collect(Collectors.joining(", "));
            String on = keyColumns.stream()
                    .map(c -> "t." + quote(c) + " = s." + quote(c))
                    .collect(Collectors.joining(" AND "));
            String insertCols = columns.stream().map(this::quote).collect(Collectors.joining(", "));
            String insertVals = columns.stream().map(c -> "s." + quote(c)).collect(Collectors.joining(", "));
            List<String> valueCols = columns.stream()
                    .filter(c -> !keyColumns.contains(c))
                    .collect(Collectors.toList());
            String updateSet = valueCols.isEmpty()
                    ? quote(keyColumns.get(0)) + " = t." + quote(keyColumns.get(0))
                    : valueCols.stream().map(c -> quote(c) + " = s." + quote(c)).collect(Collectors.joining(", "));
            String sql = "MERGE INTO " + target + " t USING (SELECT " + selectItems + " FROM DUAL) s"
                    + " ON (" + on + ")"
                    + " WHEN MATCHED THEN UPDATE SET " + updateSet
                    + " WHEN NOT MATCHED THEN INSERT (" + insertCols + ") VALUES (" + insertVals + ")";
            return new UpsertPlan(sql, 1);
        }
        // PG 模式：ON CONFLICT
        String cols = columns.stream().map(this::quote).collect(Collectors.joining(", "));
        String marks = columns.stream().map(c -> "?").collect(Collectors.joining(", "));
        String keys = keyColumns.stream().map(this::quote).collect(Collectors.joining(", "));
        List<String> valueCols = columns.stream()
                .filter(c -> !keyColumns.contains(c))
                .collect(Collectors.toList());
        String conflictAction = valueCols.isEmpty()
                ? "DO NOTHING"
                : "DO UPDATE SET " + valueCols.stream()
                .map(c -> quote(c) + " = EXCLUDED." + quote(c))
                .collect(Collectors.joining(", "));
        String sql = "INSERT INTO " + quote(table) + " (" + cols + ") VALUES (" + marks + ")"
                + " ON CONFLICT (" + keys + ") " + conflictAction;
        return new UpsertPlan(sql, 1);
    }

    @Override
    public String buildUrl(String host, String port, String dbName) {
        return "jdbc:kingbase8://" + host + ":" + port + "/" + dbName;
    }
}
