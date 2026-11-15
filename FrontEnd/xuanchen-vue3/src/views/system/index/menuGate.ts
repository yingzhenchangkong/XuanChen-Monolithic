import { useMenuStore } from '@/stores/modules/menu';
import type { MenuRecord } from '@/types/api';

/**
 * 菜单可见性判断（工作台面板按角色显隐用）
 *
 * 依据后端按角色返回的菜单树（menuStore），不硬编码角色名：
 * 角色勾了对应模块的菜单，面板才显示。
 * 需在 computed / 模板中调用以保持对菜单加载的响应性。
 */
export const useMenuGate = () => {
  const menuStore = useMenuStore();

  const matchTree = (menus: MenuRecord[], menuPath: string): boolean => {
    for (const menu of menus) {
      if (menu.path && (menu.path === menuPath || menu.path.startsWith(`${menuPath}/`))) {
        return true;
      }
      if (menu.children?.length && matchTree(menu.children, menuPath)) {
        return true;
      }
    }
    return false;
  };

  /** 菜单树中是否存在 path 为 menuPath 或其子路径的节点（如 '/filecenter' 命中 '/filecenter/my'） */
  const hasMenuPath = (menuPath: string): boolean => matchTree(menuStore.getMenuList() ?? [], menuPath);

  return { hasMenuPath };
};
