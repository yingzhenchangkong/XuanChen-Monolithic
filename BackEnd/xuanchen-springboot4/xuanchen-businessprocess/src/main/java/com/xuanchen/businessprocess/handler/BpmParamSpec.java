package com.xuanchen.businessprocess.handler;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 节点处理器参数定义-->前端设计器据此生成参数输入框
 *
 * @author XuanChen
 * @date 2026-11-08
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BpmParamSpec implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 参数名（处理器内通过 ctx.param(name) 取值）
     */
    private String name;

    /**
     * 中文标签（设计器展示）
     */
    private String label;

    /**
     * 是否必填（设计器保存前校验）
     */
    private Boolean required;

    /**
     * 默认值（可空；支持 ${form.xxx} 变量写法）
     */
    private String defaultValue;

    public BpmParamSpec(String name, String label, Boolean required) {
        this.name = name;
        this.label = label;
        this.required = required;
    }
}
