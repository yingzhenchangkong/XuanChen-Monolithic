import { theme } from 'ant-design-vue';

/**
 * 全站主题注册表（经典 / 水墨 / 墨夜 / 科技 / 护眼 / 绛紫 / 暖阳 / 暖夜 八主题，4 浅 4 暗）。
 *
 * 结构约定：
 * - key    主题标识，持久化到 localStorage（xc-theme）
 * - name   切换 UI 上显示的中文名
 * - token  antd AliasToken 覆盖（Provider 全站唯一，见 App.vue rootTheme）。
 *          🔴 只写 antd-vue 4.2.6 顶层支持的 token：ThemeConfig.token 类型是
 *          Partial<AliasToken>，组件级 token 必须走 theme.components，写在这里会被静默忽略。
 * - cssVars 自管 --xc-* 变量（见下方通用变量与侧栏专用变量）
 * - dark   是否暗色算法（墨夜已启用；路由级强制暗色不在此处，见 App.vue）
 *
 * 约束：
 * - 🔴 全站只允许 App.vue 这一个 Provider 消费注册表，业务页面禁止再嵌套
 *   不同 algorithm 的 ConfigProvider（大屏返回列表页变黑的根因，见 App.vue 注释）。
 * - 认证页（登录/注册等）的局部主题同样从本注册表取色，保持单一事实源。
 * - 语义色（成功/警告/危险）不随主题走，保持 antd 默认。
 */

export interface XcTheme {
  key: string;
  name: string;
  token: Record<string, string>;
  /** 写到 :root 的 CSS 变量（--xc-*），供业务组件/编辑器壳子的 scoped 样式引用 */
  cssVars: Record<string, string>;
  dark?: boolean;
}

/**
 * 自管 CSS 变量前缀约定。
 * 🔴 不用 antd 的 --ant-* 命名：antd-vue 4.2.6 不支持 React antd 5 的
 * theme.cssVar 配置（静默忽略、不生成变量），所以变量由 App.vue 按当前主题
 * 写入 :root，业务样式一律 var(--xc-primary) / var(--xc-primary-bg) 引用。
 */
export const XC_VAR_PRIMARY = '--xc-primary';
export const XC_VAR_PRIMARY_BG = '--xc-primary-bg';
/** 卡片/面板容器底色（普通页面的自定义卡片 + 富文本编辑器/阅读态外壳，2026-11-20 起编辑器也随主题切换） */
export const XC_VAR_BG_CONTAINER = '--xc-bg-container';
/** 卡片描边 */
export const XC_VAR_BORDER = '--xc-border';
/** 主要/次要文字色（暗色下反转） */
export const XC_VAR_TEXT_MAIN = '--xc-text-main';
export const XC_VAR_TEXT_SUB = '--xc-text-sub';
/** 更弱的说明文字（已完成项、空态提示），比 --xc-text-sub 再淡一档 */
export const XC_VAR_TEXT_MUTED = '--xc-text-muted';
/** 图表网格线/坐标轴/仪表盘底环（ECharts canvas 不读 CSS 变量，由注册表提供色值给 option） */
export const XC_VAR_CHART_SPLIT = '--xc-chart-split';
export const XC_VAR_CHART_AXIS = '--xc-chart-axis';
export const XC_VAR_CHART_TRACK = '--xc-chart-track';

/**
 * 侧栏专用变量（a-layout-sider + 暗色 a-menu）。
 * 由 App.vue 写到 :root，配合 html[data-xc-theme] 只作用于侧栏，消费方见 layout/sider/Index.vue。
 * 🔴 不要改回 token 里的 siderBg / darkItemBg / darkSubMenuItemBg 等 React antd 5 组件 token 名：
 * antd-vue 4.2.6 不认识这些键；其暗色菜单底色在 menu/style/index.js 里硬编码 #001529/#000c17，
 * 而全局 components.Menu 覆盖会同时污染亮色下拉菜单（如顶栏主题切换菜单），故用限定作用域的 CSS 覆盖。
 */
export const XC_VAR_SIDER_BG = '--xc-sider-bg';
export const XC_VAR_SIDER_SUBMENU_BG = '--xc-sider-submenu-bg';
export const XC_VAR_SIDER_HOVER_BG = '--xc-sider-hover-bg';
export const XC_VAR_SIDER_SELECTED_BG = '--xc-sider-selected-bg';

/**
 * 顶栏变量（a-layout-header）。
 * antd-vue 4.2.6 的 layout/style/index.js 把 colorBgHeader 硬编码为 #001529（明暗算法都一样），
 * 而顶栏文字色取 colorText：亮色算法下是深色，深字压深底。同侧栏一样不用 theme.components.Layout
 * （会连带改变其他布局区域），由注册表出变量 + html[data-xc-theme] 限定到顶栏覆盖。
 */
export const XC_VAR_HEADER_BG = '--xc-header-bg';
export const XC_VAR_HEADER_TEXT = '--xc-header-text';
export const XC_VAR_HEADER_BORDER = '--xc-header-border';

/**
 * 富文本工具栏配色（发布通知等页面）。
 * 默认不定义：rich-content.css 回退到 --ant-color-* / --xc-primary，其他主题外观不变；
 * 暖夜按墨夜 / 科技同款逻辑：取 layout 背景（比编辑区容器深一档）+ 浅色图标 + 半透明 hover，
 * 激活态才用主题强调色（亮琥珀），下拉回到容器色，避免整条高饱和橙棕显深。
 */
