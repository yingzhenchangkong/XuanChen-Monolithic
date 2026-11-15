package com.xuanchen.common.db;

/**
 * upsert 生成结果：SQL 中的 ? 占位符按 columns 顺序绑定一次。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
public final class UpsertPlan {

    private final String sql;
    private final int bindGroups;

    public UpsertPlan(String sql, int bindGroups) {
        this.sql = sql;
        this.bindGroups = bindGroups;
    }

    public String sql() {
        return sql;
    }

    /** 值列表需要重复绑定的次数，当前所有方言均为 1 */
    public int bindGroups() {
        return bindGroups;
    }
}
