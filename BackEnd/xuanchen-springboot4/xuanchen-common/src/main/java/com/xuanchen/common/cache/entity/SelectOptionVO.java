package com.xuanchen.common.cache.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 通用下拉选项缓存 DTO（部门 / 岗位 / 人员等）。
 *
 * <p>业务实体普遍含 LocalDateTime 与审计字段，直接序列化会在 sb3(Jackson2) / sb4(Jackson3)
 * 之间产生差异，因此下拉数据统一裁剪成本对象，读取时再还原成业务实体返回，前端契约不变。
 *
 * @author XuanChen
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SelectOptionVO implements Serializable {
    private String id;
    private String code;
    private String name;
    private Integer orderNo;
    private Integer status;
}
