import { Edge, Graph, Node, type Cell, type NodeConfig } from '@antv/x6';

/** ============ 类型 ============ */
export interface ShapeItem {
  shape: string;
  label: string;
  width: number;
  height: number;
}

export interface ShapeGroup {
  name: string;
  title: string;
  items: ShapeItem[];
}

/** 连线样式（既作为新建连线的默认值，也作为属性面板的可编辑对象） */
export interface EdgeStyle {
  router: string;
  connector: string;
  stroke: string;
  strokeWidth: number;
  dash: string;
  sourceMarker: string;
  targetMarker: string;
}

export interface CanvasOptions {
  backgroundColor: string;
  gridVisible: boolean;
  gridSize: number;
  snapline: boolean;
}

/** 随快照一起落库的编辑器设置（v2；旧快照无此字段时全部走默认值） */
export interface DiagramMeta {
  version: 2;
  canvas: CanvasOptions;
  edge: EdgeStyle;
  theme: string;
}

/** ============ 默认值与选项 ============ */
export const DEFAULT_CANVAS: CanvasOptions = {
  backgroundColor: '#fafafa',
  gridVisible: true,
  gridSize: 10,
  snapline: true,
};

export const DEFAULT_EDGE: EdgeStyle = {
  router: 'orth',
  connector: 'rounded',
  stroke: '#A2B1C6',
  strokeWidth: 1.5,
  dash: '',
  sourceMarker: 'none',
  targetMarker: 'block',
};

export const DEFAULT_META: DiagramMeta = {
  version: 2,
  canvas: { ...DEFAULT_CANVAS },
  edge: { ...DEFAULT_EDGE },
  theme: 'classic',
};

export const ROUTER_OPTIONS = [
  { label: '正交折线', value: 'orth' },
  { label: '直线', value: 'normal' },
  { label: '智能正交', value: 'manhattan' },
  { label: '曲线', value: 'er' },
  { label: '单侧折线', value: 'oneSide' },
];

export const CONNECTOR_OPTIONS = [
  { label: '圆角', value: 'rounded' },
  { label: '直角', value: 'normal' },
  { label: '平滑曲线', value: 'smooth' },
];

export const MARKER_OPTIONS = [
  { label: '无', value: 'none' },
  { label: '实心方块', value: 'block' },
  { label: '实心箭头', value: 'classic' },
  { label: '开放箭头', value: 'arrow' },
  { label: '菱形', value: 'diamond' },
  { label: '圆形', value: 'circle' },
];

export const DASH_OPTIONS = [
  { label: '实线', value: '' },
  { label: '短虚线', value: '4 2' },
  { label: '点线', value: '2 2' },
  { label: '长虚线', value: '8 4' },
];

export const GRID_SIZE_OPTIONS = [
  { label: '细网格 10', value: 10 },
  { label: '中网格 20', value: 20 },
  { label: '粗网格 40', value: 40 },
];

/** 一键配色：作用于所有节点/连线，节点自身样式仍可在属性面板单独覆盖 */
export interface ColorTheme {
  id: string;
  name: string;
  fill: string;
  stroke: string;
  text: string;
  edge: string;
  background: string;
}

export const COLOR_THEMES: ColorTheme[] = [
  { id: 'classic', name: '经典蓝', fill: '#F0F5FF', stroke: '#2F54EB', text: '#333333', edge: '#A2B1C6', background: '#fafafa' },
  { id: 'mint', name: '清新绿', fill: '#E8FFEA', stroke: '#13A66A', text: '#1D3829', edge: '#7FB69B', background: '#f7fbf8' },
  { id: 'sunset', name: '暖阳橙', fill: '#FFF3E8', stroke: '#E07A1F', text: '#4A2F12', edge: '#D6A97B', background: '#fffaf5' },
  { id: 'violet', name: '优雅紫', fill: '#F5EEFF', stroke: '#7B4BD6', text: '#34204D', edge: '#A993CE', background: '#fbf9ff' },
  { id: 'dark', name: '深色模式', fill: '#2A3342', stroke: '#6C8ABF', text: '#F2F5FA', edge: '#6C8ABF', background: '#1d232e' },
];

