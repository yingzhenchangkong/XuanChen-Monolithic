package com.xuanchen.common.db;

import com.baomidou.mybatisplus.annotation.DbType;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * 达梦 DM8 运行期方言（MySQL 兼容模式下运行）。
 * <p>
 * 达梦默认把未加双引号的标识符折叠为大写，因此本实现统一输出「大写裸标识符」：
 * 与 DDL 生成脚本的大写裸标识符一致，业务 SQL 里的小写裸标识符也会被 DM 自动转成大写。
 * 双引号标识符在这里反而会破坏大小写匹配，只有必须规避保留字时才使用。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
public class DmDbDialect implements DbDialect {

    @Override
    public DbVendor vendor() {
        return DbVendor.DM;
    }

    @Override
    public DbType mpDbType() {
        return DbType.DM;
    }

    @Override
    public String validationQuery() {
        return "SELECT 1 FROM DUAL";
    }

    @Override
    public String quote(String identifier) {
        return identifier.toUpperCase(Locale.ROOT);
    }

    @Override
    public String dateToStr(String columnExpr) {
        return "TO_CHAR(" + columnExpr + ", 'YYYY-MM-DD')";
    }

    @Override
    public String stringAgg(String columnExpr, String separator, String orderByExpr) {
        String order = orderByExpr == null || orderByExpr.isBlank() ? "1" : orderByExpr;
        return "LISTAGG(" + columnExpr + ", '" + separator + "') WITHIN GROUP (ORDER BY " + order + ")";
    }

    @Override
    public String pageSuffix(long offset, long size) {
        // 兼容模式下 LIMIT / OFFSET 与 PG 写法一致；关闭兼容模式时改用
        // OFFSET n ROWS FETCH NEXT m ROWS ONLY（Oracle 12c 风格）
        return " LIMIT " + size + " OFFSET " + offset;
    }

    @Override
    public UpsertPlan upsert(String table, List<String> columns, List<String> keyColumns) {
        String target = quote(table);
        String selectItems = columns.stream()
                .map(c -> "? AS " + quote(c))
                .collect(Collectors.joining(", "));
        String on = keyColumns.stream()
                .map(c -> "t." + quote(c) + " = s." + quote(c))
                .collect(Collectors.joining(" AND "));
        String insertCols = columns.stream().map(this::quote).collect(Collectors.joining(", "));
        String insertVals = columns.stream()
                .map(c -> "s." + quote(c))
                .collect(Collectors.joining(", "));
        List<String> valueCols = columns.stream()
                .filter(c -> !keyColumns.contains(c))
                .collect(Collectors.toList());
        String updateSet = valueCols.isEmpty()
                ? quote(keyColumns.get(0)) + " = t." + quote(keyColumns.get(0))
                : valueCols.stream()
                .map(c -> quote(c) + " = s." + quote(c))
                .collect(Collectors.joining(", "));
        String sql = "MERGE INTO " + target + " t USING (SELECT " + selectItems + " FROM DUAL) s"
                + " ON (" + on + ")"
                + " WHEN MATCHED THEN UPDATE SET " + updateSet
                + " WHEN NOT MATCHED THEN INSERT (" + insertCols + ") VALUES (" + insertVals + ")";
        return new UpsertPlan(sql, 1);
    }

    @Override
    public String buildUrl(String host, String port, String dbName) {
        return "jdbc:dm://" + host + ":" + port + "/" + dbName.toUpperCase(Locale.ROOT)
                + "?compatibleMode=mysql&characterEncoding=UTF-8";
    }
}
