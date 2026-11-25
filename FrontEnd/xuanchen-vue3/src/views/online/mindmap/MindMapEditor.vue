<template>
  <div class="mindmap-editor">
    <!-- 第一行：文档标题栏（返回、文档名、保存状态、文档级操作） -->
    <header class="titlebar">
      <div class="titlebar-left">
        <a-button size="small" class="back-btn" @click="handleBack">
          <template #icon><ArrowLeftOutlined /></template>返回
        </a-button>
        <span class="title-divider"></span>
        <span class="doc-badge"><PartitionOutlined /></span>
        <div class="doc-title-wrap">
          <a-input v-model:value="docName" size="small" class="doc-name-input" :maxlength="100" @change="markDirty" />
          <span class="save-state" :class="{ 'save-state-dirty': dirty }">
            <span class="save-dot"></span>{{ dirty ? '未保存' : '已保存' }}
          </span>
        </div>
      </div>

      <div class="toolbar-right">
        <div class="field-inline">
          <span class="field-label"><LayoutOutlined />结构</span>
          <a-select v-model:value="currentLayout" size="small" class="layout-select"
            :options="LAYOUT_OPTIONS" @change="applyLayout" />
        </div>
        <div class="field-inline">
          <span class="field-label"><BgColorsOutlined />外观</span>
          <a-select v-model:value="currentStyle" size="small" class="style-select"
            :options="STYLE_OPTIONS" @change="applyStyle" />
        </div>
        <span class="title-divider"></span>
        <a-dropdown>
          <a-button size="small"><template #icon><MoreOutlined /></template>更多</a-button>
          <template #overlay>
            <a-menu @click="handleMore">
              <a-menu-item key="richText">{{ dynamicSwitches.richText ? '关闭' : '开启' }}富文本编辑</a-menu-item>
              <a-menu-item key="scrollbar">{{ dynamicSwitches.scrollbar ? '关闭' : '开启' }}画布滚动条</a-menu-item>
              <a-menu-item key="miniMap">{{ miniMapVisible ? '隐藏' : '显示' }}小地图</a-menu-item>
              <a-menu-item key="shortcut">快捷键说明</a-menu-item>
            </a-menu>
          </template>
        </a-dropdown>
        <a-dropdown>
          <a-button size="small">
            <template #icon><DownloadOutlined /></template>导出
          </a-button>
          <template #overlay>
            <a-menu @click="handleExport">
              <a-menu-item key="png">PNG 图片</a-menu-item>
              <a-menu-item key="svg">SVG 矢量</a-menu-item>
              <a-menu-item key="json">JSON 备份</a-menu-item>
            </a-menu>
          </template>
        </a-dropdown>
        <a-button size="small" type="primary" :loading="saving" @click="handleSave">
          <template #icon><SaveOutlined /></template>保存
        </a-button>
      </div>
    </header>

    <!-- 第二行：分组工具带（编辑命令按语义分区，避免一长条平铺） -->
    <div class="ribbon">
      <div class="toolbar-center">
        <div class="tool-group">
          <span class="group-label">历史</span>
          <a-tooltip title="撤销（Ctrl+Z）"><a-button size="small" @click="exec('BACK')"><template #icon><UndoOutlined /></template>撤销</a-button></a-tooltip>
          <a-tooltip title="重做（Ctrl+Y）"><a-button size="small" @click="exec('FORWARD')"><template #icon><RedoOutlined /></template>重做</a-button></a-tooltip>
        </div>
        <span class="group-sep"></span>
        <div class="tool-group">
          <span class="group-label">节点</span>
          <a-tooltip title="插入子节点（Tab）"><a-button size="small" @click="exec('INSERT_CHILD_NODE')"><template #icon><PlusOutlined /></template>子节点</a-button></a-tooltip>
          <a-tooltip title="插入同级节点（Enter）"><a-button size="small" @click="exec('INSERT_NODE')"><template #icon><EnterOutlined /></template>同级</a-button></a-tooltip>
          <a-tooltip title="删除节点（Delete）"><a-button size="small" danger @click="exec('REMOVE_NODE')"><template #icon><DeleteOutlined /></template>删除节点</a-button></a-tooltip>
        </div>
        <span class="group-sep"></span>
        <div class="tool-group">
          <span class="group-label">格式</span>
          <a-tooltip title="格式刷：选中节点后点击，再点目标节点"><a-button size="small" :type="painterActive ? 'primary' : 'default'" @click="startPainter"><template #icon><BgColorsOutlined /></template>格式刷</a-button></a-tooltip>
          <a-tooltip title="扩大字号"><a-button size="small" @click="changeFontSize(2)">A+</a-button></a-tooltip>
          <a-tooltip title="缩小字号"><a-button size="small" @click="changeFontSize(-2)">A-</a-button></a-tooltip>
        </div>
        <span class="group-sep"></span>
        <div class="tool-group">
          <span class="group-label">视图</span>
          <a-tooltip title="搜索与替换（Ctrl+F）"><a-button size="small" @click="openSearch"><template #icon><SearchOutlined /></template>搜索</a-button></a-tooltip>
          <a-tooltip title="显示/隐藏右侧属性面板"><a-button size="small" :type="panelVisible ? 'primary' : 'default'" @click="panelVisible = !panelVisible"><template #icon><SettingOutlined /></template>属性</a-button></a-tooltip>
        </div>
      </div>
      <div class="ribbon-tail">
        <a-button size="small" type="text" class="ribbon-help" @click="shortcutVisible = true">
          <template #icon><QuestionCircleOutlined /></template>快捷键
        </a-button>
      </div>
    </div>

    <!-- 画布 + 右侧属性面板 -->
    <div class="workspace">
      <div class="canvas-wrap" @contextmenu.prevent>
        <div ref="canvasRef" class="canvas"></div>

        <!-- 画布左上角：当前结构与外观的轻量标识 -->
        <div class="canvas-meta">
          <span class="meta-chip"><LayoutOutlined />{{ currentLayoutLabel }}</span>
          <span class="meta-chip"><BgColorsOutlined />{{ currentStyleLabel }}</span>
        </div>

        <!-- 搜索替换浮层 -->
        <div v-if="searchVisible" class="search-panel">
          <div class="search-head">
            <span><SearchOutlined /> 搜索与替换</span>
            <a-button size="small" type="text" @click="closeSearch">×</a-button>
          </div>
          <div class="search-row">
            <a-input v-model:value="searchText" size="small" class="search-input" placeholder="搜索节点文字"
              allow-clear @pressEnter="doSearch" />
            <span class="search-count">{{ searchInfo.total ? `${searchInfo.currentIndex + 1}/${searchInfo.total}` : '无匹配' }}</span>
            <a-button size="small" @click="searchPrev">上一个</a-button>
            <a-button size="small" @click="doSearch">下一个</a-button>
          </div>
          <div class="search-row">
            <a-input v-model:value="replaceText" size="small" class="search-input" placeholder="替换为" allow-clear />
            <a-button size="small" @click="replaceOne">替换</a-button>
            <a-button size="small" @click="replaceAll">全部替换</a-button>
          </div>
        </div>

        <!-- 小地图（缩略图 + 视口框，可拖动平移） -->
        <div v-if="miniMapVisible" class="mini-map" @mousedown="onMiniMapDown">
          <div class="mini-map-head">
            <span>小地图</span>
            <a-button size="small" type="text" @mousedown.stop @click.stop="toggleMiniMap">×</a-button>
          </div>
          <div class="mini-map-body">
            <div class="svg-box" :style="miniMapSvgBoxStyle">
              <img v-if="miniMapImg" :src="miniMapImg" @mousedown.prevent alt="缩略图" />
            </div>
            <div class="window-box" :style="miniMapViewBoxStyle"></div>
          </div>
          <span class="mini-map-title">拖动可平移画布</span>
        </div>
      </div>

      <aside v-show="panelVisible" class="side-panel">
        <div class="panel-head">
          <div class="panel-head-title"><SettingOutlined /><span>样式设置</span></div>
          <a-button type="text" size="small" @click="panelVisible = false">收起</a-button>
        </div>
        <div class="panel-subhead">选中画布上的节点后，可单独调整其外观</div>

        <section class="panel-section">
          <button class="section-head" @click="toggleSection('node')">
            <span class="section-index">01</span>
            <span class="section-name">节点样式</span>
            <span class="panel-hint">{{ stats.selected ? `已选 ${stats.selected} 个节点` : '未选中节点' }}</span>
            <span class="section-chev" :class="{ 'is-collapsed': !sections.node }"></span>
          </button>
          <div v-show="sections.node" class="section-body">
            <div class="field-row">
              <label>字号</label>
              <a-input-number v-model:value="nodeStyle.fontSize" size="small" :min="10" :max="64" :step="1"
                class="field-number" @change="onNodeFontSizeChange" />
            </div>
            <div class="field-row">
              <label>文字颜色</label>
              <span class="field-control">
                <input type="color" class="field-color" :value="nodeStyle.color" @input="onNodeColorInput('color', $event)" />
                <span class="color-value">{{ nodeStyle.color }}</span>
              </span>
            </div>
            <div class="field-row">
              <label>填充颜色</label>
              <span class="field-control">
                <input type="color" class="field-color" :value="nodeStyle.fillColor" @input="onNodeColorInput('fillColor', $event)" />
                <span class="color-value">{{ nodeStyle.fillColor }}</span>
              </span>
            </div>
            <div class="field-row">
              <label>边框颜色</label>
              <span class="field-control">
                <input type="color" class="field-color" :value="nodeStyle.borderColor" @input="onNodeColorInput('borderColor', $event)" />
                <span class="color-value">{{ nodeStyle.borderColor }}</span>
              </span>
            </div>
            <div class="field-row">
              <label>边框宽度</label>
              <a-input-number v-model:value="nodeStyle.borderWidth" size="small" :min="0" :max="10" :step="1"
                class="field-number" @change="onNodeNumberChange('borderWidth', $event)" />
            </div>
            <div class="field-row">
              <label>圆角</label>
              <a-input-number v-model:value="nodeStyle.borderRadius" size="small" :min="0" :max="40" :step="1"
                class="field-number" @change="onNodeNumberChange('borderRadius', $event)" />
            </div>
            <div class="field-row">
              <label>加粗</label>
              <input type="checkbox" class="field-check" :checked="nodeStyle.bold" @change="onNodeBoldChange" />
            </div>
          </div>
        </section>

        <section class="panel-section">
          <button class="section-head" @click="toggleSection('base')">
            <span class="section-index">02</span>
            <span class="section-name">基础样式</span>
            <span class="panel-hint">随文档保存</span>
            <span class="section-chev" :class="{ 'is-collapsed': !sections.base }"></span>
          </button>
          <div v-show="sections.base" class="section-body">
            <div class="field-row">
              <label>画布背景</label>
              <span class="field-control">
                <input type="color" class="field-color" :value="baseStyle.backgroundColor" @input="onBaseColorInput('backgroundColor', $event)" />
                <span class="color-value">{{ baseStyle.backgroundColor }}</span>
              </span>
            </div>
            <div class="field-row">
              <label>连线颜色</label>
              <span class="field-control">
                <input type="color" class="field-color" :value="baseStyle.lineColor" @input="onBaseColorInput('lineColor', $event)" />
                <span class="color-value">{{ baseStyle.lineColor }}</span>
              </span>
            </div>
            <div class="field-row">
              <label>连线粗细</label>
              <a-input-number v-model:value="baseStyle.lineWidth" size="small" :min="1" :max="10" :step="1"
                class="field-number" @change="onBaseNumberChange" />
            </div>
          </div>
        </section>

      </aside>
    </div>

    <!-- 底部状态栏：左侧统计与操作提示，右侧视图控制 -->
    <footer class="status-bar">
      <div class="status-left">
        <span class="stat-item">字数 <b>{{ stats.words }}</b></span>
        <span class="stat-sep">·</span>
        <span class="stat-item">节点 <b>{{ stats.nodes }}</b></span>
        <span class="stat-sep">·</span>
        <span class="stat-item">选中 <b>{{ stats.selected }}</b></span>
        <span class="status-tip">右键节点=菜单 · 滚轮=缩放 · 双击编辑文字</span>
      </div>
      <div class="status-right">
        <div class="zoom-cluster">
          <a-button size="small" title="缩小" @click="zoomOut"><template #icon><MinusOutlined /></template></a-button>
          <span class="scale-text">{{ stats.scale }}%</span>
          <a-button size="small" title="放大" @click="zoomIn"><template #icon><PlusOutlined /></template></a-button>
        </div>
        <a-button size="small" @click="fitView">适应画布</a-button>
        <a-button size="small" @click="centerView">定位</a-button>
        <a-button size="small" @click="resetView">1:1</a-button>
        <a-button size="small" :type="miniMapVisible ? 'primary' : 'default'" @click="toggleMiniMap">小地图</a-button>
      </div>
    </footer>

    <!-- 节点右键菜单（fixed 定位，Teleport 到 body 防画布 transform 干扰） -->
    <Teleport to="body">
      <div v-if="ctxMenu.visible" class="ctx-mask" @mousedown="closeCtxMenu" @contextmenu.prevent="closeCtxMenu">
        <div class="ctx-menu" :style="{ left: `${ctxMenu.x}px`, top: `${ctxMenu.y}px` }"
          @mousedown.stop @contextmenu.stop>
          <div class="ctx-item" @click="ctxExec('INSERT_CHILD_NODE')">插入子节点</div>
          <template v-if="!ctxMenu.isRoot">
            <div class="ctx-item" @click="ctxExec('INSERT_NODE')">插入同级节点</div>
            <div class="ctx-divider"></div>
            <div class="ctx-item danger" @click="ctxExec('REMOVE_NODE')">删除节点</div>
          </template>
        </div>
      </div>
    </Teleport>

    <!-- 快捷键说明 -->
    <Teleport to="body">
      <div v-if="shortcutVisible" class="shortcut-mask" @click="shortcutVisible = false">
        <div class="shortcut-modal" @click.stop>
          <div class="shortcut-head">快捷键说明<a-button type="text" size="small" @click="shortcutVisible = false">关闭</a-button></div>
          <div class="shortcut-grid">
            <div v-for="item in SHORTCUTS" :key="item.label" class="shortcut-item">
              <span>{{ item.label }}</span><b>{{ item.key }}</b>
            </div>
          </div>
        </div>
      </div>
    </Teleport>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { message } from 'ant-design-vue';
