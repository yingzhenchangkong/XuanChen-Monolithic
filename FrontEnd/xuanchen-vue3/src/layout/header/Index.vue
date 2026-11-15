<template>
  <a-layout-header class="header">
    <Collapsed />
    <div class="header-right">
      <Notice />
      <ScreenEntry />
      <UserInfo />
    </div>
  </a-layout-header>
</template>

<script lang="ts" setup>
import Collapsed from './modules/Collapsed.vue';
import UserInfo from './modules/UserInfo.vue';
import ScreenEntry from './modules/ScreenEntry.vue';
import Notice from './modules/Notice.vue';
</script>

<style scoped>
.header {
  background: #fff;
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