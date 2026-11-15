/**
 * 思维导图「结构 + 外观」预设。
 *
 * 只列出 simple-mind-map 精简入口内置的布局（详见
 * node_modules/simple-mind-map/src/core/render/Render.js 的 layouts 映射）：
 * 向右/向左逻辑图、思维导图、组织/目录组织图、鱼骨图 2 种、时间轴 5 种，共 12 种。
 * 官方常量里另外两个 rightFishbone / rightFishbone2 在精简版没有布局实现，
 * 切换后会静默回退成逻辑图，因此不列入选项。
 */

export const DEFAULT_LAYOUT = 'logicalStructure';
export const DEFAULT_STYLE = 'classic';

export interface LayoutOption {
  label: string;
  value: string;
}

export const LAYOUT_OPTIONS: LayoutOption[] = [
  { label: '逻辑图（向右）', value: DEFAULT_LAYOUT },
  { label: '逻辑图（向左）', value: 'logicalStructureLeft' },
  { label: '思维导图', value: 'mindMap' },
  { label: '鱼骨图', value: 'fishbone' },
  { label: '鱼骨图（带头尾）', value: 'fishbone2' },
  { label: '目录组织图', value: 'catalogOrganization' },
  { label: '组织结构图', value: 'organizationStructure' },
  { label: '时间轴', value: 'timeline' },
  { label: '时间轴2', value: 'timeline2' },
  { label: '竖向时间轴', value: 'verticalTimeline' },
  { label: '竖向时间轴2', value: 'verticalTimeline2' },
  { label: '竖向时间轴3', value: 'verticalTimeline3' },
];

/** 白名单校验：未知或已下线的布局值（如历史快照里的自定义布局）一律回退默认 */
export const isValidLayout = (value: unknown): value is string =>
  typeof value === 'string' && LAYOUT_OPTIONS.some((item) => item.value === value);

/** 主题配置只写差异项，库的 mergeTheme 会与默认主题深合并 */
export interface StylePreset {
  key: string;
  label: string;
  config: Record<string, unknown>;
}

const makeStyle = (
  main: string,
  background: string,
  rootFill: string,
  text: string,
  nodeFill = '#fff',
): Record<string, unknown> => ({
  backgroundColor: background,
  lineColor: main,
  generalizationLineColor: main,
  root: { fillColor: rootFill, startColor: rootFill, color: '#fff' },
  second: { fillColor: nodeFill, borderColor: main, startColor: main, color: text },
  node: { fillColor: nodeFill, borderColor: main, startColor: main, color: text },
  generalization: { fillColor: nodeFill, borderColor: main, startColor: main, color: text },
});

export const STYLE_PRESETS: StylePreset[] = [
  { key: DEFAULT_STYLE, label: '经典青绿', config: {} },
  { key: 'blue', label: '沉稳蓝', config: makeStyle('#3b6fc0', '#f4f8ff', '#2f5aa8', '#33445f') },
  { key: 'orange', label: '暖阳橙', config: makeStyle('#e08b45', '#fff8f1', '#d97a2b', '#6a4a32') },
  { key: 'purple', label: '雅致紫', config: makeStyle('#7a5cc0', '#f8f5ff', '#6a4bb0', '#4b3d6b') },
  {
    key: 'dark',
    label: '深色',
    config: makeStyle('#5c7f95', '#1f2329', '#2f6f7a', '#e6ebf2', '#2a303a'),
  },
];

export const STYLE_OPTIONS: LayoutOption[] = STYLE_PRESETS.map(({ key, label }) => ({
  label,
  value: key,
}));

/** 未识别的样式 key 返回 undefined，调用方据此回退默认并清洗脏数据 */
export const getStyleConfig = (key: unknown): Record<string, unknown> | undefined =>
  STYLE_PRESETS.find((item) => item.key === key)?.config;

/** 基础样式：画布背景与连线，作为 v2 快照的可选差异项持久化 */
export interface BaseStyleConfig {
  backgroundColor?: string;
  lineColor?: string;
  lineWidth?: number;
}

/**
 * 外观预设 + 用户自定义基础样式 → 传给 setThemeConfig 的差异配置。
 * 只做一层对象合并即可（预设的 root/second/node 与基础样式的根级字段互不覆盖），
 * 库内部 render 时还会与默认主题做完整深合并。
 */
export const mergeStyleConfig = (
  preset: Record<string, unknown> | undefined,
  base: BaseStyleConfig | undefined,
): Record<string, unknown> => {
  const result: Record<string, unknown> = {};
  const assign = (src?: Record<string, unknown>) => {
    if (!src) return;
    Object.entries(src).forEach(([key, value]) => {
      if (value && typeof value === 'object' && !Array.isArray(value)) {
        result[key] = {
          ...((result[key] as Record<string, unknown>) ?? {}),
          ...(value as Record<string, unknown>),
        };
      } else {
        result[key] = value;
      }
    });
  };
  assign(preset);
  assign(base as Record<string, unknown> | undefined);
  return result;
};
