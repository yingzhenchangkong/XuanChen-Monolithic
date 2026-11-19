<template>
  <div class="diagram-editor">
    <!-- 顶部第一层：文档信息 + 主操作 -->
    <div class="toolbar">
      <div class="toolbar-top">
        <div class="toolbar-left">
          <a-button size="small" type="text" class="back-btn" @click="handleBack">
            <template #icon><ArrowLeftOutlined /></template>返回
          </a-button>
          <span class="top-divider"></span>
          <ApartmentOutlined class="doc-icon" />
          <a-input v-model:value="docName" size="small" class="doc-name-input" :maxlength="100"
            placeholder="未命名流程图" @change="dirty = true" />
          <span v-if="dirty" class="dirty-tip" title="有未保存的改动">● 未保存</span>
          <span v-else class="saved-tip">已保存</span>
        </div>
        <div class="toolbar-right">
          <a-dropdown>
            <a-button size="small">
              <template #icon><DownloadOutlined /></template>导出
            </a-button>
            <template #overlay>
              <a-menu @click="handleExport">
                <a-menu-item key="png">PNG 图片</a-menu-item>
                <a-menu-item key="svg">SVG 矢量</a-menu-item>
                <a-menu-item key="json">JSON 备份（含设置）</a-menu-item>
              </a-menu>
            </template>
          </a-dropdown>
          <a-button size="small" type="primary" :loading="saving" @click="handleSave">
            <template #icon><SaveOutlined /></template>保存
          </a-button>
        </div>
      </div>

      <!-- 顶部第二层：按功能分组的命令条 -->
      <div class="toolbar-center">
        <div class="ribbon">
          <div class="ribbon-group">
            <div class="ribbon-buttons">
              <a-tooltip title="撤销（Ctrl+Z）">
                <a-button class="ribbon-btn" type="text" @click="graph?.undo()"><UndoOutlined /><span>撤销</span></a-button>
              </a-tooltip>
              <a-tooltip title="重做（Ctrl+Y）">
                <a-button class="ribbon-btn" type="text" @click="graph?.redo()"><RedoOutlined /><span>重做</span></a-button>
              </a-tooltip>
            </div>
            <div class="ribbon-label">历史</div>
          </div>

          <div class="ribbon-group">
            <div class="ribbon-buttons">
              <a-tooltip title="复制（Ctrl+C）">
                <a-button class="ribbon-btn" type="text" @click="copySelected(false)"><CopyOutlined /><span>复制</span></a-button>
              </a-tooltip>
              <a-tooltip title="剪切（Ctrl+X）">
                <a-button class="ribbon-btn" type="text" @click="copySelected(true)"><ScissorOutlined /><span>剪切</span></a-button>
              </a-tooltip>
              <a-tooltip title="粘贴（Ctrl+V）">
                <a-button class="ribbon-btn" type="text" @click="pasteClipboard()"><SnippetsOutlined /><span>粘贴</span></a-button>
              </a-tooltip>
              <a-tooltip title="创建副本（Ctrl+D）">
                <a-button class="ribbon-btn" type="text" @click="duplicateSelected"><BlockOutlined /><span>副本</span></a-button>
              </a-tooltip>
              <a-tooltip title="格式刷：选中源节点后点击，再点目标节点">
                <a-button class="ribbon-btn" :class="{ active: painterActive }" type="text" @click="startPainter">
                  <FormatPainterOutlined /><span>格式刷</span>
                </a-button>
              </a-tooltip>
            </div>
            <div class="ribbon-label">剪贴板</div>
          </div>

          <div class="ribbon-group">
            <div class="ribbon-buttons">
              <a-dropdown>
                <a-button class="ribbon-btn" type="text"><AppstoreOutlined /><span>排列</span></a-button>
                <template #overlay>
                  <a-menu @click="handleArrange">
                    <a-menu-item key="align-left">左对齐</a-menu-item>
                    <a-menu-item key="align-center">水平居中</a-menu-item>
                    <a-menu-item key="align-right">右对齐</a-menu-item>
                    <a-menu-divider />
                    <a-menu-item key="align-top">顶对齐</a-menu-item>
                    <a-menu-item key="align-middle">垂直居中</a-menu-item>
                    <a-menu-item key="align-bottom">底对齐</a-menu-item>
                    <a-menu-divider />
                    <a-menu-item key="distribute-h">水平等距分布</a-menu-item>
                    <a-menu-item key="distribute-v">垂直等距分布</a-menu-item>
                    <a-menu-item key="same-width">统一宽度</a-menu-item>
                    <a-menu-item key="same-height">统一高度</a-menu-item>
                    <a-menu-divider />
                    <a-menu-item key="to-front">置于顶层</a-menu-item>
                    <a-menu-item key="to-back">置于底层</a-menu-item>
                    <a-menu-item key="lock">锁定选中（禁止拖动）</a-menu-item>
                    <a-menu-item key="unlock">解锁选中</a-menu-item>
                  </a-menu>
                </template>
              </a-dropdown>
              <a-tooltip title="编辑选中图形文字（F2 / 双击）">
                <a-button class="ribbon-btn" type="text" @click="editSelectedLabel"><EditOutlined /><span>文字</span></a-button>
              </a-tooltip>
              <a-tooltip title="删除选中（Delete）">
                <a-button class="ribbon-btn danger" type="text" @click="removeSelected"><DeleteOutlined /><span>删除</span></a-button>
              </a-tooltip>
            </div>
            <div class="ribbon-label">排列编辑</div>
          </div>

          <div class="ribbon-group">
            <div class="ribbon-buttons">
              <a-tooltip title="搜索与替换（Ctrl+F）">
                <a-button class="ribbon-btn" type="text" @click="openSearch"><SearchOutlined /><span>搜索</span></a-button>
              </a-tooltip>
              <a-tooltip title="显示/隐藏属性面板">
                <a-button class="ribbon-btn" :class="{ active: panelVisible }" type="text"
                  @click="panelVisible = !panelVisible"><SettingOutlined /><span>属性</span></a-button>
              </a-tooltip>
              <a-dropdown>
                <a-button class="ribbon-btn" type="text"><MoreOutlined /><span>更多</span></a-button>
                <template #overlay>
                  <a-menu @click="handleMore">
                    <a-menu-item key="import">导入 JSON 备份</a-menu-item>
                    <a-menu-item key="shortcut">快捷键说明</a-menu-item>
                    <a-menu-item key="tips">操作提示</a-menu-item>
                    <a-menu-item key="miniMap">{{ miniMapVisible ? '隐藏' : '显示' }}小地图</a-menu-item>
                    <a-menu-item key="grid">{{ canvasOptions.gridVisible ? '隐藏' : '显示' }}网格</a-menu-item>
                    <a-menu-item key="snapline">{{ canvasOptions.snapline ? '关闭' : '开启' }}对齐参考线</a-menu-item>
                    <a-menu-divider />
                    <a-menu-item key="selectAll">全选图形</a-menu-item>
                    <a-menu-item key="clear">清空画布</a-menu-item>
                  </a-menu>
                </template>
              </a-dropdown>
            </div>
            <div class="ribbon-label">查找视图</div>
          </div>
        </div>
      </div>
    </div>

    <!-- 主体：左侧图形库（可折叠） + 画布 + 右侧属性面板 -->
    <div class="workspace">
      <div class="stencil-dock" :class="{ collapsed: !stencilVisible }">
        <div ref="stencilRef" class="stencil"></div>
      </div>
      <button v-if="stencilVisible" type="button" class="dock-toggle" title="收起图形库"
        @click="stencilVisible = false"><LeftOutlined /></button>
      <button v-else type="button" class="dock-rail dock-rail-left" title="展开图形库"
        @click="stencilVisible = true"><RightOutlined /></button>

      <div class="canvas-wrap" @contextmenu.prevent>
        <div ref="canvasRef" class="canvas"></div>

        <!-- 搜索替换浮层 -->
        <div v-if="searchVisible" class="search-panel">
          <div class="search-row">
            <a-input v-model:value="searchText" size="small" class="search-input" placeholder="搜索节点 / 连线文字"
              allow-clear @pressEnter="doSearch(1)" @change="resetSearchIndex" />
            <span class="search-count">{{ searchInfo.total ? `${searchInfo.currentIndex + 1}/${searchInfo.total}` : '无匹配' }}</span>
            <a-button size="small" @click="doSearch(-1)">上一个</a-button>
            <a-button size="small" @click="doSearch(1)">下一个</a-button>
            <a-button size="small" type="text" @click="closeSearch">×</a-button>
          </div>
          <div class="search-row">
            <a-input v-model:value="replaceText" size="small" class="search-input" placeholder="替换为" allow-clear />
            <a-button size="small" @click="replaceOne">替换</a-button>
            <a-button size="small" @click="replaceAll">全部替换</a-button>
          </div>
        </div>

        <!-- 小地图 -->
        <DiagramMiniMap v-if="miniMapVisible" :graph="graphRef" />

        <!-- 可关闭的一次性操作引导 -->
        <div v-if="tipsVisible" class="hotkey-tip">
          <div class="tip-head">
            <QuestionCircleOutlined /> 操作提示
            <button type="button" class="tip-close" aria-label="关闭提示" @click="closeTips">×</button>
          </div>
          <div class="tip-body">
            <p>拖左侧图形到画布，拖动端口连线</p>
            <p>Ctrl/Shift 点选 · Shift 拖拽框选 · 双击改字</p>
            <p>滚轮缩放 · 支持拖入 / 粘贴图片</p>
          </div>
        </div>
      </div>

      <DiagramInspector
        v-show="panelVisible"
        :graph="graphRef"
        :selected="selectedCells"
        :canvas="canvasOptions"
        :edge-style="edgeDefaults"
        :theme="currentTheme"
        @dirty="dirty = true"
        @changed="refreshStats"
        @toggle-panel="panelVisible = false"
        @shortcut="shortcutVisible = true"
        @theme="applyThemeById"
        @apply-edge-all="applyEdgeToAll"
        @patch-canvas="patchCanvas"
        @patch-edge="patchEdge"
      />
      <!-- 属性面板收起后，从画布右上角快速展开 -->
      <button v-if="!panelVisible" type="button" class="dock-rail dock-rail-right" @click="panelVisible = true">
        <SettingOutlined /> 属性
      </button>
    </div>

    <!-- 底部状态栏 -->
    <div class="status-bar">
      <div class="status-left">
        节点 <b>{{ stats.nodes }}</b> · 连线 <b>{{ stats.edges }}</b> · 选中 <b>{{ stats.selected }}</b>
        <span v-if="painterActive" class="status-hint">· 格式刷已激活，请点击目标节点</span>
      </div>
      <div class="status-right">
        <div class="zoom-group">
          <button type="button" @click="zoom(-0.1)" title="缩小">−</button>
          <span class="scale-text">{{ stats.scale }}%</span>
          <button type="button" @click="zoom(0.1)" title="放大">＋</button>
        </div>
        <button type="button" class="status-btn" @click="zoomToFit">适应画布</button>
        <button type="button" class="status-btn" @click="zoomReset">1:1</button>
        <span class="status-divider"></span>
        <button type="button" class="status-btn" :class="{ on: canvasOptions.gridVisible }"
          @click="patchCanvas({ gridVisible: !canvasOptions.gridVisible }); dirty = true">网格</button>
        <button type="button" class="status-btn" :class="{ on: miniMapVisible }"
          @click="miniMapVisible = !miniMapVisible">小地图</button>
        <button type="button" class="status-btn icon-only" title="查看操作提示"
          @click="tipsVisible = true">?</button>
      </div>
    </div>

    <!-- 文字编辑弹窗 -->
    <a-modal v-model:open="labelOpen" title="编辑文字" @ok="confirmLabel">
      <a-textarea v-model:value="labelText" placeholder="输入节点/连线文字" :rows="3" :maxlength="200" />
    </a-modal>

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

    <input ref="importInputRef" type="file" accept=".json,application/json" class="hidden-file"
      @change="onImportFile" />
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, reactive, ref, shallowRef, watch } from 'vue';
import { onBeforeRouteLeave, useRoute, useRouter } from 'vue-router';
import { message, Modal } from 'ant-design-vue';
import {
  ApartmentOutlined, AppstoreOutlined, ArrowLeftOutlined, BlockOutlined, CopyOutlined,
  DeleteOutlined, DownloadOutlined, EditOutlined, FormatPainterOutlined, LeftOutlined,
  MoreOutlined, QuestionCircleOutlined, RedoOutlined, RightOutlined, SaveOutlined,
  ScissorOutlined, SearchOutlined, SettingOutlined, SnippetsOutlined, UndoOutlined,
} from '@ant-design/icons-vue';
// x6 v3：全部插件（Export/History/Keyboard/Selection/Snapline/Stencil 等）已并入主包统一导出，
// 不再需要 @antv/x6-plugin-* 独立包（见 https://x6.antv.antgroup.com/zh/tutorial/update）
import { Cell, Edge, Export, Graph, History, Keyboard, Node, Selection, Snapline, Stencil } from '@antv/x6';
import type { EdgeMetadata, NodeMetadata } from '@antv/x6';
import { useAuthStore, useSettingsStore } from '@/stores';
import { getThemeByKey } from '@/themes';
import type { Result } from '@/types/api';
import { getImageView } from '@/utils/ImageUtil';
import { getDiagramDetailApi, saveDiagramApi } from './diagram.api';
import DiagramInspector from './DiagramInspector.vue';
import DiagramMiniMap from './DiagramMiniMap.vue';
import {
  COLOR_THEMES,
  DEFAULT_CANVAS,
  DEFAULT_EDGE,
  DEFAULT_META,
  PORTS,
  SHAPE_GROUPS,
  SHORTCUTS,
  applyEdgeStyle,
  applyTheme,
  getCellText,
  readEdgeStyle,
  registerDiagramShapes,
  setCellText,
  type CanvasOptions,
  type DiagramMeta,
  type EdgeStyle,
} from './diagram.presets';