import {
  ArrowLeftOutlined,
  BgColorsOutlined,
  DeleteOutlined,
  DownloadOutlined,
  EnterOutlined,
  LayoutOutlined,
  MinusOutlined,
  MoreOutlined,
  PartitionOutlined,
  PlusOutlined,
  QuestionCircleOutlined,
  RedoOutlined,
  SaveOutlined,
  SearchOutlined,
  SettingOutlined,
  UndoOutlined,
} from '@ant-design/icons-vue';
import type MindMap from 'simple-mind-map';
import MindMapClass from 'simple-mind-map';
import type { MindMapNode, MindMapNodeData } from 'simple-mind-map';

import { getMindmapDetailApi, saveMindmapApi } from './mindmap.api';
import {
  DEFAULT_LAYOUT,
  DEFAULT_STYLE,
  LAYOUT_OPTIONS,
  STYLE_OPTIONS,
  getStyleConfig,
  isValidLayout,
  mergeStyleConfig,
  type BaseStyleConfig,
} from './mindmap.presets';
import { installMindMapPlugins, toggleDynamicPlugin, type DynamicPluginKey } from './mindmap.plugins';
import { useSettingsStore } from '@/stores';
import { getThemeByKey } from '@/themes';

// 精简入口不注册任何插件，导出/拖拽/框选/搜索/小地图等能力全部依赖这里装配
installMindMapPlugins();