export const XC_VAR_RICH_TOOLBAR_BG = '--xc-rich-toolbar-bg';
export const XC_VAR_RICH_TOOLBAR_TEXT = '--xc-rich-toolbar-text';
export const XC_VAR_RICH_TOOLBAR_HOVER = '--xc-rich-toolbar-hover';
export const XC_VAR_RICH_TOOLBAR_SEP = '--xc-rich-toolbar-sep';
export const XC_VAR_RICH_TOOLBAR_ACTIVE_BG = '--xc-rich-toolbar-active-bg';
export const XC_VAR_RICH_TOOLBAR_ACTIVE_TEXT = '--xc-rich-toolbar-active-text';
/** 工具栏内「正文」标题下拉：深一档底色 + 亮一档边框，与工具栏同色系 */
export const XC_VAR_RICH_TOOLBAR_SELECT_BG = '--xc-rich-toolbar-select-bg';
export const XC_VAR_RICH_TOOLBAR_SELECT_BORDER = '--xc-rich-toolbar-select-border';

/** 水墨主色（系统中水墨主题用）：白字对比度约 13.8:1（WCAG AAA） */
export const INK_COLOR = '#2A2E35';
export const INK_COLOR_HOVER = '#454B54';
export const INK_COLOR_ACTIVE = '#1C1F24';

/**
 * 认证页强调色（登录/注册/强制改密）：水墨画背景为纯黑白灰，主色若沿用墨色会导致
 * 按钮与链接整页无焦点，2026-11-20 改用水墨 + 经典蓝点缀（用户选定）。
 * 主色 #0958D9 白字对比度约 6.4:1（AA 通过），比 antd 默认 #1677FF 更稳。
 */
export const AUTH_ACCENT = '#0958D9';
export const AUTH_ACCENT_HOVER = '#1677FF';
export const AUTH_ACCENT_ACTIVE = '#003EB3';

/**
 * 认证页强调色 CSS 变量：裸 <a>（忘记密码/立即注册）与滑块按钮吃不到 antd token，
 * 由 App.vue 随 AUTH_CSS_VARS 写入 :root，离开认证页自动清理。
 */
export const XC_VAR_AUTH_ACCENT = '--xc-auth-accent';
export const XC_VAR_AUTH_ACCENT_HOVER = '--xc-auth-accent-hover';
export const XC_VAR_AUTH_ACCENT_ACTIVE = '--xc-auth-accent-active';

/**
 * --ant-color-* 兼容桥接：ant-design-vue 4.2.6 不支持 theme.cssVar（静默忽略、不生成变量），
 * 但编辑器/甘特图等文件里有 120+ 处 var(--ant-color-xxx, 亮色 fallback) 用法（含 rich-content.css），
 * 在墨夜下因 fallback 全是浅色而残留白块。这里按主题把中性色桥接到 :root，
 * 让那些写法无需逐个改动即可随主题切换。语义色（error/success）不在此列，保持 antd 默认。
 * 🔴 各主题可在自己的 cssVars 里 spread 之后覆盖这些键实现按主题着色
 * （如 --ant-color-fill-quaternary：科技=海军蓝 #1F3A5E、暖夜=暖棕 #3E3327），
 * 必须放在 ...LIGHT/DARK_SHARED_VARS 之后，否则被共用值覆盖。
 * 🔴 若将来升级到会生成 --ant-color-* 的 antd 版本，可移除本桥接（inline :root 值优先，不冲突）。
 */
const ANT_BRIDGE_LIGHT: Record<string, string> = {
  '--ant-color-bg-container': '#ffffff',
  '--ant-color-bg-layout': '#f5f5f5',
  '--ant-color-bg-text-hover': 'rgba(0, 0, 0, 0.06)',
  '--ant-color-border': '#f0f0f0',
  '--ant-color-border-secondary': '#e5e6eb',
  '--ant-color-text': 'rgba(0, 0, 0, 0.88)',
  '--ant-color-text-primary': 'rgba(0, 0, 0, 0.88)',
  '--ant-color-text-secondary': 'rgba(0, 0, 0, 0.65)',
  '--ant-color-text-tertiary': 'rgba(0, 0, 0, 0.45)',
  '--ant-color-text-quaternary': '#c9cdd4',
  '--ant-color-fill-quaternary': '#f6f6f6',
};

const ANT_BRIDGE_DARK: Record<string, string> = {
  '--ant-color-bg-container': '#141414',
  '--ant-color-bg-layout': '#1a1a1a',
  '--ant-color-bg-text-hover': 'rgba(255, 255, 255, 0.08)',
  '--ant-color-border': '#303030',
  '--ant-color-border-secondary': '#2a2a2a',
  '--ant-color-text': 'rgba(255, 255, 255, 0.88)',
  '--ant-color-text-primary': 'rgba(255, 255, 255, 0.88)',
  '--ant-color-text-secondary': 'rgba(255, 255, 255, 0.65)',
  '--ant-color-text-tertiary': 'rgba(255, 255, 255, 0.45)',
  '--ant-color-text-quaternary': 'rgba(255, 255, 255, 0.30)',
  '--ant-color-fill-quaternary': '#2a2a2a',
};

