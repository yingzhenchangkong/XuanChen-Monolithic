<template>
  <a-layout-header class="header">
    <Collapsed />
    <div class="header-right">
      <Notice />
      <ScreenEntry />
      <ThemeSwitch />
      <UserInfo />
    </div>
  </a-layout-header>
</template>

<script lang="ts" setup>
import Collapsed from './modules/Collapsed.vue';
import UserInfo from './modules/UserInfo.vue';
import ScreenEntry from './modules/ScreenEntry.vue';
import Notice from './modules/Notice.vue';
import ThemeSwitch from './modules/ThemeSwitch.vue';
</script>

<style scoped>
.header {
  /* 底色由主题注册表的 --xc-header-* 提供（见下方非 scoped 样式） */
  padding: 0;
  display: flex;
  align-items: center;
}

.header-right {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 18px;
  padding-right: 24px;
  height: 100%;
}
</style>

<style>
/*
 * antd-vue 4.2.6 把 Layout 的 colorBgHeader 硬编码为 #001529（明暗算法都一样），
 * 顶栏文字却取 colorText：经典下变成深字压深底。theme.components.Layout 会连带影响
 * 其他布局区域，故按根节点的 data-xc-theme 只覆盖顶栏（大屏强制暗色路由也一并处理）。
 * 🔴 选择器不限主题 key——凡是挂了 data-xc-theme 的状态都吃 var(--xc-header-*)，
 * 新增主题只要在注册表里定义了 header 变量即自动生效（此前逐个枚举 key，
 * 护眼绿/绛紫/暖阳/暖夜漏配，顶栏残留 #001529 深蓝）。
 * 经典未定义 header 变量？否：classic 也走 LIGHT_SHARED_VARS 的白顶栏组。
 */
html[data-xc-theme] .ant-layout-header {
  background: var(--xc-header-bg) !important;
  color: var(--xc-header-text) !important;
  border-bottom: 1px solid var(--xc-header-border) !important;
}
</style>