export const SHORTCUTS = [
  { label: '保存', key: 'Ctrl + S' },
  { label: '撤销 / 重做', key: 'Ctrl + Z / Ctrl + Y' },
  { label: '全选', key: 'Ctrl + A' },
  { label: '复制 / 剪切 / 粘贴', key: 'Ctrl + C / X / V' },
  { label: '创建副本', key: 'Ctrl + D' },
  { label: '删除选中', key: 'Delete / Backspace' },
  { label: '编辑文字', key: 'F2 / 双击' },
  { label: '搜索替换', key: 'Ctrl + F' },
  { label: '微移选中节点', key: '方向键（Shift 加速）' },
  { label: '置顶 / 置底', key: 'Ctrl + ] / Ctrl + [' },
  { label: '1:1 / 适应画布', key: 'Ctrl + 0 / Ctrl + I' },
  { label: '框选多个图形', key: 'Shift + 左键拖拽' },
  { label: '多选图形', key: 'Ctrl / Shift + 点击' },
  { label: '取消选择 / 关闭浮层', key: 'Esc' },
];

/** ============ 端口 ============ */
/** 四向连线端口，hover 节点时显示（全局样式见编辑器非 scoped style） */
const PORT_CIRCLE = {
  r: 4,
  magnet: true,
  stroke: '#5F95FF',
  strokeWidth: 1,
  fill: '#fff',
  style: { visibility: 'hidden' },
};

export const PORTS = {
  groups: {
    top: { position: 'top' as const, attrs: { circle: { ...PORT_CIRCLE } } },
    right: { position: 'right' as const, attrs: { circle: { ...PORT_CIRCLE } } },
    bottom: { position: 'bottom' as const, attrs: { circle: { ...PORT_CIRCLE } } },
    left: { position: 'left' as const, attrs: { circle: { ...PORT_CIRCLE } } },
  },
  items: [{ group: 'top' }, { group: 'right' }, { group: 'bottom' }, { group: 'left' }],
};

/** 连线标签的统一样式 */
export const EDGE_LABEL_BODY = { fill: '#fff', stroke: '#D8DCE6', strokeWidth: 1, rx: 3, ry: 3 };

/** ============ 图形注册 ============ */
const label = (text: string) => ({ text, fontSize: 12, fill: '#333' });
const common = { ports: PORTS, zIndex: 1 };

/**
 * 形状定义集中在这里，注册时逐个判重。
 * 旧快照里的 8 个形状名保持不变，新增形状只做增量添加，保证历史数据可直接打开。
 */