const route = useRoute();
const router = useRouter();

const docId = route.params.id as string;
const docName = ref('');
const canvasRef = ref<HTMLDivElement>();
const stencilRef = ref<HTMLDivElement>();
const importInputRef = ref<HTMLInputElement>();
const saving = ref(false);
const dirty = ref(false);
const panelVisible = ref(true);
const miniMapVisible = ref(false);
const stencilVisible = ref(true);
const TIPS_KEY = 'xc-diagram-tips-dismissed';
const tipsVisible = ref(true);
try {
  tipsVisible.value = localStorage.getItem(TIPS_KEY) !== '1';
} catch { /* 隐私模式下 localStorage 不可用，按首次进入处理 */ }
const closeTips = () => {
  tipsVisible.value = false;
  try { localStorage.setItem(TIPS_KEY, '1'); } catch { /* 隐私模式下忽略 */ }
};
const searchVisible = ref(false);
const shortcutVisible = ref(false);
const painterActive = ref(false);
const labelOpen = ref(false);
const labelText = ref('');
const currentTheme = ref(DEFAULT_META.theme);

/** 命令式引用（编辑器内部操作）与响应式引用（传给子组件）保持同步 */
let graph: Graph | null = null;
const graphRef = shallowRef<Graph | null>(null);
let stencil: Stencil | null = null;
let snapline: Snapline | null = null;

const selectedCells = shallowRef<Cell[]>([]);
const stats = reactive({ nodes: 0, edges: 0, selected: 0, scale: 100 });
const canvasOptions = reactive<CanvasOptions>({ ...DEFAULT_CANVAS });
const edgeDefaults = reactive<EdgeStyle>({ ...DEFAULT_EDGE });

const settingsStore = useSettingsStore();
/** 应用主题是否暗色（墨夜/科技/暖夜），切主题时画布底色/网格随之刷新 */
const appThemeDark = () => getThemeByKey(settingsStore.themeKey).dark;

/** 画布是 SVG 环境，CSS 变量不可用，只能取 :root 桥接变量的字面色值 */
const rootColorVar = (name: string, fallback: string): string => {
  const value = getComputedStyle(document.documentElement).getPropertyValue(name).trim();
  return value || fallback;
};

/** 运行时画布背景：用户显式设置过背景色（≠默认值）随文档；否则暗色主题注入深色底。不写入快照 */
function effectiveBackgroundColor(): string {
  if (canvasOptions.backgroundColor !== DEFAULT_CANVAS.backgroundColor) return canvasOptions.backgroundColor;
  if (appThemeDark()) return rootColorVar('--ant-color-bg-layout', canvasOptions.backgroundColor);
  return canvasOptions.backgroundColor;
}

