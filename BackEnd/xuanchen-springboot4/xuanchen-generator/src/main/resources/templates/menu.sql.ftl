-- =====================================================================
-- 菜单权限 SQL --> ${tableComment}
-- 使用说明：
--   1. 菜单的 parent_id 取自「表配置 - 上级菜单ID」，为 '0' 时表示挂到根菜单；
--   2. 图标 / 排序码可按需调整；
--   3. 执行后请在"菜单管理"中确认层级，并给相关角色分配按钮权限；
--   4. 纯 INSERT 脚本：不含会话变量、数据库生成的 ID 或当前时间函数，
--      ID 与时间由生成器预置为字符串字面量，MySQL / PostgreSQL / 达梦均可直接执行（表名、列名小写裸写）。
-- 生成时间：${now}
-- =====================================================================

-- 菜单（C 类型）
INSERT INTO sys_menu (id, parent_id, path, name, component, perms, title, icon, menu_type, is_leaf, order_no, status, del_flag, create_by, create_time)
VALUES ('${menuId}', '${parentMenuId}', '/${vueDir}', '${entityPath}', '${vueDir}/Index', '${permsBase}:list', '${tableComment?replace("'", "''")}', 'AppstoreOutlined', 'C', 1, 99, 1, 0, 'admin', '${now}');

-- 按钮权限（F 类型）
INSERT INTO sys_menu (id, parent_id, path, name, component, perms, title, icon, menu_type, is_leaf, order_no, status, del_flag, create_by, create_time)
VALUES ('${btnAddId}', '${menuId}', NULL, NULL, NULL, '${permsBase}:add', '添加', NULL, 'F', 1, 1, 1, 0, 'admin', '${now}');

INSERT INTO sys_menu (id, parent_id, path, name, component, perms, title, icon, menu_type, is_leaf, order_no, status, del_flag, create_by, create_time)
VALUES ('${btnEditId}', '${menuId}', NULL, NULL, NULL, '${permsBase}:edit', '编辑', NULL, 'F', 1, 2, 1, 0, 'admin', '${now}');

INSERT INTO sys_menu (id, parent_id, path, name, component, perms, title, icon, menu_type, is_leaf, order_no, status, del_flag, create_by, create_time)
VALUES ('${btnDeleteId}', '${menuId}', NULL, NULL, NULL, '${permsBase}:delete', '删除', NULL, 'F', 1, 3, 1, 0, 'admin', '${now}');

INSERT INTO sys_menu (id, parent_id, path, name, component, perms, title, icon, menu_type, is_leaf, order_no, status, del_flag, create_by, create_time)
VALUES ('${btnDeleteBatchId}', '${menuId}', NULL, NULL, NULL, '${permsBase}:deleteBatch', '批量删除', NULL, 'F', 1, 4, 1, 0, 'admin', '${now}');

INSERT INTO sys_menu (id, parent_id, path, name, component, perms, title, icon, menu_type, is_leaf, order_no, status, del_flag, create_by, create_time)
VALUES ('${btnExportId}', '${menuId}', NULL, NULL, NULL, '${permsBase}:exportExcel', '导出', NULL, 'F', 1, 5, 1, 0, 'admin', '${now}');

INSERT INTO sys_menu (id, parent_id, path, name, component, perms, title, icon, menu_type, is_leaf, order_no, status, del_flag, create_by, create_time)
VALUES ('${btnImportId}', '${menuId}', NULL, NULL, NULL, '${permsBase}:importExcel', '导入', NULL, 'F', 1, 6, 1, 0, 'admin', '${now}');