// x6 v3：Node.Config 命名空间类型改为顶层导出的 NodeConfig
const SHAPES: Record<string, NodeConfig & { inherit?: string }> = {
  // ---- 起止与连接 ----
  'flow-start': {
    inherit: 'ellipse', width: 70, height: 40,
    attrs: { body: { fill: '#EFF8FF', stroke: '#5F95FF', strokeWidth: 1.2 }, label: label('开始') },
    ...common,
  },
  'flow-end': {
    inherit: 'ellipse', width: 70, height: 40,
    attrs: { body: { fill: '#FFF1F0', stroke: '#F5222D', strokeWidth: 1.2 }, label: label('结束') },
    ...common,
  },
  'flow-connector': {
    inherit: 'ellipse', width: 30, height: 30,
    attrs: { body: { fill: '#FFF', stroke: '#5F95FF', strokeWidth: 1.5 }, label: { text: '', fontSize: 12, fill: '#333' } },
    ...common,
  },
  'flow-terminate': {
    inherit: 'ellipse', width: 72, height: 42,
    attrs: { body: { fill: '#FFF1F0', stroke: '#CF1322', strokeWidth: 2.4 }, label: label('终止') },
    ...common,
  },
  // ---- 流程基础 ----
  'flow-process': {
    inherit: 'rect', width: 100, height: 44,
    attrs: { body: { rx: 8, ry: 8, fill: '#F0F5FF', stroke: '#2F54EB', strokeWidth: 1.2 }, label: label('流程') },
    ...common,
  },
  'flow-decision': {
    inherit: 'polygon', width: 100, height: 60,
    attrs: { body: { refPoints: '0,10 10,0 20,10 10,20', fill: '#FFF7E6', stroke: '#FA8C16', strokeWidth: 1.2 }, label: label('判断') },
    ...common,
  },
  'flow-gateway': {
    inherit: 'polygon', width: 72, height: 62,
    attrs: { body: { refPoints: '0,10 10,0 20,10 10,20', fill: '#F9F0FF', stroke: '#722ED1', strokeWidth: 1.4 }, label: label('网关') },
    ...common,
  },
  'flow-subprocess': {
    inherit: 'rect', width: 120, height: 50,
    attrs: { body: { rx: 2, ry: 2, fill: '#EAF4FF', stroke: '#1677FF', strokeWidth: 2.2 }, label: label('子流程') },
    ...common,
  },
  'flow-data': {
    inherit: 'polygon', width: 100, height: 44,
    attrs: { body: { refPoints: '4,0 20,0 16,10 0,10', fill: '#F9F0FF', stroke: '#722ED1', strokeWidth: 1.2 }, label: label('数据') },
    ...common,
  },
  'flow-prepare': {
    inherit: 'polygon', width: 110, height: 50,
    attrs: { body: { refPoints: '3,0 17,0 20,5 17,10 3,10 0,5', fill: '#E6FFFB', stroke: '#13C2C2', strokeWidth: 1.2 }, label: label('准备') },
    ...common,
  },
  // ---- 数据与标注 ----
  'flow-document': {
    inherit: 'polygon', width: 96, height: 50,
    attrs: { body: { refPoints: '0,0 16,0 20,4 20,10 4,10 0,7', fill: '#FFFBE6', stroke: '#D4A017', strokeWidth: 1.2 }, label: label('文档') },
    ...common,
  },
  'flow-storage': {
    inherit: 'polygon', width: 92, height: 54,
    attrs: { body: { refPoints: '0,2 10,0 20,2 20,10 10,12 0,10', fill: '#EAF7F2', stroke: '#0F9D58', strokeWidth: 1.2 }, label: label('存储') },
    ...common,
  },
  'flow-input': {
    inherit: 'polygon', width: 100, height: 46,
    attrs: { body: { refPoints: '0,2 20,0 20,10 0,10', fill: '#FFF0F6', stroke: '#EB2F96', strokeWidth: 1.2 }, label: label('输入') },
    ...common,
  },
  'flow-delay': {
    inherit: 'polygon', width: 88, height: 46,
    attrs: { body: { refPoints: '0,0 14,0 20,5 14,10 0,10', fill: '#FFF7E6', stroke: '#FA8C16', strokeWidth: 1.2 }, label: label('延迟') },
    ...common,
  },
  'flow-note': {
    inherit: 'polygon', width: 100, height: 48,
    attrs: { body: { refPoints: '0,0 16,0 20,4 20,10 0,10', fill: '#FFFBE6', stroke: '#D4A017', strokeWidth: 1.1, strokeDasharray: '4 3' }, label: { text: '注释', fontSize: 12, fill: '#8C6B14' } },
    ...common,
  },
  'flow-arrow': {
    inherit: 'polygon', width: 104, height: 40,
    attrs: { body: { refPoints: '0,3 14,3 14,0 20,5 14,10 14,7 0,7', fill: '#E6F4FF', stroke: '#1677FF', strokeWidth: 1.2 }, label: label('走向') },
    ...common,
  },
  // ---- 架构 / 通用 ----
  'arch-box': {
    inherit: 'rect', width: 120, height: 50,
    attrs: { body: { rx: 4, ry: 4, fill: '#F5F7FA', stroke: '#4E5969', strokeWidth: 1.2 }, label: label('模块') },
    ...common,
  },
  'arch-server': {
    inherit: 'rect', width: 104, height: 56,
    attrs: { body: { rx: 3, ry: 3, fill: '#EDF3FF', stroke: '#2B5AED', strokeWidth: 1.4 }, label: label('服务') },
    ...common,
  },
  'arch-cloud': {
    inherit: 'ellipse', width: 110, height: 56,
    attrs: { body: { fill: '#F0FAFF', stroke: '#40A9FF', strokeWidth: 1.3, strokeDasharray: '5 3' }, label: label('云 / 网络') },
    ...common,
  },
  'arch-terminal': {
    inherit: 'rect', width: 104, height: 44,
    attrs: { body: { rx: 20, ry: 20, fill: '#F6FFED', stroke: '#52C41A', strokeWidth: 1.2 }, label: label('终端') },
    ...common,
  },
  'arch-container': {
    inherit: 'rect', width: 190, height: 120,
    attrs: { body: { rx: 6, ry: 6, fill: 'transparent', stroke: '#86909C', strokeWidth: 1.2, strokeDasharray: '6 4' }, label: { text: '区域 / 泳道', fontSize: 12, fill: '#86909C', textVerticalAnchor: 'top', refY: 8 } },
    ports: PORTS,
    zIndex: 0,
  },
  'arch-stack': {
    inherit: 'polygon', width: 104, height: 52,
    attrs: { body: { refPoints: '4,0 20,0 20,7 16,10 0,10 0,3', fill: '#F3F0FF', stroke: '#642AB5', strokeWidth: 1.2 }, label: label('层叠') },
    ...common,
  },
  'flow-text': {
    inherit: 'rect', width: 80, height: 30,
    attrs: { body: { fill: 'transparent', stroke: 'transparent' }, label: { text: '文本说明', fontSize: 12, fill: '#666' } },
    ports: PORTS,
    zIndex: 1,
  },
};