/** 网格点色：亮色浅灰点阵；暗色换半透明白微点（固定亮灰在深底上过亮，固定暗灰在三种暗底色调不同） */
function effectiveGridColor(): string {
  return appThemeDark() ? 'rgba(255, 255, 255, 0.16)' : '#dce1ea';
}

const searchText = ref('');
const replaceText = ref('');
const searchInfo = reactive({ currentIndex: -1, total: 0 });
let searchMatches: Cell[] = [];
let clipboard: Record<string, unknown>[] = [];
let pasteCount = 0;
let editingCell: Cell | null = null;
let painterSource: Node | null = null;
/** 加载快照 / 导入时屏蔽脏标记；初始化完成前所有模型事件都不算用户改动 */
let suppressDirty = false;
let ready = false;

// ---------------- 图片拖入 / 粘贴 ----------------
const IMAGE_MIME_RE = /^image\//;
const dragHasFiles = (e: DragEvent): boolean =>
  Array.from(e.dataTransfer?.types ?? []).includes('Files');

/** 上传图片到文件中心，成功返回可直接访问的完整 URL，失败返回 null */
const uploadImage = async (file: File): Promise<string | null> => {
  const formData = new FormData();
  formData.append('file', file, file.name);
  formData.append('customPath', 'diagram');
  try {
    const token = useAuthStore().getToken();
    const resp = await fetch(import.meta.env.APP_BASE_URL + import.meta.env.APP_FILE_UPLOAD_PATH, {
      method: 'POST',
      headers: token ? { 'XC-ACCESS-TOKEN': token } : undefined,
      body: formData,
    });
    const res = (await resp.json()) as Result<string | null>;
    if (res.code === 200) {
      const url = getImageView((res.data ?? res.msg) as string);
      if (url) return url;
    }
    message.error(res.msg || '图片上传失败');
  } catch {
    message.error('图片上传失败，请检查网络或重新登录');
  }
  return null;
};

/** 在画布插入图片节点：保持原始宽高比缩放到 240x180 以内 */
const insertImageNode = (url: string, clientX?: number, clientY?: number) => {
  if (!graph) return;
  const img = new Image();
  img.onload = () => {
    if (!graph) return;
    const naturalW = img.width || 240;
    const naturalH = img.height || 180;
    const scale = Math.min(1, 240 / naturalW, 180 / naturalH);
    const w = Math.max(40, Math.round(naturalW * scale));
    const h = Math.max(30, Math.round(naturalH * scale));
    let cx = clientX;
    let cy = clientY;
    if (cx == null || cy == null) {
      const rect = canvasRef.value?.getBoundingClientRect();
      cx = rect ? rect.left + rect.width / 2 : window.innerWidth / 2;
      cy = rect ? rect.top + rect.height / 2 : window.innerHeight / 2;
    }
    const local = graph.clientToLocal(cx!, cy!);
    graph.addNode({
      shape: 'image',
      x: local.x - w / 2,
      y: local.y - h / 2,
      width: w,
      height: h,
      imageUrl: url,
      ports: PORTS,
      zIndex: 1,
    });
    message.success('图片已插入画布，记得保存');
  };
  img.onerror = () => message.error('图片加载失败');
  img.src = url;
};

const onDocumentDragOver = (e: DragEvent) => {
  // 必须阻止默认行为，否则浏览器不会派发 drop 事件
  if (dragHasFiles(e)) e.preventDefault();
};

const onDocumentDrop = (e: DragEvent) => {
  if (!dragHasFiles(e)) return;
  // 兜底：不阻止默认行为会被浏览器导航到被拖入的图片
  e.preventDefault();
  const files = Array.from(e.dataTransfer?.files ?? []);
  const images = files.filter((f) => IMAGE_MIME_RE.test(f.type));
  if (!images.length) {
    message.warning('仅支持拖入图片文件（jpg/png 等）');
    return;
  }
  images.forEach(async (file, index) => {
    const url = await uploadImage(file);
    if (url) insertImageNode(url, e.clientX + index * 24, e.clientY + index * 24);
  });
};

const onDocumentPaste = (e: ClipboardEvent) => {
  const item = Array.from(e.clipboardData?.items ?? []).find((it) => IMAGE_MIME_RE.test(it.type));
  const file = item?.getAsFile();
  if (!file) return;
  e.preventDefault();
  void (async () => {
    const url = await uploadImage(file);
    if (url) insertImageNode(url);
  })();
};

// ---------------- 生命周期 ----------------
onMounted(async () => {
  registerDiagramShapes();

  // 加载详情
  let snapshotData: Record<string, unknown> | undefined;
  try {
    const res = await getDiagramDetailApi(docId);
    if (res.code !== 200 || !res.data) {
      message.error(res.msg || '文档加载失败');
      router.replace('/onlinedoc/diagram');
      return;
    }
    docName.value = res.data.docName;
    if (res.data.snapshot) {
      try {
        snapshotData = JSON.parse(res.data.snapshot) as Record<string, unknown>;
      } catch {
        message.warning('快照数据解析失败，已初始化为空画布');
      }
    }
  } catch {
    message.error('文档加载失败');
    router.replace('/onlinedoc/diagram');
    return;
  }

  if (!canvasRef.value) return;
  const g = new Graph({
    container: canvasRef.value,
    grid: {
      size: canvasOptions.gridSize,
      visible: canvasOptions.gridVisible,
      // 默认的 #aaaaaa 点阵太抢眼，降低对比度让图形成为视觉主体；暗色主题运行时换微白点
      args: { color: effectiveGridColor(), thickness: 1 },
    },
    background: { color: effectiveBackgroundColor() },
    mousewheel: { enabled: true, minScale: 0.4, maxScale: 2.5 },
    panning: { enabled: true, eventTypes: ['leftMouseDown', 'rightMouseDown'] },
    // 锁定的节点不可拖动（锁定状态存 cell.data，随 graph.toJSON() 一并落库）
    interacting: (cellView) => {
      if (!cellView.cell.isNode()) return true;
      const data = cellView.cell.getData() as { locked?: boolean } | undefined;
      return !data?.locked;
    },
    connecting: {
      router: 'orth',
      connector: { name: 'rounded', args: { radius: 8 } },
      anchor: 'center',
      connectionPoint: 'anchor',
      allowBlank: false,
      allowLoop: false,
      allowNode: false,
      allowEdge: false,
      snap: { radius: 24 },
      highlight: true,
      createEdge: (): Edge => {
        // 回调执行时画布已挂载，用响应式引用避免初始化器自引用导致的隐式 any
        const current = graphRef.value;
        if (!current) throw new Error('画布尚未初始化');
        const edge = current.createEdge({ shape: 'flow-edge' });
        applyEdgeStyle(edge, edgeDefaults);
        return edge;
      },
    },
    highlighting: {
      magnetAdsorbed: { name: 'stroke', args: { attrs: { fill: '#5F95FF', stroke: '#5F95FF' } } },
    },
  });
  snapline = new Snapline();
  g.use(snapline)
    .use(new History({ enabled: true }))
    .use(new Keyboard({ enabled: true }))
    .use(new Selection({
      enabled: true,
      multiple: true,
      multipleSelectionModifiers: ['ctrl', 'meta', 'shift'],
      rubberband: true,
      // 只有按住 Shift 拖拽空白才框选，普通左键拖拽仍用于平移画布
      modifiers: 'shift',
      showEdgeSelectionBox: true,
    }))
    .use(new Export());
  snapline.toggleEnabled(canvasOptions.snapline);
  graph = g;
  graphRef.value = g;

  const markDirty = () => { if (ready && !suppressDirty) dirty.value = true; };
  const onModelChange = () => { markDirty(); refreshStats(); };
  ['cell:added', 'cell:removed', 'node:moved', 'edge:connected',
    'cell:change:attrs', 'cell:change:labels', 'cell:change:position', 'cell:change:size',
    'cell:change:router', 'cell:change:connector', 'history:undo', 'history:redo'].forEach((name) => {
      g.on(name as 'cell:added', onModelChange);
    });
  g.on('selection:changed', ({ selected }: { selected: Cell[] }) => {
    selectedCells.value = selected;
    stats.selected = selected.length;
  });
  g.on('cell:dblclick', ({ cell }: { cell: Cell }) => {
    editingCell = cell;
    labelText.value = getCellText(cell);
    labelOpen.value = true;
  });
  g.on('cell:click', ({ cell }: { cell: Cell }) => {
    if (painterActive.value) applyPainter(cell);
  });
  g.on('edge:connected', ({ edge }: { edge: Edge }) => {
    // 新连线统一套用当前默认样式（含用户改过的线型/箭头/颜色）
    applyEdgeStyle(edge, edgeDefaults);
  });
  g.on('scale', () => {
    stats.scale = Math.round(g.zoom() * 100);
  });

  // 加载快照（兼容旧版：无 diagramMeta 时全部走默认值）
  if (snapshotData) {
    const meta = normalizeMeta(snapshotData.diagramMeta);
    Object.assign(canvasOptions, meta.canvas);
    Object.assign(edgeDefaults, meta.edge);
    currentTheme.value = meta.theme;
    const { diagramMeta: _ignored, ...graphData } = snapshotData;
    suppressDirty = true;
    try {
      g.fromJSON(graphData as Parameters<Graph['fromJSON']>[0]);
    } catch {
      message.warning('快照数据不完整，已初始化为空画布');
    }
    // cleanHistory 会派发 history:change，必须留在屏蔽区间内
    g.cleanHistory();
    suppressDirty = false;
    dirty.value = false;
    // 清理因旧快照留下的重复 meta 字段引用
    void _ignored;
  }
  applyCanvasOptions();
  initStencil();
  refreshStats();
  setTimeout(() => g.centerContent(), 100);
  // 初始化期间（含 X6 异步渲染 / 插件自发的模型事件）不计入用户改动
  setTimeout(() => { ready = true; }, 400);

  document.addEventListener('dragover', onDocumentDragOver);
  document.addEventListener('drop', onDocumentDrop);
  document.addEventListener('paste', onDocumentPaste);
  document.addEventListener('keydown', onKeyDown);
  window.addEventListener('beforeunload', onBeforeUnload);
});

