<template>
  <div ref="rootRef" class="diagram-minimap" @mousedown="onDown" @mousemove="onMove"
    @mouseup="onUp" @mouseleave="onUp">
    <svg :width="W" :height="H" :viewBox="`0 0 ${W} ${H}`" class="mini-svg">
      <!-- SVG 属性不支持 CSS 变量，底色/连线色用 style 绑定随主题切换 -->
      <rect :x="0" :y="0" :width="W" :height="H" class="mini-bg" />
      <line v-for="(e, i) in model.edges" :key="`e${i}`" :x1="e.x1" :y1="e.y1" :x2="e.x2" :y2="e.y2"
        :style="{ stroke: 'var(--xc-border)' }" :stroke-width="1" />
      <rect v-for="(n, i) in model.nodes" :key="`n${i}`" :x="n.x" :y="n.y" :width="n.w" :height="n.h"
        :rx="2" :fill="n.fill" :style="{ stroke: 'var(--xc-border)' }" :stroke-width="0.8" />
      <rect v-if="model.view" class="mini-view" :x="model.view.x" :y="model.view.y"
        :width="model.view.w" :height="model.view.h" />
    </svg>
    <span class="mini-title">小地图</span>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue';
import type { Graph } from '@antv/x6';

const props = defineProps<{ graph: Graph | null }>();

const W = 190;
const H = 130;
const PAD = 8;
const rootRef = ref<HTMLDivElement>();
/** 数据版本号：graph 事件只负责 bump，计算全部收敛到 computed */
const version = ref(0);
const dragging = ref(false);

interface MiniNode { x: number; y: number; w: number; h: number; fill: string }
interface MiniEdge { x1: number; y1: number; x2: number; y2: number }
interface MiniView { x: number; y: number; w: number; h: number }
interface MiniModel {
  nodes: MiniNode[];
  edges: MiniEdge[];
  view: MiniView | null;
  scale: number;
  ox: number;
  oy: number;
  x1: number;
  y1: number;
}

const EMPTY: MiniModel = { nodes: [], edges: [], view: null, scale: 1, ox: 0, oy: 0, x1: 0, y1: 0 };

const model = computed<MiniModel>(() => {
  // 显式读取版本号，让所有 graph 事件都能触发重算
  void version.value;
  const g = props.graph;
  if (!g) return EMPTY;
  try {
    const area = g.getGraphArea();
    let content: { x: number; y: number; width: number; height: number } | null = null;
    try {
      content = g.getContentBBox();
    } catch {
      content = null;
    }
    const x1 = Math.min(area.x, content ? content.x : area.x);
    const y1 = Math.min(area.y, content ? content.y : area.y);
    const x2 = Math.max(area.x + area.width, content ? content.x + content.width : area.x + area.width);
    const y2 = Math.max(area.y + area.height, content ? content.y + content.height : area.y + area.height);
    const bw = Math.max(1, x2 - x1);
    const bh = Math.max(1, y2 - y1);
    const scale = Math.min((W - PAD * 2) / bw, (H - PAD * 2) / bh);
    const ox = PAD + ((W - PAD * 2) - bw * scale) / 2 - x1 * scale;
    const oy = PAD + ((H - PAD * 2) - bh * scale) / 2 - y1 * scale;
    const tx = (x: number) => x * scale + ox;
    const ty = (y: number) => y * scale + oy;
    const nodes: MiniNode[] = g.getNodes().map((node) => {
      const box = node.getBBox();
      const fill = node.attr('body/fill');
      return {
        x: tx(box.x), y: ty(box.y),
        w: Math.max(2, box.width * scale), h: Math.max(2, box.height * scale),
        fill: typeof fill === 'string' && fill !== 'transparent' ? fill : 'var(--xc-primary-bg)',
      };
    });
    const edges: MiniEdge[] = [];
    g.getEdges().forEach((edge) => {
      try {
        const s = edge.getSourcePoint();
        const t = edge.getTargetPoint();
        edges.push({ x1: tx(s.x), y1: ty(s.y), x2: tx(t.x), y2: ty(t.y) });
      } catch {
        // 悬空边（端点尚未连接）忽略，不影响整体缩略图
      }
    });
    const view: MiniView = {
      x: tx(area.x), y: ty(area.y),
      w: Math.max(2, area.width * scale), h: Math.max(2, area.height * scale),
    };
    return { nodes, edges, view, scale, ox, oy, x1, y1 };
  } catch {
    return EMPTY;
  }
});

const EVENTS = [
  'cell:added', 'cell:removed', 'node:moved', 'edge:connected',
  'cell:change:position', 'cell:change:size', 'cell:change:attrs',
  'cell:change:labels', 'cell:change:router', 'cell:change:connector',
  'scale', 'translate', 'resize', 'history:change',
];

let timer: ReturnType<typeof setTimeout> | null = null;
function refresh() {
  if (timer) return;
  timer = setTimeout(() => {
    timer = null;
    version.value += 1;
  }, 120);
}

watch(() => props.graph, (g, old) => {
  if (old) EVENTS.forEach((name) => old.off(name, refresh));
  if (g) EVENTS.forEach((name) => g.on(name, refresh));
  refresh();
}, { immediate: true });

onBeforeUnmount(() => {
  if (timer) clearTimeout(timer);
  props.graph && EVENTS.forEach((name) => props.graph?.off(name, refresh));
});

/** 点击或拖拽缩略图，把对应画布坐标移到视口中心 */
function centerAt(e: MouseEvent) {
  const el = rootRef.value;
  const g = props.graph;
  if (!el || !g || model.value.scale === 0) return;
  const rect = el.getBoundingClientRect();
  const px = e.clientX - rect.left;
  const py = e.clientY - rect.top;
  const m = model.value;
  const lx = (px - m.ox) / m.scale + m.x1;
  const ly = (py - m.oy) / m.scale + m.y1;
  g.centerPoint(lx, ly);
}

function onDown(e: MouseEvent) {
  dragging.value = true;
  centerAt(e);
}
function onMove(e: MouseEvent) {
  if (dragging.value) centerAt(e);
}
function onUp() {
  dragging.value = false;
}
</script>

<style scoped>
.diagram-minimap {
  position: absolute;
  right: 16px;
  bottom: 16px;
  width: 196px;
  height: 134px;
  border: 1px solid var(--xc-border);
  border-radius: 8px;
  background: var(--ant-color-bg-container);
  box-shadow: 0 6px 20px rgba(29, 33, 41, 0.14);
  cursor: crosshair;
  overflow: hidden;
  z-index: 6;
}

/* SVG 呈现属性读不到 CSS 变量，底色/描边必须走 style 或 CSS 类 */
.mini-bg {
  fill: var(--ant-color-bg-container);
}

.mini-svg {
  display: block;
}

.mini-view {
  fill: var(--xc-primary-bg);
  stroke: var(--xc-primary);
  stroke-width: 1.5;
}

.mini-title {
  position: absolute;
  left: 0;
  right: 0;
  top: 0;
  font-size: 11px;
  font-weight: 600;
  color: var(--xc-text-muted);
  pointer-events: none;
  background: var(--ant-color-bg-container);
  padding: 4px 8px;
  border-bottom: 1px solid var(--ant-color-border-secondary, #f0f1f3);
}
</style>