const route = useRoute();
const router = useRouter();
const settingsStore = useSettingsStore();

/**
 * 画布底色的暗色适配（2026-11-19）：simple-mind-map 的主题配置是显式色值且随文档保存，
 * 亮色外观预设（经典青绿 #fafafa 等）在暗色应用主题下会残留一大块浅色画布。
 * 这里在「外观预设」与「用户基础样式」之间插入一层运行时的暗色画布底（不写入快照）：
 * 取 :root 上桥接的 --ant-color-bg-layout 实际色值（SVG 读不到 CSS 变量，只能取字面值）；
 * 用户在基础样式面板显式改过画布背景时以用户为准。
 */
const appThemeDark = computed(() => getThemeByKey(settingsStore.themeKey).dark);

const resolveDarkCanvasBase = (): Record<string, unknown> => {
  if (!appThemeDark.value) return {};
  const value = getComputedStyle(document.documentElement).getPropertyValue('--ant-color-bg-layout').trim();
  return value ? { backgroundColor: value } : {};
};

/** 有效主题配置 = 外观预设 + 暗色画布适配（运行时） + 用户基础样式（持久化，优先级最高） */
const effectiveThemeConfig = (): Record<string, unknown> =>
  mergeStyleConfig(mergeStyleConfig(getStyleConfig(currentStyle.value), resolveDarkCanvasBase()), customBase.value);

// 应用主题切换（含从亮色切回）时同步画布，不标记文档脏
watch(
  () => settingsStore.themeKey,
  () => {
    if (!mindMap) return;
    mindMap.setThemeConfig(effectiveThemeConfig());
    refreshBaseStyleDisplay();
  },
);

const docId = route.params.id as string;
const docName = ref('');
const canvasRef = ref<HTMLDivElement>();
const saving = ref(false);
const currentLayout = ref<string>(DEFAULT_LAYOUT);
const currentStyle = ref<string>(DEFAULT_STYLE);
/** 窄屏默认收起属性面板，把宽度让给画布 */
const panelVisible = ref(window.innerWidth >= 1100);
const sections = reactive({ node: true, base: true });
const currentLayoutLabel = computed(
  () => LAYOUT_OPTIONS.find((item) => item.value === currentLayout.value)?.label ?? '逻辑图',
);
const currentStyleLabel = computed(
  () => STYLE_OPTIONS.find((item) => item.value === currentStyle.value)?.label ?? '经典青绿',
);
const toggleSection = (key: keyof typeof sections) => {
  sections[key] = !sections[key];
};
const shortcutVisible = ref(false);
const miniMapVisible = ref(false);
const painterActive = ref(false);
const searchVisible = ref(false);
const searchText = ref('');
const replaceText = ref('');
const searchInfo = reactive({ currentIndex: -1, total: 0 });
const dynamicSwitches = reactive({ richText: false, scrollbar: false });

const stats = reactive({ words: 0, nodes: 0, scale: 100, selected: 0 });
const nodeStyle = reactive({
  fontSize: 16,
  color: '#565656',
  fillColor: '#ffffff',
  borderColor: '#549688',
  borderWidth: 1,
  borderRadius: 4,
  bold: false,
});
const baseStyle = reactive({ backgroundColor: '#fafafa', lineColor: '#549688', lineWidth: 1 });
/** 只保存用户改过的基础样式差异，未改动时不写入快照 */
const customBase = ref<BaseStyleConfig>({});

const SHORTCUTS = [
  { label: '插入子节点', key: 'Tab / Insert' },
  { label: '插入同级节点', key: 'Enter' },
  { label: '插入父节点', key: 'Shift + Tab' },
  { label: '删除节点', key: 'Delete / Backspace' },
  { label: '编辑节点文字', key: 'F2 / 双击' },
  { label: '撤销 / 重做', key: 'Ctrl+Z / Ctrl+Y' },
  { label: '全选节点', key: 'Ctrl+A' },
  { label: '多选节点', key: 'Ctrl + 左键 / 右键框选' },
  { label: '复制 / 剪切 / 粘贴', key: 'Ctrl+C / X / V' },
  { label: '搜索替换', key: 'Ctrl+F' },
  { label: '放大 / 缩小', key: 'Ctrl + 滚轮' },
  { label: '适应画布', key: 'Ctrl+I' },
  { label: '回到根节点', key: 'Ctrl+Enter' },
];

let mindMap: MindMap | null = null;
/** 未保存状态：标题栏实时展示，保存成功后清空 */
const dirty = ref(false);
/** 构造/首帧渲染期间库会自行派发 data_change 等事件，不应算作用户改动 */
let dirtyEnabled = false;
let dirtyReadyTimer: number | undefined;
const markDirty = () => {
  dirty.value = true;
};
let statsTimer: number | undefined;
let miniMapTimer: number | undefined;

/** v2 快照：节点树 + 结构 + 外观 + 可选基础样式差异 */
interface MindmapSnapshot {
  version: 2;
  root: MindMapNodeData;
  layout: string;
  style: string;
  config?: BaseStyleConfig;
}