/** 亮色顶栏：白底深字，与深蓝侧栏形成明确层次 */
const HEADER_VARS_LIGHT: Record<string, string> = {
  [XC_VAR_HEADER_BG]: '#ffffff',
  [XC_VAR_HEADER_TEXT]: 'rgba(0, 0, 0, 0.88)',
  [XC_VAR_HEADER_BORDER]: '#f0f0f0',
};

/** 暗色顶栏：与墨夜页面容器同色，避免残留 antd 硬编码的 #001529 */
const HEADER_VARS_DARK: Record<string, string> = {
  [XC_VAR_HEADER_BG]: '#141414',
  [XC_VAR_HEADER_TEXT]: 'rgba(255, 255, 255, 0.88)',
  [XC_VAR_HEADER_BORDER]: '#303030',
};

/** 亮色主题共用的容器/边框/文字/图表网格变量 */
const LIGHT_SHARED_VARS: Record<string, string> = {
  // 告知浏览器原生 UI（滚动条/表单控件/默认画布）按亮色渲染；
  // 当自定义滚动条样式在某内核失效时，原生滚动条至少保持亮色系，不会在暗色页残留白轨
  'color-scheme': 'light',
  [XC_VAR_BG_CONTAINER]: '#ffffff',
  [XC_VAR_BORDER]: '#f0f0f0',
  [XC_VAR_TEXT_MAIN]: 'rgba(0, 0, 0, 0.88)',
  [XC_VAR_TEXT_SUB]: 'rgba(0, 0, 0, 0.45)',
  [XC_VAR_TEXT_MUTED]: 'rgba(0, 0, 0, 0.35)',
  [XC_VAR_CHART_SPLIT]: 'rgba(0, 0, 0, 0.08)',
  [XC_VAR_CHART_AXIS]: 'rgba(0, 0, 0, 0.15)',
  [XC_VAR_CHART_TRACK]: 'rgba(0, 0, 0, 0.06)',
  ...ANT_BRIDGE_LIGHT,
  ...HEADER_VARS_LIGHT,
};

/** 暗色主题共用的容器/边框/文字/图表网格变量 */
const DARK_SHARED_VARS: Record<string, string> = {
  // 告知浏览器原生 UI 按暗色渲染：原生滚动条变暗轨深滑块（修复暗色页残留系统白轨），
  // 表单控件/自动填充/原生画布底色也随之走暗色。App.vue 经 style.setProperty 写入 :root。
  'color-scheme': 'dark',
  [XC_VAR_BG_CONTAINER]: '#141414',
  [XC_VAR_BORDER]: '#303030',
  [XC_VAR_TEXT_MAIN]: 'rgba(255, 255, 255, 0.88)',
  [XC_VAR_TEXT_SUB]: 'rgba(255, 255, 255, 0.45)',
  [XC_VAR_TEXT_MUTED]: 'rgba(255, 255, 255, 0.35)',
  [XC_VAR_CHART_SPLIT]: 'rgba(255, 255, 255, 0.10)',
  [XC_VAR_CHART_AXIS]: 'rgba(255, 255, 255, 0.20)',
  [XC_VAR_CHART_TRACK]: 'rgba(255, 255, 255, 0.12)',
  // 滚动条（basic.css 全局细条样式消费）：暗色用白色低透明度，替代系统默认白轨宽条
  '--xc-scrollbar-thumb': 'rgba(255, 255, 255, 0.20)',
  '--xc-scrollbar-thumb-hover': 'rgba(255, 255, 255, 0.32)',
  ...ANT_BRIDGE_DARK,
  ...HEADER_VARS_DARK,
};

/** 水墨侧栏色（原 ink 主题里那组无效组件 token 的正确落点） */
const INK_SIDER_VARS: Record<string, string> = {
  [XC_VAR_SIDER_BG]: INK_COLOR,
  [XC_VAR_SIDER_SUBMENU_BG]: '#23272E',
  [XC_VAR_SIDER_HOVER_BG]: '#3A3F47',
  [XC_VAR_SIDER_SELECTED_BG]: INK_COLOR_HOVER,
};

/** 墨夜侧栏色（比页面容器 #141414 略亮，保持侧栏层次） */
const INK_DARK_SIDER_VARS: Record<string, string> = {
  [XC_VAR_SIDER_BG]: '#1E2126',
  [XC_VAR_SIDER_SUBMENU_BG]: '#171A1E',
  [XC_VAR_SIDER_HOVER_BG]: '#2A2E35',
  [XC_VAR_SIDER_SELECTED_BG]: INK_COLOR_HOVER,
};

/** 科技：深海军蓝底 + 青蓝强调色（原"侧栏与顶栏同底色一体感"改为与墨夜/暖夜同构的明度分层，用户 2026-11-25 选定） */
const TECH_BG = '#0D1E33';
// 容器色 = antd 暗色算法对种子的派生值（colorBgContainer = 种子 lighten(+8)），
// 自定义面板/富文本外壳与 antd 卡片严格同色（暖夜 #342A21 即同构做法，墨夜结构参照 2026-11-25）
const TECH_SURFACE = '#153153';
// 🔴 边框不能贴着背景明度走：#1B3A5C 对容器对比仅约 1.4:1，输入框/表格边框全部隐形；
// #285c9d（种子推导）又偏艳。#3D628F 是降饱和钢蓝（hsl 215,40%,40%），对容器约 2.1:1，
// 既不刺眼也勾得出轮廓。次级边框（表格内线）稍暗一档。
const TECH_BORDER = '#3D628F';
const TECH_BORDER_SECONDARY = '#2A4A6E';
const TECH_PRIMARY = '#22D3EE';

