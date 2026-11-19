<template>
  <aside class="diagram-inspector">
    <div class="panel-head">
      <span class="panel-head-title"><SettingOutlined /> 属性</span>
      <a-button type="text" size="small" @click="emit('toggle-panel')">收起</a-button>
    </div>

    <div class="panel-tabs">
      <button type="button" :class="{ active: activeTab === 'style' }" @click="setTab('style')">样式</button>
      <button type="button" :class="{ active: activeTab === 'canvas' }" @click="setTab('canvas')">画布</button>
      <button type="button" :class="{ active: activeTab === 'help' }" @click="setTab('help')">帮助</button>
    </div>

    <div class="panel-scroll">
      <!-- ===== 选中对象样式 ===== -->
      <div v-show="activeTab === 'style'" class="tab-pane">
      <!-- 选中状态概览 -->
      <div class="panel-section selection-info">
        <template v-if="selected.length">
          已选中 <b>{{ selected.length }}</b> 个图形
          <span v-if="selected.length > 1" class="panel-hint">（样式改动将批量应用）</span>
        </template>
        <template v-else>未选中图形 · 以下设置作用于画布与新连线</template>
      </div>

      <div v-if="!selected.length" class="panel-empty">
        <div class="empty-icon"><SelectOutlined /></div>
        <div class="empty-title">点击画布上的图形</div>
        <div class="empty-desc">即可调整文字、填充、边框、圆角与连线样式；按住 Ctrl / Shift 可多选批量修改。</div>
        <a-button size="small" @click="setTab('canvas')">去设置画布</a-button>
      </div>

      <!-- 节点样式 -->
      <div v-if="nodeCells.length" class="panel-section">
        <div class="panel-section-title">节点样式</div>
        <div class="field-row field-col">
          <label>文字内容</label>
          <a-textarea v-model:value="nodeForm.text" size="small" :rows="2" :maxlength="200"
            placeholder="节点文字" @change="onNodeText" />
        </div>
        <div class="field-row">
          <label>字号</label>
          <a-input-number v-model:value="nodeForm.fontSize" size="small" :min="9" :max="64" :step="1"
            class="field-number" @change="applyNode({ fontSize: nodeForm.fontSize })" />
        </div>
        <div class="field-row">
          <label>文字颜色</label>
          <input type="color" class="field-color" :value="nodeForm.color"
            @input="onColor('node', 'color', $event)" />
        </div>
        <div class="field-row">
          <label>填充颜色</label>
          <input type="color" class="field-color" :value="nodeForm.fill"
            @input="onColor('node', 'fill', $event)" />
        </div>
        <div class="field-row">
          <label>边框颜色</label>
          <input type="color" class="field-color" :value="nodeForm.stroke"
            @input="onColor('node', 'stroke', $event)" />
        </div>
        <div class="field-row">
          <label>边框宽度</label>
          <a-input-number v-model:value="nodeForm.strokeWidth" size="small" :min="0" :max="10" :step="0.5"
            class="field-number" @change="applyNode({ strokeWidth: nodeForm.strokeWidth })" />
        </div>
        <div class="field-row">
          <label>边框样式</label>
          <a-select v-model:value="nodeForm.dash" size="small" class="field-select" :options="DASH_OPTIONS"
            @change="applyNode({ dash: nodeForm.dash })" />
        </div>
        <div class="field-row">
          <label>圆角</label>
          <a-input-number v-model:value="nodeForm.radius" size="small" :min="0" :max="60" :step="1"
            class="field-number" @change="applyNode({ radius: nodeForm.radius })" />
        </div>
        <div class="field-row">
          <label>不透明度</label>
          <a-input-number v-model:value="nodeForm.opacity" size="small" :min="10" :max="100" :step="5"
            class="field-number" @change="applyNode({ opacity: nodeForm.opacity })" />
        </div>
        <div class="field-row">
          <label>宽度</label>
          <a-input-number v-model:value="nodeForm.width" size="small" :min="20" :max="800" :step="2"
            class="field-number" @change="applyNode({ width: nodeForm.width })" />
        </div>
        <div class="field-row">
          <label>高度</label>
          <a-input-number v-model:value="nodeForm.height" size="small" :min="16" :max="600" :step="2"
            class="field-number" @change="applyNode({ height: nodeForm.height })" />
        </div>
        <div class="field-row">
          <label>加粗</label>
          <input type="checkbox" class="field-check" :checked="nodeForm.bold"
            @change="onNodeBold" />
        </div>
      </div>

      <!-- 连线样式 -->
      <div v-if="edgeCells.length" class="panel-section">
        <div class="panel-section-title">连线样式</div>
        <div class="field-row field-col">
          <label>连线文字</label>
          <a-textarea v-model:value="edgeForm.text" size="small" :rows="2" :maxlength="200"
            placeholder="如：是 / 否" @change="onEdgeText" />
        </div>
        <div class="field-row">
          <label>走线方式</label>
          <a-select v-model:value="edgeForm.router" size="small" class="field-select" :options="ROUTER_OPTIONS"
            @change="applyEdge({ router: edgeForm.router })" />
        </div>
        <div class="field-row">
          <label>拐角样式</label>
          <a-select v-model:value="edgeForm.connector" size="small" class="field-select" :options="CONNECTOR_OPTIONS"
            @change="applyEdge({ connector: edgeForm.connector })" />
        </div>
        <div class="field-row">
          <label>线条颜色</label>
          <input type="color" class="field-color" :value="edgeForm.stroke"
            @input="onColor('edge', 'stroke', $event)" />
        </div>
        <div class="field-row">
          <label>线条宽度</label>
          <a-input-number v-model:value="edgeForm.strokeWidth" size="small" :min="0.5" :max="10" :step="0.5"
            class="field-number" @change="applyEdge({ strokeWidth: edgeForm.strokeWidth })" />
        </div>
        <div class="field-row">
          <label>线型</label>
          <a-select v-model:value="edgeForm.dash" size="small" class="field-select" :options="DASH_OPTIONS"
            @change="applyEdge({ dash: edgeForm.dash })" />
        </div>
        <div class="field-row">
          <label>起点箭头</label>
          <a-select v-model:value="edgeForm.sourceMarker" size="small" class="field-select" :options="MARKER_OPTIONS"
            @change="applyEdge({ sourceMarker: edgeForm.sourceMarker })" />
        </div>
        <div class="field-row">
          <label>终点箭头</label>
          <a-select v-model:value="edgeForm.targetMarker" size="small" class="field-select" :options="MARKER_OPTIONS"
            @change="applyEdge({ targetMarker: edgeForm.targetMarker })" />
        </div>
        <a-button size="small" block @click="emit('apply-edge-all')">把此样式应用到全部连线</a-button>
      </div>
      </div>

      <!-- ===== 画布与全局样式 ===== -->
      <div v-show="activeTab === 'canvas'" class="tab-pane">
      <!-- 画布设置 -->
      <div class="panel-section">
        <div class="panel-section-title">画布设置 <span class="panel-hint">随文档保存</span></div>
        <div class="field-row">
          <label>背景颜色</label>
          <input type="color" class="field-color" :value="canvas.backgroundColor"
            @input="onCanvasColor($event)" />
        </div>
        <div class="field-row">
          <label>显示网格</label>
          <input type="checkbox" class="field-check" :checked="canvas.gridVisible"
            @change="patchCanvas({ gridVisible: !canvas.gridVisible })" />
        </div>
        <div class="field-row">
          <label>网格尺寸</label>
          <a-select :value="canvas.gridSize" size="small" class="field-select" :options="GRID_SIZE_OPTIONS"
            @change="(v: number) => patchCanvas({ gridSize: Number(v) })" />
        </div>
        <div class="field-row">
          <label>对齐参考线</label>
          <input type="checkbox" class="field-check" :checked="canvas.snapline"
            @change="patchCanvas({ snapline: !canvas.snapline })" />
        </div>
      </div>

      <!-- 新连线默认样式 -->
      <div class="panel-section">
        <div class="panel-section-title">新连线默认样式 <span class="panel-hint">随文档保存</span></div>
        <div class="field-row">
          <label>走线方式</label>
          <a-select :value="edgeStyle.router" size="small" class="field-select" :options="ROUTER_OPTIONS"
            @change="(v: string) => patchEdge({ router: v })" />
        </div>
        <div class="field-row">
          <label>线条颜色</label>
          <input type="color" class="field-color" :value="edgeStyle.stroke"
            @input="onDefaultEdgeColor($event)" />
        </div>
        <div class="field-row">
          <label>线条宽度</label>
          <a-input-number :value="edgeStyle.strokeWidth" size="small" :min="0.5" :max="10" :step="0.5"
            class="field-number" @change="(v: number) => patchEdge({ strokeWidth: Number(v) || 1.5 })" />
        </div>
        <div class="field-row">
          <label>线型</label>
          <a-select :value="edgeStyle.dash" size="small" class="field-select" :options="DASH_OPTIONS"
            @change="(v: string) => patchEdge({ dash: v })" />
        </div>
        <div class="field-row">
          <label>起点箭头</label>
          <a-select :value="edgeStyle.sourceMarker" size="small" class="field-select" :options="MARKER_OPTIONS"
            @change="(v: string) => patchEdge({ sourceMarker: v })" />
        </div>
        <div class="field-row">
          <label>终点箭头</label>
          <a-select :value="edgeStyle.targetMarker" size="small" class="field-select" :options="MARKER_OPTIONS"
            @change="(v: string) => patchEdge({ targetMarker: v })" />
        </div>
      </div>

      <!-- 一键配色 -->
      <div class="panel-section">
        <div class="panel-section-title">一键配色 <span class="panel-hint">应用到全部图形</span></div>
        <div class="theme-list">
          <button v-for="t in COLOR_THEMES" :key="t.id" type="button" class="theme-chip"
            :class="{ active: t.id === theme }" :title="t.name"
            :style="{ background: t.fill, borderColor: t.stroke, color: t.text }"
            @click="emit('theme', t.id)">
            <span class="theme-dot" :style="{ background: t.stroke }"></span>{{ t.name }}
          </button>
        </div>
      </div>
      </div>

      <!-- ===== 帮助 ===== -->
      <div v-show="activeTab === 'help'" class="tab-pane">
        <div class="panel-section">
          <div class="panel-section-title">常用快捷键</div>
          <ul class="shortcut-list">
            <li v-for="item in SHORTCUTS.slice(0, 8)" :key="item.label">
              <span>{{ item.label }}</span><b>{{ item.key }}</b>
            </li>
          </ul>
          <a-button size="small" block @click="emit('shortcut')">查看全部快捷键</a-button>
        </div>
        <div class="panel-section">
          <div class="panel-section-title">操作提示</div>
          <ul class="tip-list">
            <li>拖左侧图形到画布，拖动端口连线</li>
            <li>Ctrl / Shift 点选多个，Shift 拖拽框选</li>
            <li>双击图形编辑文字，滚轮缩放画布</li>
            <li>支持直接拖入或粘贴图片</li>
          </ul>
        </div>
      </div>
    </div>
  </aside>
