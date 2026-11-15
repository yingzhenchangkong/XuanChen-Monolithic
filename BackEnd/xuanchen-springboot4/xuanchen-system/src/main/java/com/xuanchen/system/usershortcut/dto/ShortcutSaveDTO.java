package com.xuanchen.system.usershortcut.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * DTO-->保存用户快捷菜单入参
 *
 * @author XuanChen
 * @date 2026-11-09
 */
@Data
public class ShortcutSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 菜单 id 列表（按展示顺序；空列表 = 恢复默认）
     */
    private List<String> menuIds;
}