const TECH_SIDER_VARS: Record<string, string> = {
  // 同墨夜（#1E2126 vs #141414）/ 暖夜（#2B2218 vs #1B1611）同构：侧栏比页面底色亮一档做层次；
  // 原与内容区同色 #0D1E33 边界完全消失（用户反馈），先试过分界线后改为明度差方案
  [XC_VAR_SIDER_BG]: '#152A45',
  [XC_VAR_SIDER_SUBMENU_BG]: '#0F2440',
  [XC_VAR_SIDER_HOVER_BG]: '#163A5F',
  [XC_VAR_SIDER_SELECTED_BG]: '#0E4E6E',
};

const TECH_HEADER_VARS: Record<string, string> = {
  // 顶栏取容器色（=卡片同色），标签栏行/页面底保持种子色：形成"顶栏+卡片一体 / 底座一体"
  // 的双段结构（用户 2026-11-25 参照截图格式：1=顶栏=卡片、2=标签栏=页底）
  [XC_VAR_HEADER_BG]: TECH_SURFACE,
  [XC_VAR_HEADER_TEXT]: 'rgba(255, 255, 255, 0.88)',
  // 顶栏底线用次级边框：参考墨夜 #303030 的低调分界（对底色 ~1.75:1），
  // 原主边框 #3D628F 达 ~2.4:1，横贯全宽的一条线过抢（用户 2026-11-25 参考墨夜微调）
  [XC_VAR_HEADER_BORDER]: TECH_BORDER_SECONDARY,
};

/** 护眼：豆沙绿容器/顶栏 + 深绿主色/侧栏（编辑器外壳也随主题染成豆沙绿，用户显式设置的正文颜色不变） */
const EYE_GREEN_CONTAINER = '#F4F8EF';
const EYE_GREEN_BORDER = '#DCE5D8';
const EYE_GREEN_SIDER_VARS: Record<string, string> = {
  [XC_VAR_SIDER_BG]: '#2F5D3A',
  [XC_VAR_SIDER_SUBMENU_BG]: '#285032',
  [XC_VAR_SIDER_HOVER_BG]: '#3D6B49',
  [XC_VAR_SIDER_SELECTED_BG]: '#3F7A4D',
};
const EYE_GREEN_HEADER_VARS: Record<string, string> = {
  [XC_VAR_HEADER_BG]: EYE_GREEN_CONTAINER,
  [XC_VAR_HEADER_TEXT]: 'rgba(0, 0, 0, 0.88)',
  [XC_VAR_HEADER_BORDER]: EYE_GREEN_BORDER,
};

/** 绛紫：白容器 + 紫罗兰主色/侧栏，浅紫强调底；顶栏淡紫染色（同护眼绿手法，避免恒白不随主题） */
const PURPLE_HEADER_VARS: Record<string, string> = {
  [XC_VAR_HEADER_BG]: '#F7F6FD',
  [XC_VAR_HEADER_TEXT]: 'rgba(0, 0, 0, 0.88)',
  [XC_VAR_HEADER_BORDER]: '#E2E0F6',
};
const PURPLE_SIDER_VARS: Record<string, string> = {
  [XC_VAR_SIDER_BG]: '#3C3489',
  [XC_VAR_SIDER_SUBMENU_BG]: '#322B75',
  [XC_VAR_SIDER_HOVER_BG]: '#4A42A0',
  [XC_VAR_SIDER_SELECTED_BG]: '#534AB7',
};

/** 暖阳：暖白容器/边框 + 琥珀主色 + 暖褐侧栏 */
const WARM_CONTAINER = '#FFFCF5';
const WARM_BORDER = '#EFE6D9';
const WARM_SIDER_VARS: Record<string, string> = {
  [XC_VAR_SIDER_BG]: '#292524',
  [XC_VAR_SIDER_SUBMENU_BG]: '#221E1D',
  [XC_VAR_SIDER_HOVER_BG]: '#3B3432',
  [XC_VAR_SIDER_SELECTED_BG]: '#443C38',
};
/** 暖阳顶栏：暖白容器同色 + 暖棕描边（同护眼绿：顶栏取主题容器色） */
const WARM_HEADER_VARS: Record<string, string> = {
  [XC_VAR_HEADER_BG]: WARM_CONTAINER,
  [XC_VAR_HEADER_TEXT]: 'rgba(0, 0, 0, 0.88)',
  [XC_VAR_HEADER_BORDER]: WARM_BORDER,
};

