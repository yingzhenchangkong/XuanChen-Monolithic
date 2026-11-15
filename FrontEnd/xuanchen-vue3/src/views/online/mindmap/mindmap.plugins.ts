/**
 * 思维导图插件装配。
 *
 * 官方 Web Demo 与本项目用的是同一个 simple-mind-map 版本，功能差距只在于
 * 插件注册：精简入口 index.js 的 pluginList 为空，必须显式 usePlugin。
 * 这里只装配「按需增强」所需的 7 个静态插件；富文本 / 滚动条较重且会改变
 * 编辑行为，做成可开关的动态插件（addPlugin / removePlugin）。
 *
 * usePlugin 是类级静态方法（MindMap.pluginList 全局），内部按插件引用去重，
 * 因此编辑器反复进出不会重复注册。
 */
import MindMap from 'simple-mind-map';
import ExportPlugin from 'simple-mind-map/src/plugins/Export.js';
import DragPlugin from 'simple-mind-map/src/plugins/Drag.js';
import SelectPlugin from 'simple-mind-map/src/plugins/Select.js';
import KeyboardNavigationPlugin from 'simple-mind-map/src/plugins/KeyboardNavigation.js';
import PainterPlugin from 'simple-mind-map/src/plugins/Painter.js';
import SearchPlugin from 'simple-mind-map/src/plugins/Search.js';
import MiniMapPlugin from 'simple-mind-map/src/plugins/MiniMap.js';
import RichTextPlugin from 'simple-mind-map/src/plugins/RichText.js';
import ScrollbarPlugin from 'simple-mind-map/src/plugins/Scrollbar.js';

/** 需要用户手动开启的插件（会改变编辑行为或增加界面元素） */
export const DYNAMIC_PLUGINS = {
  richText: RichTextPlugin,
  scrollbar: ScrollbarPlugin,
} as const;

export type DynamicPluginKey = keyof typeof DYNAMIC_PLUGINS;

let installed = false;

/** 静态插件只需注册一次；每个 MindMap 实例构造时自动 initPlugin */
export const installMindMapPlugins = (): void => {
  if (installed) return;
  installed = true;
  MindMap.usePlugin(ExportPlugin)
    .usePlugin(DragPlugin)
    .usePlugin(SelectPlugin)
    .usePlugin(KeyboardNavigationPlugin)
    .usePlugin(PainterPlugin)
    .usePlugin(SearchPlugin)
    .usePlugin(MiniMapPlugin);
};

/** 动态插件开关：addPlugin 只影响当前实例，removePlugin 会做 beforePluginRemove 清理 */
export const toggleDynamicPlugin = (
  mindMap: MindMap,
  key: DynamicPluginKey,
  enabled: boolean,
): void => {
  const plugin = DYNAMIC_PLUGINS[key];
  if (enabled) {
    mindMap.addPlugin(plugin);
  } else {
    mindMap.removePlugin(plugin);
  }
};
