package com.xuanchen.common.api.DictApi.entity;

import lombok.Data;

import java.io.Serializable;

/**
 * 字典主表缓存对象（common 层轻量 DTO）。
 * <p>
 * 与 {@link DictItemVO} 同理：不含审计时间字段，避免 Jackson 2/3 差异。
 *
 * @author XuanChen
 * @date 2026-11-12
 */
@Data
public class DictMetaVO implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    /** 字典编码 */
    private String dictCode;
    /** 字典名称 */
    private String dictName;
    /** 排序码 */
    private Integer orderNo;
    /** 状态（1启用，0停用） */
    private Integer status;
    /** 删除状态（0正常，1已删除） */
    private Integer delFlag;
}
