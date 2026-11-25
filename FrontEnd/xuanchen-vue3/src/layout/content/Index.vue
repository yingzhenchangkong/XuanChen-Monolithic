<template>
  <Tabs @updateValue="handleUpdate" />
  <a-layout-content class="content-shell" :key="receivedValue">
    <div ref="scrollRef" class="content-scroll">
      <RouterView />
    </div>
  </a-layout-content>
</template>

<script lang="ts" setup>
import Tabs from './modules/Tabs.vue';
import { nextTick, ref, watch } from 'vue';
import { useRoute } from 'vue-router';

const route = useRoute();
const receivedValue = ref('');
const scrollRef = ref<HTMLElement | null>(null);

const handleUpdate = (value: string) => {
  receivedValue.value = value;
};

/**
 * 右侧内容区是独立滚动容器：切换页面后从顶部开始，
 * 不会把上一页的滚动位置带到新页面（尤其是从长列表进入内页）。
 */
watch(
  () => route.fullPath,
  async () => {
    await nextTick();
    scrollRef.value?.scrollTo({ top: 0, left: 0 });
  },
);
</script>

<style scoped>
/*
 * 右侧内边距必须为 0：滚动条画在滚动容器（.content-scroll）的边框边缘，
 * 若外壳保留 padding-right，滚动条就会离浏览器右缘一条内边距的距离（用户 2026-11-25 反馈）。
 * 右侧留白改由 .content-scroll 自身的 padding-right 提供（在滚动容器内、滑块内侧）。
 */
.content-shell {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  padding: 15px 0 15px 15px;
}

.content-scroll {
  height: 100%;
  overflow-x: hidden;
  overflow-y: auto;
  padding-right: 15px;
  scrollbar-width: thin;
}
</style>
