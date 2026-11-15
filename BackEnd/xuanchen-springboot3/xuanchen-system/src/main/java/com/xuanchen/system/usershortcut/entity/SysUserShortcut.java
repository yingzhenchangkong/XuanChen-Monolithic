package com.xuanchen.system.usershortcut.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 实体类 --> 用户自定义快捷菜单
 *
 * <p>user_name 存 sys_account.user_name（与 sys_todo/sys_notice_status 语义一致）；
 * menu_id 关联 sys_menu.id。无记录的用户回退为自动生成入口。</p>
 *
 * @author XuanChen
 * @date 2026-11-09
 */
@Data
@TableName("sys_user_shortcut")
public class SysUserShortcut implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private String id;

    /**
     * 所属用户（sys_account.user_name）
     */
    private String userName;

    /**
     * 菜单 id（sys_menu.id）
     */
    private String menuId;

    /**
     * 排序号（展示顺序）
     */
    private Integer sortNo;

    /**
     * 创建人（MybatisInterceptor 自动填充）
     */
    private String createBy;

    /**
     * 创建时间（MybatisInterceptor 自动填充）
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    /**
     * 更新人（MybatisInterceptor 自动填充）
     */
    private String updateBy;

    /**
     * 更新时间（MybatisInterceptor 自动填充）
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;
}