interface LoadedSnapshot {
  data?: MindMapNodeData;
  layout: string;
  style: string;
  theme?: string;
  themeConfig?: Record<string, unknown>;
  base?: BaseStyleConfig;
}

/**
 * 兼容三种历史数据：
 * 1. v2 包装：{version:2, root, layout, style, config?}
 * 2. 旧版 getData(true) 全量快照：{layout, root, theme:{template,config}, view}
 * 3. 早期只存节点树：{data:{text}, children:[]}
 * 未知或已下线的 layout 值（如历史上保存的自定义括号图）由 isValidLayout 拦下，回退默认结构。
 */
const parseSnapshot = (raw: string): LoadedSnapshot => {
  const fallback: LoadedSnapshot = { layout: DEFAULT_LAYOUT, style: DEFAULT_STYLE };
  const parsed = JSON.parse(raw) as Record<string, unknown>;
  if (!parsed || typeof parsed !== 'object') return fallback;
  const isNode = (value: unknown): value is MindMapNodeData =>
    !!value &&
    typeof value === 'object' &&
    'data' in value &&
    Array.isArray((value as MindMapNodeData).children);
  const root = parsed.root ?? parsed;
  if (!isNode(root)) return fallback;
  const style = getStyleConfig(parsed.style) === undefined ? DEFAULT_STYLE : (parsed.style as string);
  const theme = parsed.theme as { template?: string; config?: Record<string, unknown> } | undefined;
  const rawConfig = (parsed.config ?? parsed.themeConfig) as Record<string, unknown> | undefined;
  const base: BaseStyleConfig = {};
  if (rawConfig && typeof rawConfig === 'object') {
    if (typeof rawConfig.backgroundColor === 'string') base.backgroundColor = rawConfig.backgroundColor;
    if (typeof rawConfig.lineColor === 'string') base.lineColor = rawConfig.lineColor;
    if (typeof rawConfig.lineWidth === 'number') base.lineWidth = rawConfig.lineWidth;
  }
  return {
    data: root,
    layout: isValidLayout(parsed.layout) ? (parsed.layout as string) : DEFAULT_LAYOUT,
    style,
    theme: theme?.template,
    //旧全量快照/历史自定义主题配置仅在本次加载生效，保存后由外观预设接管
    themeConfig: theme?.config,
    base,
  };
};

/**
 * 富文本插件开启时库会把节点文字写成 HTML 并在 data 上打 richText 标志。
 * 这类快照必须配套注册插件才能正确渲染，否则会显示成字面 <p> 标签，
 * 因此加载时按数据自动启用插件（关闭插件时库会自动还原成纯文本）。
 */
const hasRichTextData = (node?: MindMapNodeData): boolean => {
  if (!node) return false;
  if (node.data?.richText === true) return true;
  return (node.children ?? []).some(hasRichTextData);
};

/** 状态栏统计：遍历节点树算字数与节点数，缩放取 view.scale */
const refreshStats = () => {
  if (!mindMap) return;
  const data = mindMap.getData() as MindMapNodeData;
  let words = 0;
  let nodes = 0;
  const walk = (node: MindMapNodeData) => {
    const text = typeof node?.data?.text === 'string' ? node.data.text : '';
    words += text.replace(/<[^>]*>/g, '').length;
    nodes += 1;
    (node.children ?? []).forEach(walk);
  };
  if (data) walk(data);
  stats.words = words;
  stats.nodes = nodes;
  stats.selected = mindMap.renderer?.activeNodeList?.length ?? 0;
  stats.scale = Math.round((mindMap.view?.scale ?? 1) * 100);
};

const scheduleStats = () => {
  if (statsTimer) window.clearTimeout(statsTimer);
  statsTimer = window.setTimeout(refreshStats, 60);
};

const scheduleMiniMap = () => {
  if (miniMapTimer) window.clearTimeout(miniMapTimer);
  miniMapTimer = window.setTimeout(refreshMiniMap, 160);
};

/** 从「外观预设 + 暗色适配 + 用户基础样式」回显右侧基础样式表单 */
const refreshBaseStyleDisplay = () => {
  const merged = effectiveThemeConfig();
  baseStyle.backgroundColor = (merged.backgroundColor as string) ?? '#fafafa';
  baseStyle.lineColor = (merged.lineColor as string) ?? '#549688';
  baseStyle.lineWidth = (merged.lineWidth as number) ?? 1;
};

/** 选中节点变化时回显节点样式表单 */
const syncNodeStyle = (node?: MindMapNode) => {
  if (!node) return;
  const read = <T,>(key: string, fallback: T): T => {
    const value = node.getData<T>(key);
    return value === undefined || value === null ? fallback : value;
  };
  nodeStyle.fontSize = read<number>('fontSize', 16);
  nodeStyle.color = read<string>('color', '#565656');
  nodeStyle.fillColor = read<string>('fillColor', '#ffffff');
  nodeStyle.borderColor = read<string>('borderColor', '#549688');
  nodeStyle.borderWidth = read<number>('borderWidth', 1);
  nodeStyle.borderRadius = read<number>('borderRadius', 4);
  nodeStyle.bold = read<string>('fontWeight', 'normal') === 'bold';
};