/** 图形面板分组（左栏），顺序即展示顺序 */
export const SHAPE_GROUPS: ShapeGroup[] = [
  {
    name: 'endpoint', title: '起止与连接',
    items: [
      { shape: 'flow-start', label: '开始', width: 70, height: 40 },
      { shape: 'flow-end', label: '结束', width: 70, height: 40 },
      { shape: 'flow-connector', label: '连接点', width: 34, height: 34 },
      { shape: 'flow-terminate', label: '终止', width: 72, height: 40 },
    ],
  },
  {
    name: 'basic', title: '流程基础',
    items: [
      { shape: 'flow-process', label: '流程', width: 84, height: 40 },
      { shape: 'flow-decision', label: '判断', width: 88, height: 54 },
      { shape: 'flow-gateway', label: '网关', width: 70, height: 56 },
      { shape: 'flow-subprocess', label: '子流程', width: 88, height: 40 },
      { shape: 'flow-prepare', label: '准备', width: 92, height: 48 },
      { shape: 'flow-data', label: '数据', width: 84, height: 40 },
    ],
  },
  {
    name: 'document', title: '数据与标注',
    items: [
      { shape: 'flow-document', label: '文档', width: 84, height: 46 },
      { shape: 'flow-storage', label: '存储', width: 84, height: 50 },
      { shape: 'flow-input', label: '输入', width: 84, height: 42 },
      { shape: 'flow-delay', label: '延迟', width: 80, height: 42 },
      { shape: 'flow-note', label: '注释', width: 84, height: 44 },
      { shape: 'flow-arrow', label: '走向', width: 88, height: 38 },
    ],
  },
  {
    name: 'arch', title: '架构与通用',
    items: [
      { shape: 'arch-box', label: '模块', width: 88, height: 44 },
      { shape: 'arch-server', label: '服务', width: 84, height: 48 },
      { shape: 'arch-cloud', label: '云/网络', width: 88, height: 46 },
      { shape: 'arch-terminal', label: '终端', width: 84, height: 38 },
      { shape: 'arch-container', label: '区域', width: 88, height: 56 },
      { shape: 'arch-stack', label: '层叠', width: 84, height: 44 },
      { shape: 'flow-text', label: '文本', width: 76, height: 28 },
    ],
  },
];

