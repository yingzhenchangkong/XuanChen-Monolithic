package com.xuanchen.common.db;

import com.baomidou.mybatisplus.extension.plugins.inner.InnerInterceptor;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.reflection.SystemMetaObject;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;

import java.sql.SQLException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * SQL Server 分页子句改写拦截器。
 * <p>
 * 项目里有约 30 处历史 SQL 直接拼 {@code LIMIT n} / {@code LIMIT offset,n}（注解 SQL 与
 * {@code .last("LIMIT ...")}），SQL Server 不支持 LIMIT。本拦截器只在主库 vendor=sqlserver 时
 * 启用，把末尾的 LIMIT 改写成 {@code OFFSET n ROWS FETCH NEXT m ROWS ONLY}；若原 SQL 没有
 * ORDER BY，补一个中性的 {@code ORDER BY (SELECT NULL)}（SQL Server 的 OFFSET/FETCH 强制要求排序）。
 * <p>
 * 只处理末尾 LIMIT，且仅在检测不到已有 OFFSET 时改写——MP 的 PaginationInnerInterceptor
 * 生成的分页 SQL 不会被二次改写。参数占位符 {@code ?} 的位置保持不变，绑定顺序不受影响。
 *
 * @author XuanChen
 * @date 2026-11-17
 */
public class SqlServerLimitInterceptor implements InnerInterceptor {

    /** 末尾 LIMIT n 或 LIMIT offset,n；参数既可能是字面量也可能是 MyBatis 的 ? */
    private static final Pattern LIMIT_TAIL = Pattern.compile(
            "(?is)^(.*?)\\s+limit\\s+(\\d+|\\?)\\s*(?:,\\s*(\\d+|\\?)\\s*)?$");
    private static final Pattern HAS_ORDER_BY = Pattern.compile("(?i)\\border\\s+by\\b");
    private static final Pattern HAS_OFFSET = Pattern.compile("(?i)\\boffset\\b[\\s\\S]*\\brows?\\b");

    private final boolean enabled;

    public SqlServerLimitInterceptor(DbVendorProvider provider) {
        this.enabled = provider.vendor() == DbVendor.SQLSERVER;
    }

    @Override
    public void beforeQuery(Executor executor, MappedStatement ms, Object parameter, RowBounds rowBounds,
                            ResultHandler resultHandler, BoundSql boundSql) throws SQLException {
        if (!enabled) {
            return;
        }
        String sql = boundSql.getSql();
        Matcher matcher = LIMIT_TAIL.matcher(sql);
        if (!matcher.matches()) {
            return;
        }
        String head = matcher.group(1);
        if (HAS_OFFSET.matcher(head).find()) {
            // 已有 MP 分页插件生成的 OFFSET/FETCH，不再叠加
            return;
        }
        String first = matcher.group(2);
        String second = matcher.group(3);
        String offset = second == null ? "0" : first;
        String size = second == null ? first : second;
        StringBuilder rewritten = new StringBuilder(head);
        if (!HAS_ORDER_BY.matcher(head).find()) {
            rewritten.append(" ORDER BY (SELECT NULL)");
        }
        rewritten.append(" OFFSET ").append(offset)
                .append(" ROWS FETCH NEXT ").append(size).append(" ROWS ONLY");

        MetaObject meta = SystemMetaObject.forObject(boundSql);
        meta.setValue("sql", rewritten.toString());
    }
}