</template>

<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue';
import { SelectOutlined, SettingOutlined } from '@ant-design/icons-vue';
import type { Cell, Edge, Graph, Node } from '@antv/x6';
import {
  COLOR_THEMES,
  CONNECTOR_OPTIONS,
  DASH_OPTIONS,
  GRID_SIZE_OPTIONS,
  MARKER_OPTIONS,
  ROUTER_OPTIONS,
  SHORTCUTS,
  applyEdgeStyle,
  getCellText,
  readEdgeStyle,
  setCellText,
  type CanvasOptions,
  type EdgeStyle,
} from './diagram.presets';

const props = defineProps<{
  graph: Graph | null;
  selected: Cell[];
  canvas: CanvasOptions;
  edgeStyle: EdgeStyle;
  theme: string;
}>();

const emit = defineEmits<{
  (e: 'dirty'): void;
  (e: 'changed'): void;
  (e: 'toggle-panel'): void;
  (e: 'shortcut'): void;
  (e: 'theme', id: string): void;
  (e: 'apply-edge-all'): void;
  (e: 'patch-canvas', patch: Partial<CanvasOptions>): void;
  (e: 'patch-edge', patch: Partial<EdgeStyle>): void;
}>();

interface NodeForm {
  text: string;
  fontSize: number;
  color: string;
  fill: string;
  stroke: string;
  strokeWidth: number;
  dash: string;
  radius: number;
  opacity: number;
  width: number;
  height: number;
  bold: boolean;
}

