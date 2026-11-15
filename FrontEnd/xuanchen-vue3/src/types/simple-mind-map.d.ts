/**
 * simple-mind-map 类型声明（包声称带 types 但发布产物缺失，按需宽松声明）
 * 参考版本：0.14.0-fix.3；仅声明本项目用到的 API 面
 */
declare module 'simple-mind-map' {
  export interface MindMapNodeData {
    data: {
      text: string;
      uid?: string;
      [key: string]: unknown;
    };
    children: MindMapNodeData[];
  }

  export interface MindMapFullSnapshot {
    layout?: string;
    root: MindMapNodeData;
    theme?: {
      template?: string;
      config?: Record<string, unknown>;
    };
    view?: unknown;
  }

  export interface MindMapNode {
    getData<T = unknown>(key: string): T;
    /** 是否为根节点 */
    isRoot?: boolean;
    [key: string]: unknown;
  }

  export interface MindMapOptions {
    el: HTMLElement;
    data?: MindMapNodeData;
    layout?: string;
    theme?: string;
    themeConfig?: Record<string, unknown>;
    readonly?: boolean;
    /** 鼠标滚轮行为：zoom=缩放（默认 move=平移画布） */
    mousewheelAction?: 'zoom' | 'move';
    /** true=左键框选、右键拖画布；默认 false=右键框选、左键拖画布 */
    useLeftKeySelectionRightKeyDrag?: boolean;
    [key: string]: unknown;
  }

  /** 搜索插件实例（只有注册 Search 插件后才存在） */
  export interface MindMapSearch {
    search(text: string, callback?: () => void): void;
    endSearch(): void;
    searchNext(callback?: () => void, index?: number): void;
    jump(index: number, callback?: () => void): void;
    replace(text: string, jumpNext?: boolean): void;
    replaceAll(text: string): void;
  }

  /** 小地图插件实例 */
  export interface MindMapMiniMap {
    calculationMiniMap(
      width: number,
      height: number,
    ): {
      svgHTML: string;
      viewBoxStyle: Record<string, string>;
      miniMapBoxScale: number;
      miniMapBoxLeft: number;
      miniMapBoxTop: number;
      getImgUrl(callback: (url: string) => void): void;
    };
    onMousedown(e: MouseEvent): void;
    onMousemove(e: MouseEvent, sensitivity?: number): void;
    onMouseup(): void;
  }

  export default class MindMap {
    constructor(options: MindMapOptions);

    /** 注册插件：精简入口 index.js 默认不注册任何插件，导出前必须注册 Export */
    static usePlugin(plugin: unknown, opt?: Record<string, unknown>): typeof MindMap;

    /** 获取数据；withConfig=true 时返回 {layout, root, theme:{template,config}, view} 全量快照 */
    getData(withConfig?: boolean): MindMapNodeData | MindMapFullSnapshot;
    /** 当前结构布局值 */
    getLayout(): string;
    /** 切换布局（只接受内置 layoutValueList，越界值会被重置成逻辑图） */
    setLayout(layout: string, notRender?: boolean): void;
    /** 只传差异配置即可，库每次 render 会与默认主题深合并 */
    setThemeConfig(config: Record<string, unknown>, notRender?: boolean): void;
    /** 动态挂载插件到当前实例（会加入类级 pluginList） */
    addPlugin(plugin: unknown, opt?: Record<string, unknown>): void;
    /** 从当前实例卸载插件 */
    removePlugin(plugin: unknown): void;
    /** 执行命令：INSERT_CHILD_NODE / INSERT_NODE / REMOVE_NODE / SET_NODE_STYLE 等 */
    execCommand(...args: unknown[]): void;
    on(event: string, handler: (...args: any[]) => void): void;
    off(event: string, handler: (...args: any[]) => void): void;
    destroy(): void;

    view: {
      reset(): void;
      /** 当前缩放比例 */
      scale: number;
      enlarge(): void;
      narrow(): void;
      fit(): void;
      setScale(scale: number): void;
      [key: string]: unknown;
    };
    render: {
      render(): void;
      [key: string]: unknown;
    };
    renderer: {
      /** 当前选中节点列表 */
      activeNodeList: MindMapNode[];
      /** 根节点移到画布中心（保持当前缩放） */
      setRootNodeCenter(): void;
      [key: string]: unknown;
    };
    /** Search 插件实例（注册后才有） */
    search: MindMapSearch;
    /** MiniMap 插件实例（注册后才有） */
    miniMap: MindMapMiniMap;
    /** Painter 插件实例（注册后才有） */
    painter: { startPainter(): void; endPainter(): void };
    /**
     * 导出：第二参是 isDownload（true 时库内部自行触发下载），不是 includeConfig。
     * png/svg 返回 data:URL 字符串；内部异常被库吞掉时返回 undefined。
     */
    export(
      type: 'png' | 'svg' | 'json' | 'pdf' | 'smm',
      isDownload?: boolean,
      name?: string,
      ...rest: unknown[]
    ): Promise<string | null | undefined>;
  }
}

/** 按需引入的导出插件（精简入口未注册，需 MindMap.usePlugin 注册） */
declare module 'simple-mind-map/src/plugins/Export.js' {
  const plugin: unknown;
  export default plugin;
}

/** 其余插件深路径入口（Drag / Select / Search / MiniMap / RichText 等） */
declare module 'simple-mind-map/src/plugins/*' {
  const plugin: unknown;
  export default plugin;
}