onBeforeUnmount(() => {
  document.removeEventListener('dragover', onDocumentDragOver);
  document.removeEventListener('drop', onDocumentDrop);
  document.removeEventListener('paste', onDocumentPaste);
  document.removeEventListener('keydown', onKeyDown);
  window.removeEventListener('beforeunload', onBeforeUnload);
  graph?.dispose();
  graph = null;
  graphRef.value = null;
  stencil?.dispose?.();
  stencil = null;
  snapline = null;
});

onBeforeRouteLeave((_to, _from, next) => {
  if (!dirty.value) {
    next();
    return;
  }
  Modal.confirm({
    title: '有未保存的修改',
    content: '离开将丢失本次改动，确定离开吗？',
    okText: '放弃修改并离开',
    cancelText: '继续编辑',
    onOk: () => next(),
    onCancel: () => next(false),
  });
});

const onBeforeUnload = (e: BeforeUnloadEvent) => {
  if (!dirty.value) return;
  e.preventDefault();
  e.returnValue = '';
};

/** 快照里的编辑器设置：字段缺失/类型异常时回退默认值 */
function normalizeMeta(raw: unknown): DiagramMeta {
  const meta = (raw && typeof raw === 'object' ? raw : {}) as Partial<DiagramMeta>;
  const canvas = (meta.canvas && typeof meta.canvas === 'object' ? meta.canvas : {}) as Partial<CanvasOptions>;
  const edge = (meta.edge && typeof meta.edge === 'object' ? meta.edge : {}) as Partial<EdgeStyle>;
  return {
    version: 2,
    canvas: {
      backgroundColor: typeof canvas.backgroundColor === 'string' ? canvas.backgroundColor : DEFAULT_CANVAS.backgroundColor,
      gridVisible: typeof canvas.gridVisible === 'boolean' ? canvas.gridVisible : DEFAULT_CANVAS.gridVisible,
      gridSize: [10, 20, 40].includes(Number(canvas.gridSize)) ? Number(canvas.gridSize) : DEFAULT_CANVAS.gridSize,
      snapline: typeof canvas.snapline === 'boolean' ? canvas.snapline : DEFAULT_CANVAS.snapline,
    },
    edge: {
      router: typeof edge.router === 'string' ? edge.router : DEFAULT_EDGE.router,
      connector: typeof edge.connector === 'string' ? edge.connector : DEFAULT_EDGE.connector,
      stroke: typeof edge.stroke === 'string' ? edge.stroke : DEFAULT_EDGE.stroke,
      strokeWidth: typeof edge.strokeWidth === 'number' ? edge.strokeWidth : DEFAULT_EDGE.strokeWidth,
      dash: typeof edge.dash === 'string' ? edge.dash : DEFAULT_EDGE.dash,
      sourceMarker: typeof edge.sourceMarker === 'string' ? edge.sourceMarker : DEFAULT_EDGE.sourceMarker,
      targetMarker: typeof edge.targetMarker === 'string' ? edge.targetMarker : DEFAULT_EDGE.targetMarker,
    },
    theme: typeof meta.theme === 'string' && COLOR_THEMES.some((t) => t.id === meta.theme)
      ? meta.theme : DEFAULT_META.theme,
  };
}

/** 画布设置生效（背景 / 网格 / 对齐线）。背景与网格走运行时主题适配值（见 effectiveBackgroundColor） */
function applyCanvasOptions() {
  const g = graph;
  if (!g) return;
  g.drawBackground({ color: effectiveBackgroundColor() });
  g.drawGrid({ args: { color: effectiveGridColor(), thickness: 1 } });
  g.setGridSize(canvasOptions.gridSize);
  if (canvasOptions.gridVisible) g.showGrid();
  else g.hideGrid();
  snapline?.toggleEnabled(canvasOptions.snapline);
}

watch(canvasOptions, applyCanvasOptions, { deep: true });

/** 切换应用主题时刷新画布底色与网格（运行时适配，不标脏、不写入快照） */
watch(() => settingsStore.themeKey, () => {
  if (graph) applyCanvasOptions();
});

/** 左右面板折叠会改变画布宽度；等 0.18s 宽度过渡结束后同步 X6 尺寸。
 *  X6 初始化时把宽高写成容器 inline style，所以必须取 .canvas-wrap 的新尺寸，
 *  不能用已被写死的 canvas.clientWidth。 */
watch([stencilVisible, panelVisible], () => {
  window.setTimeout(() => {
    const wrap = canvasRef.value?.parentElement;
    if (graph && wrap) graph.resize(wrap.clientWidth, wrap.clientHeight);
  }, 220);
});

function patchCanvas(patch: Partial<CanvasOptions>) {
  Object.assign(canvasOptions, patch);
}
function patchEdge(patch: Partial<EdgeStyle>) {
  Object.assign(edgeDefaults, patch);
}

// ---------------- 图形面板 ----------------
// 左侧面板缩略图缩放比例：仅缩小预览，拖到画布后由 getDropNode 还原为原始尺寸
const STENCIL_PREVIEW_SCALE = 0.7;
function initStencil() {
  if (!stencilRef.value || !graph) return;
  stencil = new Stencil({
    title: '图形库',
    placeholder: '搜索图形名称…',
    notFoundText: '没有匹配的图形',
    target: graph,
    search(cell: Cell, keyword: string) {
      // 预览节点带形状默认文字，同时也支持按形状名搜索
      return getCellText(cell).includes(keyword) || String(cell.shape).includes(keyword);
    },
    collapsable: true,
    stencilGraphWidth: 168,
    // 落板时还原尺寸：预览被缩小了，但画布上的节点需用原始大小
    getDropNode: (draggingNode) => {
      const node = draggingNode.clone();
      const origin = node.getData<{ originWidth?: number; originHeight?: number }>();
      if (origin?.originWidth && origin?.originHeight) {
        node.resize(origin.originWidth, origin.originHeight);
        node.setData({});
      }
      return node;
    },
    groups: SHAPE_GROUPS.map((group) => ({
      name: group.name,
      title: group.title,
      graphHeight: Math.ceil(group.items.length / 2) * 46 + 10,
    })),
    layoutOptions: { columns: 2, columnWidth: 78, rowHeight: 46 },
  });
  stencilRef.value.appendChild(stencil.container);
  SHAPE_GROUPS.forEach((group) => {
    stencil!.load(
      group.items.map((item) => ({
        shape: item.shape,
        width: Math.round(item.width * STENCIL_PREVIEW_SCALE),
        height: Math.round(item.height * STENCIL_PREVIEW_SCALE),
        data: { originWidth: item.width, originHeight: item.height },
      })),
      group.name,
    );
  });
}

