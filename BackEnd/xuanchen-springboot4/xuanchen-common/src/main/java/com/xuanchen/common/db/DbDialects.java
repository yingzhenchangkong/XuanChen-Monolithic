package com.xuanchen.common.db;

import com.xuanchen.common.exception.BusinessException;

import java.util.List;
import java.util.Map;

/**
 * 运行期方言注册表。
 * <p>
 * 「已打包驱动 ∩ 已实现方言」的交集由 {@link DbVendorProvider#supportedVendorKeys()} 暴露，
 * 前端下拉、sys_datasource 校验与代码生成器共用同一份能力清单，避免「能选不能连」。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
public final class DbDialects {

    private static final Map<DbVendor, DbDialect> DIALECTS = Map.of(
            DbVendor.MYSQL, new MySqlDbDialect(),
            DbVendor.MARIADB, new MySqlDbDialect(),
            DbVendor.POSTGRESQL, new PostgreSqlDbDialect(),
            DbVendor.DM, new DmDbDialect()
    );

    private DbDialects() {
    }

    public static DbDialect of(DbVendor vendor) {
        DbDialect dialect = vendor == null ? null : DIALECTS.get(vendor);
        if (dialect == null) {
            throw new BusinessException(400, "暂不支持的数据库类型：" + (vendor == null ? "null" : vendor.key())
                    + "（当前支持 mysql / mariadb / postgresql / dm）");
        }
        return dialect;
    }

    /** 是否已有可用运行期方言 */
    public static boolean supports(DbVendor vendor) {
        return vendor != null && DIALECTS.containsKey(vendor);
    }

    /** 当前已实现的厂商 key（用于数据源能力表） */
    public static List<String> supportedKeys() {
        return List.of("mysql", "mariadb", "postgresql", "dm");
    }
}
