/**
 * bpmn-js 主题桥接（设计器 + 审批弹窗流程图预览共用）
 *
 * <p>bpmn-js 18 的画布/调色板/右键菜单样式走 @bpmn-io/theme 的 --bio-* 语义令牌，
 * 默认值写死在库自带的 .bio-theme-parent（由库挂到 .djs-container 上），因此浅色主题下正常、
 * 暗色主题下整块画布和调色板仍是白的；这部分由 bpmn-theme.css 在更内层选择器覆盖。</p>
 *
 * 流程图形（节点填充/描边/文字）则由 BpmnRenderer 直接把字面量颜色写进 SVG
 * （默认 fill=white、stroke=黑），CSS 变量到不了 SVG 属性，所以构造 Modeler/Viewer 时
 * 把返回对象放到 options.bpmnRenderer 字段注入。构造 options 本身就是 DI config，
 * 🔴 不要再包一层 `config: { bpmnRenderer: ... }`（实测无效，节点仍是白底黑字）。
 */

/** 主题变量读取失败时的亮色兜底（与 bpmn-js 默认值一致） */
const FALLBACKS = {
  fill: '#ffffff',
  stroke: 'hsl(225, 10%, 15%)',
  label: 'hsl(225, 10%, 15%)',
};

/** 供 Modeler / Viewer 构造 options 的 bpmnRenderer 字段使用（平铺，不包 config） */
export const getBpmnRendererThemeConfig = () => {
  const style = getComputedStyle(document.documentElement);
  const read = (name: string, fallback: string) => style.getPropertyValue(name).trim() || fallback;
  const text = read('--xc-text-main', FALLBACKS.label);
  return {
    defaultFillColor: read('--xc-bg-container', FALLBACKS.fill),
    defaultStrokeColor: text,
    defaultLabelColor: text,
  };
};