onMounted(async () => {
  if (!canvasRef.value) return;
  //加载详情（含结构与外观）
  let snapshot: LoadedSnapshot = { layout: DEFAULT_LAYOUT, style: DEFAULT_STYLE };
  try {
    const res = await getMindmapDetailApi(docId);
    if (res.code !== 200 || !res.data) {
      message.error(res.msg || '文档加载失败');
      router.replace('/onlinedoc/mindmap');
      return;
    }
    docName.value = res.data.docName;
    if (res.data.snapshot) {
      try {
        snapshot = parseSnapshot(res.data.snapshot);
      } catch {
        message.warning('快照数据解析失败，已初始化为空导图');
      }
    }
  } catch {
    message.error('文档加载失败');
    router.replace('/onlinedoc/mindmap');
    return;
  }

  currentLayout.value = snapshot.layout;
  currentStyle.value = snapshot.style;
  customBase.value = snapshot.base ?? {};
  refreshBaseStyleDisplay();
  const preset = getStyleConfig(snapshot.style) ?? {};
  const themeConfig = mergeStyleConfig(
    mergeStyleConfig({ ...preset, ...(snapshot.themeConfig ?? {}) }, resolveDarkCanvasBase()),
    customBase.value,
  );

  mindMap = new MindMapClass({
    el: canvasRef.value,
    data: snapshot.data ?? {
      data: { text: docName.value || '中心主题' },
      children: [],
    },
    layout: snapshot.layout,
    theme: snapshot.theme ?? 'default',
    themeConfig,
    //滚轮缩放（库默认 'move' 只平移画布；按住画布拖拽仍可平移）
    mousewheelAction: 'zoom',
    //左键拖画布平移、右键/ctrl+左键框选，避免与画布平移冲突
    useLeftKeySelectionRightKeyDrag: false,
    //初始展开与只读由数据驱动；编辑能力全开
    readonly: false,
  });

  // 快照里带富文本数据的历史文档，必须配套注册插件才能正确渲染
  if (hasRichTextData(snapshot.data)) {
    dynamicSwitches.richText = true;
    toggleDynamicPlugin(mindMap, 'richText', true);
  }

  mindMap.on('data_change', () => {
    if (dirtyEnabled) dirty.value = true;
    scheduleStats();
    scheduleMiniMap();
  });
  mindMap.on('layout_change', () => {
    if (dirtyEnabled) dirty.value = true;
    scheduleMiniMap();
  });
  mindMap.on('view_theme_change', () => {
    if (dirtyEnabled) dirty.value = true;
    scheduleMiniMap();
  });
  mindMap.on('view_data_change', () => {
    scheduleStats();
    scheduleMiniMap();
  });
  mindMap.on('scale', scheduleStats);
  mindMap.on('node_active', (node: MindMapNode, list: MindMapNode[]) => {
    syncNodeStyle(node ?? list?.[0]);
    scheduleStats();
  });
  mindMap.on('search_info_change', (info: { currentIndex: number; total: number }) => {
    searchInfo.currentIndex = info.currentIndex;
    searchInfo.total = info.total;
  });
  mindMap.on('painter_start', () => {
    painterActive.value = true;
  });
  mindMap.on('painter_end', () => {
    painterActive.value = false;
  });
  mindMap.on('node_contextmenu', onNodeContextmenu);
  refreshStats();
  // 等首帧渲染派发完毕后再开启脏标记，避免刚打开就显示「未保存」
  dirtyReadyTimer = window.setTimeout(() => {
    dirtyEnabled = true;
    dirty.value = false;
  }, 300);
});

onBeforeUnmount(() => {
  if (dirtyReadyTimer) window.clearTimeout(dirtyReadyTimer);
  if (statsTimer) window.clearTimeout(statsTimer);
  if (miniMapTimer) window.clearTimeout(miniMapTimer);
  mindMap?.search?.endSearch();
  mindMap?.destroy();
  mindMap = null;
});

/** 节点命令（依赖当前选中节点，未选中时库内部自行处理根节点） */
const exec = (cmd: string) => {
  mindMap?.execCommand(cmd);
};

// ---------- 节点右键菜单 ----------
const CTX_MENU_W = 140;
const CTX_MENU_H = 118;
const ctxMenu = reactive({ visible: false, x: 0, y: 0, isRoot: false });
/** 右键命中的节点实例 */
let ctxNode: MindMapNode | null = null;

const onNodeContextmenu = (e: unknown, node: MindMapNode) => {
  const ev = e as MouseEvent;
  ev.preventDefault();
  ctxNode = node;
  ctxMenu.isRoot = !!node.isRoot;
  //防止菜单溢出视口边缘
  ctxMenu.x = Math.min(ev.clientX, window.innerWidth - CTX_MENU_W - 8);
  ctxMenu.y = Math.min(ev.clientY, window.innerHeight - CTX_MENU_H - 8);
  ctxMenu.visible = true;
};

const closeCtxMenu = () => {
  ctxMenu.visible = false;
  ctxNode = null;
};

/** 右键菜单命令：显式指定目标节点，不依赖选中态（openEdit=true 让新节点直接进入文字编辑） */
const ctxExec = (cmd: 'INSERT_CHILD_NODE' | 'INSERT_NODE' | 'REMOVE_NODE') => {
  if (!mindMap || !ctxNode) return;
  if (cmd === 'REMOVE_NODE') {
    mindMap.execCommand(cmd, [ctxNode]);
  } else {
    mindMap.execCommand(cmd, true, [ctxNode]);
  }
  closeCtxMenu();
};

const changeFontSize = (delta: number) => {
  const active = mindMap?.renderer?.activeNodeList ?? [];
  if (!active.length) {
    message.warning('请先选中节点');
    return;
  }
  active.forEach((node) => {
    const current = node.getData<number>('fontSize') ?? 16;
    //库没有 SET_NODE_FONT_SIZE 命令，统一走 SET_NODE_STYLE
    mindMap?.execCommand('SET_NODE_STYLE', node, 'fontSize', Math.max(10, Math.min(64, current + delta)));
  });
};

// ---------- 节点样式面板 ----------
const applyNodeStyle = (prop: string, value: unknown) => {
  const active = mindMap?.renderer?.activeNodeList ?? [];
  if (!active.length) {
    message.warning('请先选中节点');
    return;
  }
  active.forEach((node) => mindMap?.execCommand('SET_NODE_STYLE', node, prop, value));
  scheduleMiniMap();
  dirty.value = true;
};

const onNodeFontSizeChange = (value: number | null) => {
  if (value !== null) applyNodeStyle('fontSize', Math.max(10, Math.min(64, value)));
};
const onNodeNumberChange = (prop: string, value: number | null) => {
  if (value !== null) applyNodeStyle(prop, value);
};
const onNodeColorInput = (prop: string, e: Event) => {
  applyNodeStyle(prop, (e.target as HTMLInputElement).value);
};
const onNodeBoldChange = (e: Event) => {
  applyNodeStyle('fontWeight', (e.target as HTMLInputElement).checked ? 'bold' : 'normal');
};

// ---------- 基础样式面板 ----------
const applyBaseStyle = (prop: keyof BaseStyleConfig, value: string | number) => {
  customBase.value = { ...customBase.value, [prop]: value };
  mindMap?.setThemeConfig(effectiveThemeConfig());
  scheduleMiniMap();
  dirty.value = true;
};
const onBaseColorInput = (prop: keyof BaseStyleConfig, e: Event) => {
  applyBaseStyle(prop, (e.target as HTMLInputElement).value);
};
const onBaseNumberChange = (value: number | null) => {
  if (value !== null) applyBaseStyle('lineWidth', value);
};

// ---------- 视图与状态栏 ----------
const centerView = () => {
  mindMap?.renderer.setRootNodeCenter();
};

const resetView = () => {
  if (!mindMap) return;
  mindMap.view.reset();
  mindMap.renderer.setRootNodeCenter();
  scheduleStats();
  scheduleMiniMap();
};

const fitView = () => {
  mindMap?.view.fit();
  scheduleStats();
  scheduleMiniMap();
};

const zoomIn = () => {
  mindMap?.view.enlarge();
  scheduleStats();
  scheduleMiniMap();
};

const zoomOut = () => {
  mindMap?.view.narrow();
  scheduleStats();
  scheduleMiniMap();
};

/** 切换结构：全部为库内置布局，直接走 setLayout */
const applyLayout = (value: string) => {
  if (!mindMap || !isValidLayout(value)) return;
  mindMap.setLayout(value);
  //布局重绘是异步的，重绘期间 renderer.root 可能为 null（库的 setRootNodeCenter 会解构它报错），
  //延后一拍并判空再居中
  window.setTimeout(() => {
    if (mindMap?.renderer?.root) {
      mindMap.renderer.setRootNodeCenter();
    }
  }, 60);
  dirty.value = true;
};

