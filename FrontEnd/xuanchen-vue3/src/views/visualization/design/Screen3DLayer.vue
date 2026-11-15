<template>
  <!-- 三维场景层：置于 2D 画布底层（zIndex 0）。仅在 mode != '2d' 时由父组件挂载。
       内含 WebGL 画布（SceneManager 动态插入）与 DOM 标签层（节点标注，随 stage 一起缩放） -->
  <div ref="rootRef" class="bs-3d-layer">
    <div ref="labelRef" class="bs-3d-label-layer"></div>
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue';

import { SceneManager } from './SceneManager';
import type { ScreenConfig } from '../visualization.types';

const props = withDefaults(defineProps<{
  config: ScreenConfig;
  /** 是否可交互（展示/预览=true；设计器只读=false） */
  interactive?: boolean;
  /** 数据集取数结果，驱动节点状态着色 */
  datasetMap?: Record<string, { rows: Record<string, unknown>[]; columns: string[] }>;
}>(), {
  interactive: false,
  datasetMap: () => ({}),
});

const emit = defineEmits<{
  (e: 'node-click', nodeId: string): void;
}>();

const rootRef = ref<HTMLDivElement | null>(null);
const labelRef = ref<HTMLDivElement | null>(null);
let manager: SceneManager | null = null;

onMounted(() => {
  if (!rootRef.value || !labelRef.value) return;
  manager = new SceneManager(rootRef.value, labelRef.value, {
    interactive: props.interactive,
    onNodeClick: (id) => emit('node-click', id),
  });
  manager.applyConfig(props.config?.scene ?? {});
  manager.setDatasetMap(props.datasetMap ?? {});
});

// 场景配置变化（相机/灯光/模型/节点）实时刷新
watch(
  () => props.config?.scene,
  (scene) => manager?.applyConfig(scene ?? {}),
  { deep: true },
);

// 数据集变化驱动节点着色
watch(
  () => props.datasetMap,
  (map) => manager?.setDatasetMap(map ?? {}),
  { deep: true },
);

// 交互开关（设计器预览/展示页切换）
watch(
  () => props.interactive,
  (v) => manager?.setInteractive(!!v),
);

onBeforeUnmount(() => {
  manager?.dispose();
  manager = null;
});
</script>

<style scoped>
.bs-3d-layer {
  position: absolute;
  inset: 0;
  z-index: 0;
  overflow: hidden;
}

/* 标签层覆盖在画布之上、组件之下；标签本身不拦截指针 */
.bs-3d-label-layer {
  position: absolute;
  inset: 0;
  z-index: 1;
  pointer-events: none;
  overflow: hidden;
}
</style>