const nodeForm = reactive<NodeForm>({
  text: '', fontSize: 12, color: '#333333', fill: '#F0F5FF', stroke: '#2F54EB',
  strokeWidth: 1.2, dash: '', radius: 8, opacity: 100, width: 100, height: 44, bold: false,
});

/** 连线表单：EdgeStyle + 独立的文字字段（applyEdgeStyle 会忽略多余字段） */
const edgeForm = reactive<EdgeStyle & { text: string }>({
  router: 'orth', connector: 'rounded', stroke: '#A2B1C6', strokeWidth: 1.5,
  dash: '', sourceMarker: 'none', targetMarker: 'block', text: '',
});

const nodeCells = computed(() => props.selected.filter((c) => c.isNode()) as Node[]);
const edgeCells = computed(() => props.selected.filter((c) => c.isEdge()) as Edge[]);

/** 面板分三栏；选中对象时自动切到「样式」，清空选中时回到「画布」 */
type TabKey = 'style' | 'canvas' | 'help';
const activeTab = ref<TabKey>('canvas');
const setTab = (key: TabKey) => { activeTab.value = key; };
watch(() => props.selected.length, (count) => {
  if (count > 0) activeTab.value = 'style';
  else if (activeTab.value === 'style') activeTab.value = 'canvas';
});