/** 暖夜：咖啡暗底（colorBgBase 种子染色）+ 琥珀强调，唯一暖色暗色生态位 */
const WARM_DARK_BG = '#1B1611';
const WARM_DARK_SURFACE = '#342A21';
const WARM_DARK_BORDER = '#463A2E';
const WARM_DARK_ACCENT = '#E8A33D';
const WARM_DARK_SIDER_VARS: Record<string, string> = {
  // 侧栏明确亮暖一档，向容器 #342A21 的暖棕靠拢（同 ~35° 色相），消除"冷左暖右"割裂；
  // 前两版 #1E1913/#251D14 与页面底色 #1B1611 只差几个色阶，肉眼无感知（用户 2026-11-25 二次反馈）
  [XC_VAR_SIDER_BG]: '#2B2218',
  [XC_VAR_SIDER_SUBMENU_BG]: '#241C13',
  [XC_VAR_SIDER_HOVER_BG]: '#3B2F22',
  [XC_VAR_SIDER_SELECTED_BG]: '#4A3A28',
};
const WARM_DARK_HEADER_VARS: Record<string, string> = {
  // 顶栏取容器色（=卡片 #342A21 同色），与科技同构：顶栏+卡片一体，标签栏行/页面底保持种子色
  [XC_VAR_HEADER_BG]: WARM_DARK_SURFACE,
  [XC_VAR_HEADER_TEXT]: 'rgba(255, 248, 240, 0.88)',
  // 顶栏底线单独收淡一档（#463A2E 对底色 ~1.5:1 → #3A2F24 ~1.35:1），
  // 参考墨夜 #303030 的"刚能看出"分界；全局 --xc-border 仍用 WARM_DARK_BORDER 不动
  [XC_VAR_HEADER_BORDER]: '#3A2F24',
};

/**
 * info 类提示（a-alert type="info" 等）的别名 token。
 * 🔴 antd-vue 4.2.6 把 colorInfo 当固定种子 #1677ff，不随 colorPrimary 推导：
 * 结果所有浅色主题共用 #e6f4ff 浅蓝底、所有暗色主题共用 #111a2c 深蓝底，
 * 切主题时提示背景纹丝不动（用户 2026-11-20 反馈）。这里按主题强调色显式覆盖
 * 背景/边框/图标三色（ThemeConfig.token 类型是 Partial<AliasToken>，支持别名覆盖）。
 * 成功/警告/危险语义色仍保持 antd 默认，不在此列。
 */
const infoTokens = (icon: string, bg: string, border: string) => ({
  colorInfo: icon,
  colorInfoBg: bg,
  colorInfoBorder: border,
});

/**
 * 经典侧栏变量 = antd 暗色菜单默认值（Menu theme='dark' 源码硬编码：
 * colorItemBg #001529 / colorSubItemBg #000c17 / hover 为暗色算法白色 alpha 0.12 填充 /
 * 选中色 = colorPrimary 默认蓝）。
 * 🔴 侧栏 CSS 选择器已通用化为 html[data-xc-theme]（同顶栏，不枚举主题 key——
 * 曾枚举漏护眼/绛紫/暖阳/暖夜 4 主题残留 antd 默认深蓝），经典也必须定义全套变量兜底，
 * 否则 var() 未定义时 background 回落 transparent 穿底。
 */
const CLASSIC_SIDER_VARS: Record<string, string> = {
  [XC_VAR_SIDER_BG]: '#001529',
  [XC_VAR_SIDER_SUBMENU_BG]: '#000c17',
  [XC_VAR_SIDER_HOVER_BG]: 'rgba(255, 255, 255, 0.12)',
  [XC_VAR_SIDER_SELECTED_BG]: '#1677ff',
};

