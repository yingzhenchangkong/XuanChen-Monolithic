package com.xuanchen.common.db;

import com.xuanchen.common.exception.BusinessException;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 运行期方言注册表。
 * <p>
 * 「已打包驱动 ∩ 已实现方言」的交集由 {@link DbVendorProvider#supportedVendorKeys()} 暴露，
 * 前端下拉、sys_datasource 校验与代码生成器共用同一份能力清单，避免「能选不能连」。
 * <p>
 * Oracle / Kingbase 支持兼容模式：{@link #of(DbVendor, String)} 按 mode 构造对应实例，
 * 无 mode 的调用方（如外部数据源 upsert）走默认模式（Oracle 12c / Kingbase Oracle 兼容）。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
public final class DbDialects {

    private static final Map<DbVendor, DbDialect> DIALECTS = Map.of(
            DbVendor.MYSQL, new MySqlDbDialect(),
            DbVendor.MARIADB, new MySqlDbDialect(),
            DbVendor.POSTGRESQL, new PostgreSqlDbDialect(),
            DbVendor.DM, new DmDbDialect(),
            DbVendor.SQLSERVER, new SqlServerDbDialect(),
            DbVendor.H2, new H2DbDialect()
    );

    private DbDialects() {
    }

    public static DbDialect of(DbVendor vendor) {
        return of(vendor, null);
    }

    /**
     * 按厂商 + 兼容模式取方言。
     *
     * @param vendor 厂商
     * @param mode   Oracle: 11g/12c；Kingbase: oracle/pg；其它厂商忽略
     */
    public static DbDialect of(DbVendor vendor, String mode) {
        if (vendor == DbVendor.ORACLE) {
            return new OracleDbDialect(mode == null || mode.isBlank() ? "12c" : mode);
        }
        if (vendor == DbVendor.KINGBASE) {
            return new KingbaseDbDialect(mode == null || mode.isBlank() ? "oracle" : mode);
        }
        DbDialect dialect = vendor == null ? null : DIALECTS.get(vendor);
        if (dialect == null) {
            throw new BusinessException(400, "暂不支持的数据库类型：" + (vendor == null ? "null" : vendor.key())
                    + "（当前支持 mysql / mariadb / postgresql / dm / sqlserver / oracle / kingbase / h2）");
        }
        return dialect;
    }

    /** 是否已有可用运行期方言 */
    public static boolean supports(DbVendor vendor) {
        return vendor != null && (DIALECTS.containsKey(vendor)
                || vendor == DbVendor.ORACLE || vendor == DbVendor.KINGBASE);
    }

    /** 当前已实现的厂商 key（用于数据源能力表） */
    public static List<String> supportedKeys() {
        return List.of("mysql", "mariadb", "postgresql", "dm", "sqlserver", "oracle", "kingbase", "h2");
    }

    /** 归一化兼容模式配置：oracle 支持 11g/12c，kingbase 支持 oracle/pg */
    public static String normalizeMode(DbVendor vendor, String raw) {
        if (vendor == null || raw == null || raw.isBlank()) {
            return null;
        }
        String value = raw.trim().toLowerCase(Locale.ROOT);
        if (vendor == DbVendor.ORACLE) {
            return value.startsWith("11") ? "11g" : "12c";
        }
        if (vendor == DbVendor.KINGBASE) {
            return value.startsWith("pg") ? "pg" : "oracle";
        }
        return null;
    }
}