/** 注册全部自定义形状与默认连线；重复调用安全（X6 注册表是模块级单例） */
export function registerDiagramShapes() {
  Object.entries(SHAPES).forEach(([name, config]) => {
    if (!Node.registry.exist(name)) {
      Graph.registerNode(name, config);
    }
  });
  if (!Edge.registry.exist('flow-edge')) {
    Graph.registerEdge('flow-edge', {
      inherit: 'edge',
      attrs: {
        line: {
          stroke: DEFAULT_EDGE.stroke,
          strokeWidth: DEFAULT_EDGE.strokeWidth,
          targetMarker: { name: DEFAULT_EDGE.targetMarker, width: 10, height: 6 },
        },
      },
      label: {
        attrs: {
          labelBody: { ...EDGE_LABEL_BODY },
          labelText: { fill: '#4E5969', fontSize: 11 },
        },
      },
      zIndex: 0,
    });
  }
}

/** ============ 单元格文字读写 ============ */
/** 节点文字存 attrs.label/text；连线文字存 labels[0].attrs.labelText/text */
export function getCellText(cell: Cell): string {
  if (cell.isEdge()) {
    const item = (cell as Edge).getLabelAt(0) as { attrs?: { labelText?: { text?: string } } } | null;
    return item?.attrs?.labelText?.text ?? '';
  }
  return ((cell as Node).attr('label/text') as string) ?? '';
}

export function setCellText(cell: Cell, text: string) {
  if (cell.isEdge()) {
    const edge = cell as Edge;
    if (text) {
      edge.setLabels([
        {
          attrs: {
            labelBody: { ...EDGE_LABEL_BODY },
            labelText: { fill: '#4E5969', fontSize: 11, text },
          },
        },
      ]);
    } else {
      edge.setLabels([]);
    }
  } else {
    (cell as Node).attr('label/text', text);
  }
}

/** 把一套连线样式应用到指定边（新建边、属性面板、批量应用共用） */
export function applyEdgeStyle(edge: Edge, style: EdgeStyle) {
  edge.setRouter(style.router || 'normal');
  if (style.connector === 'rounded') {
    edge.setConnector('rounded', { radius: 8 });
  } else {
    edge.setConnector(style.connector || 'normal');
  }
  edge.attr('line/stroke', style.stroke);
  edge.attr('line/strokeWidth', style.strokeWidth);
  edge.attr('line/strokeDasharray', style.dash || null);
  edge.attr(
    'line/sourceMarker',
    style.sourceMarker === 'none' ? null : { name: style.sourceMarker, width: 10, height: 6 },
  );
  edge.attr(
    'line/targetMarker',
    style.targetMarker === 'none' ? null : { name: style.targetMarker, width: 10, height: 6 },
  );
}

/** 从边反向读取样式，用于属性面板回填 */
export function readEdgeStyle(edge: Edge, fallback: EdgeStyle): EdgeStyle {
  const router = edge.getRouter();
  const connector = edge.getConnector();
  const sourceMarker = edge.attr('line/sourceMarker') as { name?: string } | null;
  const targetMarker = edge.attr('line/targetMarker') as { name?: string } | null;
  const stroke = edge.attr('line/stroke') as string | undefined;
  const strokeWidth = edge.attr('line/strokeWidth') as number | undefined;
  const dash = (edge.attr('line/strokeDasharray') as string | undefined) ?? '';
  return {
    router: typeof router === 'string' ? router : router?.name ?? fallback.router,
    connector: typeof connector === 'string' ? connector : connector?.name ?? fallback.connector,
    stroke: stroke ?? fallback.stroke,
    strokeWidth: typeof strokeWidth === 'number' ? strokeWidth : fallback.strokeWidth,
    dash,
    sourceMarker: sourceMarker?.name ?? 'none',
    targetMarker: targetMarker?.name ?? fallback.targetMarker,
  };
}

/** 一键配色：仅改颜色，不改线型/形状/尺寸；纯文本节点与图片节点跳过 */
export function applyTheme(graph: Graph, theme: ColorTheme) {
  const transparent = new Set(['flow-text', 'arch-container']);
  graph.getNodes().forEach((node) => {
    const shape = node.getProp<string>('shape', '');
    if (transparent.has(shape) || shape === 'image') return;
    node.attr('body/fill', theme.fill);
    node.attr('body/stroke', theme.stroke);
    node.attr('label/fill', theme.text);
  });
  graph.getEdges().forEach((edge) => edge.attr('line/stroke', theme.edge));
}
