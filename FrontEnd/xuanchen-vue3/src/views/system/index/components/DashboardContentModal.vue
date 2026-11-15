<template>
  <XCModal
    v-model:open="visible"
    :title="title"
    :width="1000"
    hide-footer
    destroy-on-close
    default-fullscreen
    wrap-class-name="dashboard-content-modal"
  >
    <div class="dashboard-content-body">
      <slot />
    </div>
  </XCModal>
</template>

<script setup lang="ts">
/**
 * 工作台第三行面板（报表管理 / 文件中心 / 在线文档）共用的全屏内容弹窗。
 * 点列表项名称就地展示内容，不跳列表页；默认全屏、无底部按钮、关闭即销毁，
 * 避免报表渲染实例 / Office 编辑器 / 预览 iframe 在后台残留。
 */
import { ref } from 'vue';
import XCModal from '@/components/xuanchen/XCModal.vue';

const visible = ref(false);
const title = ref('查看');

const open = (text: string) => {
  title.value = text || '查看';
  visible.value = true;
};

const close = () => {
  visible.value = false;
};

defineExpose({ open, close, visible });
</script>

<style lang="scss">
/**
 * 弹窗被 teleport 到 body，样式必须非 scoped；
 * 只作用于本弹窗的 wrap 类名，避免影响其他 XCModal 全屏实例。
 */
.dashboard-content-modal.xc-full-modal {
  .ant-modal-body {
    display: flex;
    flex-direction: column;
    padding: 0;
  }

  .dashboard-content-body {
    position: relative;
    flex: 1 1 auto;
    min-height: 0;
    display: flex;
    flex-direction: column;

    /* 报表渲染 / 预览 / 编辑器作为直接子节点铺满剩余高度 */
    > * {
      flex: 1 1 auto;
      min-height: 0;
    }
  }
}
</style>
