package com.xuanchen.generator.dialect;

import com.xuanchen.common.exception.BusinessException;
import com.xuanchen.generator.gentable.entity.GenTable;
import com.xuanchen.generator.gentable.entity.GenTableColumn;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * SQL Server（2012+）代码生成方言。
 * <p>
 * 约定：
 * <ul>
 *     <li>元数据查 INFORMATION_SCHEMA，TABLE_CATALOG 对应库名（dbName），用 ? 绑定防注入；
 *     dbName 为空时不按库过滤，退回当前数据库；</li>
 *     <li>元数据类型归一化为项目内部 MySQL 风格名，与 MySqlDialect / PostgresDialect 同一套 Map 契约；</li>
 *     <li>建表 DDL 用方括号标识符、nvarchar 存中文；注释走 sp_addextendedproperty；
 *     单列主键且为整型时用 IDENTITY(1,1)。</li>
 * </ul>
 *
 * @author XuanChen
 * @date 2026-11-17
 */
public class SqlServerDialect implements DatabaseDialect {

    private static final Pattern IDENTIFIER_PATTERN = Pattern.compile("[A-Za-z_][A-Za-z0-9_]{0,127}");

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "tinyint", "smallint", "mediumint", "int", "integer", "bigint",
            "decimal", "numeric", "float", "double",
            "char", "varchar", "tinytext", "text", "mediumtext", "longtext",
            "binary", "varbinary", "blob", "mediumblob", "longblob",
            "date", "datetime", "timestamp", "time", "year",
            "bit", "bool", "boolean", "json");

    private static final Set<String> LENGTH_TYPES = Set.of("char", "varchar", "binary", "varbinary");
    private static final Set<String> SCALE_TYPES = Set.of("decimal", "numeric");
    private static final Set<String> INT_TYPES = Set.of("tinyint", "smallint", "mediumint", "int", "integer", "bigint");
    private static final Set<String> NUMERIC_TYPES = Set.of(
            "tinyint", "smallint", "mediumint", "int", "integer", "bigint",
            "decimal", "numeric", "float", "double", "bit", "bool", "boolean");
    private static final int MAX_LENGTH = 4000;
    private static final int MAX_SCALE = 30;
    private static final int MAX_NUMERIC_PRECISION = 38;

    @Override
    public String key() {
        return "sqlserver";
    }

    @Override
    public String buildUrl(String host, String port, String dbName) {
        return "jdbc:sqlserver://" + host + ":" + port
                + ";databaseName=" + dbName
                + ";encrypt=true;trustServerCertificate=true";
    }

    @Override
    public List<Map<String, Object>> listTables(Connection conn, String dbName) throws SQLException {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT t.TABLE_NAME AS tableName, CAST(ep.value AS nvarchar(4000)) AS tableComment "
                + "FROM INFORMATION_SCHEMA.TABLES t "
                + "LEFT JOIN sys.extended_properties ep ON ep.class = 1 AND ep.minor_id = 0 "
                + " AND ep.name = 'MS_Description'"
                + " AND ep.major_id = OBJECT_ID(QUOTENAME(t.TABLE_SCHEMA) + '.' + QUOTENAME(t.TABLE_NAME)) "
                + "WHERE t.TABLE_TYPE = 'BASE TABLE' "
                + "AND (@db IS NULL OR @db = '' OR t.TABLE_CATALOG = @db) "
                + "ORDER BY t.TABLE_NAME";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dbName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> map = new HashMap<>();
                    map.put("tableName", lower(rs.getString("tableName")));
                    map.put("tableComment", rs.getString("tableComment"));
                    list.add(map);
                }
            }
        }
        return list;
    }

    @Override
    public List<Map<String, Object>> listColumns(Connection conn, String dbName, String tableName) throws SQLException {
        Set<String> pkColumns = listPrimaryKeys(conn, dbName, tableName);
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT c.COLUMN_NAME, c.DATA_TYPE, c.CHARACTER_MAXIMUM_LENGTH, "
                + "c.NUMERIC_PRECISION, c.NUMERIC_SCALE, c.IS_NULLABLE, c.COLUMN_DEFAULT, "
                + "CAST(ep.value AS nvarchar(4000)) AS COLUMN_COMMENT "
                + "FROM INFORMATION_SCHEMA.COLUMNS c "
                + "LEFT JOIN sys.extended_properties ep ON ep.class = 1 AND ep.name = 'MS_Description'"
                + " AND ep.major_id = OBJECT_ID(QUOTENAME(c.TABLE_SCHEMA) + '.' + QUOTENAME(c.TABLE_NAME))"
                + " AND ep.minor_id = c.ORDINAL_POSITION "
                + "WHERE c.TABLE_NAME = ? AND (@db IS NULL OR @db = '' OR c.TABLE_CATALOG = @db) "
                + "ORDER BY c.ORDINAL_POSITION";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tableName);
            ps.setString(2, dbName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String columnName = lower(rs.getString("COLUMN_NAME"));
                    String normalized = normalizeMetaType(rs.getString("DATA_TYPE"));
                    Map<String, Object> map = new HashMap<>();
                    map.put("columnName", columnName);
                    map.put("columnComment", rs.getString("COLUMN_COMMENT"));
                    map.put("columnType", normalized);
                    Object length = NUMERIC_TYPES.contains(normalized)
                            ? rs.getObject("NUMERIC_PRECISION") : rs.getObject("CHARACTER_MAXIMUM_LENGTH");
                    map.put("columnLength", length == null ? 0 : length);
                    map.put("columnScale", rs.getObject("NUMERIC_SCALE"));
                    map.put("columnDefault", rs.getString("COLUMN_DEFAULT"));
                    map.put("columnIsPk", pkColumns.contains(columnName));
                    map.put("columnIsNullable", "YES".equalsIgnoreCase(rs.getString("IS_NULLABLE")));
                    map.put("extra", "");
                    list.add(map);
                }
            }
        }
        return list;
    }

    private Set<String> listPrimaryKeys(Connection conn, String dbName, String tableName) throws SQLException {
        Set<String> pk = new HashSet<>();
        String sql = "SELECT kcu.COLUMN_NAME FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS tc "
                + "JOIN INFORMATION_SCHEMA.KEY_COLUMN_USAGE kcu "
                + " ON tc.CONSTRAINT_NAME = kcu.CONSTRAINT_NAME AND tc.TABLE_SCHEMA = kcu.TABLE_SCHEMA "
                + "WHERE tc.CONSTRAINT_TYPE = 'PRIMARY KEY' AND kcu.TABLE_NAME = ? "
                + "AND (@db IS NULL OR @db = '' OR tc.TABLE_CATALOG = @db) "
                + "ORDER BY kcu.ORDINAL_POSITION";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tableName);
            ps.setString(2, dbName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    pk.add(lower(rs.getString("COLUMN_NAME")));
                }
            }
        }
        return pk;
    }

    @Override
    public List<String> buildCreateTable(GenTable table, List<GenTableColumn> columns) {
        String tableName = table.getTableName();
        if (tableName == null || !IDENTIFIER_PATTERN.matcher(tableName).matches()) {
            throw new BusinessException(400, "表名仅允许字母、数字、下划线，且必须以字母或下划线开头（最长 128 位）");
        }
        if (columns == null || columns.isEmpty()) {
            throw new BusinessException(400, "已选择「是否创建表 = 是」，但没有配置任何字段，"
                    + "请先在「数据库表配置」页签添加字段（至少包含一个主键字段）");
        }

        List<String> pkColumns = new ArrayList<>();
        for (GenTableColumn column : columns) {
            String columnName = column.getColumnName();
            if (columnName == null || !IDENTIFIER_PATTERN.matcher(columnName).matches()) {
                throw new BusinessException(400, "字段名「" + columnName
                        + "」不合法：仅允许字母、数字、下划线，且必须以字母或下划线开头");
            }
            if (isTrue(column.getColumnIsPk())) {
                pkColumns.add(columnName);
            }
        }
        if (pkColumns.isEmpty()) {
            throw new BusinessException(400, "建表至少需要一个主键字段，请在「数据库表配置」中勾选一个字段的「是否主键」");
        }

        List<String> definitions = new ArrayList<>();
        List<String> comments = new ArrayList<>();
        for (GenTableColumn column : columns) {
            boolean pk = isTrue(column.getColumnIsPk());
            boolean identity = pkColumns.size() == 1 && pk;
            definitions.add(definition(column, pk, identity));
            String comment = column.getColumnComment();
            comments.add(extProperty(tableName, column.getColumnName(),
                    comment == null || comment.isBlank() ? column.getColumnName() : comment, false));
        }
        definitions.add("PRIMARY KEY (" + bracketAll(pkColumns) + ")");

        List<String> sqls = new ArrayList<>();
        sqls.add("CREATE TABLE " + bracket(tableName) + " (\n  "
                + String.join(",\n  ", definitions) + "\n);");
        String tableComment = table.getTableComment();
        if (tableComment != null && !tableComment.isBlank()) {
            sqls.add(extProperty(tableName, null, tableComment, true));
        }
        sqls.addAll(comments);
        return sqls;
    }

    private String definition(GenTableColumn column, boolean pk, boolean identity) {
        String type = column.getColumnType() == null ? "" : column.getColumnType().trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_TYPES.contains(type)) {
            throw new BusinessException(400, "字段类型「" + column.getColumnType() + "」不受支持，请从下拉框中选择");
        }
        StringBuilder sb = new StringBuilder();
        sb.append(bracket(column.getColumnName())).append(' ').append(sqlServerTypeExpr(type, column));
        if (pk || !isTrue(column.getColumnIsNullable())) {
            sb.append(" NOT NULL");
        }
        String defaultValue = defaultValueExpr(type, column.getColumnDefault(), pk);
        if (defaultValue != null) {
            sb.append(" DEFAULT ").append(defaultValue);
        }
        if (identity && INT_TYPES.contains(type) && defaultValue == null) {
            sb.append(" IDENTITY(1,1)");
        }
        return sb.toString();
    }

    private String sqlServerTypeExpr(String type, GenTableColumn column) {
        if (SCALE_TYPES.contains(type)) {
            Integer length = column.getColumnLength();
            Integer scale = column.getColumnScale();
            if (length != null && length > 0) {
                StringBuilder sb = new StringBuilder("decimal(").append(Math.min(length, MAX_NUMERIC_PRECISION));
                if (scale != null && scale > 0) {
                    sb.append(',').append(Math.min(scale, MAX_SCALE));
                }
                return sb.append(')').toString();
            }
            return "decimal(18,2)";
        }
        if (LENGTH_TYPES.contains(type)) {
            Integer length = column.getColumnLength();
            if (length == null || length <= 0) {
                throw new BusinessException(400, "字段「" + column.getColumnName() + "」类型为 " + type
                        + "，必须填写字段长度");
            }
            int len = Math.min(length, MAX_LENGTH);
            return switch (type) {
                case "char", "varchar" -> "nvarchar(" + len + ")";
                default -> type + "(" + len + ")";
            };
        }
        return switch (type) {
            case "tinyint", "smallint", "mediumint", "int", "integer", "year" -> "int";
            case "bigint" -> "bigint";
            case "decimal", "numeric" -> "decimal(18,2)";
            case "float", "double" -> "float";
            case "tinytext", "text", "mediumtext", "longtext", "json" -> "nvarchar(max)";
            case "binary", "varbinary", "blob", "mediumblob", "longblob" -> "varbinary(max)";
            case "datetime", "timestamp" -> "datetime2(0)";
            case "date" -> "date";
            case "time" -> "time";
            case "bit", "bool", "boolean" -> "bit";
            default -> type;
        };
    }

    private String defaultValueExpr(String type, String rawDefault, boolean pk) {
        if (rawDefault == null || rawDefault.isBlank()) {
            return null;
        }
        String value = rawDefault.trim();
        String upper = value.toUpperCase(Locale.ROOT);
        if ("CURRENT_TIMESTAMP".equals(upper) || "CURRENT_TIMESTAMP()".equals(upper) || "NOW()".equals(upper)) {
            if (!"datetime".equals(type) && !"timestamp".equals(type)) {
                throw new BusinessException(400, "只有 datetime/timestamp 字段可以使用 CURRENT_TIMESTAMP 默认值");
            }
            return "CURRENT_TIMESTAMP";
        }
        if ("NULL".equals(upper)) {
            if (pk) {
                throw new BusinessException(400, "主键字段不能设置默认值 NULL");
            }
            return "NULL";
        }
        if (NUMERIC_TYPES.contains(type) && value.matches("-?\\d+(\\.\\d+)?")) {
            return value;
        }
        if (("boolean".equals(type) || "bool".equals(type) || "bit".equals(type))
                && ("TRUE".equals(upper) || "FALSE".equals(upper))) {
            return "TRUE".equals(upper) ? "1" : "0";
        }
        return "N'" + escape(value) + "'";
    }

    private String extProperty(String table, String column, String comment, boolean tableLevel) {
        String sql = "EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'" + escape(comment) + "'"
                + ", @level0type=N'SCHEMA', @level0name=N'dbo'"
                + ", @level1type=N'TABLE', @level1name=" + nString(table);
        if (!tableLevel) {
            sql += ", @level2type=N'COLUMN', @level2name=" + nString(column);
        }
        return sql + ";";
    }

    private String bracket(String identifier) {
        return "[" + identifier.replace("]", "]]") + "]";
    }

    private String bracketAll(List<String> identifiers) {
        List<String> result = new ArrayList<>();
        for (String identifier : identifiers) {
            result.add(bracket(identifier));
        }
        return String.join(", ", result);
    }

    private String nString(String value) {
        return "N'" + escape(value) + "'";
    }

    private String lower(String value) {
        return value == null ? null : value.toLowerCase(Locale.ROOT);
    }

    private String escape(String value) {
        return value.replace("'", "''");
    }

    private boolean isTrue(Object value) {
        if (value instanceof Boolean b) {
            return b;
        }
        if (value instanceof Number n) {
            return n.intValue() == 1;
        }
        return false;
    }

    static String normalizeMetaType(String sqlServerType) {
        if (sqlServerType == null) {
            return "varchar";
        }
        String type = sqlServerType.trim().toLowerCase(Locale.ROOT);
        int paren = type.indexOf('(');
        if (paren > 0) {
            type = type.substring(0, paren).trim();
        }
        return switch (type) {
            case "nvarchar", "varchar", "nchar", "char", "sysname", "text", "ntext" -> "varchar";
            case "tinyint", "smallint", "int", "bigint" -> switch (type) {
                case "tinyint", "smallint" -> "tinyint";
                case "bigint" -> "bigint";
                default -> "int";
            };
            case "decimal", "numeric", "money", "smallmoney" -> "decimal";
            case "float", "real" -> "float";
            case "datetime", "datetime2", "smalldatetime", "datetimeoffset" -> "datetime";
            case "date" -> "date";
            case "time" -> "time";
            case "bit" -> "boolean";
            case "image", "binary", "varbinary" -> "blob";
            default -> "varchar";
        };
    }
}
