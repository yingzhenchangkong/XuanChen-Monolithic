<template>
  <a-config-provider :locale="zhCN" :theme="rootTheme">
    <RouterView />
  </a-config-provider>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, watchEffect } from 'vue';
import { useRoute } from 'vue-router';
import { theme } from 'ant-design-vue';
import { useSettingsStore } from '@/stores';
import {
  AUTH_CSS_VARS,
  AUTH_THEME,
  getThemeByKey,
  isAuthRoute,
  isRouteDark,
  ROUTE_DARK_CSS_VARS,
  ROUTE_DARK_PRIMARY,
} from '@/themes';
import zhCN from 'ant-design-vue/es/locale/zh_CN';
import dayjs from 'dayjs';
import 'dayjs/locale/zh-cn';
dayjs.locale('zh-cn');

/**
 * 全站兜底：携带文件的拖拽一律阻止浏览器默认行为。
 * 不拦截时，用户误把图片/文件拖进窗口（尤其在各类编辑器画布里），
 * 整个标签页会被浏览器导航到该文件——应用 UI 全部消失，看起来像"页面变成了上传的那张图，
 * 没有退出/保存按钮"，只能靠浏览器后退找回。只 preventDefault，不阻断传播，
 * 各页面自己的 drop 处理（如流程图编辑器的拖图入画布）不受影响。
 */
const preventFileNavigation = (e: DragEvent) => {
  if (Array.from(e.dataTransfer?.types ?? []).includes('Files')) {
    e.preventDefault();
  }
};

onMounted(() => {
  window.addEventListener('dragover', preventFileNavigation);
  window.addEventListener('drop', preventFileNavigation);
});

onBeforeUnmount(() => {
  window.removeEventListener('dragover', preventFileNavigation);
  window.removeEventListener('drop', preventFileNavigation);
});

/**
 * 全站唯一的主题 Provider，按路由动态切换算法（官方支持的动态主题模式）。
 * 🔴 不要在业务页面里再嵌套带不同 algorithm 的 ConfigProvider：
 * antd-vue 4.x 局部主题 Provider 卸载后会污染全局主题上下文，
 * 导致之后挂载的页面整套按暗色 token 渲染（大屏设计器返回列表页变黑的根因）。
 * 认证页此前的 4 处嵌套 Provider 已统一收敛到这里按路由切换。
 * 路由规则、认证页主题配置均集中在 @/themes，单一事实源。
 */

// setup 里会声明局部变量 theme（当前主题对象），为避免遮蔽 antd 的 theme 模块，
// 暗色算法在此提前取出
const rootDarkAlgorithm = theme.darkAlgorithm;

const route = useRoute();
const settingsStore = useSettingsStore();
/**
 * 主题合并规则（优先级从高到低）：
 * 1) 大屏设计器/查看器：路由强制暗色（科技蓝），与用户所选主题无关；
 * 2) 认证页：固定水墨亮色（defaultAlgorithm + 墨 token），防止墨夜算法穿透登录框；
 * 3) 其余路由按 settings store 中用户所选主题（账号维度持久化，见 stores/settings.ts）；
 * 4) Provider 全站唯一，业务页面禁止再嵌套不同 algorithm 的 ConfigProvider。
 */
const rootTheme = computed(() => {
  const path = route.path;
  // 大屏路由优先
  if (isRouteDark(path)) {
    return { algorithm: rootDarkAlgorithm, token: { colorPrimary: ROUTE_DARK_PRIMARY, borderRadius: 4 } };
  }
  // 认证页固定水墨亮色
  if (isAuthRoute(path)) {
    return AUTH_THEME;
  }
  const current = getThemeByKey(settingsStore.themeKey);
  if (current.dark) {
    return { algorithm: rootDarkAlgorithm, token: { ...current.token } };
  }
  return { token: { ...current.token } };
});

/**
 * 把当前主题的 --xc-* CSS 变量写到 :root（业务/编辑器壳子的 scoped 样式引用）。
 * 用 watchEffect 而非 computed 副作用；路由强制暗色时同样要覆盖变量。
 * 注意：不能用 antd 的 theme.cssVar——antd-vue 4.2.6 不支持该配置（静默忽略）。
 * 🔴 切换前先移除上一轮变量：各主题变量集合不要求完全一致，
 * 否则从带侧栏变量的主题切回未定义某变量的主题会残留旧值。
 * data-xc-theme 供顶栏/侧栏 CSS 限定作用域（选择器不限主题 key）：
 * 8 主题均定义了全套 header/sider 变量（classic 为 antd 默认值兜底），route-dark 用墨夜侧栏组。
 */
let appliedThemeVars: string[] = [];

watchEffect(() => {
  const path = route.path;
  const userTheme = getThemeByKey(settingsStore.themeKey);
  const darkRoute = isRouteDark(path);
  const authRoute = isAuthRoute(path);
  const vars = darkRoute ? ROUTE_DARK_CSS_VARS : authRoute ? AUTH_CSS_VARS : userTheme.cssVars;
  const style = document.documentElement.style;
  for (const key of appliedThemeVars) style.removeProperty(key);
  for (const [key, value] of Object.entries(vars)) {
    style.setProperty(key, value);
  }
  appliedThemeVars = Object.keys(vars);
  document.documentElement.dataset.xcTheme = darkRoute
    ? 'route-dark'
    : authRoute ? 'ink' : userTheme.key;
});
</script>
