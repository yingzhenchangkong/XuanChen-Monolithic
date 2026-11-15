package com.xuanchen.common.db;

import com.baomidou.mybatisplus.annotation.DbType;

import java.util.List;

/**
 * 运行期 SQL 方言：只封装「无法用标准 SQL 表达」的差异。
 * <p>
 * 注意与 generator 模块的 {@code DatabaseDialect} 分工：
 * 后者负责元数据查询与建表 DDL（方法签名依赖 GenTable/GenTableColumn，不能上提到 common）；
 * 本接口负责业务运行期的函数、引号、分页、upsert。两者通过 {@link DbVendor} 对齐。
 * <p>
 * 约定：能用标准 SQL 写的一律写标准 SQL（COALESCE / CASE WHEN / CAST / CURRENT_TIMESTAMP），
 * 本接口只用于确实没有标准等价物的场景。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
public interface DbDialect {

    DbVendor vendor();

    /** MyBatis-Plus 分页方言；返回 null 表示交给 MP 按 JDBC URL 自动识别 */
    DbType mpDbType();

    /** Druid 连接探活 SQL */
    String validationQuery();

    /** 必须加引号时（DDL / 动态 SQL 拼接）的标识符引号 */
    String quote(String identifier);

    /** 日期/时间表达式格式化成 yyyy-MM-dd 字符串 */
    String dateToStr(String columnExpr);

    /** 分组内字符串聚合；orderByExpr 为空时不排序 */
    String stringAgg(String columnExpr, String separator, String orderByExpr);

    /** 拼在 SQL 末尾的分页子句 */
    String pageSuffix(long offset, long size);

    /** 按唯一键 upsert；占位符顺序恒为 columns 顺序，只绑定一次 */
    UpsertPlan upsert(String table, List<String> columns, List<String> keyColumns);

    /** 代码生成器 / 外部数据源使用的 JDBC URL 模板 */
    String buildUrl(String host, String port, String dbName);
}