// ---------------- 统计与视图 ----------------
function refreshStats() {
  const g = graph;
  if (!g) return;
  stats.nodes = g.getNodes().length;
  stats.edges = g.getEdges().length;
  stats.selected = g.getSelectedCells().length;
  stats.scale = Math.round(g.zoom() * 100);
}

const zoom = (delta: number) => {
  if (!graph) return;
  const factor = delta > 0 ? 1.1 : 0.9;
  const next = Math.min(2.5, Math.max(0.4, graph.zoom() * factor));
  graph.zoomTo(next);
  stats.scale = Math.round(graph.zoom() * 100);
};
const zoomReset = () => {
  graph?.zoomTo(1);
  graph?.centerContent();
  if (graph) stats.scale = Math.round(graph.zoom() * 100);
};
const zoomToFit = () => {
  graph?.zoomToFit({ padding: 40, maxScale: 1.5 });
  if (graph) stats.scale = Math.round(graph.zoom() * 100);
};

// ---------------- 选择 / 编辑 / 删除 ----------------
const removeSelected = () => {
  const g = graph;
  if (!g) return;
  const cells = g.getSelectedCells();
  if (!cells.length) {
    message.warning('请先选中节点或连线');
    return;
  }
  g.removeCells(cells);
  dirty.value = true;
  refreshStats();
};

const editSelectedLabel = () => {
  const g = graph;
  if (!g) return;
  const cells = g.getSelectedCells();
  if (cells.length !== 1) {
    message.warning('请先选中一个节点或连线');
    return;
  }
  editingCell = cells[0];
  labelText.value = getCellText(editingCell);
  labelOpen.value = true;
};

const confirmLabel = () => {
  if (editingCell && graph) {
    setCellText(editingCell, labelText.value ?? '');
    dirty.value = true;
  }
  labelOpen.value = false;
};

// ---------------- 复制 / 剪切 / 粘贴 / 副本 ----------------
const newCellId = () => `cell-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 8)}`;

function copySelected(cut = false) {
  const g = graph;
  if (!g) return;
  const cells = g.getSelectedCells();
  if (!cells.length) {
    message.warning('请先选中要复制的图形');
    return;
  }
  clipboard = cells.map((cell) =>
    JSON.parse(JSON.stringify({ ...cell.toJSON(), __kind: cell.isNode() ? 'node' : 'edge' })) as Record<string, unknown>,
  );
  pasteCount = 0;
  if (cut) {
    g.removeCells(cells);
    dirty.value = true;
    refreshStats();
  }
  message.success(`${cut ? '已剪切' : '已复制'} ${cells.length} 个图形`);
}

function pasteClipboard(offset = 24) {
  const g = graph;
  if (!g || !clipboard.length) {
    message.warning('剪贴板为空，请先复制图形');
    return;
  }
  pasteCount += 1;
  const distance = offset * pasteCount;
  const idMap = new Map<string, string>();
  clipboard.forEach((item) => idMap.set(String(item.id), newCellId()));
  const nodeJson: Record<string, unknown>[] = [];
  const edgeJson: Record<string, unknown>[] = [];

  clipboard.forEach((item) => {
    const json = JSON.parse(JSON.stringify(item)) as Record<string, unknown>;
    const kind = json.__kind;
    delete json.__kind;
    json.id = idMap.get(String(item.id));
    const position = json.position as { x?: number; y?: number } | undefined;
    if (position && typeof position === 'object') {
      json.position = { x: (position.x ?? 0) + distance, y: (position.y ?? 0) + distance };
    }
    if (kind === 'node') {
      nodeJson.push(json);
      return;
    }
    // 边：端点指向剪贴板内的节点时换成新 id；指向画布已有节点时保持连接
    ['source', 'target'].forEach((key) => {
      const terminal = json[key] as { cell?: string; x?: number; y?: number } | undefined;
      if (!terminal || typeof terminal !== 'object') return;
      if (terminal.cell && idMap.has(terminal.cell)) {
        terminal.cell = idMap.get(terminal.cell);
      } else if (terminal.cell && !g.getCellById(terminal.cell)) {
        json.__skip = true;
      } else if (typeof terminal.x === 'number' && typeof terminal.y === 'number') {
        terminal.x += distance;
        terminal.y += distance;
      }
    });
    const vertices = json.vertices as { x?: number; y?: number }[] | undefined;
    if (Array.isArray(vertices)) {
      json.vertices = vertices.map((v) => ({ x: (v.x ?? 0) + distance, y: (v.y ?? 0) + distance }));
    }
    if (!json.__skip) {
      delete json.__skip;
      edgeJson.push(json);
    }
  });

  const nodeIds = nodeJson.map((item) => String(item.id));
  const edgeIds = edgeJson.map((item) => String(item.id));
  // x6 v3：Node.Metadata / Edge.Metadata 命名空间类型改为顶层导出的 NodeMetadata / EdgeMetadata
  if (nodeJson.length) g.addNodes(nodeJson as unknown as NodeMetadata[]);
  if (edgeJson.length) g.addEdges(edgeJson as unknown as EdgeMetadata[]);
  const added = [...nodeIds, ...edgeIds]
    .map((id) => g.getCellById(id))
    .filter((cell): cell is Cell => Boolean(cell));
  g.cleanSelection();
  if (added.length) g.select(added);
  dirty.value = true;
  refreshStats();
  message.success(`已粘贴 ${added.length} 个图形`);
}

function duplicateSelected() {
  copySelected(false);
  pasteClipboard();
}

// ---------------- 格式刷 ----------------
function startPainter() {
  const g = graph;
  if (!g) return;
  if (painterActive.value) {
    painterActive.value = false;
    painterSource = null;
    return;
  }
  const source = g.getSelectedCells().find((cell) => cell.isNode()) as Node | undefined;
  if (!source) {
    message.warning('请先选中一个节点作为样式来源');
    return;
  }
  painterSource = source;
  painterActive.value = true;
  message.info('请点击目标节点应用样式');
}

const PAINTER_ATTRS = [
  'body/fill', 'body/stroke', 'body/strokeWidth', 'body/strokeDasharray',
  'body/rx', 'body/ry', 'body/fillOpacity',
  'label/fill', 'label/fontSize', 'label/fontWeight',
];

function applyPainter(cell: Cell) {
  if (!painterActive.value || !painterSource || !cell.isNode()) return;
  if (cell.id === painterSource.id) return;
  const target = cell as Node;
  PAINTER_ATTRS.forEach((path) => {
    const value = painterSource!.attr(path);
    if (value !== undefined && value !== null) {
      target.setAttrByPath(path, value as never);
    }
  });
  painterActive.value = false;
  painterSource = null;
  dirty.value = true;
  message.success('样式已应用');
}

// ---------------- 对齐 / 分布 / 层级 / 锁定 ----------------
interface NodeRect { node: Node; x: number; y: number; w: number; h: number }

function selectedNodes(): Node[] {
  return graph ? (graph.getSelectedCells().filter((cell) => cell.isNode()) as Node[]) : [];
}

function nodeRects(): NodeRect[] {
  return selectedNodes().map((node) => {
    const position = node.position();
    const size = node.size();
    return { node, x: position.x, y: position.y, w: size.width, h: size.height };
  });
}

