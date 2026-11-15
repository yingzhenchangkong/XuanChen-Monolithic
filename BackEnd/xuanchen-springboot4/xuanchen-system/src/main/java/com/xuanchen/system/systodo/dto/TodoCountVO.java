package com.xuanchen.system.systodo.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * VO-->我的待办计数（顶栏铃铛用）
 *
 * <p>逾期口径统一为：status=0 且 due_date 非空且早于当前时间；与列表页 overdue 派生字段一致。</p>
 *
 * @author XuanChen
 * @date 2026-11-10
 */
@Data
public class TodoCountVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 未完成总数（status=0）
     */
    private Integer pending;

    /**
     * 其中已逾期的数量
     */
    private Integer overdue;
}
