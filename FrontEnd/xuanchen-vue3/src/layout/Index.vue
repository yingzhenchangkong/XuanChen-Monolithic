<template>
  <a-layout class="layout">
    <Sider />
    <a-layout class="layout-main">
      <Header />
      <Content />
    </a-layout>
  </a-layout>
  <!-- 全局 AI 助手：悬浮球全页面可见（组件由 unplugin-vue-components 自动引入） -->
  <XCAiAssistant />
</template>

<script lang="ts" setup>
import Sider from "./sider/Index.vue";
import Header from "./header/Index.vue";
import Content from "./content/Index.vue";
</script>

<style scoped>
/*
 * 固定视口高度：左侧菜单再长也只在自己的容器里滚动，不再把整页撑高。
 * 否则 antd Menu 选中最后一项时调用 scrollIntoView，滚动的是 window，
 * 右侧页面会跟着一起滚上去、顶部内容被顶出视口。
 */
.layout {
  height: 100vh;
  overflow: hidden;
}

.layout-main {
  min-width: 0;
  height: 100%;
  overflow: hidden;
}
</style>