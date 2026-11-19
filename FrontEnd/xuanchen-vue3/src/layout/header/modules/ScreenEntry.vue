<template>
  <span v-if="visible" class="screen-entry" title="可视化大屏（新窗口打开）" @click="openScreen">
    <FundProjectionScreenOutlined class="icon" />
  </span>
</template>
<script lang="ts" setup>
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { getHomeScreenApi } from '@/views/visualization/visualization.api';
import type { HomeScreenInfo } from '@/views/visualization/visualization.api';
import { useMenuGate } from '@/views/system/index/menuGate';

const router = useRouter();
const { hasMenuPath } = useMenuGate();

/** 角色菜单含"数据大屏"才显示 */
const visible = computed(() => hasMenuPath('/visualization'));

/** 大屏首页（未设置或未发布时为 null，点击回退数据大屏列表） */
const home = ref<HomeScreenInfo | null>(null);

onMounted(async () => {
  if (visible.value) {
    home.value = await getHomeScreenApi();
  }
});

/** 新窗口打开：有已发布的首页大屏则直达展示页，否则回退数据大屏列表 */
const openScreen = () => {
  if (home.value && Number(home.value.status) === 1 && home.value.screenCode) {
    const { href } = router.resolve(`/visualization/viewer/${home.value.screenCode}`);
    window.open(href, '_blank');
  } else {
    const { href } = router.resolve('/visualization');
    window.open(href, '_blank');
  }
};
</script>

<style scoped>
.screen-entry {
  display: inline-flex;
  align-items: center;
  cursor: pointer;
}

.icon {
  font-size: 20px;
  color: #8c8c8c;
  cursor: pointer;
  transition: color 0.3s;
}

.screen-entry:hover .icon {
  color: var(--xc-primary);
}
</style>
