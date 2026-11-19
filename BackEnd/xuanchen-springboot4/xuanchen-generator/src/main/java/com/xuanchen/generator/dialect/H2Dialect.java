package com.xuanchen.generator.dialect;

import com.xuanchen.generator.gentable.entity.GenTable;
import com.xuanchen.generator.gentable.entity.GenTableColumn;
import com.xuanchen.generator.utils.TableDdlBuilder;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * H2 代码生成方言（配合 MODE=MySQL 使用）。
 * <p>
 * H2 的 INFORMATION_SCHEMA 列名与 MySQL 不同（REMARKS 而非 TABLE_COMMENT，
 * 主键需从 KEY_COLUMN_USAGE + TABLE_CONSTRAINTS 取），故元数据查询单独实现；
 * 建表 DDL 复用 MySQL 白名单构造器后去掉 InnoDB/CHARSET 与表级 COMMENT。
 *
 * @author XuanChen
 * @date 2026-11-18
 */
public class H2Dialect implements DatabaseDialect {

    @Override
    public String key() {
        return "h2";
    }

    @Override
    public String buildUrl(String host, String port, String dbName) {
        return "jdbc:h2:mem:" + dbName
                + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1";
    }

    @Override
    public List<Map<String, Object>> listTables(Connection conn, String dbName) throws SQLException {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT TABLE_NAME, REMARKS FROM INFORMATION_SCHEMA.TABLES "
                + "WHERE UPPER(TABLE_SCHEMA) = UPPER(?) AND TABLE_TYPE = 'BASE TABLE' ORDER BY TABLE_NAME";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dbName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> map = new HashMap<>();
                    map.put("tableName", rs.getString("TABLE_NAME"));
                    map.put("tableComment", nullToEmpty(rs.getString("REMARKS")));
                    list.add(map);
                }
            }
        }
        return list;
    }

    @Override
    public List<Map<String, Object>> listColumns(Connection conn, String dbName, String tableName) throws SQLException {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT C.COLUMN_NAME, C.REMARKS, C.DATA_TYPE, C.CHARACTER_MAXIMUM_LENGTH, "
                + "C.NUMERIC_SCALE, C.IS_NULLABLE, C.COLUMN_DEFAULT, "
                + "CASE WHEN K.COLUMN_NAME IS NULL THEN '' ELSE 'PRI' END AS COLUMN_KEY "
                + "FROM INFORMATION_SCHEMA.COLUMNS C "
                + "LEFT JOIN (SELECT KU.TABLE_SCHEMA, KU.TABLE_NAME, KU.COLUMN_NAME "
                + "  FROM INFORMATION_SCHEMA.KEY_COLUMN_USAGE KU "
                + "  JOIN INFORMATION_SCHEMA.TABLE_CONSTRAINTS TC "
                + "    ON TC.CONSTRAINT_SCHEMA = KU.CONSTRAINT_SCHEMA "
                + "   AND TC.CONSTRAINT_NAME = KU.CONSTRAINT_NAME "
                + "   AND TC.TABLE_NAME = KU.TABLE_NAME "
                + " WHERE TC.CONSTRAINT_TYPE = 'PRIMARY KEY') K "
                + "  ON K.TABLE_SCHEMA = C.TABLE_SCHEMA AND K.TABLE_NAME = C.TABLE_NAME "
                + " AND K.COLUMN_NAME = C.COLUMN_NAME "
                + "WHERE UPPER(C.TABLE_SCHEMA) = UPPER(?) AND UPPER(C.TABLE_NAME) = UPPER(?) "
                + "ORDER BY C.ORDINAL_POSITION";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dbName);
            ps.setString(2, tableName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> map = new HashMap<>();
                    map.put("columnName", rs.getString("COLUMN_NAME"));
                    map.put("columnComment", nullToEmpty(rs.getString("REMARKS")));
                    map.put("columnType", normalizeType(rs.getString("DATA_TYPE")));
                    map.put("columnLength", rs.getString("CHARACTER_MAXIMUM_LENGTH"));
                    map.put("columnScale", rs.getString("NUMERIC_SCALE"));
                    map.put("columnDefault", rs.getString("COLUMN_DEFAULT"));
                    map.put("columnIsPk", "PRI".equals(rs.getString("COLUMN_KEY")));
                    map.put("columnIsNullable", "YES".equalsIgnoreCase(rs.getString("IS_NULLABLE")));
                    map.put("extra", "");
                    list.add(map);
                }
            }
        }
        return list;
    }

    @Override
    public List<String> buildCreateTable(GenTable table, List<GenTableColumn> columns) {
        String ddl = TableDdlBuilder.build(table, columns)
                .replaceAll("(?i)\\s+ENGINE\\s*=\\s*\\w+\\s+DEFAULT\\s+CHARSET\\s*=\\s*\\w+", "")
                .replaceAll("(?i)\\s+COMMENT\\s*=\\s*'(?:[^']|'')*'\\s*$", "");
        return List.of(ddl);
    }

    /** H2 的 DATA_TYPE 归一成项目内部的 MySQL 风格类型名，保持上层 Java 类型映射不变 */
    private static String normalizeType(String dataType) {
        String type = dataType == null ? "" : dataType.trim().toUpperCase(Locale.ROOT);
        return switch (type) {
            case "CHARACTER VARYING", "VARCHAR", "VARCHAR2" -> "varchar";
            case "CHARACTER", "CHAR", "NCHAR" -> "char";
            case "CLOB", "NCLOB", "TEXT" -> "text";
            case "BLOB", "BINARY", "VARBINARY" -> "blob";
            case "BOOLEAN" -> "tinyint";
            case "INTEGER", "INT" -> "int";
            case "REAL", "FLOAT" -> "float";
            case "DOUBLE", "DOUBLE PRECISION" -> "double";
            case "TIMESTAMP", "TIMESTAMP WITHOUT TIME ZONE" -> "datetime";
            default -> type.toLowerCase(Locale.ROOT);
        };
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
