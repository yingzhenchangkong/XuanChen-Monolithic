/** 大屏记录（vis_screen） */
export interface VisualizationRecord {
  id?: string;
  screenCode?: string;
  screenName?: string;
  thumbnail?: string;
  status?: number;
  /** 大屏首页标记（0否 1是，全局仅一张） */
  isHome?: number | string;
  publishTime?: string;
  remark?: string;
  configJson?: string;
  createBy?: string;
  createName?: string;
  createTime?: string;
  updateBy?: string;
  updateName?: string;
  updateTime?: string;
  /** 大屏类型：0二维 1三维 2混合（vis_screen.screen_type） */
  screenType?: number | string;
  [key: string]: unknown;
}

/** 大屏数据集（vis_dataset） */
export interface ScreenDataset {
  id?: string;
  screenId?: string;
  datasetKey?: string;
  datasetName?: string;
  sqlText?: string;
  /** 外部数据源ID（空=主库） */
  dsId?: string | null;
  remark?: string;
  [key: string]: unknown;
}

/** 外部数据源记录（下拉用） */
export interface ScreenDatasource {
  id: string;
  dsName: string;
  dsType: string;
}

/** 画布配置 */
export interface ScreenCanvas {
  /** 设计分辨率宽度（等比缩放到容器） */
  width: number;
  /** 设计分辨率高度 */
  height: number;
  background: string;
  /** 画布背景图（相对路径或外链） */
  backgroundImage?: string;
  /** 缩放方式：fit=等比留黑边，full=拉伸铺满 */
  scaleMode: 'fit' | 'full';
  /** 设计器是否显示网格 */
  showGrid?: boolean;
}

/** 组件类型 */
export type WidgetType = 'text' | 'number' | 'bar' | 'line' | 'pie' | 'table' | 'image' | 'border';

/** 数据字段映射：不同组件用到的键不同 */
export interface WidgetMapping {
  /** 类目字段（柱/线/饼的维度、表格首列） */
  x?: string;
  /** 数值字段（柱/线/数值卡的指标） */
  y?: string;
  /** 系列字段（多系列柱/线） */
  series?: string;
  /** 饼图数值字段 */
  value?: string;
  /** 饼图/系列名称字段 */
  name?: string;
}

/** 大屏组件实例 */
export interface ScreenWidget {
  id: string;
  type: WidgetType;
  /** 图层面板显示名 */
  name: string;
  x: number;
  y: number;
  w: number;
  h: number;
  zIndex: number;
  /** 组件样式与文案 */
  props: Record<string, any>;
  /** 数据来源 */
  data: {
    mode: 'static' | 'dataset';
    datasetKey?: string;
    staticRows?: Record<string, unknown>[];
    mapping?: WidgetMapping;
  };
}

/** 大屏渲染模式（v2 引入场景层） */
export type ScreenMode = '2d' | 'hybrid' | '3d';

/** 三维场景资源（模型绝不内嵌 base64，只存文件中心 id 或外链 URL） */
export interface SceneModel {
  /** 文件中心 file_info.id（优先于 url） */
  fileId?: string;
  /** 外链模型地址（fileId 为空时生效） */
  url?: string;
  /** 模型格式 */
  format?: 'glb' | 'gltf' | 'obj';
}

/** 场景相机 */
export interface SceneCamera {
  position?: [number, number, number];
  target?: [number, number, number];
  fov?: number;
  /** 自动环绕展示 */
  autoRotate?: boolean;
  autoRotateSpeed?: number;
}

/** 场景灯光 */
export interface SceneLight {
  type: 'ambient' | 'directional' | 'point' | 'hemisphere';
  color?: string;
  intensity?: number;
  position?: [number, number, number];
}

/** 后处理特效（P3 增强预留） */
export interface SceneFx {
  bloom?: boolean;
  outline?: boolean;
}

/** 节点数据绑定：把数据集的一行映射到场景节点 */
export interface SceneNodeBind {
  datasetKey?: string;
  /** 用哪个字段的值去匹配节点（如设备编码） */
  rowKey?: string;
  /** 字段映射：target -> 数据集列名 */
  fields?: Record<string, string>;
  /** 状态着色规则，when 形如 "status=1" */
  rules: { when: string; color: string }[];
}

/** 节点交互动作 */
export interface SceneNodeAction {
  type: 'filter' | 'link' | 'none';
  /** 联动的 2D 组件 id */
  targets?: string[];
  url?: string;
}

/** 三维场景节点（设备/楼栋/点位） */
export interface SceneNode {
  id: string;
  /** 命中模型子网格名（GLTF 节点名）；为空时按 anchor 空间锚点放置 */
  mesh?: string;
  label?: string;
  /** 节点在空间中的锚点坐标 */
  anchor: [number, number, number];
  /** 节点数据绑定（默认空绑定，数据集驱动状态着色） */
  bind: SceneNodeBind;
  action?: SceneNodeAction;
}

/** 三维场景配置（v2 顶层，与 widgets 平级；v1 历史配置无此字段） */
export interface SceneConfig {
  model?: SceneModel;
  camera?: SceneCamera;
  lights?: SceneLight[];
  fx?: SceneFx;
  /** 数据自动刷新间隔（毫秒，0=不刷新） */
  refreshInterval?: number;
  /** 场景节点（绑定数据集） */
  nodes?: SceneNode[];
}

/** 大屏整体配置（存 configJson） */
export interface ScreenConfig {
  /** 配置版本：1=老纯2D（无 scene/mode），2=引入场景层 */
  version?: number;
  /** 渲染模式：2d=仅2D组件；hybrid=3D底+2D叠层；3d=仅3D场景 */
  mode?: ScreenMode;
  canvas: ScreenCanvas;
  /** 三维场景配置（v1 历史数据无该字段，解析时补空壳） */
  scene?: SceneConfig;
  widgets: ScreenWidget[];
}

/** 取数结果（单个数据集） */
export interface DatasetData {
  datasetKey: string;
  datasetName?: string;
  columns?: string[];
  rows?: Record<string, unknown>[];
  error?: string;
}

/** 展示页加载结果 */
export interface ScreenViewConfig {
  id: string;
  screenCode: string;
  screenName: string;
  configJson: string;
  datasets: DatasetData[];
}

/** 设计器加载结果 */
export interface ScreenDesignConfig {
  screen: VisualizationRecord;
  datasets: ScreenDataset[];
}
