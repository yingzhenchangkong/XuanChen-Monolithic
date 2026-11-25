<template>
  <!-- 图片查看器（共享组件）：滚轮缩放 / 拖拽平移 / 双击放大 / 左右旋转 / 重置，悬浮工具条 -->
  <div ref="rootRef" class="xc-image-viewer" :class="{ grabbing: dragging }" @wheel.prevent="onWheel"
    @pointerdown="onPointerDown" @pointermove="onPointerMove" @pointerup="endDrag" @pointercancel="endDrag"
    @dblclick="onDblClick">
    <img :src="src" :alt="alt" draggable="false" class="xc-image" :class="{ smooth: smooth && !dragging }"
      :style="imgStyle" @dragstart.prevent />
    <div class="xc-image-bar" @click.stop @pointerdown.stop @wheel.stop>
      <span class="xc-image-btn" title="缩小" @click="zoomBy(1 / 1.25)">
        <ZoomOutOutlined />
      </span>
      <span class="xc-image-ratio" title="点击重置" @click="reset">{{ ratioText }}</span>
      <span class="xc-image-btn" title="放大" @click="zoomBy(1.25)">
        <ZoomInOutlined />
      </span>
      <span class="xc-image-btn" title="向左旋转" @click="rotateBy(-90)">
        <RotateLeftOutlined />
      </span>
      <span class="xc-image-btn" title="向右旋转" @click="rotateBy(90)">
        <RotateRightOutlined />
      </span>
      <span class="xc-image-btn" title="重置" @click="reset">
        <UndoOutlined />
      </span>
    </div>
  </div>
</template>

<script lang="ts" setup>
/**
 * 图片查看器（共享组件）：图片预览的旋转 / 缩放 / 平移。
 * - 缩放：工具条按钮 / 滚轮（以光标位置为中心），范围 20%~800%，双击在 100% 与适应间切换
 * - 平移：按住拖拽（缩放后超出容器的部分可拖回可视区）
 * - 旋转：左右各 90°，重置一键复原（比例、位移、角度）
 * transform-origin 为容器中心，img 基础尺寸由 max-width/max-height 适应容器，
 * scale 只做倍率叠加，容器 resize 时浏览器自动重算适应尺寸，无需监听。
 */
import { computed, ref } from 'vue';

defineProps<{ src: string; alt?: string }>();

const rootRef = ref<HTMLElement | null>(null);
/** 缩放倍率（1 = 适应容器），位移 px，旋转角度 deg */
const scale = ref(1);
const tx = ref(0);
const ty = ref(0);
const rotation = ref(0);
const dragging = ref(false);
/** 按钮触发的变换走过渡动画；滚轮/拖拽跟手需瞬时 */
const smooth = ref(false);

const MIN_SCALE = 0.2;
const MAX_SCALE = 8;

const imgStyle = computed(() => ({
  transform: `translate(${tx.value}px, ${ty.value}px) rotate(${rotation.value}deg) scale(${scale.value})`,
}));

const ratioText = computed(() => `${Math.round(scale.value * 100)}%`);

/** 以光标位置为中心缩放：缩放前后光标指向的图像点保持不动 */
const zoomAt = (clientX: number, clientY: number, next: number) => {
  const rect = rootRef.value?.getBoundingClientRect();
  if (!rect) return;
  const clamped = Math.min(MAX_SCALE, Math.max(MIN_SCALE, next));
  const k = clamped / scale.value;
  if (k === 1) return;
  const cx = clientX - rect.left - rect.width / 2;
  const cy = clientY - rect.top - rect.height / 2;
  tx.value = cx - (cx - tx.value) * k;
  ty.value = cy - (cy - ty.value) * k;
  scale.value = clamped;
};

const zoomBy = (factor: number) => {
  const rect = rootRef.value?.getBoundingClientRect();
  smooth.value = true;
  if (rect) zoomAt(rect.left + rect.width / 2, rect.top + rect.height / 2, scale.value * factor);
  else scale.value = Math.min(MAX_SCALE, Math.max(MIN_SCALE, scale.value * factor));
};

const rotateBy = (delta: number) => {
  smooth.value = true;
  rotation.value = (((rotation.value + delta) % 360) + 360) % 360;
};

const reset = () => {
  smooth.value = true;
  scale.value = 1;
  tx.value = 0;
  ty.value = 0;
  rotation.value = 0;
};

const onWheel = (e: WheelEvent) => {
  smooth.value = false;
  zoomAt(e.clientX, e.clientY, scale.value * (e.deltaY < 0 ? 1.1 : 1 / 1.1));
};

const onDblClick = () => {
  smooth.value = true;
  if (scale.value !== 1 || tx.value !== 0 || ty.value !== 0) {
    reset();
  } else {
    scale.value = 2;
  }
};

/** 拖拽平移：pointer capture 保证移出容器仍跟手 */
let lastX = 0;
let lastY = 0;
const onPointerDown = (e: PointerEvent) => {
  if (e.button !== 0 || !rootRef.value) return;
  dragging.value = true;
  lastX = e.clientX;
  lastY = e.clientY;
  rootRef.value.setPointerCapture(e.pointerId);
};
const onPointerMove = (e: PointerEvent) => {
  if (!dragging.value) return;
  tx.value += e.clientX - lastX;
  ty.value += e.clientY - lastY;
  lastX = e.clientX;
  lastY = e.clientY;
};
const endDrag = (e: PointerEvent) => {
  if (!dragging.value) return;
  dragging.value = false;
  rootRef.value?.releasePointerCapture(e.pointerId);
};
</script>

<style scoped>
.xc-image-viewer {
  position: relative;
  width: 100%;
  height: 100%;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: grab;
  touch-action: none;
}

.xc-image-viewer.grabbing {
  cursor: grabbing;
}

.xc-image {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
  user-select: none;
  -webkit-user-drag: none;
}

.xc-image.smooth {
  transition: transform 0.18s ease-out;
}

/* 悬浮工具条：深色半透明胶囊，任意主题背景上均可读 */
.xc-image-bar {
  position: absolute;
  top: 12px;
  right: 12px;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 5px 12px;
  border-radius: 16px;
  background: rgba(20, 20, 20, 0.85);
  user-select: none;
  z-index: 2;
}

.xc-image-btn {
  color: #fff;
  font-size: 15px;
  line-height: 1;
  cursor: pointer;
  transition: color 0.2s;
}

.xc-image-btn:hover {
  color: var(--xc-primary);
}

.xc-image-ratio {
  color: #fff;
  font-size: 12px;
  min-width: 44px;
  text-align: center;
  font-variant-numeric: tabular-nums;
  cursor: pointer;
  transition: color 0.2s;
}

.xc-image-ratio:hover {
  color: var(--xc-primary);
}
</style>