function handleArrange({ key }: { key: string }) {
  const g = graph;
  if (!g) return;
  if (key === 'to-front' || key === 'to-back') {
    const cells = g.getSelectedCells();
    if (!cells.length) { message.warning('请先选中图形'); return; }
    cells.forEach((cell) => (key === 'to-front' ? cell.toFront() : cell.toBack()));
    dirty.value = true;
    return;
  }
  if (key === 'lock' || key === 'unlock') {
    const nodes = selectedNodes();
    if (!nodes.length) { message.warning('请先选中节点'); return; }
    nodes.forEach((node) => {
      const data = (node.getData() as { locked?: boolean } | undefined) ?? {};
      node.setData({ ...data, locked: key === 'lock' });
    });
    dirty.value = true;
    message.success(key === 'lock' ? '已锁定选中节点' : '已解锁选中节点');
    return;
  }
  const rects = nodeRects();
  if (rects.length < 2) { message.warning('请至少选中 2 个节点'); return; }
  const minX = Math.min(...rects.map((r) => r.x));
  const maxX = Math.max(...rects.map((r) => r.x + r.w));
  const minY = Math.min(...rects.map((r) => r.y));
  const maxY = Math.max(...rects.map((r) => r.y + r.h));
  const centerX = (minX + maxX) / 2;
  const centerY = (minY + maxY) / 2;
  const maxW = Math.max(...rects.map((r) => r.w));
  const maxH = Math.max(...rects.map((r) => r.h));

  switch (key) {
    case 'align-left': rects.forEach((r) => r.node.position(minX, r.y)); break;
    case 'align-center': rects.forEach((r) => r.node.position(centerX - r.w / 2, r.y)); break;
    case 'align-right': rects.forEach((r) => r.node.position(maxX - r.w, r.y)); break;
    case 'align-top': rects.forEach((r) => r.node.position(r.x, minY)); break;
    case 'align-middle': rects.forEach((r) => r.node.position(r.x, centerY - r.h / 2)); break;
    case 'align-bottom': rects.forEach((r) => r.node.position(r.x, maxY - r.h)); break;
    case 'same-width': rects.forEach((r) => r.node.size(maxW, r.h)); break;
    case 'same-height': rects.forEach((r) => r.node.size(r.w, maxH)); break;
    case 'distribute-h': {
      const sorted = [...rects].sort((a, b) => a.x - b.x);
      const span = sorted[sorted.length - 1].x + sorted[sorted.length - 1].w - sorted[0].x;
      const totalW = sorted.reduce((sum, r) => sum + r.w, 0);
      const gap = (span - totalW) / (sorted.length - 1);
      let cursor = sorted[0].x;
      sorted.forEach((r) => { r.node.position(cursor, r.y); cursor += r.w + gap; });
      break;
    }
    case 'distribute-v': {
      const sorted = [...rects].sort((a, b) => a.y - b.y);
      const span = sorted[sorted.length - 1].y + sorted[sorted.length - 1].h - sorted[0].y;
      const totalH = sorted.reduce((sum, r) => sum + r.h, 0);
      const gap = (span - totalH) / (sorted.length - 1);
      let cursor = sorted[0].y;
      sorted.forEach((r) => { r.node.position(r.x, cursor); cursor += r.h + gap; });
      break;
    }
    default: return;
  }
  dirty.value = true;
  refreshStats();
}

// ---------------- 搜索与替换 ----------------
function openSearch() {
  searchVisible.value = true;
  searchInfo.currentIndex = -1;
  searchInfo.total = 0;
}
function closeSearch() {
  searchVisible.value = false;
  searchInfo.currentIndex = -1;
  searchInfo.total = 0;
}
function resetSearchIndex() {
  searchInfo.currentIndex = -1;
  searchInfo.total = 0;
}
function collectMatches(): Cell[] {
  const g = graph;
  const keyword = searchText.value.trim().toLowerCase();
  if (!g || !keyword) return [];
  return g.getCells().filter((cell) => getCellText(cell).toLowerCase().includes(keyword));
}
function doSearch(step: number) {
  const g = graph;
  if (!g) return;
  searchMatches = collectMatches();
  searchInfo.total = searchMatches.length;
  if (!searchMatches.length) {
    searchInfo.currentIndex = -1;
    message.info('没有匹配的图形');
    return;
  }
  searchInfo.currentIndex = (searchInfo.currentIndex + step + searchInfo.total) % searchInfo.total;
  const cell = searchMatches[searchInfo.currentIndex];
  g.cleanSelection();
  g.select(cell);
  g.centerCell(cell);
}
function replaceOne() {
  if (!searchMatches.length) { doSearch(1); return; }
  const cell = searchMatches[searchInfo.currentIndex];
  if (!cell) return;
  setCellText(cell, replaceText.value);
  dirty.value = true;
  message.success('已替换 1 处');
  doSearch(1);
}
function replaceAll() {
  const matches = collectMatches();
  if (!matches.length) { message.info('没有匹配的图形'); return; }
  matches.forEach((cell) => setCellText(cell, replaceText.value));
  dirty.value = true;
  message.success(`已替换 ${matches.length} 处`);
  doSearch(1);
}

// ---------------- 主题 / 连线批量 / 更多 ----------------
function applyThemeById(id: string) {
  const g = graph;
  const theme = COLOR_THEMES.find((item) => item.id === id);
  if (!g || !theme) return;
  applyTheme(g, theme);
  currentTheme.value = id;
  patchCanvas({ backgroundColor: theme.background });
  dirty.value = true;
  message.success(`已应用「${theme.name}」配色`);
}

function applyEdgeToAll() {
  const g = graph;
  if (!g) return;
  const first = selectedCells.value.find((cell) => cell.isEdge()) as Edge | undefined;
  if (first) Object.assign(edgeDefaults, readEdgeStyle(first, edgeDefaults));
  const edges = g.getEdges();
  if (!edges.length) { message.info('画布上还没有连线'); return; }
  edges.forEach((edge) => applyEdgeStyle(edge, edgeDefaults));
  dirty.value = true;
  message.success(`已更新 ${edges.length} 条连线`);
}

function handleMore({ key }: { key: string }) {
  const g = graph;
  switch (key) {
    case 'import': importInputRef.value?.click(); break;
    case 'shortcut': shortcutVisible.value = true; break;
    case 'tips': tipsVisible.value = true; break;
    case 'miniMap': miniMapVisible.value = !miniMapVisible.value; break;
    case 'grid': patchCanvas({ gridVisible: !canvasOptions.gridVisible }); dirty.value = true; break;
    case 'snapline': patchCanvas({ snapline: !canvasOptions.snapline }); dirty.value = true; break;
    case 'selectAll':
      if (g) { g.select(g.getCells()); message.info(`已选中 ${g.getCells().length} 个图形`); }
      break;
    case 'clear':
      if (!g || !g.getCells().length) { message.info('画布已经是空的'); break; }
      Modal.confirm({
        title: '清空画布',
        content: '将删除画布上的全部图形，可通过撤销（Ctrl+Z）恢复。确定继续吗？',
        okText: '清空',
        cancelText: '取消',
        onOk: () => {
          g.removeCells(g.getCells());
          dirty.value = true;
          refreshStats();
        },
      });
      break;
    default: break;
  }
}

// ---------------- 导入 / 导出 / 保存 ----------------
function onImportFile(e: Event) {
  const input = e.target as HTMLInputElement;
  const file = input.files?.[0];
  input.value = '';
  if (!file) return;
  const reader = new FileReader();
  reader.onload = () => {
    let data: Record<string, unknown>;
    try {
      data = JSON.parse(String(reader.result)) as Record<string, unknown>;
    } catch {
      message.error('JSON 格式不正确');
      return;
    }
    if (!data || !Array.isArray(data.cells)) {
      message.error('不是有效的流程图备份（缺少 cells）');
      return;
    }
    const cells = data.cells as unknown[];
    Modal.confirm({
      title: '导入 JSON 备份',
      content: '导入会覆盖当前画布内容（可用撤销恢复），确定继续吗？',
      okText: '导入',
      cancelText: '取消',
      onOk: () => {
        if (!graph) return;
        suppressDirty = true;
        try {
          graph.fromJSON({ cells } as Parameters<Graph['fromJSON']>[0]);
        } catch {
          message.error('导入失败：数据结构不兼容');
          suppressDirty = false;
          return;
        }
        suppressDirty = false;
        graph.cleanHistory();
        dirty.value = true;
        refreshStats();
        graph.centerContent();
        message.success(`已导入 ${cells.length} 个图形`);
      },
    });
  };
  reader.readAsText(file);
}

/** 快照 = graph 原生 JSON + 编辑器设置（旧版快照不含 meta，加载时自动回退默认值） */
function buildSnapshot(): string {
  if (!graph) return '{}';
  const meta: DiagramMeta = {
    version: 2,
    canvas: { ...canvasOptions },
    edge: { ...edgeDefaults },
    theme: currentTheme.value,
  };
  return JSON.stringify({ ...graph.toJSON(), diagramMeta: meta });
}

