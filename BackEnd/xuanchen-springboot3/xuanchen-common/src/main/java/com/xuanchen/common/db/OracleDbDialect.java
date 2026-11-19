package com.xuanchen.common.db;

import com.baomidou.mybatisplus.annotation.DbType;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Oracle 运行期方言（11g / 12c+ 双模式）。
 * <p>
 * 与达梦同属 Oracle 风格：未加双引号的标识符折叠为大写，故 quote() 输出大写裸标识符，
 * 与 DDL 生成脚本一致；日期用 TO_CHAR、聚合用 LISTAGG、upsert 用 MERGE。
 * <p>
 * 两种模式的差异：
 * <ul>
 *     <li>分页：12c+ 用 {@code OFFSET n ROWS FETCH NEXT m ROWS ONLY}（DbType.ORACLE_12C）；
 *     11g 无 OFFSET/FETCH，交给 MyBatis-Plus 的 ROWNUM 分页（DbType.ORACLE）。</li>
 *     <li>历史 {@code LIMIT n}：由 {@link OracleLimitInterceptor} 改写——12c 用 FETCH FIRST，
 *     11g 用 ROWNUM 子查询包裹。</li>
 * </ul>
 * 探活 SELECT 1 FROM DUAL；连接串默认服务名写法 {@code jdbc:oracle:thin:@//host:port/service}。
 *
 * @author XuanChen
 * @date 2026-11-17
 */
public class OracleDbDialect implements DbDialect {

    /** 12c+ 支持 OFFSET/FETCH；11g 只能 ROWNUM */
    private final boolean v12c;

    public OracleDbDialect(String mode) {
        String normalized = mode == null ? "" : mode.trim().toLowerCase(Locale.ROOT);
        this.v12c = !normalized.startsWith("11");
    }

    @Override
    public DbVendor vendor() {
        return DbVendor.ORACLE;
    }

    @Override
    public DbType mpDbType() {
        return v12c ? DbType.ORACLE_12C : DbType.ORACLE;
    }

    @Override
    public String validationQuery() {
        return "SELECT 1 FROM DUAL";
    }

    /**
     * Oracle 未加引号标识符折叠为大写；支持 schema.table 逐段处理。
     * 只有必须规避保留字时才用双引号，这里与 DDL 的大写裸标识符保持一致。
     */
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
        return value.toUpperCase(Locale.ROOT);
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
        // 11g 无法用后缀表达 ROWNUM 分页，返回空串——MyBatis-Plus 已按 DbType.ORACLE 生成 ROWNUM 分页。
        return v12c ? " OFFSET " + offset + " ROWS FETCH NEXT " + size + " ROWS ONLY" : "";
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
        // Oracle MERGE 的 UPDATE SET 不允许出现 ON 条件里的键列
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
        // 服务名写法（推荐）；SID 场景手工改为 @host:port:SID
        return "jdbc:oracle:thin:@//" + host + ":" + port + "/" + dbName;
    }
}
