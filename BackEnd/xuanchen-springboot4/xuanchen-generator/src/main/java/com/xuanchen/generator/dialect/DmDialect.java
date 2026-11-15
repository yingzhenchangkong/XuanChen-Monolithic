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
 * 达梦 DM8 方言实现。
 * <p>
 * 约定：
 * <ul>
 *     <li>元数据只查当前模式：ALL_* 视图一律用
 *     {@code OWNER = SYS_CONTEXT('USERENV','CURRENT_SCHEMA')} 限定，USER_TAB_COLUMNS
 *     本身也只含当前用户对象，避免跨库/跨模式泄露；dbName（URL 里的库名）在达梦里
 *     是实例库名而非模式名，故不用于过滤。</li>
 *     <li>达梦未加引号的标识符一律折叠为大写，因此元数据查询入参统一转大写、
 *     返回值统一转小写，与 MySQL / PostgreSQL 侧保持同一套 Map 契约。</li>
 *     <li>元数据类型统一归一化为项目内部 MySQL 风格名，供上层 toJavaType() 复用。</li>
 * </ul>
 * 建表：不加反引号、不加 ENGINE/CHARSET、不加列内 COMMENT，注释走 COMMENT ON；
 * 标识符统一大写裸写，字符串字面量只转义单引号（不做 MySQL 反斜杠转义）。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
public class DmDialect implements DatabaseDialect {

    private static final Pattern IDENTIFIER_PATTERN = Pattern.compile("[A-Za-z_][A-Za-z0-9_]{0,63}");

    /** 当前模式过滤：达梦/Oracle 的 SYS_CONTEXT 返回当前 schema，避免查到其它模式对象 */
    private static final String CURRENT_SCHEMA = "SYS_CONTEXT('USERENV','CURRENT_SCHEMA')";

    /** 归一化后的类型白名单（与 MySQL / PG 侧保持同一套语义） */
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
    private static final int MAX_LENGTH = 65535;
    private static final int MAX_SCALE = 30;
    private static final int MAX_NUMERIC_PRECISION = 65;

    @Override
    public String key() {
        return "dm";
    }

    @Override
    public String buildUrl(String host, String port, String dbName) {
        return "jdbc:dm://" + host + ":" + port + "/" + upper(dbName)
                + "?compatibleMode=mysql&characterEncoding=UTF-8";
    }