export const THEMES: XcTheme[] = [
  {
    key: 'classic',
    name: '经典',
    // 空 token = antd 默认蓝，保持升级兼容；侧栏变量 = antd 默认值，视觉完全等同原生
    token: {},
    cssVars: {
      [XC_VAR_PRIMARY]: '#1677ff',
      [XC_VAR_PRIMARY_BG]: '#e6f4ff',
      ...LIGHT_SHARED_VARS,
      ...CLASSIC_SIDER_VARS,
    },
  },
  {
    key: 'ink',
    name: '水墨',
    token: {
      colorPrimary: INK_COLOR,
      colorPrimaryHover: INK_COLOR_HOVER,
      colorPrimaryActive: INK_COLOR_ACTIVE,
      colorLink: INK_COLOR,
      colorLinkHover: INK_COLOR_HOVER,
      ...infoTokens(INK_COLOR, '#ECEDEF', '#D3D5D9'),
    },
    cssVars: {
      [XC_VAR_PRIMARY]: INK_COLOR,
      [XC_VAR_PRIMARY_BG]: '#ECEDEF',
      ...LIGHT_SHARED_VARS,
      '--ant-color-fill-quaternary': '#EFF1F3',
      ...INK_SIDER_VARS,
    },
  },
  {
    key: 'inkDark',
    name: '墨夜',
    dark: true,
    // 暗色下主色取墨色 hover 档（#454B54）：白字对比度约 7.4:1（AAA）；
    // 若用 #2A2E35 会与暗色底糊在一起。文字/图标类强调色用更亮的浅墨（见 cssVars）
    token: {
      colorPrimary: INK_COLOR_HOVER,
      colorPrimaryHover: '#5D646E',
      colorPrimaryActive: '#33383F',
      // 链接用蓝灰而非纯灰：与正文白区分出可点性（#141414 底上 9.1:1）
      colorLink: '#9DB9D6',
      colorLinkHover: '#BCD2E8',
      ...infoTokens('#A6ADB8', '#2A2E35', '#454B54'),
    },
    cssVars: {
      [XC_VAR_PRIMARY]: '#A6ADB8',
      [XC_VAR_PRIMARY_BG]: '#2A2E35',
      ...DARK_SHARED_VARS,
      '--ant-color-fill-quaternary': '#2A2E35',
      ...INK_DARK_SIDER_VARS,
    },
  },
  {
    key: 'tech',
    name: '科技',
    dark: true,
    // 🔴 colorBgBase 是暗色算法的种子色：以海军蓝为种子推导全部背景/填充/边框，
    // antd 组件（卡片/表格/输入框/下拉/弹窗）整体从默认中性黑灰变深海军系，
    // 消除"左侧海军蓝侧栏 + 右侧中性黑内容区"的割裂（colorBgLayout 暗色下默认纯黑 #000000）。
    // 墨夜主题刻意保持中性黑灰，不加种子。
    // 双轨制：组件主色用深青 #0E7490（白字 5.4:1，AA 达标——亮青 #22D3EE 白字仅 1.8:1 不合格）；
    // 亮青降级为装饰色，保留在 --xc-primary（图标/边框/高亮，海军蓝底上 9.3:1）与 colorLink。
    // hover/active 沿暗色算法方向：hover 亮一档，active 压深。
    token: {
      colorBgBase: TECH_BG,
      colorPrimary: '#0E7490',
      colorPrimaryHover: '#0891B2',
      colorPrimaryActive: '#0B5E75',
      colorLink: '#67E8F9',
      colorLinkHover: '#A5F3FC',
      // 种子推导的 colorBorder #285c9d 偏艳，压到与 --xc-border / 面板边框同一语言
      colorBorder: TECH_BORDER,
      colorBorderSecondary: TECH_BORDER_SECONDARY,
      ...infoTokens(TECH_PRIMARY, '#0E3A47', '#0E7490'),
    },
    cssVars: {
      ...DARK_SHARED_VARS,
      [XC_VAR_PRIMARY]: TECH_PRIMARY,
      [XC_VAR_PRIMARY_BG]: '#0E3A47',
      [XC_VAR_BG_CONTAINER]: TECH_SURFACE,
      [XC_VAR_BORDER]: TECH_BORDER,
      [XC_VAR_TEXT_SUB]: 'rgba(224, 242, 254, 0.65)',
      [XC_VAR_TEXT_MUTED]: 'rgba(224, 242, 254, 0.45)',
      [XC_VAR_CHART_SPLIT]: 'rgba(103, 232, 249, 0.12)',
      [XC_VAR_CHART_AXIS]: 'rgba(103, 232, 249, 0.22)',
      [XC_VAR_CHART_TRACK]: 'rgba(103, 232, 249, 0.10)',
      '--ant-color-bg-container': TECH_SURFACE,
      '--ant-color-bg-layout': TECH_BG,
      '--ant-color-border': TECH_BORDER,
      '--ant-color-border-secondary': TECH_BORDER_SECONDARY,
      // 容器(#153153)上的海军蓝填充（hover/选中底），比容器亮一档，替代共用灰 #2a2a2a
      '--ant-color-fill-quaternary': '#1F3A5E',
      ...TECH_SIDER_VARS,
      ...TECH_HEADER_VARS,
    },
  },
  {
    key: 'eyeGreen',
    name: '护眼',
    // colorBgBase 浅绿种子：亮色算法下卡片/表格/输入框整体染豆沙绿，护眼主题的核心手法
    token: {
      colorBgBase: EYE_GREEN_CONTAINER,
      colorPrimary: '#2E7D32',
      colorPrimaryHover: '#43A047',
      colorPrimaryActive: '#256528',
      colorLink: '#2E7D32',
      colorLinkHover: '#43A047',
      ...infoTokens('#2E7D32', '#E3F0E4', '#B7D8B9'),
    },
    cssVars: {
      [XC_VAR_PRIMARY]: '#2E7D32',
      [XC_VAR_PRIMARY_BG]: '#E3F0E4',
      [XC_VAR_BG_CONTAINER]: EYE_GREEN_CONTAINER,
      [XC_VAR_BORDER]: EYE_GREEN_BORDER,
      [XC_VAR_CHART_SPLIT]: 'rgba(47, 93, 58, 0.12)',
      [XC_VAR_CHART_AXIS]: 'rgba(47, 93, 58, 0.24)',
      [XC_VAR_CHART_TRACK]: 'rgba(47, 93, 58, 0.10)',
      ...LIGHT_SHARED_VARS,
      '--ant-color-fill-quaternary': '#EAF1E6',
      ...EYE_GREEN_SIDER_VARS,
      ...EYE_GREEN_HEADER_VARS,
    },
  },
  {
    key: 'purple',
    name: '绛紫',
    token: {
      colorPrimary: '#534AB7',
      colorPrimaryHover: '#6B62C9',
      colorPrimaryActive: '#463D9E',
      colorLink: '#534AB7',
      colorLinkHover: '#6B62C9',
      ...infoTokens('#534AB7', '#EEEDFE', '#C5C0F5'),
    },
    cssVars: {
      [XC_VAR_PRIMARY]: '#534AB7',
      [XC_VAR_PRIMARY_BG]: '#EEEDFE',
      ...LIGHT_SHARED_VARS,
      '--ant-color-fill-quaternary': '#F1F0FA',
      ...PURPLE_SIDER_VARS,
      ...PURPLE_HEADER_VARS,
    },
  },
  {
    key: 'warm',
    name: '暖阳',
    token: {
      colorPrimary: '#B45309',
      colorPrimaryHover: '#D97706',
      colorPrimaryActive: '#93440A',
      colorLink: '#B45309',
      colorLinkHover: '#D97706',
      ...infoTokens('#B45309', '#FAEEDA', '#E8C896'),
    },
    cssVars: {
      [XC_VAR_PRIMARY]: '#B45309',
      [XC_VAR_PRIMARY_BG]: '#FAEEDA',
      [XC_VAR_BG_CONTAINER]: WARM_CONTAINER,
      [XC_VAR_BORDER]: WARM_BORDER,
      [XC_VAR_CHART_SPLIT]: 'rgba(96, 70, 40, 0.12)',
      [XC_VAR_CHART_AXIS]: 'rgba(96, 70, 40, 0.24)',
      [XC_VAR_CHART_TRACK]: 'rgba(96, 70, 40, 0.10)',
      ...LIGHT_SHARED_VARS,
      '--ant-color-fill-quaternary': '#F7F1E7',
      ...WARM_SIDER_VARS,
      ...WARM_HEADER_VARS,
    },
  },
  {
    key: 'warmDark',
    name: '暖夜',
    dark: true,
    // colorBgBase 咖啡种子：暗色算法推导暖棕系背景（同科技的种子染色手法）；
    // 主色琥珀 #B45309 白字 5.0:1，hover 亮一档 #D97706（暗色算法方向）；强调色用亮琥珀
    token: {
      colorBgBase: WARM_DARK_BG,
      colorPrimary: '#B45309',
      colorPrimaryHover: '#D97706',
      colorPrimaryActive: '#8F4506',
      colorLink: WARM_DARK_ACCENT,
      colorLinkHover: '#F0B455',
      // 种子推导边框偏浅（#6c5844），压到与 --xc-border 同一语言
      colorBorder: WARM_DARK_BORDER,
      colorBorderSecondary: '#2C241C',
      ...infoTokens(WARM_DARK_ACCENT, '#3A2E1F', '#6B522E'),
    },
    cssVars: {
      ...DARK_SHARED_VARS,
      [XC_VAR_PRIMARY]: WARM_DARK_ACCENT,
      [XC_VAR_PRIMARY_BG]: '#3A2E1F',
      [XC_VAR_BG_CONTAINER]: WARM_DARK_SURFACE,
      [XC_VAR_BORDER]: WARM_DARK_BORDER,
      [XC_VAR_TEXT_MAIN]: 'rgba(255, 248, 240, 0.88)',
      [XC_VAR_TEXT_SUB]: 'rgba(255, 238, 220, 0.62)',
      [XC_VAR_TEXT_MUTED]: 'rgba(255, 238, 220, 0.42)',
      [XC_VAR_CHART_SPLIT]: 'rgba(232, 163, 61, 0.12)',
      [XC_VAR_CHART_AXIS]: 'rgba(232, 163, 61, 0.22)',
      [XC_VAR_CHART_TRACK]: 'rgba(232, 163, 61, 0.10)',
      '--ant-color-bg-container': WARM_DARK_SURFACE,
      '--ant-color-bg-layout': WARM_DARK_BG,
      '--ant-color-border': WARM_DARK_BORDER,
      '--ant-color-border-secondary': '#2C241C',
      // 比容器(#342A21)浅一档的暖棕填充，替代共用灰 #2a2a2a
      '--ant-color-fill-quaternary': '#3E3327',
      ...WARM_DARK_SIDER_VARS,
      ...WARM_DARK_HEADER_VARS,
      // 工具栏对齐墨夜 / 科技：layout 底 + 浅字 + 半透明 hover，激活态才用强调色；
      // 比之前整条 #9C4A0B 高饱和橙棕更轻，且下拉回到容器色同款层次
      [XC_VAR_RICH_TOOLBAR_BG]: WARM_DARK_BG,
      [XC_VAR_RICH_TOOLBAR_TEXT]: 'rgba(255, 248, 240, 0.88)',
      [XC_VAR_RICH_TOOLBAR_HOVER]: 'rgba(255, 255, 255, 0.08)',
      [XC_VAR_RICH_TOOLBAR_SEP]: '#2C241C',
      [XC_VAR_RICH_TOOLBAR_ACTIVE_BG]: '#3A2E1F',
      [XC_VAR_RICH_TOOLBAR_ACTIVE_TEXT]: WARM_DARK_ACCENT,
      [XC_VAR_RICH_TOOLBAR_SELECT_BG]: WARM_DARK_SURFACE,
      [XC_VAR_RICH_TOOLBAR_SELECT_BORDER]: WARM_DARK_BORDER,
    },
  },
];