/** 切换外观：预设差异 + 暗色画布适配 + 用户基础样式一起下发给库 */
const applyStyle = (value: string) => {
  const config = getStyleConfig(value);
  if (!mindMap || config === undefined) return;
  mindMap.setThemeConfig(effectiveThemeConfig());
  refreshBaseStyleDisplay();
  dirty.value = true;
};

// ---------- 更多：插件开关与帮助 ----------
const handleMore = ({ key }: { key: string }) => {
  if (key === 'shortcut') {
    shortcutVisible.value = true;
    return;
  }
  if (key === 'miniMap') {
    toggleMiniMap();
    return;
  }
  if (key !== 'richText' && key !== 'scrollbar') return;
  const pluginKey = key as DynamicPluginKey;
  dynamicSwitches[pluginKey] = !dynamicSwitches[pluginKey];
  if (mindMap) toggleDynamicPlugin(mindMap, pluginKey, dynamicSwitches[pluginKey]);
  message.success(`${dynamicSwitches[pluginKey] ? '已开启' : '已关闭'}${pluginKey === 'richText' ? '富文本编辑' : '画布滚动条'}`);
};

const startPainter = () => {
  const active = mindMap?.renderer?.activeNodeList ?? [];
  if (!active.length) {
    message.warning('请先选中一个节点，再点击格式刷');
    return;
  }
  if (painterActive.value) {
    mindMap?.painter?.endPainter();
    painterActive.value = false;
  } else {
    mindMap?.painter?.startPainter();
  }
};

// ---------- 搜索替换 ----------
const openSearch = () => {
  searchVisible.value = true;
};
const closeSearch = () => {
  mindMap?.search?.endSearch();
  searchInfo.currentIndex = -1;
  searchInfo.total = 0;
  searchVisible.value = false;
};
const doSearch = () => {
  if (!mindMap?.search) return;
  if (!searchText.value.trim()) {
    mindMap.search.endSearch();
    return;
  }
  mindMap.search.search(searchText.value);
};
const searchPrev = () => {
  if (!mindMap?.search || searchInfo.total === 0) return;
  mindMap.search.jump(Math.max(0, searchInfo.currentIndex - 1));
};
const replaceOne = () => {
  if (!mindMap?.search || searchInfo.total === 0) return;
  mindMap.search.replace(replaceText.value, true);
};
const replaceAll = () => {
  if (!mindMap?.search || searchInfo.total === 0) return;
  mindMap.search.replaceAll(replaceText.value);
};

// ---------- 小地图 ----------
const MINI_W = 200;
const MINI_H = 140;
const miniMapImg = ref('');
const miniMapScale = ref(1);
const miniMapLeft = ref(0);
const miniMapTop = ref(0);
const miniMapViewBoxStyle = ref<Record<string, string>>({});
const miniMapSvgBoxStyle = computed(() => ({
  transform: `scale(${miniMapScale.value})`,
  left: `${miniMapLeft.value}px`,
  top: `${miniMapTop.value}px`,
}));

const refreshMiniMap = () => {
  if (!miniMapVisible.value || !mindMap?.miniMap) return;
  try {
    const res = mindMap.miniMap.calculationMiniMap(MINI_W, MINI_H);
    miniMapScale.value = res.miniMapBoxScale;
    miniMapLeft.value = res.miniMapBoxLeft;
    miniMapTop.value = res.miniMapBoxTop;
    miniMapViewBoxStyle.value = res.viewBoxStyle;
    // getImgUrl 内部把缩略 SVG 转成 dataURL，直接给 <img> 使用，无需 v-html
    res.getImgUrl((url) => {
      miniMapImg.value = typeof url === 'string' ? url : '';
    });
  } catch (error) {
    console.warn('[mindmap] 小地图渲染失败', error);
  }
};

const toggleMiniMap = () => {
  miniMapVisible.value = !miniMapVisible.value;
  if (miniMapVisible.value) {
    nextTick(() => refreshMiniMap());
  }
};

const onMiniMapDown = (e: MouseEvent) => {
  if (!mindMap?.miniMap) return;
  mindMap.miniMap.onMousedown(e);
  const move = (ev: MouseEvent) => mindMap?.miniMap?.onMousemove(ev);
  const up = () => {
    mindMap?.miniMap?.onMouseup();
    window.removeEventListener('mousemove', move);
    window.removeEventListener('mouseup', up);
    scheduleMiniMap();
  };
  window.addEventListener('mousemove', move);
  window.addEventListener('mouseup', up);
};

const buildSnapshot = (): MindmapSnapshot => {
  const snap: MindmapSnapshot = {
    version: 2,
    root: mindMap!.getData() as MindMapNodeData,
    layout: mindMap!.getLayout(),
    style: currentStyle.value,
  };
  if (Object.keys(customBase.value).length) snap.config = customBase.value;
  return snap;
};

const handleSave = async () => {
  if (!mindMap) return;
  saving.value = true;
  try {
    //v2 快照同时记录节点树、结构、外观与基础样式；不直接落 getData(true)，
    //其 {layout, root, theme, view} 包装结构混入 view 变换数据且格式不受控
    const snapshot = JSON.stringify(buildSnapshot());
    const res = await saveMindmapApi(docId, docName.value.trim() || '未命名导图', snapshot);
    if (res.code === 200) {
      dirty.value = false;
      message.success('保存成功！');
    } else {
      message.error(res.msg || '保存失败');
    }
  } finally {
    saving.value = false;
  }
};

/** 导出：PNG/SVG 直接下载；JSON 备份含结构与外观，可原样还原 */
const handleExport = async ({ key }: { key: string }) => {
  if (!mindMap) return;
  const name = docName.value.trim() || '思维导图';
  if (key === 'json') {
    const blob = new Blob([JSON.stringify(buildSnapshot(), null, 2)], {
      type: 'application/json;charset=utf-8',
    });
    triggerDownload(URL.createObjectURL(blob), `${name}.json`);
    return;
  }
  try {
    //第二参是 isDownload：传 true 会让库内部先自动下载一次同名文件（造成重复下载）。
    //png/svg 的返回值是 data:URL 字符串（不是 Blob），不能再包一层 Blob，
    //否则落盘内容变成 "data:image/png;base64,..." 文本，图片预览必然失败。
    const dataUrl = await mindMap.export(key as 'png' | 'svg', false, name);
    if (typeof dataUrl !== 'string' || !dataUrl.startsWith('data:')) {
      //export() 内部异常会被库吞掉（只回调 errorHandler），此处必须显式拦截
      message.error('导出失败：未获取到有效图片数据，请查看控制台日志');
      return;
    }
    triggerDownload(URL.createObjectURL(dataUrlToBlob(dataUrl)), `${name}.${key}`);
  } catch (error) {
    console.error('[mindmap] 导出失败', error);
    message.error('导出失败，请重试');
  }
};