const handleSave = async () => {
  if (!graph) return;
  saving.value = true;
  try {
    const res = await saveDiagramApi(docId, docName.value.trim() || '未命名流程图', buildSnapshot());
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

const handleExport = async ({ key }: { key: string }) => {
  const g = graph;
  if (!g) return;
  const name = docName.value.trim() || '流程图';
  if (key === 'json') {
    const blob = new Blob([buildSnapshot()], { type: 'application/json;charset=utf-8' });
    triggerDownload(URL.createObjectURL(blob), `${name}.json`);
    return;
  }
  try {
    if (key === 'png') {
      // 导出按文档语义背景（非运行时暗色适配值），保证导出结果与保存的文档一致
      await g.toPNG((dataUri: string) => triggerDownload(dataUri, `${name}.png`),
        { padding: 20, backgroundColor: canvasOptions.backgroundColor, quality: 1 });
    } else {
      await g.toSVG((dataUri: string) => triggerDownload(dataUri, `${name}.svg`));
    }
  } catch {
    message.error('导出失败，请重试');
  }
};

const triggerDownload = (url: string, filename: string) => {
  const link = document.createElement('a');
  link.href = url;
  link.setAttribute('download', filename);
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  if (url.startsWith('blob:')) URL.revokeObjectURL(url);
};

const handleBack = () => {
  router.push('/onlinedoc/diagram');
};

// ---------------- 快捷键 ----------------
function onKeyDown(e: KeyboardEvent) {
  const target = e.target as HTMLElement | null;
  if (target && (['INPUT', 'TEXTAREA', 'SELECT'].includes(target.tagName) || target.isContentEditable)) return;
  const g = graph;
  if (!g) return;
  const key = e.key.toLowerCase();
  const ctrl = e.ctrlKey || e.metaKey;

  if (ctrl && key === 's') { e.preventDefault(); void handleSave(); return; }
  if (ctrl && key === 'z') { e.preventDefault(); e.shiftKey ? g.redo() : g.undo(); return; }
  if (ctrl && key === 'y') { e.preventDefault(); g.redo(); return; }
  if (ctrl && key === 'a') { e.preventDefault(); g.select(g.getCells()); return; }
  if (ctrl && key === 'c') { e.preventDefault(); copySelected(false); return; }
  if (ctrl && key === 'x') { e.preventDefault(); copySelected(true); return; }
  if (ctrl && key === 'v') { e.preventDefault(); pasteClipboard(); return; }
  if (ctrl && key === 'd') { e.preventDefault(); duplicateSelected(); return; }
  if (ctrl && key === 'f') { e.preventDefault(); openSearch(); return; }
  if (ctrl && key === '0') { e.preventDefault(); zoomReset(); return; }
  if (ctrl && key === 'i') { e.preventDefault(); zoomToFit(); return; }
  if (ctrl && (key === ']' || key === '[')) {
    e.preventDefault();
    handleArrange({ key: key === ']' ? 'to-front' : 'to-back' });
    return;
  }
  if (key === 'delete' || key === 'backspace') { e.preventDefault(); removeSelected(); return; }
  if (key === 'f2') { e.preventDefault(); editSelectedLabel(); return; }
  if (key === 'escape') {
    g.cleanSelection();
    painterActive.value = false;
    painterSource = null;
    shortcutVisible.value = false;
    closeSearch();
    return;
  }
  if (['arrowup', 'arrowdown', 'arrowleft', 'arrowright'].includes(key)) {
    const nodes = selectedNodes();
    if (!nodes.length) return;
    e.preventDefault();
    const step = e.shiftKey ? 10 : 1;
    const dx = key === 'arrowleft' ? -step : key === 'arrowright' ? step : 0;
    const dy = key === 'arrowup' ? -step : key === 'arrowdown' ? step : 0;
    nodes.forEach((node) => {
      const p = node.position();
      node.position(p.x + dx, p.y + dy);
    });
    dirty.value = true;
  }
}
</script>

<style scoped>
.diagram-editor {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: var(--ant-color-bg-layout);
  color: var(--xc-text-main);
}

/* ---------- 顶部两层：文档栏 + 分组命令条 ---------- */
.toolbar {
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background: var(--ant-color-bg-container);
  box-shadow: 0 1px 0 rgba(29, 33, 41, 0.06);
  z-index: 3;
}

.toolbar-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  height: 48px;
  padding: 0 14px;
}

.toolbar-left,
.toolbar-right {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.toolbar-left { flex: 1; }
.toolbar-right { flex-shrink: 0; }

.back-btn {
  color: var(--xc-text-sub) !important;
  padding: 0 6px !important;
}

.top-divider {
  width: 1px;
  height: 18px;
  background: var(--xc-border);
  margin: 0 4px;
  flex-shrink: 0;
}

.doc-icon {
  color: var(--xc-primary);
  font-size: 16px;
  flex-shrink: 0;
}

.doc-name-input {
  width: 260px;
  border: none !important;
  border-bottom: 1px solid transparent !important;
  border-radius: 0 !important;
  background: transparent !important;
  box-shadow: none !important;
  font-size: 15px;
  font-weight: 600;
  padding: 2px 4px;
}

.doc-name-input:hover,
.doc-name-input:focus { border-bottom-color: var(--xc-primary) !important; }

.dirty-tip {
  color: #fa8c16;
  font-size: 12px;
  white-space: nowrap;
}

.saved-tip {
  color: var(--xc-text-muted);
  font-size: 12px;
  white-space: nowrap;
}

.toolbar-center {
  height: 62px;
  padding: 3px 10px 2px;
  background: var(--ant-color-bg-layout, #fafbfc);
  border-top: 1px solid var(--ant-color-border-secondary, #f0f1f3);
  border-bottom: 1px solid var(--xc-border);
  overflow-x: auto;
  overflow-y: hidden;
}

.ribbon {
  display: flex;
  align-items: stretch;
  height: 100%;
  min-width: max-content;
}

.ribbon-group {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: flex-start;
  padding: 0 10px;
  border-right: 1px solid var(--xc-border);
  flex-shrink: 0;
}

.ribbon-group:first-child { padding-left: 4px; }
.ribbon-group:last-child { border-right: none; }

.ribbon-buttons {
  display: flex;
  align-items: center;
  gap: 2px;
  flex: 1;
}

.ribbon-label {
  font-size: 10px;
  color: var(--xc-text-muted);
  line-height: 12px;
  letter-spacing: 1px;
  padding-bottom: 2px;
}

.ribbon-btn.ant-btn {
  display: inline-flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 3px;
  height: 40px;
  min-width: 46px;
  padding: 0 7px;
  border-radius: 6px;
  color: var(--xc-text-sub);
  line-height: 1;
}

.ribbon-btn.ant-btn .anticon {
  font-size: 15px;
  margin: 0 !important;
}

.ribbon-btn > span:last-child {
  font-size: 11px;
  line-height: 12px;
}

.ribbon-btn.ant-btn:hover { background: var(--xc-primary-bg); color: var(--xc-primary); }
.ribbon-btn.active { background: var(--xc-primary-bg); color: var(--xc-primary); }
.ribbon-btn.danger:hover { background: var(--ant-color-error-bg, #fff1f0); color: #ff4d4f; }

.workspace {
  display: flex;
  flex: 1;
  overflow: hidden;
  position: relative;
}

.stencil-dock {
  position: relative;
  width: 210px;
  flex-shrink: 0;
  height: 100%;
  border-right: 1px solid var(--xc-border);
  background: var(--ant-color-bg-container);
  overflow: hidden;
  transition: width 0.18s ease;
}

.stencil-dock.collapsed {
  width: 0;
  border-right: none;
}

.stencil {
  /* X6 stencil 是 absolute 铺满定位父级，父级必须 relative，否则会盖住顶部工具条 */
  position: relative;
  width: 210px;
  flex-shrink: 0;
  height: 100%;
  overflow: auto;
}

/* 面板折叠把手：展开时贴在图形库标题栏右侧，折叠后浮在画布左边界 */
.dock-rail {
  position: absolute;
  z-index: 8;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}

.dock-toggle {
  position: absolute;
  z-index: 8;
  top: 52px;
  left: 180px;
  width: 22px;
  height: 22px;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px solid var(--xc-border);
  border-radius: 5px;
  background: var(--ant-color-bg-container);
  color: var(--xc-text-muted);
  font-size: 11px;
  cursor: pointer;
}

.dock-toggle:hover { color: var(--xc-primary); border-color: var(--xc-primary); background: var(--xc-primary-bg); }

.dock-rail-left {
  top: 50%;
  left: 0;
  transform: translateY(-50%);
  width: 18px;
  height: 44px;
  border: 1px solid var(--xc-border);
  border-left: none;
  border-radius: 0 8px 8px 0;
  background: var(--ant-color-bg-container);
  color: var(--xc-text-muted);
  font-size: 11px;
  box-shadow: 2px 2px 8px rgba(29, 33, 41, 0.07);
}

.dock-rail-left:hover { color: var(--xc-primary); background: var(--xc-primary-bg); }

.dock-rail-right {
  top: 14px;
  right: 12px;
  height: 30px;
  gap: 5px;
  padding: 0 10px;
  border: 1px solid var(--xc-border);
  border-radius: 6px;
  background: var(--ant-color-bg-container);
  color: var(--xc-text-sub);
  font-size: 12px;
  box-shadow: 0 2px 8px rgba(29, 33, 41, 0.09);
}

.dock-rail-right:hover { color: var(--xc-primary); border-color: var(--xc-primary); }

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

.hotkey-tip {
  position: absolute;
  left: 16px;
  bottom: 16px;
  z-index: 6;
  width: 262px;
  background: var(--ant-color-bg-container);
  border: 1px solid var(--xc-border);
  border-radius: 8px;
  box-shadow: 0 6px 20px rgba(29, 33, 41, 0.12);
  font-size: 12px;
  overflow: hidden;
  /* 提示卡片浮在画布上，不能抢走拖拽平移 / 框选事件；仅关闭按钮可交互 */
  pointer-events: none;
}

.tip-head {
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 8px 10px;
  font-weight: 600;
  color: var(--xc-text-main);
  border-bottom: 1px solid var(--ant-color-border-secondary, #f0f1f3);
}

.tip-close {
  margin-left: auto;
  border: none;
  background: none;
  cursor: pointer;
  font-size: 16px;
  line-height: 1;
  color: var(--xc-text-muted);
  pointer-events: auto;
}

.tip-close:hover { color: var(--xc-primary); }

.tip-body {
  padding: 8px 10px 10px;
  color: var(--xc-text-muted);
}

.tip-body p { margin: 0 0 4px; line-height: 1.5; }
.tip-body p:last-child { margin: 0; }

.search-panel {
  position: absolute;
  left: 16px;
  top: 12px;
  z-index: 7;
  padding: 8px;
  background: var(--ant-color-bg-container);
  border: 1px solid var(--xc-border);
  border-radius: 6px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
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
  width: 190px;
}

.search-count {
  font-size: 12px;
  color: var(--xc-text-muted);
  min-width: 44px;
  text-align: center;
}

.status-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  height: 34px;
  flex-shrink: 0;
  padding: 0 12px;
  background: var(--ant-color-bg-container);
  border-top: 1px solid var(--xc-border);
  font-size: 12px;
  color: var(--xc-text-muted);
}

.status-left,
.status-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.status-left b { color: var(--xc-text-main); font-weight: 600; }

.status-hint {
  color: var(--xc-primary);
}

.zoom-group {
  display: flex;
  align-items: center;
  height: 22px;
  border: 1px solid var(--xc-border);
  border-radius: 6px;
  overflow: hidden;
}

.zoom-group button {
  width: 24px;
  height: 22px;
  border: none;
  background: var(--ant-color-bg-container);
  color: var(--xc-text-sub);
  cursor: pointer;
  font-size: 13px;
  line-height: 1;
}

.zoom-group button:hover { background: var(--xc-primary-bg); color: var(--xc-primary); }

.scale-text {
  min-width: 44px;
  text-align: center;
  font-size: 11px;
  color: var(--xc-text-sub);
  line-height: 22px;
  border-left: 1px solid var(--ant-color-border-secondary, #f0f1f3);
  border-right: 1px solid var(--ant-color-border-secondary, #f0f1f3);
}

.status-btn {
  height: 22px;
  padding: 0 8px;
  border: 1px solid transparent;
  border-radius: 5px;
  background: transparent;
  color: var(--xc-text-muted);
  font-size: 11px;
  cursor: pointer;
}

.status-btn:hover { background: var(--xc-primary-bg); color: var(--xc-primary); }
.status-btn.on { background: var(--xc-primary-bg); color: var(--xc-primary); }
.status-btn.icon-only { width: 22px; padding: 0; border-color: var(--xc-border); font-weight: 600; }
.status-divider { width: 1px; height: 14px; background: var(--xc-border); }

.hidden-file {
  display: none;
}

.shortcut-mask {
  position: fixed;
  inset: 0;
  z-index: 1000;
  background: rgba(0, 0, 0, 0.45);
  display: flex;
  align-items: center;
  justify-content: center;
}

.shortcut-modal {
  width: 560px;
  max-width: 90vw;
  background: var(--ant-color-bg-container);
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.2);
}

.shortcut-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 12px;
}

.shortcut-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px 20px;
}

.shortcut-item {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 5px 0;
  border-bottom: 1px dashed var(--ant-color-border-secondary, #f0f1f3);
  font-size: 12px;
  color: var(--xc-text-sub);
}

.shortcut-item b {
  color: var(--xc-text-main);
  font-weight: 500;
}
</style>

<style>
/* X6 画布与面板全局样式（不能 scoped：内层选择器会被丢掉） */
.x6-graph-scroller,
.x6-graph-svg {
  user-select: none;
}

/* 端口默认隐藏，hover 节点时显示 */
.x6-port-body {
  visibility: hidden;
}

.x6-node:hover .x6-port-body,
.x6-node:hover .x6-port {
  visibility: visible !important;
}

/* stencil 面板样式：弱化灰底分组条，建立「搜索 → 标题 → 分组」的层级 */
.x6-widget-stencil {
  background: var(--ant-color-bg-container);
  color: var(--xc-text-main);
  border: none;
}

.x6-widget-stencil-search { background: var(--ant-color-bg-container); }

.x6-widget-stencil-search-text {
  height: 28px !important;
  max-height: 28px !important;
  line-height: 28px !important;
  margin: 7px 5% !important;
  border: 1px solid var(--xc-border) !important;
  border-radius: 6px !important;
  background: var(--ant-color-fill-quaternary, #f7f8fa) !important;
  color: var(--xc-text-sub) !important;
  font-size: 12px !important;
}

.x6-widget-stencil-search-text::placeholder { color: var(--xc-text-muted); }
.x6-widget-stencil-search-text:focus {
  background: var(--ant-color-bg-container) !important;
  border-color: var(--xc-primary) !important;
}

.x6-widget-stencil-title {
  height: 32px !important;
  line-height: 32px !important;
  background: var(--ant-color-bg-container) !important;
  color: var(--xc-text-main) !important;
  font-size: 12px !important;
  font-weight: 600 !important;
  border-bottom: 1px solid var(--ant-color-border-secondary, #f0f1f3) !important;
  padding-left: 26px !important;
  box-sizing: border-box !important;
}

.x6-widget-stencil-group {
  background: var(--ant-color-bg-container);
  padding-bottom: 4px !important;
}

.x6-widget-stencil-group > .x6-widget-stencil-group-title {
  height: 28px !important;
  line-height: 28px !important;
  background: var(--ant-color-bg-container) !important;
  color: var(--xc-text-muted) !important;
  font-size: 11px !important;
  font-weight: 600 !important;
  padding-left: 26px !important;
  margin: 2px 0 3px;
  border-bottom: 1px solid var(--ant-color-border-secondary, #f0f1f3) !important;
  box-sizing: border-box !important;
}

.x6-widget-stencil-group.collapsed > .x6-widget-stencil-group-title { border-bottom: none !important; }
.x6-widget-stencil-group:hover > .x6-widget-stencil-group-title { color: var(--xc-primary) !important; }
.x6-widget-stencil-group.collapsed { max-height: 28px !important; }

.x6-widget-stencil.collapsable > .x6-widget-stencil-title::before,
.x6-widget-stencil-group.collapsable > .x6-widget-stencil-group-title::before {
  background-image: none !important;
  content: '▾';
  width: 14px !important;
  height: 14px !important;
  top: 7px !important;
  left: 8px !important;
  font-size: 12px !important;
  line-height: 14px !important;
  color: var(--xc-text-muted) !important;
  opacity: 1 !important;
}

.x6-widget-stencil.collapsable.collapsed > .x6-widget-stencil-title::before,
.x6-widget-stencil-group.collapsable.collapsed > .x6-widget-stencil-group-title::before {
  content: '▸';
  background-image: none !important;
}

.x6-widget-stencil-item { border-radius: 4px; }

/* 框选时的虚线框 */
.x6-widget-selection-rubberband {
  border: 1px dashed var(--xc-primary);
  background: var(--xc-primary-bg, rgba(22, 119, 255, 0.06));
}
</style>
