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
 * Oracle 历史 LIMIT 子句改写拦截器。
 * <p>
 * 项目里有约 30 处历史 SQL 直接拼 {@code LIMIT n}（注解 SQL 与
 * {@code .last("LIMIT ...")}），Oracle 不支持 LIMIT。本拦截器只在主库 vendor=oracle 时启用：
 * <ul>
 *     <li>12c+：末尾 {@code LIMIT n} → {@code FETCH FIRST n ROWS ONLY}；
 *     {@code LIMIT o,n} → {@code OFFSET o ROWS FETCH NEXT n ROWS ONLY}（数字字面量或 ? 占位符均可）；</li>
 *     <li>11g：无 OFFSET/FETCH，用 ROWNUM 子查询包裹；
 *     {@code LIMIT n}（含 ? 占位符）→ {@code SELECT * FROM (head) WHERE ROWNUM &lt;= n}；
 *     {@code LIMIT o,n} 仅在两个值都是数字字面量时可改写（11g 需要重复绑定 offset，占位符形式无法安全改写，
 *     此时保持原样并由 SQL 层暴露语法错误，提示改用 MyBatis-Plus Page 分页）。</li>
 * </ul>
 * 只处理末尾 LIMIT，且检测不到已有 OFFSET/FETCH / ROWNUM / FETCH FIRST 时不叠加——
 * MyBatis-Plus 分页插件生成的分页 SQL 不会被二次改写。占位符 {@code ?} 的位置与绑定顺序保持不变。
 *
 * @author XuanChen
 * @date 2026-11-17
 */
public class OracleLimitInterceptor implements InnerInterceptor {

    /** 末尾 LIMIT n 或 LIMIT offset,n；参数既可能是字面量也可能是 MyBatis 的 ? */
    private static final Pattern LIMIT_TAIL = Pattern.compile(
            "(?is)^(.*?)\\s+limit\\s+(\\d+|\\?)\\s*(?:,\\s*(\\d+|\\?)\\s*)?$");
    private static final Pattern HAS_OFFSET = Pattern.compile(
            "(?i)\\boffset\\b[\\s\\S]*\\brows?\\b|\\bfetch\\s+(first|next)\\b|\\brownum\\b");

    private final boolean enabled;
    private final boolean v12c;

    public OracleLimitInterceptor(DbVendorProvider provider) {
        this.enabled = provider.vendor() == DbVendor.ORACLE;
        this.v12c = !(provider.compatMode() != null && provider.compatMode().startsWith("11"));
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
        String head = matcher.group(1).stripTrailing();
        if (HAS_OFFSET.matcher(head).find()) {
            // 已有 MP 分页插件生成的 ROWNUM/OFFSET/FETCH，不再叠加
            return;
        }
        String first = matcher.group(2);
        String second = matcher.group(3);

        String rewritten;
        if (v12c) {
            rewritten = head + (second == null
                    ? " FETCH FIRST " + first + " ROWS ONLY"
                    : " OFFSET " + first + " ROWS FETCH NEXT " + second + " ROWS ONLY");
        } else {
            if (second == null) {
                rewritten = "SELECT * FROM (" + head + ") WHERE ROWNUM <= " + first;
            } else {
                // 11g 的 offset,n 需要重复绑定 offset；仅数字字面量可安全改写
                if (!first.matches("\\d+") || !second.matches("\\d+")) {
                    return;
                }
                long offset = Long.parseLong(first);
                long size = Long.parseLong(second);
                rewritten = "SELECT * FROM (SELECT x.*, ROWNUM rn__ FROM (" + head + ") x) "
                        + "WHERE rn__ > " + offset + " AND rn__ <= " + (offset + size);
            }
        }

        MetaObject meta = SystemMetaObject.forObject(boundSql);
        meta.setValue("sql", rewritten);
    }
}