/** 颜色输入兼容 hex / rgb，X6 存的是原始字符串 */
const normalizeColor = (value: string): string => value || '#000000';

function syncFromSelection() {
  const node = nodeCells.value[0];
  if (node) {
    const size = node.size();
    nodeForm.text = getCellText(node) || '';
    nodeForm.fontSize = num(node.attr('label/fontSize'), 12);
    nodeForm.color = str(node.attr('label/fill'), '#333333');
    nodeForm.fill = str(node.attr('body/fill'), '#F0F5FF');
    nodeForm.stroke = str(node.attr('body/stroke'), '#2F54EB');
    nodeForm.strokeWidth = num(node.attr('body/strokeWidth'), 1.2);
    nodeForm.dash = str(node.attr('body/strokeDasharray'), '');
    nodeForm.radius = num(node.attr('body/rx'), 8);
    nodeForm.opacity = Math.round(num(node.attr('body/fillOpacity'), 1) * 100);
    nodeForm.width = Math.round(size.width);
    nodeForm.height = Math.round(size.height);
    nodeForm.bold = node.attr('label/fontWeight') === 'bold' || node.attr('label/fontWeight') === 700;
  }
  const edge = edgeCells.value[0];
  if (edge) {
    const style = readEdgeStyle(edge, props.edgeStyle);
    Object.assign(edgeForm, style, { text: getCellText(edge) });
  }
}

function num(value: unknown, fallback: number): number {
  return typeof value === 'number' && Number.isFinite(value) ? value : fallback;
}
function str(value: unknown, fallback: string): string {
  return typeof value === 'string' && value ? value : fallback;
}

watch(() => props.selected, syncFromSelection, { immediate: true });
watch(() => props.graph, (g, old) => {
  if (old) {
    old.off('history:undo', syncFromSelection);
    old.off('history:redo', syncFromSelection);
  }
  if (g) {
    g.on('history:undo', syncFromSelection);
    g.on('history:redo', syncFromSelection);
    syncFromSelection();
  }
}, { immediate: true });

