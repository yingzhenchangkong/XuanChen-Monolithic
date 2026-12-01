<template>
  <a-layout-sider v-model:collapsed="collapsed" :trigger="null" collapsible class="xc-sider">
    <div class="logo">
      <img :src="logoUrl" class="logoImg" alt="萱晨管理系统 Logo" />
      <h2 v-if="show">萱晨管理系统</h2>
    </div>
    <!-- 菜单独立滚动：长菜单不撑高整页，选中末项时不会带动右侧页面一起滚动 -->
    <div class="menu-scroll">
      <Menu />
    </div>
  </a-layout-sider>
</template>

<script lang="ts" setup>
import { computed, ref, watch } from 'vue';
import Menu from './modules/Menu.vue';
import { useCollapsedStore } from '@/stores';
import logoUrl from '@/assets/images/logo.png';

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
.xc-sider {
  height: 100%;
  overflow: hidden;
}

/* 🔴 antd Sider 内部还有一层 .ant-layout-sider-children（见 Sider.js:198），
   logo / menu-scroll 是它的子元素。flex 必须加在这一层，否则 menu-scroll 的
   flex:1 + overflow-y:auto 不生效，展开子菜单后底部被外层 overflow:hidden 裁掉。 */
.xc-sider :deep(.ant-layout-sider-children) {
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow: hidden;
}

.logo {
  flex: none;
  height: 32px;
  margin: 16px;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.logoImg {
  width: 32px;
  height: 32px;
  flex: none;
  object-fit: contain;
}

.menu-scroll {
  flex: 1;
  min-height: 0;
  overflow-x: hidden;
  overflow-y: auto;
  /* 保留滚轮/触控滚动，但隐藏滚动条本体 */
  scrollbar-width: none; /* Firefox */
  -ms-overflow-style: none; /* 旧版 Edge / IE */
}

/* Chrome / Edge / Safari */
.menu-scroll::-webkit-scrollbar {
  display: none;
}

.logo h2 {
  color: #fff;
  text-align: center;
  height: 32px;
  line-height: 32px;
  margin-bottom: 0px;
  white-space: nowrap;
}
</style>

<style>
/*
 * 非 scoped：antd-vue 4.2.6 把暗色 Menu token（colorItemBg / colorSubItemBg 等）和
 * Layout Sider 背景（colorBgHeader）在源码里硬编码 #001529 / #000c17，顶层 theme.token
 * 写 React antd5 的 siderBg / darkItemBg 无效；全局 components.Menu 覆盖又会连亮色下拉
 * 菜单（顶栏主题切换等）一起染黑。因此按根节点的 data-xc-theme 把覆盖严格限定在侧栏内。
 * 🔴 选择器不限主题 key——凡是挂了 data-xc-theme 的状态（含大屏 route-dark）都吃
 * var(--xc-sider-*)，新增主题只要在注册表里定义了侧栏变量即自动生效。
 * 此前逐个枚举 ink/inkDark/tech，护眼/绛紫/暖阳/暖夜全部漏配残留 antd 深蓝
 * （用户 2026-11-25 反馈暖夜侧栏"没感觉有变化"即此因）。
 * classic 由 CLASSIC_SIDER_VARS 提供全套 antd 默认值，视觉零变化。
 * 折叠态弹出的菜单挂在 body 上、不在侧栏内，仍走 antd 默认色（inline 展开态均被覆盖）。
 */
html[data-xc-theme] .ant-layout-sider,
html[data-xc-theme] .ant-layout-sider .ant-menu-dark {
  background: var(--xc-sider-bg) !important;
}

html[data-xc-theme] .ant-layout-sider .ant-menu-dark .ant-menu-submenu > .ant-menu {
  background: var(--xc-sider-submenu-bg) !important;
}

html[data-xc-theme] .ant-layout-sider .ant-menu-dark .ant-menu-item:not(.ant-menu-item-selected):hover,
html[data-xc-theme] .ant-layout-sider .ant-menu-dark .ant-menu-submenu-title:not(.ant-menu-submenu-selected):hover {
  background: var(--xc-sider-hover-bg) !important;
}

html[data-xc-theme] .ant-layout-sider .ant-menu-dark .ant-menu-item-selected,
html[data-xc-theme] .ant-layout-sider .ant-menu-dark .ant-menu-submenu-selected > .ant-menu-submenu-title {
  background: var(--xc-sider-selected-bg) !important;
}
</style>