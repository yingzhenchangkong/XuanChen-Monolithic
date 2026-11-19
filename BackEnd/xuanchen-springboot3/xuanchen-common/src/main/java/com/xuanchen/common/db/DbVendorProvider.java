package com.xuanchen.common.db;

import com.baomidou.mybatisplus.annotation.DbType;
import com.xuanchen.common.exception.BusinessException;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 主库方言上下文：全应用只解析一次厂商，分页插件、DatabaseIdProvider、
 * Druid 探活、动态 SQL 守卫、代码生成器共用同一结果。
 * <p>
 * 优先级：xuanchen.db.vendor（显式配置，可审计） &gt; spring.datasource.url 推断 &gt; mysql。
 * 不建立数据库连接，避免把数据库可用性变成启动前置条件。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
@Component
public class DbVendorProvider {

    private static final Logger log = LoggerFactory.getLogger(DbVendorProvider.class);

    private final DbVendor vendor;
    private final DbDialect dialect;
    private final String compatMode;
    private final String jdbcUrl;
    private final String driverClassName;
    private final boolean strict;
    private final boolean autoDetectPagination;

    public DbVendorProvider(Environment env) {
        this.jdbcUrl = env.getProperty("spring.datasource.url", "");
        this.driverClassName = env.getProperty("spring.datasource.driver-class-name", "");
        this.strict = Boolean.parseBoolean(env.getProperty("xuanchen.db.strict", "false"));
        this.autoDetectPagination = Boolean.parseBoolean(
                env.getProperty("xuanchen.db.auto-detect-pagination", "true"));

        DbVendor configured = DbVendor.of(env.getProperty("xuanchen.db.vendor", ""));
        DbVendor fromUrl = DbVendor.fromJdbcUrl(jdbcUrl);
        DbVendor resolved = configured != null ? configured : (fromUrl != null ? fromUrl : DbVendor.MYSQL);
        if (!DbDialects.supports(resolved)) {
            throw new BusinessException(400, "主库数据库类型未实现运行期方言：" + resolved.key()
                    + "（当前支持 mysql / mariadb / postgresql / dm / sqlserver / oracle / kingbase / h2）");
        }
        this.vendor = resolved;
        // 兼容模式：Oracle 11g/12c、Kingbase oracle/pg；由 application-db-{vendor}.yml 提供默认值
        String rawMode = env.getProperty(resolved == DbVendor.ORACLE ? "xuanchen.db.oracle.mode"
                : resolved == DbVendor.KINGBASE ? "xuanchen.db.kingbase.mode" : "", "");
        this.compatMode = DbDialects.normalizeMode(resolved, rawMode);
        this.dialect = DbDialects.of(resolved, compatMode);
    }

    @PostConstruct
    public void validate() {
        DbVendor fromUrl = DbVendor.fromJdbcUrl(jdbcUrl);
        boolean mismatch = fromUrl != null && fromUrl != vendor
                && !(fromUrl.mysqlLike() && vendor.mysqlLike());
        String message = "主库方言 vendor=" + vendor.key()
                + (compatMode == null ? "" : ", mode=" + compatMode)
                + ", url=" + jdbcUrl + ", driver=" + driverClassName
                + (fromUrl == null ? ", URL 未能识别厂商" : ", URL 推断=" + fromUrl.key());
        if (mismatch) {
            if (strict) {
                throw new IllegalStateException("数据库方言配置与 JDBC URL 不一致：" + message
                        + "；请检查 xuanchen.db.vendor / SPRING_DATASOURCE_URL，或设 xuanchen.db.strict=false");
            }
            log.warn("数据库方言配置与 JDBC URL 不一致：{}（xuanchen.db.strict=true 可改为启动失败）", message);
        } else {
            log.info("主库方言已就绪：{}", message);
        }
    }

    public DbVendor vendor() {
        return vendor;
    }

    /** 兼容模式：oracle=11g/12c、kingbase=oracle/pg，其它为 null */
    public String compatMode() {
        return compatMode;
    }

    /**
     * Mapper XML 分支标识：Kingbase PG 模式单独给 kingbase_pg（走 STRING_AGG），
     * 其余厂商沿用 vendor.key()（Oracle 两模式共用 TO_CHAR/LISTAGG，落 otherwise 分支）。
     */
    public String databaseId() {
        if (vendor == DbVendor.KINGBASE && "pg".equals(compatMode)) {
            return "kingbase_pg";
        }
        return vendor.key();
    }

    public DbDialect dialect() {
        return dialect;
    }

    /** null 表示交给 MyBatis-Plus 按连接 URL 自动识别分页方言 */
    public DbType mpDbType() {
        return autoDetectPagination ? null : dialect.mpDbType();
    }

    public String validationQuery() {
        return dialect.validationQuery();
    }

    public String quote(String identifier) {
        return dialect.quote(identifier);
    }

    public String upsertSql(String table, List<String> columns, List<String> keyColumns) {
        return dialect.upsert(table, columns, keyColumns).sql();
    }

    /** 已打包驱动 ∩ 已实现方言，供 sys_datasource 能力表与前端下拉使用 */
    public List<String> supportedVendorKeys() {
        return DbDialects.supportedKeys();
    }
}