    @Override
    public List<Map<String, Object>> listTables(Connection conn, String dbName) throws SQLException {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT t.TABLE_NAME, c.COMMENTS FROM ALL_TABLES t "
                + "LEFT JOIN ALL_TAB_COMMENTS c ON c.OWNER = t.OWNER AND c.TABLE_NAME = t.TABLE_NAME "
                + "WHERE t.OWNER = " + CURRENT_SCHEMA + " ORDER BY t.TABLE_NAME";
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> map = new HashMap<>();
                map.put("tableName", lower(rs.getString("TABLE_NAME")));
                map.put("tableComment", rs.getString("COMMENTS"));
                list.add(map);
            }
        }
        return list;
    }

    @Override
    public List<Map<String, Object>> listColumns(Connection conn, String dbName, String tableName) throws SQLException {
        Set<String> pkColumns = listPrimaryKeys(conn, tableName);
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT c.COLUMN_NAME, c.DATA_TYPE, c.DATA_LENGTH, c.DATA_PRECISION, c.DATA_SCALE, "
                + "c.NULLABLE, c.DATA_DEFAULT, cc.COMMENTS AS COLUMN_COMMENT "
                + "FROM USER_TAB_COLUMNS c "
                + "LEFT JOIN ALL_COL_COMMENTS cc ON cc.OWNER = " + CURRENT_SCHEMA
                + " AND cc.TABLE_NAME = c.TABLE_NAME AND cc.COLUMN_NAME = c.COLUMN_NAME "
                + "WHERE c.TABLE_NAME = ? ORDER BY c.COLUMN_ID";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, upper(tableName));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String columnName = lower(rs.getString("COLUMN_NAME"));
                    String normalized = normalizeMetaType(rs.getString("DATA_TYPE"));
                    Map<String, Object> map = new HashMap<>();
                    map.put("columnName", columnName);
                    map.put("columnComment", rs.getString("COLUMN_COMMENT"));
                    map.put("columnType", normalized);
                    // 数值类型用精度、字符类型用长度，语义与 PG 侧的 character_maximum_length 对齐
                    map.put("columnLength", NUMERIC_TYPES.contains(normalized)
                            ? rs.getString("DATA_PRECISION") : rs.getString("DATA_LENGTH"));
                    map.put("columnScale", rs.getString("DATA_SCALE"));
                    map.put("columnDefault", rs.getString("DATA_DEFAULT"));
                    map.put("columnIsPk", pkColumns.contains(columnName));
                    map.put("columnIsNullable", "Y".equalsIgnoreCase(rs.getString("NULLABLE")));
                    map.put("extra", "");
                    list.add(map);
                }
            }
        }
        return list;
    }

    /**
     * 查询主键列集合：USER_TAB_COLUMNS 不带主键信息，需查 ALL_CONSTRAINTS + ALL_CONS_COLUMNS。
     */
    private Set<String> listPrimaryKeys(Connection conn, String tableName) throws SQLException {
        Set<String> pk = new HashSet<>();
        String sql = "SELECT cc.COLUMN_NAME FROM ALL_CONSTRAINTS ac "
                + "JOIN ALL_CONS_COLUMNS cc ON ac.OWNER = cc.OWNER AND ac.CONSTRAINT_NAME = cc.CONSTRAINT_NAME "
                + "WHERE ac.CONSTRAINT_TYPE = 'P' AND ac.OWNER = " + CURRENT_SCHEMA
                + " AND ac.TABLE_NAME = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, upper(tableName));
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
            throw new BusinessException(400, "表名仅允许字母、数字、下划线，且必须以字母或下划线开头（最长 64 位）");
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
            comments.add("COMMENT ON COLUMN " + upper(tableName) + "." + upper(column.getColumnName())
                    + " IS '" + escape(comment == null || comment.isBlank() ? column.getColumnName() : comment) + "'");
        }
        definitions.add("PRIMARY KEY (" + upperAll(pkColumns) + ")");

        List<String> sqls = new ArrayList<>();
        StringBuilder ddl = new StringBuilder();
        ddl.append("CREATE TABLE IF NOT EXISTS ").append(upper(tableName)).append(" (\n  ")
                .append(String.join(",\n  ", definitions)).append("\n)");
        sqls.add(ddl.toString());

        String tableComment = table.getTableComment();
        if (tableComment != null && !tableComment.isBlank()) {
            sqls.add("COMMENT ON TABLE " + upper(tableName) + " IS '" + escape(tableComment) + "'");
        }
        sqls.addAll(comments);
        return sqls;
    }

    private String definition(GenTableColumn column, boolean pk, boolean identity) {
        // 建表时的类型来自字段配置（已是 MySQL 风格白名单值），不能走元数据归一化
        String type = column.getColumnType() == null ? "" : column.getColumnType().trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_TYPES.contains(type)) {
            throw new BusinessException(400, "字段类型「" + column.getColumnType() + "」不受支持，请从下拉框中选择");
        }
        StringBuilder sb = new StringBuilder();
        sb.append(upper(column.getColumnName())).append(' ').append(dmTypeExpr(type, column));
        // 达梦/Oracle 风格不下发 " NULL" 关键字：可空列省略即可，避免部分版本不认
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

    /**
     * 归一化类型 --> 达梦类型表达式（含长度/精度）。
     */
    private String dmTypeExpr(String type, GenTableColumn column) {
        if (SCALE_TYPES.contains(type)) {
            Integer length = column.getColumnLength();
            Integer scale = column.getColumnScale();
            if (length != null && length > 0) {
                StringBuilder sb = new StringBuilder("NUMBER(").append(Math.min(length, MAX_NUMERIC_PRECISION));
                if (scale != null && scale > 0) {
                    sb.append(',').append(Math.min(scale, MAX_SCALE));
                }
                return sb.append(')').toString();
            }
            return "NUMBER";
        }
        if (LENGTH_TYPES.contains(type)) {
            Integer length = column.getColumnLength();
            if (length == null || length <= 0) {
                throw new BusinessException(400, "字段「" + column.getColumnName() + "」类型为 " + type
                        + "，必须填写字段长度");
            }
            return "VARCHAR2(" + Math.min(length, MAX_LENGTH) + ")";
        }
        return dmTypeExpr(type);
    }

    private String dmTypeExpr(String type) {
        return switch (type) {
            case "tinyint", "smallint", "mediumint", "int", "integer", "year" -> "INT";
            case "bigint" -> "BIGINT";
            case "decimal", "numeric" -> "NUMBER";
            case "float" -> "FLOAT";
            case "double" -> "DOUBLE";
            case "tinytext", "text", "mediumtext", "longtext", "json" -> "CLOB";
            case "binary", "varbinary", "blob", "mediumblob", "longblob" -> "BLOB";
            case "datetime", "timestamp" -> "TIMESTAMP";
            case "date" -> "DATE";
            case "time" -> "TIME";
            case "bit", "bool", "boolean" -> "NUMBER(1)";
            case "char", "varchar" -> "VARCHAR2";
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
        return "'" + escape(value) + "'";
    }

    private String upper(String identifier) {
        return identifier == null ? null : identifier.toUpperCase(Locale.ROOT);
    }

    private String upperAll(List<String> identifiers) {
        List<String> upper = new ArrayList<>();
        for (String identifier : identifiers) {
            upper.add(upper(identifier));
        }
        return String.join(", ", upper);
    }

    private String lower(String value) {
        return value == null ? null : value.toLowerCase(Locale.ROOT);
    }

    /** 达梦/标准 SQL 字符串字面量只转义单引号（不做 MySQL 反斜杠转义） */
    private String escape(String value) {
        return value.replace("'", "''");
    }

    /**
     * 达梦类型名 --> 内部归一化类型名（MySQL 风格，参考 PostgresDialect.normalizeMetaType）。
     */
    static String normalizeMetaType(String dmType) {
        if (dmType == null) {
            return "varchar";
        }
        String type = dmType.trim().toLowerCase(Locale.ROOT);
        int paren = type.indexOf('(');
        if (paren > 0) {
            type = type.substring(0, paren).trim();
        }
        return switch (type) {
            case "varchar2", "varchar", "nvarchar2", "nvarchar", "character varying" -> "varchar";
            case "char", "nchar", "character", "bpchar" -> "char";
            case "number", "numeric", "decimal", "dec", "money" -> "decimal";
            case "tinyint", "smallint", "mediumint", "int", "integer", "pls_integer", "binary_integer",
                 "year" -> "int";
            case "bigint" -> "bigint";
            case "float", "binary_float", "real" -> "float";
            case "double", "double precision", "binary_double" -> "double";
            case "timestamp", "timestamp with time zone", "timestamp with local time zone" -> "timestamp";
            case "datetime" -> "datetime";
            case "date" -> "date";
            case "time", "time with time zone" -> "time";
            case "clob", "nclob", "text", "tinytext", "mediumtext", "longtext" -> "text";
            case "json" -> "json";
            case "blob", "raw", "long raw", "binary", "varbinary", "image",
                 "tinyblob", "mediumblob", "longblob" -> "blob";
            case "bit", "bool", "boolean" -> "boolean";
            default -> "varchar";
        };
    }

    /**
     * sb3 的实体布尔字段是 Integer（1/0），sb4 是 Boolean，这里统一兼容。
     */
    private boolean isTrue(Object value) {
        if (value instanceof Boolean b) {
            return b;
        }
        if (value instanceof Number n) {
            return n.intValue() == 1;
        }
        return false;
    }
}
