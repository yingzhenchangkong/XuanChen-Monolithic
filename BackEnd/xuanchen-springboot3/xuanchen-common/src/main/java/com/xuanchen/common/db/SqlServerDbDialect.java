package com.xuanchen.common.db;

import com.baomidou.mybatisplus.annotation.DbType;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * SQL Server（2012+）运行期方言。
 * <p>
 * 与 PG / 达梦支的关键差异：
 * <ul>
 *     <li>标识符一律用方括号 {@code [name]}：SQL Server 保留字多（offset / scale / key / user ...），
 *     裸写会直接语法错误，方括号还能兼容大小写不敏感的默认排序规则；</li>
 *     <li>没有 LIMIT，分页必须 {@code OFFSET n ROWS FETCH NEXT m ROWS ONLY} 且前面必须有 ORDER BY；
 *     本 dialect 的 pageSuffix 只补片段，调用方需保证 SQL 已排序；</li>
 *     <li>字符串聚合用 STRING_AGG + WITHIN GROUP（2017+），不用 LISTAGG；</li>
 *     <li>upsert 用 MERGE ... USING (VALUES (...)) s(...) ON ...，占位符绑定一次。</li>
 * </ul>
 * 优先用标准 SQL（COALESCE / CASE WHEN / CURRENT_TIMESTAMP）；只有确实无标准等价物才用本方言。
 *
 * @author XuanChen
 * @date 2026-11-17
 */
public class SqlServerDbDialect implements DbDialect {

    @Override
    public DbVendor vendor() {
        return DbVendor.SQLSERVER;
    }

    @Override
    public DbType mpDbType() {
        return DbType.SQL_SERVER;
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
        // 已加方括号的不再包裹，避免 [[x]]
        if (value.startsWith("[") && value.endsWith("]")) {
            return value;
        }
        // 允许 schema.table 形式：[] 包裹每一段
        if (value.contains(".")) {
            return java.util.Arrays.stream(value.split("\\.", -1))
                    .map(this::quote)
                    .collect(Collectors.joining("."));
        }
        return "[" + value.replace("]", "]]") + "]";
    }

    @Override
    public String dateToStr(String columnExpr) {
        // style 23 = yyyy-mm-dd，等价于 MySQL DATE_FORMAT(..., '%Y-%m-%d')
        return "CONVERT(varchar(10), " + columnExpr + ", 23)";
    }

    @Override
    public String stringAgg(String columnExpr, String separator, String orderByExpr) {
        String sep = separator.replace("'", "''");
        String order = orderByExpr == null || orderByExpr.isBlank()
                ? ""
                : " WITHIN GROUP (ORDER BY " + orderByExpr + ")";
        return "STRING_AGG(" + columnExpr + ", N'" + sep + "')" + order;
    }

    @Override
    public String pageSuffix(long offset, long size) {
        // SQL Server 要求 OFFSET/FETCH 前必须有 ORDER BY；无排序的 SQL 需由调用方补
        // ORDER BY (SELECT NULL)。这里只输出片段，与 PG/DM 方言保持同一契约。
        return " OFFSET " + offset + " ROWS FETCH NEXT " + size + " ROWS ONLY";
    }

    @Override
    public UpsertPlan upsert(String table, List<String> columns, List<String> keyColumns) {
        String target = quote(table);
        String cols = columns.stream().map(this::quote).collect(Collectors.joining(", "));
        String marks = columns.stream().map(c -> "?").collect(Collectors.joining(", "));
        String on = keyColumns.stream()
                .map(c -> "t." + quote(c) + " = s." + quote(c))
                .collect(Collectors.joining(" AND "));
        List<String> valueCols = columns.stream()
                .filter(c -> !keyColumns.contains(c))
                .collect(Collectors.toList());
        String updateSet;
        if (valueCols.isEmpty()) {
            String key = quote(keyColumns.get(0));
            updateSet = key + " = t." + key;
        } else {
            updateSet = valueCols.stream()
                    .map(c -> quote(c) + " = s." + quote(c))
                    .collect(Collectors.joining(", "));
        }
        String insertVals = columns.stream()
                .map(c -> "s." + quote(c))
                .collect(Collectors.joining(", "));
        String sql = "MERGE INTO " + target + " AS t"
                + " USING (VALUES (" + marks + ")) AS s (" + cols + ")"
                + " ON (" + on + ")"
                + " WHEN MATCHED THEN UPDATE SET " + updateSet
                + " WHEN NOT MATCHED THEN INSERT (" + cols + ") VALUES (" + insertVals + ");";
        return new UpsertPlan(sql, 1);
    }

    @Override
    public String buildUrl(String host, String port, String dbName) {
        // trustServerCertificate=true：适配自签名证书环境；encrypt=true 保持传输加密
        return "jdbc:sqlserver://" + host + ":" + port
                + ";databaseName=" + dbName
                + ";encrypt=true;trustServerCertificate=true";
    }
}
