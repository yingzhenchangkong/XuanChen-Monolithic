<template>
  <a-layout-sider v-model:collapsed="collapsed" :trigger="null" collapsible>
    <div class="logo">
      <h2 v-if="show">萱晨管理系统</h2>
      <h2 v-else>萱晨</h2>
    </div>
    <Menu />
  </a-layout-sider>
</template>

<script lang="ts" setup>
import { computed, ref, watch } from 'vue';
import Menu from './modules/Menu.vue';
import { useCollapsedStore } from '@/stores';

const collapsedStore = useCollapsedStore();
const collapsed = computed(() => collapsedStore.getCollapsed);
const show = ref(true);

watch(() => collapsed.value, (collapsed: boolean) => {
  if (collapsed) {
    show.value = !collapsed;
  } else {
    setTimeout(() => {
      show.value = !collapsed;
    }, 200);
  }
});
</script>

<style scoped>
.logo {
  height: 32px;
  margin: 16px;
  overflow: hidden;
}

.logo h2 {
  color: #fff;
  text-align: center;
  height: 32px;
  line-height: 32px;
  margin-bottom: 0px;
}
</style>

<style>
/*
 * 非 scoped：antd-vue 4.2.6 的暗色 Menu token（colorItemBg / colorSubItemBg 等）在源码里
 * 硬编码 #001529 / #000c17，顶层 theme.token 写 React antd5 的 siderBg / darkItemBg 无效；
 * 而全局 components.Menu 覆盖会连亮色下拉菜单（顶栏主题切换等）一起染黑。
 * 因此按根节点的 data-xc-theme 把覆盖严格限定在侧栏内：classic 不命中任何规则，视觉零变化。
 * 折叠态弹出的菜单挂在 body 上、不在侧栏内，仍走 antd 默认色（inline 展开态均被覆盖）。
 */
html[data-xc-theme='ink'] .ant-layout-sider,
html[data-xc-theme='inkDark'] .ant-layout-sider,
html[data-xc-theme='tech'] .ant-layout-sider,
html[data-xc-theme='ink'] .ant-layout-sider .ant-menu-dark,
html[data-xc-theme='inkDark'] .ant-layout-sider .ant-menu-dark,
html[data-xc-theme='tech'] .ant-layout-sider .ant-menu-dark {
  background: var(--xc-sider-bg) !important;
}

html[data-xc-theme='ink'] .ant-layout-sider .ant-menu-dark .ant-menu-submenu > .ant-menu,
html[data-xc-theme='inkDark'] .ant-layout-sider .ant-menu-dark .ant-menu-submenu > .ant-menu,
html[data-xc-theme='tech'] .ant-layout-sider .ant-menu-dark .ant-menu-submenu > .ant-menu {
  background: var(--xc-sider-submenu-bg) !important;
}

html[data-xc-theme='ink'] .ant-layout-sider .ant-menu-dark .ant-menu-item:not(.ant-menu-item-selected):hover,
html[data-xc-theme='ink'] .ant-layout-sider .ant-menu-dark .ant-menu-submenu-title:not(.ant-menu-submenu-selected):hover,
html[data-xc-theme='inkDark'] .ant-layout-sider .ant-menu-dark .ant-menu-item:not(.ant-menu-item-selected):hover,
html[data-xc-theme='inkDark'] .ant-layout-sider .ant-menu-dark .ant-menu-submenu-title:not(.ant-menu-submenu-selected):hover,
html[data-xc-theme='tech'] .ant-layout-sider .ant-menu-dark .ant-menu-item:not(.ant-menu-item-selected):hover,
html[data-xc-theme='tech'] .ant-layout-sider .ant-menu-dark .ant-menu-submenu-title:not(.ant-menu-submenu-selected):hover {
  background: var(--xc-sider-hover-bg) !important;
}

html[data-xc-theme='ink'] .ant-layout-sider .ant-menu-dark .ant-menu-item-selected,
html[data-xc-theme='ink'] .ant-layout-sider .ant-menu-dark .ant-menu-submenu-selected > .ant-menu-submenu-title,
html[data-xc-theme='inkDark'] .ant-layout-sider .ant-menu-dark .ant-menu-item-selected,
html[data-xc-theme='inkDark'] .ant-layout-sider .ant-menu-dark .ant-menu-submenu-selected > .ant-menu-submenu-title,
html[data-xc-theme='tech'] .ant-layout-sider .ant-menu-dark .ant-menu-item-selected,
html[data-xc-theme='tech'] .ant-layout-sider .ant-menu-dark .ant-menu-submenu-selected > .ant-menu-submenu-title {
  background: var(--xc-sider-selected-bg) !important;
}
</style>