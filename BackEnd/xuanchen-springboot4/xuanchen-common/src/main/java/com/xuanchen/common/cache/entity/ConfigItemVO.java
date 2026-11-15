package com.xuanchen.common.cache.entity;

import lombok.Data;

import java.io.Serializable;

/**
 * 系统参数缓存 DTO。
 *
 * <p>刻意不含 createTime / updateTime：sb3 是 Jackson 2、sb4 是 Jackson 3，
 * LocalDateTime 的默认反序列化行为在两端不一致。缓存只保留读路径真正需要的字段。
 *
 * @author XuanChen
 */
@Data
public class ConfigItemVO implements Serializable {
    private String id;
    private String configName;
    private String configDescription;
    private String configKey;
    private String configValue;
    private String configType;
    private Integer orderNo;
    /** 1 启用 / 0 停用 */
    private Integer status;
    /** 0 正常 / 1 已删除 */
    private Integer delFlag;

    public boolean isEffective() {
        return (status == null || status == 1) && (delFlag == null || delFlag == 0);
    }
}
