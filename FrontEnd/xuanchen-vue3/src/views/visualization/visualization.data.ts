import { reactive } from 'vue';
import type { ScreenConfig, SceneConfig } from './visualization.types';

/** 大屏状态：0草稿 1已发布 2停用 */
export const screenStatusOptions = [
  { label: '草稿', value: 0 },
  { label: '已发布', value: 1 },
  { label: '停用', value: 2 },
];

export const screenStatusText = (status?: number) =>
  ({ 0: '草稿', 1: '已发布', 2: '停用' } as Record<number, string>)[Number(status)] ?? '未知';

/**
 * 状态标签颜色（a-tag 的 color 值）。
 * 🔴 草稿不能用 'default'：ant-design-vue 4.2.6 的 Tag 只生成了
 * success/processing/error/warning 四种状态色规则，'default' 会被当作内置色
 * 而不加 has-color 类、也不生成 .ant-tag-default 样式，最终退化成
 * 「透明底 + 浅色边框 + 深色文字」——在大屏卡片深色封面上就成了白框且文字不可见。
 * 用自定义灰色：Tag 会走 has-color（灰底 + 白字），浅色列表页与深色封面/顶栏都清晰。
 */
const STATUS_COLORS: Record<number, string> = { 0: '#8c8c8c', 1: 'green', 2: 'volcano' };

export const screenStatusColor = (status?: number) => STATUS_COLORS[Number(status)] ?? '#8c8c8c';

/** 大屏类型：0二维 1三维 2混合（与 vis_screen.screen_type 对应） */
export const screenTypeOptions = [
  { label: '二维', value: 0 },
  { label: '三维', value: 1 },
  { label: '混合', value: 2 },
];

export const screenTypeText = (type?: number | string) =>
  ({ 0: '二维', 1: '三维', 2: '混合' } as Record<number, string>)[Number(type)] ?? '二维';

export const screenTypeColor = (type?: number | string) =>
  ({ 0: 'blue', 1: 'purple', 2: 'geekblue' } as Record<number, string>)[Number(type)] ?? 'blue';

/** 查询参数（与 XCListPage 共用同一份 reactive 对象） */
export const queryParams = reactive<Record<string, unknown>>({
  screenName: '',
  screenCode: '',
  status: undefined as number | undefined,
  screenType: undefined as number | undefined,
  pageNo: 1,
  pageSize: 10,
});

/** 查询配置 */
export const queryFormItems = reactive([
  { name: 'screenName', label: '大屏名称', type: 'input' as const, placeholder: '请输入大屏名称' },
  { name: 'screenCode', label: '大屏编码', type: 'input' as const, placeholder: '请输入大屏编码' },
  { name: 'status', label: '状态', type: 'select' as const, placeholder: '请选择状态', options: screenStatusOptions },
  { name: 'screenType', label: '类型', type: 'select' as const, placeholder: '请选择类型', options: screenTypeOptions },
]);

/** 列表列定义 */
export const columns = [
  {
    title: '#',
    dataIndex: '',
    key: 'rowIndex',
    align: 'center',
    width: 60,
    customRender: ({ index }: { index: number }) => index + 1,
  },
  { title: '大屏编码', dataIndex: 'screenCode', align: 'left', width: 180 },
  { title: '大屏名称', dataIndex: 'screenName', align: 'left', width: 200 },
  { title: '类型', dataIndex: 'screenType', align: 'center', width: 80 },
  { title: '状态', dataIndex: 'status', align: 'center', width: 90 },
  { title: '发布时间', dataIndex: 'publishTime', align: 'center', width: 160 },
  { title: '备注', dataIndex: 'remark', align: 'left', ellipsis: true },
  { title: '操作', dataIndex: 'operation', align: 'center', width: 350, fixed: 'right' as const },
];

/** 默认画布：1920x1080 是行业通用大屏分辨率，等比缩放到容器 */
export const DEFAULT_CANVAS: ScreenConfig['canvas'] = {
  width: 1920,
  height: 1080,
  background: '#0b1020',
  backgroundImage: '',
  scaleMode: 'fit',
  showGrid: true,
};

/** 默认三维场景：纯 2D 屏虽然 mode='2d' 不渲染该层，但保留默认相机/灯光便于将来切换为混合屏 */
export const DEFAULT_SCENE: SceneConfig = {
  camera: { position: [0, 60, 120], target: [0, 0, 0], fov: 45, autoRotate: false },
  lights: [
    { type: 'ambient', color: '#ffffff', intensity: 0.8 },
    { type: 'directional', color: '#ffffff', intensity: 0.7, position: [50, 100, 50] },
  ],
  refreshInterval: 0,
  nodes: [],
};

/** 新建大屏时的空白配置（v2：带 version/mode/scene） */
export const createDefaultConfig = (): ScreenConfig => ({
  version: 2,
  mode: '2d',
  canvas: { ...DEFAULT_CANVAS },
  scene: { ...DEFAULT_SCENE },
  widgets: [],
});

/**
 * 解析配置 JSON，容错为空/损坏时回退默认配置；同时补齐历史配置缺失的字段。
 * 兼容性：老 v1 配置只有 {canvas, widgets}，无 version/mode/scene → 自动补齐为
 * version=1、mode='2d'、scene 空壳，行为逐字节等同改动前（渲染只消费 canvas/widgets）。
 * 任意 v2 配置（含 scene）原样采用，不破坏三维扩展字段。
 */
export const parseScreenConfig = (configJson?: string): ScreenConfig => {
  if (!configJson) {
    return createDefaultConfig();
  }
  try {
    const parsed = JSON.parse(configJson) as Partial<ScreenConfig>;
    const widgets = Array.isArray(parsed?.widgets) ? parsed.widgets : [];
    const version = typeof parsed?.version === 'number' ? parsed.version : 1;
    // 无显式 mode 时：带 scene 视为混合，否则纯 2D
    const mode = parsed?.mode ?? (parsed?.scene ? 'hybrid' : '2d');
    return {
      version,
      mode,
      canvas: { ...DEFAULT_CANVAS, ...(parsed?.canvas ?? {}) },
      // 历史 v1 配置无 scene，补空壳；v2 直接采用
      scene: parsed?.scene ?? { ...DEFAULT_SCENE },
      // 老配置可能缺 data/mapping/props：补齐后再交给画布与属性面板，避免各处判空
      widgets: widgets.map((widget) => ({
        ...widget,
        props: widget.props ?? {},
        data: {
          mode: widget.data?.mode ?? 'static',
          datasetKey: widget.data?.datasetKey ?? '',
          staticRows: widget.data?.staticRows ?? [],
          mapping: widget.data?.mapping ?? {},
        },
      })),
    };
  } catch {
    return createDefaultConfig();
  }
};
