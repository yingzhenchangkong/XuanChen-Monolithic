package com.xuanchen.common.api.DictApi.entity;

import lombok.Data;

import java.io.Serializable;

/**
 * 字典项缓存对象（common 层轻量 DTO）。
 * <p>
 * 放在 common 而非 system，是因为 Excel 导出翻译、masterdata 人员导入等多个模块都要读字典，
 * 而它们只依赖 common，不能反向依赖 system 的 {@code SysDictItem} 实体。
 * <p>
 * 字段名与 {@code SysDictItem} 保持一致，使 {@code /system/dict/select} 的 JSON 契约不变；
 * 刻意不含 createTime/updateTime 等 LocalDateTime 字段——sb3 用 Jackson 2、sb4 用 Jackson 3，
 * 缓存值经 {@code JsonUtils} 读写时避免时间模块差异导致反序列化失败。
 *
 * @author XuanChen
 * @date 2026-11-12
 */
@Data
public class DictItemVO implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    /** 字典编码 */
    private String dictCode;
    /** 字典文本 */
    private String dictItemText;
    /** 字典值 */
    private String dictItemValue;
    /** 标签颜色（ant-design-vue 预设色名，供列表/详情的带色标签使用） */
    private String color;
    /** 排序码 */
    private Integer orderNo;
    /** 状态（1启用，0停用） */
    private Integer status;
    /** 删除状态（0正常，1已删除） */
    private Integer delFlag;
}