export const DEFAULT_THEME_KEY = 'classic';

export const getThemeByKey = (key: string): XcTheme =>
  THEMES.find((t) => t.key === key) ?? THEMES[0];

/**
 * 路由级主题覆盖规则（单一事实源，此前散落在 App.vue 的 DARK_THEME_ROUTES）。
 * - 大屏设计器/查看器：强制暗色，优先级最高，用户选了水墨进入大屏仍是蓝色暗色科技风。
 *   path === 前缀 或 path.startsWith(`${前缀}/`)，覆盖 /visualization/designer/:id 等子路由。
 * - 认证页（登录/注册/强制改密）：固定水墨亮色，不随系统内所选主题变化（水墨画背景）。
 *   以 root Provider 按路由切换实现，业务页不得再嵌套不同 algorithm 的 Provider。
 */
export const isRouteDark = (path: string): boolean =>
  ['/visualization/designer', '/visualization/viewer'].some(
    (p) => path === p || path.startsWith(`${p}/`),
  );

export const isAuthRoute = (path: string): boolean =>
  ['/login', '/register', '/force-change-password'].some(
    (p) => path === p || path.startsWith(`${p}/`),
  );

/** 大屏设计器/查看器路由强制暗色时的 --xc-* 变量 */
export const ROUTE_DARK_CSS_VARS: Record<string, string> = {
  [XC_VAR_PRIMARY]: '#40a9ff',
  [XC_VAR_PRIMARY_BG]: '#153450',
  ...DARK_SHARED_VARS,
  ...INK_DARK_SIDER_VARS,
};