/** 节点表单字段：edgeForm 与 edgeFormWithText 保持同步 */
function syncEdgeForm(patch: Partial<EdgeStyle>) {
  Object.assign(edgeForm, patch);
}

function notify() {
  emit('dirty');
  emit('changed');
}

function applyNode(patch: Partial<NodeForm>) {
  if (!nodeCells.value.length) return;
  nodeCells.value.forEach((node) => {
    if (patch.text !== undefined) node.attr('label/text', patch.text);
    if (patch.fontSize !== undefined) node.attr('label/fontSize', patch.fontSize);
    if (patch.color !== undefined) node.attr('label/fill', patch.color);
    if (patch.fill !== undefined) node.attr('body/fill', patch.fill);
    if (patch.stroke !== undefined) node.attr('body/stroke', patch.stroke);
    if (patch.strokeWidth !== undefined) node.attr('body/strokeWidth', patch.strokeWidth);
    if (patch.dash !== undefined && patch.dash !== '__keep__') {
      node.attr('body/strokeDasharray', patch.dash || null);
    }
    if (patch.radius !== undefined) {
      node.attr('body/rx', patch.radius);
      node.attr('body/ry', patch.radius);
    }
    if (patch.opacity !== undefined) node.attr('body/fillOpacity', patch.opacity / 100);
    if (patch.bold !== undefined) {
      node.attr('label/fontWeight', patch.bold ? 'bold' : 'normal');
    }
    if (patch.width !== undefined || patch.height !== undefined) {
      const size = node.size();
      node.size(patch.width ?? size.width, patch.height ?? size.height);
    }
  });
  notify();
}

function onNodeText() {
  applyNode({ text: nodeForm.text });
}

function onNodeBold(e: Event) {
  nodeForm.bold = (e.target as HTMLInputElement).checked;
  applyNode({ bold: nodeForm.bold });
}

function applyEdge(patch: Partial<EdgeStyle>) {
  if (!edgeCells.value.length) return;
  syncEdgeForm(patch);
  edgeCells.value.forEach((edge) => applyEdgeStyle(edge, edgeForm));
  notify();
}

function onEdgeText() {
  if (!edgeCells.value.length) return;
  edgeCells.value.forEach((edge) => setCellText(edge, edgeForm.text));
  notify();
}

function onColor(kind: 'node' | 'edge', field: string, e: Event) {
  const value = normalizeColor((e.target as HTMLInputElement).value);
  if (kind === 'node') {
    if (field === 'color') nodeForm.color = value;
    if (field === 'fill') nodeForm.fill = value;
    if (field === 'stroke') nodeForm.stroke = value;
    applyNode({ [field]: value } as Partial<NodeForm>);
  } else {
    edgeForm.stroke = value;
    applyEdge({ stroke: value });
  }
}

function patchCanvas(patch: Partial<CanvasOptions>) {
  emit('patch-canvas', patch);
  emit('dirty');
}
function patchEdge(patch: Partial<EdgeStyle>) {
  emit('patch-edge', patch);
  emit('dirty');
}
function onCanvasColor(e: Event) {
  patchCanvas({ backgroundColor: normalizeColor((e.target as HTMLInputElement).value) });
}
function onDefaultEdgeColor(e: Event) {
  patchEdge({ stroke: normalizeColor((e.target as HTMLInputElement).value) });
}

defineExpose({ syncFromSelection });
</script>

