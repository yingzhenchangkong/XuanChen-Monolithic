package com.xuanchen.common.db;

import com.baomidou.mybatisplus.annotation.DbType;

import java.util.List;
import java.util.stream.Collectors;

/**
 * H2 运行期方言。
 * <p>
 * H2 定位为本地开发 / 单元测试库，主库 profile 使用 {@code MODE=MySQL} 兼容模式，
 * 因此 Mapper XML 复用 MySQL 的 DATE_FORMAT / GROUP_CONCAT 分支，SQL 守卫也放行
 * MySQL 风格写法。这里只封装 H2 自身与 MySQL 确实不同的部分：标准双引号标识符、
 * FORMATDATETIME / LISTAGG、标准 LIMIT/OFFSET、原生 MERGE upsert。
 *
 * @author XuanChen
 * @date 2026-11-18
 */
public class H2DbDialect implements DbDialect {

    @Override
    public DbVendor vendor() {
        return DbVendor.H2;
    }

    @Override
    public DbType mpDbType() {
        return DbType.H2;
    }

    @Override
    public String validationQuery() {
        return "SELECT 1";
    }

    @Override
    public String quote(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    @Override
    public String dateToStr(String columnExpr) {
        return "FORMATDATETIME(" + columnExpr + ", 'yyyy-MM-dd')";
    }

    @Override
    public String stringAgg(String columnExpr, String separator, String orderByExpr) {
        String base = "LISTAGG(" + columnExpr + ", '" + separator + "')";
        return orderByExpr == null || orderByExpr.isBlank()
                ? base
                : base + " WITHIN GROUP (ORDER BY " + orderByExpr + ")";
    }

    @Override
    public String pageSuffix(long offset, long size) {
        return offset > 0 ? " LIMIT " + size + " OFFSET " + offset : " LIMIT " + size;
    }

    /**
     * H2 原生 MERGE：KEY 列必须存在唯一约束/主键（项目主键即唯一键）。
     * 相比 MySQL 兼容模式的 ON DUPLICATE KEY，原生写法在两种 H2 模式下都稳定。
     */
    @Override
    public UpsertPlan upsert(String table, List<String> columns, List<String> keyColumns) {
        String cols = columns.stream().map(this::quote).collect(Collectors.joining(", "));
        String keys = keyColumns.stream().map(this::quote).collect(Collectors.joining(", "));
        String marks = columns.stream().map(c -> "?").collect(Collectors.joining(", "));
        String sql = "MERGE INTO " + quote(table) + " (" + cols + ") KEY (" + keys
                + ") VALUES (" + marks + ")";
        return new UpsertPlan(sql, 1);
    }

    @Override
    public String buildUrl(String host, String port, String dbName) {
        // H2 无独立端口概念；mem 库配 DB_CLOSE_DELAY=-1 避免最后一个连接关闭后数据丢失
        return "jdbc:h2:mem:" + dbName
                + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1";
    }
}