/** 大屏强制暗色路由的 antd token（与 ROUTE_DARK_CSS_VARS 的 #40a9ff 同源） */
export const ROUTE_DARK_PRIMARY = '#40a9ff';

/**
 * 认证页主题（全站唯一 Provider 按路由切换使用）。
 * - 显式 defaultAlgorithm：即使当前用户选了墨夜，认证页也不得被暗色算法穿透（输入框/勾选框变黑底）。
 * - 背景与容器沿用 ink 水墨系，但强调色（主按钮/链接）改经典蓝：纯黑白灰水墨背景上
 *   再压墨色按钮会全页无焦点，蓝色点缀既点睛又不破坏水墨感（用户 2026-11-20 选定）。
 * - info 提示恢复 antd 标准浅蓝：找回密码弹窗的 a-alert 用浅蓝底，图标/文字色与强调蓝同源
 *   （用户 2026-11-20 要求；此前误覆盖成墨灰导致提示框失去原有浅蓝视觉）。
 */
export const AUTH_THEME = {
  algorithm: theme.defaultAlgorithm,
  token: {
    ...getThemeByKey('ink').token,
    colorPrimary: AUTH_ACCENT,
    colorPrimaryHover: AUTH_ACCENT_HOVER,
    colorPrimaryActive: AUTH_ACCENT_ACTIVE,
    colorLink: AUTH_ACCENT,
    colorLinkHover: AUTH_ACCENT_HOVER,
    colorInfo: AUTH_ACCENT,
    colorInfoBg: '#e6f4ff',
    colorInfoBorder: '#91caff',
  },
};

/**
 * 认证页 CSS 变量集合：水墨底 + 经典蓝强调色。
 * no 侧栏变量（认证页无侧栏），并带专用 --xc-auth-accent* 供裸 <a> 与滑块按钮使用。
 */
export const AUTH_CSS_VARS: Record<string, string> = {
  ...getThemeByKey('ink').cssVars,
  [XC_VAR_PRIMARY]: AUTH_ACCENT,
  [XC_VAR_AUTH_ACCENT]: AUTH_ACCENT,
  [XC_VAR_AUTH_ACCENT_HOVER]: AUTH_ACCENT_HOVER,
  [XC_VAR_AUTH_ACCENT_ACTIVE]: AUTH_ACCENT_ACTIVE,
};

/**
 * 图表配色（ECharts 系列语义色以外的文字/网格）：从主题注册表 cssVars 取值，
 * 避免各图表文件自行硬编码两套明暗色造成双事实源。
 * 注意：canvas 绘制读不到 CSS 变量，因此由注册表直接提供色值字符串给 option。
 * 系列语义色（如 CPU 绿/黄/红）刻意不随主题，保证含义恒定。
 */
export const getChartPalette = (themeKey: string) => {
  const vars = getThemeByKey(themeKey).cssVars;
  return {
    textMain: vars[XC_VAR_TEXT_MAIN],
    textSub: vars[XC_VAR_TEXT_SUB],
    splitLine: vars[XC_VAR_CHART_SPLIT],
    axisLine: vars[XC_VAR_CHART_AXIS],
    gaugeTrack: vars[XC_VAR_CHART_TRACK],
  };
};

/**
 * CAD 查看器主题：MlCadViewer 只认 light/dark 两态 + packed 24-bit RGB 背景色，
 * 从主题注册表的 --xc-bg-container 直接派生，避免再维护一份明暗/背景色映射。
 * 背景取容器色（与卡片/文本预览内容区同色），暗色主题下不再残留白底画布。
 */
export const getCadViewerTheme = (themeKey: string): { theme: 'light' | 'dark'; background: number } => {
  const t = getThemeByKey(themeKey);
  const hex = t.cssVars[XC_VAR_BG_CONTAINER]?.replace('#', '') ?? 'ffffff';
  return {
    theme: t.dark ? 'dark' : 'light',
    background: Number.parseInt(hex, 16),
  };
};

/** 墨夜主题与大屏强制暗色路由共用 darkAlgorithm（全站仍只有 App.vue 一个 Provider） */
export const darkAlgorithm = theme.darkAlgorithm;