/** data:URL → 带正确 MIME 的 Blob，保证落盘是真正的 PNG/SVG 二进制而非 base64 文本 */
const dataUrlToBlob = (dataUrl: string): Blob => {
  const comma = dataUrl.indexOf(',');
  const meta = dataUrl.slice(0, comma);
  const payload = dataUrl.slice(comma + 1);
  const semicolon = meta.indexOf(';');
  const mime = meta.slice(5, semicolon === -1 ? undefined : semicolon) || 'application/octet-stream';
  if (!/;base64/i.test(meta)) {
    return new Blob([decodeURIComponent(payload)], { type: mime });
  }
  const binary = atob(payload);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i += 1) {
    bytes[i] = binary.charCodeAt(i);
  }
  return new Blob([bytes], { type: mime });
};

const triggerDownload = (url: string, filename: string) => {
  const link = document.createElement('a');
  link.href = url;
  link.setAttribute('download', filename);
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  if (url.startsWith('blob:')) {
    //点击后立即 revoke 在部分浏览器会中断下载，延后释放
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }
};

const handleBack = () => {
  router.push('/onlinedoc/mindmap');
};
</script>

<style scoped>
.mindmap-editor {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: var(--ant-color-bg-layout, #f5f5f5);
}

/* ---------- 第一行：文档标题栏 ---------- */
.titlebar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  min-height: 52px;
  padding: 8px 16px;
  background: var(--ant-color-bg-container, #fff);
  border-bottom: 1px solid var(--ant-color-border-secondary, #f0f0f0);
}

.titlebar-left {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.back-btn {
  flex-shrink: 0;
}

.title-divider {
  width: 1px;
  height: 20px;
  flex-shrink: 0;
  background: var(--ant-color-border-secondary, #e8e8e8);
}

.doc-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  flex-shrink: 0;
  border-radius: 7px;
  color: var(--xc-primary);
  background: var(--xc-primary-bg);
  font-size: 15px;
}

.doc-title-wrap {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.doc-name-input {
  width: 240px;
  font-weight: 500;
}

.save-state {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 12px;
  color: var(--ant-color-text-tertiary, rgba(0, 0, 0, 0.45));
  white-space: nowrap;
}

.save-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #52c41a;
}

.save-state-dirty {
  color: #d46b08;
}

.save-state-dirty .save-dot {
  background: #fa8c16;
}

.toolbar-right {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}

.field-inline {
  display: flex;
  align-items: center;
  gap: 6px;
}

.field-label {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: var(--ant-color-text-secondary, rgba(0, 0, 0, 0.65));
  white-space: nowrap;
}

.layout-select {
  width: 148px;
}

.style-select {
  width: 108px;
}

/* ---------- 第二行：分组工具带 ---------- */
.ribbon {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  min-height: 44px;
  padding: 6px 16px;
  background: var(--ant-color-bg-container, #fff);
  border-bottom: 1px solid var(--ant-color-border-secondary, #f0f0f0);
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.02);
}

.toolbar-center {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
  overflow-x: auto;
  scrollbar-width: thin;
}

.tool-group {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
}

.group-label {
  margin-right: 2px;
  font-size: 11px;
  font-weight: 500;
  color: var(--ant-color-text-secondary, rgba(0, 0, 0, 0.55));
  white-space: nowrap;
}

.group-sep {
  width: 1px;
  height: 20px;
  flex-shrink: 0;
  background: var(--ant-color-border-secondary, #ededed);
}

.ribbon-tail {
  flex-shrink: 0;
}

.ribbon-help {
  font-size: 12px;
  color: var(--ant-color-text-secondary, rgba(0, 0, 0, 0.65));
}

.workspace {
  display: flex;
  flex: 1;
  min-height: 0;
}

.canvas-wrap {
  position: relative;
  flex: 1;
  min-width: 0;
  overflow: hidden;
}

.canvas {
  width: 100%;
  height: 100%;
}

.side-panel {
  display: flex;
  flex-direction: column;
  width: 300px;
  flex-shrink: 0;
  overflow-y: auto;
  background: var(--ant-color-bg-container, #fff);
  border-left: 1px solid var(--ant-color-border-secondary, #f0f0f0);
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 14px 8px;
  font-size: 14px;
  font-weight: 500;
  /* 裸文本节点不吃 antd token，暗色主题下继承浏览器默认黑字会与深底糊在一起 */
  color: var(--ant-color-text-primary, rgba(0, 0, 0, 0.88));
}

.panel-head-title {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.panel-head-title > svg {
  color: var(--xc-primary);
}

.panel-subhead {
  padding: 0 14px 12px;
  font-size: 11px;
  color: var(--ant-color-text-tertiary, rgba(0, 0, 0, 0.45));
  border-bottom: 1px solid var(--ant-color-border-secondary, #f0f0f0);
}

.panel-section {
  border-bottom: 1px solid var(--ant-color-border-secondary, #f0f0f0);
}

.section-head {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  padding: 10px 14px;
  border: 0;
  background: transparent;
  cursor: pointer;
  text-align: left;
  font-size: 13px;
  color: var(--ant-color-text-primary, rgba(0, 0, 0, 0.88));
}

.section-head:hover {
  background: var(--ant-color-bg-text-hover, rgba(0, 0, 0, 0.03));
}

.section-index {
  padding: 2px 5px;
  border-radius: 4px;
  font-size: 10px;
  letter-spacing: 0.5px;
  color: var(--xc-primary);
  background: var(--xc-primary-bg);
}

.section-name {
  font-weight: 500;
}

.section-head .panel-hint {
  margin-left: auto;
}

.section-chev {
  width: 6px;
  height: 6px;
  flex-shrink: 0;
  border-right: 1.5px solid var(--ant-color-text-tertiary, #999);
  border-bottom: 1.5px solid var(--ant-color-text-tertiary, #999);
  transform: rotate(45deg) translateY(-2px);
  transition: transform 0.18s ease;
}

.section-chev.is-collapsed {
  transform: rotate(-45deg) translateY(-1px);
}

.section-body {
  margin: 0 12px 12px;
  padding: 10px 12px;
  background: var(--ant-color-bg-layout, #fafafa);
  border: 1px solid var(--ant-color-border-secondary, #f0f0f0);
  border-radius: 8px;
}

.panel-hint {
  font-size: 11px;
  color: var(--ant-color-text-tertiary, rgba(0, 0, 0, 0.45));
}

.field-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 8px;
  font-size: 12px;
  color: var(--ant-color-text-secondary, rgba(0, 0, 0, 0.65));
}

.field-row:last-child {
  margin-bottom: 0;
}

.field-number {
  width: 96px;
}

.field-control {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.field-color {
  width: 40px;
  height: 22px;
  padding: 1px;
  border: 1px solid var(--ant-color-border-secondary, #f0f0f0);
  border-radius: 4px;
  background: transparent;
  cursor: pointer;
}

.color-value {
  min-width: 56px;
  font-family: var(--font-mono, monospace);
  font-size: 11px;
  color: var(--ant-color-text-tertiary, rgba(0, 0, 0, 0.45));
}

.field-check {
  width: 16px;
  height: 16px;
  cursor: pointer;
}

/* 只有两个分组时不再保留底部的多余分隔线 */
.panel-section:last-child {
  border-bottom: 0;
}

.canvas-meta {
  position: absolute;
  top: 12px;
  left: 12px;
  z-index: 3;
  display: flex;
  gap: 6px;
  pointer-events: none;
}

.meta-chip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 3px 9px;
  border: 1px solid var(--ant-color-border-secondary, #eaeaea);
  border-radius: 999px;
  background: var(--ant-color-bg-container, #fff);
  font-size: 11px;
  color: var(--ant-color-text-secondary, rgba(0, 0, 0, 0.65));
}

.search-panel {
  position: absolute;
  top: 12px;
  left: 50%;
  z-index: 6;
  transform: translateX(-50%);
  min-width: 400px;
  padding: 10px 12px 12px;
  background: var(--ant-color-bg-container, #fff);
  border: 1px solid var(--ant-color-border-secondary, #f0f0f0);
  border-radius: 10px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
}

.search-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
  font-size: 12px;
  font-weight: 500;
  color: var(--ant-color-text-primary, rgba(0, 0, 0, 0.88));
}

.search-head > span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.search-row {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 6px;
}

.search-row:last-child {
  margin-bottom: 0;
}

.search-input {
  width: 180px;
}

.search-count {
  min-width: 52px;
  text-align: center;
  font-size: 12px;
  color: var(--ant-color-text-secondary, rgba(0, 0, 0, 0.65));
}

.mini-map {
  position: absolute;
  right: 16px;
  bottom: 16px;
  width: 200px;
  height: 140px;
  overflow: hidden;
  background: var(--ant-color-bg-container, #fff);
  border: 1px solid var(--ant-color-border-secondary, #f0f0f0);
  border-radius: 8px;
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.14);
  cursor: crosshair;
  user-select: none;
}

.mini-map-head {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  z-index: 2;
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 26px;
  padding: 0 4px 0 9px;
  background: var(--ant-color-bg-container, #fff);
  border-bottom: 1px solid var(--ant-color-border-secondary, #f0f0f0);
  font-size: 11px;
  color: var(--ant-color-text-secondary, rgba(0, 0, 0, 0.65));
  pointer-events: none;
}

.mini-map-head button {
  pointer-events: auto;
}

.mini-map-body {
  position: absolute;
  inset: 0;
}

.svg-box {
  position: absolute;
  transform-origin: left top;
}

.svg-box img {
  display: block;
  pointer-events: none;
}

.window-box {
  position: absolute;
  border: 2px solid #e24b4a;
  background: rgba(226, 75, 74, 0.16);
  pointer-events: none;
}

.mini-map-title {
  position: absolute;
  left: 8px;
  bottom: 4px;
  z-index: 2;
  font-size: 11px;
  color: var(--ant-color-text-tertiary, rgba(0, 0, 0, 0.45));
  pointer-events: none;
}

.status-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  height: 40px;
  padding: 0 16px;
  background: var(--ant-color-bg-container, #fff);
  border-top: 1px solid var(--ant-color-border-secondary, #f0f0f0);
  font-size: 12px;
  color: var(--ant-color-text-secondary, rgba(0, 0, 0, 0.65));
}

.status-left {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  white-space: nowrap;
}

.stat-item b {
  font-weight: 500;
  color: var(--ant-color-text-primary, rgba(0, 0, 0, 0.88));
}

.stat-sep {
  color: var(--ant-color-border-secondary, #d9d9d9);
}

.status-tip {
  margin-left: 12px;
  padding-left: 14px;
  border-left: 1px solid var(--ant-color-border-secondary, #ededed);
  overflow: hidden;
  text-overflow: ellipsis;
  font-size: 11px;
  color: var(--ant-color-text-tertiary, rgba(0, 0, 0, 0.45));
}

.status-right {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-shrink: 0;
}

.zoom-cluster {
  display: flex;
  align-items: center;
  gap: 2px;
  padding: 0 2px;
  border: 1px solid var(--ant-color-border-secondary, #e8e8e8);
  border-radius: 6px;
}

.zoom-cluster :deep(.ant-btn) {
  border: 0;
  box-shadow: none;
}

.scale-text {
  min-width: 46px;
  text-align: center;
  font-variant-numeric: tabular-nums;
}

@media (max-width: 1280px) {
  .field-label {
    display: none;
  }

  .doc-name-input {
    width: 190px;
  }

  .status-tip {
    display: none;
  }
}

@media (max-width: 960px) {
  .titlebar {
    flex-wrap: wrap;
  }

  .toolbar-right {
    flex-wrap: wrap;
  }

  .side-panel {
    width: 260px;
  }

  .group-label {
    display: none;
  }
}

/* 节点右键菜单（Teleport 到 body，元素仍带 scoped 属性） */
.ctx-mask {
  position: fixed;
  inset: 0;
  z-index: 1000;
}

.ctx-menu {
  position: fixed;
  min-width: 132px;
  padding: 4px;
  background: var(--ant-color-bg-container, #fff);
  border: 1px solid var(--ant-color-border-secondary, #f0f0f0);
  border-radius: 8px;
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.12);
}

.ctx-item {
  padding: 6px 12px;
  border-radius: 4px;
  font-size: 13px;
  color: var(--ant-color-text, rgba(0, 0, 0, 0.88));
  cursor: pointer;
  white-space: nowrap;
}

.ctx-item:hover {
  background: var(--ant-color-bg-text-hover, rgba(0, 0, 0, 0.06));
}

.ctx-item.danger {
  color: var(--ant-color-error, #ff4d4f);
}

.ctx-divider {
  height: 1px;
  margin: 4px 8px;
  background: var(--ant-color-border-secondary, #f0f0f0);
}

.shortcut-mask {
  position: fixed;
  inset: 0;
  z-index: 1100;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(0, 0, 0, 0.35);
}

.shortcut-modal {
  width: 520px;
  max-height: 70vh;
  overflow-y: auto;
  padding: 12px 16px;
  background: var(--ant-color-bg-container, #fff);
  border-radius: 10px;
}

.shortcut-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 14px;
  font-weight: 500;
  margin-bottom: 10px;
  /* 弹窗 Teleport 到 body，裸文本继承 body 默认黑字，暗色主题下必须与背景解耦 */
  color: var(--ant-color-text-primary, rgba(0, 0, 0, 0.88));
}

.shortcut-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 6px 20px;
}

.shortcut-item {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  padding: 4px 0;
  font-size: 12px;
  color: var(--ant-color-text, rgba(0, 0, 0, 0.88));
  border-bottom: 1px solid var(--ant-color-border-secondary, #f0f0f0);
}

.shortcut-item b {
  font-weight: 400;
  color: var(--ant-color-text-tertiary, rgba(0, 0, 0, 0.45));
}
</style>