<style scoped>
.diagram-inspector {
  width: 284px;
  flex-shrink: 0;
  height: 100%;
  display: flex;
  flex-direction: column;
  border-left: 1px solid var(--xc-border);
  background: var(--ant-color-bg-container, #fff);
  font-size: 12px;
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 40px;
  padding: 0 12px;
  font-weight: 600;
  font-size: 13px;
  color: var(--xc-text-main);
  border-bottom: 1px solid var(--ant-color-border-secondary, #f0f1f3);
}

.panel-head-title {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.panel-head-title .anticon { color: var(--xc-primary); }

.panel-tabs {
  display: flex;
  align-items: stretch;
  height: 34px;
  flex-shrink: 0;
  padding: 0 8px;
  border-bottom: 1px solid var(--xc-border);
  background: var(--ant-color-bg-layout, #fafbfc);
}

.panel-tabs button {
  flex: 1;
  border: none;
  border-bottom: 2px solid transparent;
  background: transparent;
  color: var(--xc-text-muted);
  font-size: 12px;
  cursor: pointer;
}

.panel-tabs button:hover { color: var(--xc-primary); }
.panel-tabs button.active { color: var(--xc-primary); border-bottom-color: var(--xc-primary); font-weight: 600; }

.panel-scroll {
  flex: 1;
  overflow-y: auto;
  padding: 0 0 16px;
}

.tab-pane { min-height: 100%; }

.panel-section {
  padding: 12px;
  border-bottom: 1px solid var(--ant-color-border-secondary, #f0f1f3);
}

.panel-section-title {
  display: flex;
  align-items: baseline;
  gap: 6px;
  font-weight: 600;
  color: var(--xc-text-main);
  margin-bottom: 10px;
  padding-left: 8px;
  border-left: 3px solid var(--xc-primary);
  line-height: 1.4;
}

.panel-hint {
  font-weight: 400;
  color: var(--xc-text-muted);
  font-size: 11px;
}

.selection-info {
  color: var(--xc-text-sub);
  background: var(--ant-color-fill-quaternary, #f7f8fa);
  padding: 10px 12px;
}

.selection-info b {
  color: var(--xc-primary);
}

.panel-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  padding: 26px 20px 28px;
  color: var(--xc-text-muted);
}

.empty-icon {
  width: 44px;
  height: 44px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 12px;
  background: var(--xc-primary-bg);
  color: var(--xc-primary);
  font-size: 20px;
  margin-bottom: 12px;
}

.empty-title { font-size: 13px; font-weight: 600; color: var(--xc-text-sub); margin-bottom: 6px; }
.empty-desc { font-size: 11px; line-height: 1.6; margin-bottom: 14px; }

.tip-list {
  list-style: none;
  padding: 0;
  margin: 0;
  color: var(--xc-text-muted);
  font-size: 11px;
  line-height: 1.8;
}

.tip-list li { padding-left: 12px; position: relative; }
.tip-list li::before { content: '·'; position: absolute; left: 2px; color: var(--xc-primary); font-weight: 700; }

.field-row {
  display: flex;
  align-items: center;
  gap: 8px;
  min-height: 30px;
  margin-bottom: 6px;
}

.field-row > label {
  width: 74px;
  flex-shrink: 0;
  color: var(--xc-text-sub);
}

.field-col {
  flex-direction: column;
  align-items: stretch;
}

.field-col > label {
  width: auto;
  margin-bottom: 4px;
}

.field-number,
.field-select {
  flex: 1;
  min-width: 0;
}

.field-color {
  width: 46px;
  height: 24px;
  padding: 0;
  border: 1px solid var(--xc-border);
  border-radius: 4px;
  background: none;
  cursor: pointer;
}

.field-check {
  width: 15px;
  height: 15px;
  cursor: pointer;
}

.theme-list {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 6px;
}

.theme-chip {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 8px;
  border: 1px solid;
  border-radius: 4px;
  font-size: 12px;
  cursor: pointer;
}

.theme-chip.active {
  outline: 2px solid var(--xc-primary);
  outline-offset: 1px;
}

.theme-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  flex-shrink: 0;
}

.shortcut-list {
  list-style: none;
  padding: 0;
  margin: 0 0 8px;
}

.shortcut-list li {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  padding: 3px 0;
  color: var(--xc-text-sub);
}

.shortcut-list b {
  color: var(--xc-text-main);
  font-weight: 500;
  text-align: right;
}
</style>
