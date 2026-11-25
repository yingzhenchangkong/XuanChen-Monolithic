<template>
  <div class="xc-cad-viewer">
    <a-spin v-if="loading" class="cad-loading" tip="正在加载 CAD 查看器组件（首次较慢）" />
    <a-result v-else-if="error" status="warning" :title="error" />
    <component :is="viewerComp" v-else-if="viewerComp" :url="url" locale="zh" :theme="cadTheme.theme"
      :background="cadTheme.background" class="cad-canvas" @create="onViewerCreate" />
  </div>
</template>

<script setup lang="ts">
/**
 * CAD 图纸预览封装（DWG / DXF）。
 *
 * 基于 @mlightcad/cad-viewer（MIT，浏览器端解析渲染，无后端依赖）：
 * - DXF 用内置 MIT 解析器；DWG 走 @mlightcad/libredwg-converter（LibreDWG WASM，
 *   GPL——按官方设计隔离在独立 Web Worker bundle 里，与主应用代码分离）
 * - worker / wasm 静态资源由 scripts/copy-cad-workers.mjs 拷到 public/workers
 *
 * 整个 cad-viewer（含 three.js、element-plus）体积很大，全部走动态 import 懒加载，
 * 只在第一次打开 CAD 预览时才拉取，不进首屏 chunk。Element Plus / vue-i18n 是
 * cad-viewer 的宿主要求，安装为插件后其内部组件才能解析（与 antd 的 a-* 前缀无冲突）。
 *
 * ⚠️ 单例时序（踩过的坑）：AcApDocManager 是单例，MlCadViewer 挂载时会携带真实容器
 * 调 createInstance；若我们先擅自 createInstance（只为传 worker 地址），单例已存在，
 * 容器参数被忽略，视图会绑到默认游离 canvas（300x150、不在文档里）→ 画布 0 尺寸白屏。
 * 解决：包裹 createInstance，把 worker 地址合并进 MlCadViewer 传来的参数（它携带容器）。
 * 另：文档打开过程会重置视图背景色，需在 documentCreated 后重放 background prop。
 */
import { computed, getCurrentInstance, onMounted, onUnmounted, ref, shallowRef, watch, type App } from 'vue';
import { message } from 'ant-design-vue';
import { useSettingsStore } from '@/stores';
import { getCadViewerTheme } from '@/themes';

defineProps<{ url: string }>();

/** 查看器明暗与画布背景随系统主题（单一事实源 themes/index.ts），暗色主题不再残留白底 */
const settingsStore = useSettingsStore();
const cadTheme = computed(() => getCadViewerTheme(settingsStore.themeKey));
/** @create 回调里重放背景用（文档打开各阶段会重置背景色），始终取当前主题值 */
let reapplyBackground: (() => void) | null = null;
watch(cadTheme, () => reapplyBackground?.());

const loading = ref(true);
const error = ref('');
const viewerComp = shallowRef<unknown>(null);
/** @create 事件回调（非 setup 执行期）里产生的资源清理函数，组件卸载时统一执行 */
const viewerCleanups: Array<() => void> = [];
onUnmounted(() => viewerCleanups.forEach((fn) => fn()));

const workerBase = `${import.meta.env.BASE_URL}workers/`.replace('//workers', '/workers');
/**
 * CAD 字体源（离线自托管）：mlightcad 默认从 jsDelivr CDN 拉字体清单
 * （https://cdn.jsdelivr.net/gh/mlightcad/cad-data/fonts/），国内网络取不到会报
 * 「无法从 ... 获取可用的字体信息」。字体文件已全量落到 public/cad-assets/fonts/
 * （99 个 shx/woff + fonts.json，约 44MB），这里通过 baseUrl 指向本地——
 * AcApDocManager 内部按 `${baseUrl}/fonts/` 拼字体地址，所以 baseUrl 只给到
 * cad-assets 这一级（不能带结尾斜杠，否则会拼成 //fonts 变成协议相对 URL）。
 */
const cadAssetsBase = `${import.meta.env.BASE_URL}cad-assets`.replace('//cad-assets', '/cad-assets');
const CAD_WORKER_URLS = {
  dwgParser: `${workerBase}libredwg-parser-worker.js`,
  mtextRender: `${workerBase}mtext-renderer-worker.js`,
};

/** 跨实例只初始化一次（插件安装 / DWG 转换器注册都是全局单例操作） */
let initPromise: Promise<void> | null = null;
/** @create 回调里要用，initCadRuntime 加载后暂存 */
let simpleViewerMod: typeof import('@mlightcad/cad-simple-viewer') | null = null;

/**
 * 字体告警对账（模块级一次性初始化）：FontManager 是跨实例单例，fontLoaded
 * 监听器只在首次调用时挂一个，避免 MlCadViewer 重复 create 时反复注册泄漏。
 * 主线程桥接对 worker 的 fontLoaded 只按消息名清 missedFonts，遇到「pool 一次性
 * dispatch 后又收到新的 fontNotFound」或 worker 侧补丁未生效时，已加载字体的
 * 告警条目会永久残留——这里累积已加载主名，供轮询对账时判断哪些 missed 条目
 * 实际早已加载成功（applyRemoteFontLoaded 同时清 fontRequestFailed）。
 */
let reconcileInit: Promise<void> | null = null;
const loadedFontNames = new Set<string>();
let fontMgrInstance: import('@mlightcad/mtext-renderer').FontManager | null = null;
function ensureFontReconcile(): void {
  if (reconcileInit) return;
  reconcileInit = import('@mlightcad/mtext-renderer')
    .then(({ FontManager }) => {
      fontMgrInstance = FontManager.instance;
      FontManager.instance.events.fontLoaded.addEventListener((e) => {
        if (e?.fontName) loadedFontNames.add(e.fontName.trim().toLowerCase());
      });
    })
    .catch(() => {
      /* mtext-renderer 未安装时跳过对账，仅保留诊断日志 */
      reconcileInit = null;
    });
}

/** MlCadViewer 完成挂载（单例已带真实容器创建）后重放背景色（打开过程会重置它） */
function onViewerCreate() {
  const dm = simpleViewerMod?.AcApDocManager.tryGetInstance();
  if (!dm) return;
  const applyBackground = () => {
    const bg = cadTheme.value.background;
    if (dm.curView && dm.curView.backgroundColor !== bg) {
      dm.curView.backgroundColor = bg;
    }
  };
  reapplyBackground = applyBackground;
  //背景色在文档打开各阶段会被反复重置（documentCreated 时设置的值会被后续
  //转换/取景覆盖），因此事件 + 多级延时兜底，直到打开完成后的最后一次生效
  dm.events.documentCreated.addEventListener(applyBackground);
  dm.events.documentActivated.addEventListener(applyBackground);
  [200, 800, 2000, 4000].forEach((t) => window.setTimeout(applyBackground, t));
  //诊断：curView.missedData.fonts 与官方告警面板同源（键=渲染时精确命中的缺失字体名）。
  //fonts.json 别名映射必须与这些名字逐字匹配（大小写不敏感），用于排查告警残留；
  //告警可能滞后（字体加载有超时窗口），故持续轮询直到拿到非空清单或组件销毁
  const missedSeen = new Set<string>();
  let catalogLogged = false;
  //告警对账（兜底）：用全局已加载主名清单清理「已加载但告警残留」的 missed 条目，
  //并 dispatch 一次 fontLoaded 让官方告警面板联动清理 + 调度字形重绘
  ensureFontReconcile();
  const reconcileMissedFonts = (
    fonts: Record<string, number>,
    catalog: Array<{ name?: string[]; file?: string }>,
  ) => {
    if (!fontMgrInstance) return;
    let cleared = false;
    for (const raw of Object.keys(fonts)) {
      const key = raw.trim().toLowerCase();
      let ok = loadedFontNames.has(key);
      if (!ok) {
        const entry = catalog.find((e) =>
          e.name?.some((n) => n.trim().toLowerCase() === key),
        );
        const stem = entry?.file?.replace(/\.[^.]+$/, '').toLowerCase();
        if (stem && loadedFontNames.has(stem)) ok = true;
      }
      if (ok) {
        fontMgrInstance.applyRemoteFontLoaded(raw);
        fontMgrInstance.events.fontLoaded.dispatch({ fontName: raw });
        cleared = true;
      }
    }
    if (cleared) {
      console.info('[XCCadViewer 字体对账] 已加载字体的残留缺失告警已清理');
    }
  };
  const diagTimer = window.setInterval(() => {
    const catalog: Array<{ name?: string[]; file?: string }> =
      (dm as { avaiableFonts?: Array<{ name?: string[]; file?: string }> }).avaiableFonts ?? [];
    //首轮无论有无缺失都报告一次目录状态（验证 fonts.json 是否加载成功）
    if (!catalogLogged && catalog.length > 0) {
      catalogLogged = true;
      console.info(`[XCCadViewer 调试] 本地字体目录已加载 ${catalog.length} 个字体（fonts.json）`);
    }
    //与 findFontInfoByName 同款匹配（name 数组 trim+lowercase），区分两类死因：
    //目录无=别名缺；目录有但缺失=字体文件加载/解析失败
    const catalogNames = new Set(
      catalog.flatMap((e) => e.name?.map((n) => n.trim().toLowerCase()) ?? []),
    );
    const fonts: Record<string, number> | undefined = dm.curView?.missedData?.fonts;
    const names = fonts ? Object.keys(fonts) : [];
    const fresh = names.filter((n) => !missedSeen.has(n));
    if (fresh.length) {
      fresh.forEach((n) => missedSeen.add(n));
      const detail = names
        .map((n) => `${n}(${catalogNames.has(n.trim().toLowerCase()) ? '目录有·加载失败' : '目录无'})`)
        .join(', ');
      console.warn(
        `[XCCadViewer 缺失字体诊断|目录${catalog.length}条]`,
        detail,
        `| 已加载主名:[${[...loadedFontNames].join(',') || '无'}]`,
      );
    }
    reconcileMissedFonts(fonts ?? {}, catalog);
  }, 1000);
  //终态报告：字体加载与对账通常在打开后几秒内完成，15 秒时输出一次全量状态——
  //此时若 missedData 仍有条目即为「永久残留」，为空则是首帧瞬时告警（正常）
  viewerCleanups.push(
    (() => {
      const t = window.setTimeout(() => {
        const fonts: Record<string, number> | undefined = dm.curView?.missedData?.fonts;
        const names = fonts ? Object.keys(fonts) : [];
        console.info(
          `[XCCadViewer 字体终态@15s]`,
          names.length ? `仍缺失: ${names.join(', ')}` : '无缺失（瞬时告警已全部清除）',
          `| 已加载主名: [${[...loadedFontNames].join(',') || '无'}]`,
          `| 对账模块: ${fontMgrInstance ? '已就绪' : '未就绪'}`,
        );
      }, 15000);
      return () => window.clearTimeout(t);
    })(),
  );
  //onViewerCreate 由 @create 事件触发，不在 setup() 执行期，此处不能直接调
  //onUnmounted（Vue 会警告 no active component instance），清理函数交给 setup
  //里注册的 onUnmounted 统一执行（MlCadViewer 可能重复触发 create，逐个登记）
  viewerCleanups.push(() => {
    window.clearInterval(diagTimer);
    reapplyBackground = null;
  });
}

async function initCadRuntime(app: App): Promise<void> {
  const [cadViewer, elementPlus, dataModel, libredwg, simpleViewer] = await Promise.all([
    import('@mlightcad/cad-viewer'),
    import('element-plus'),
    import('@mlightcad/data-model'),
    import('@mlightcad/libredwg-converter'),
    import('@mlightcad/cad-simple-viewer'),
  ]);
  simpleViewerMod = simpleViewer;
  //cad-viewer.js 自带 `import './cad-viewer.css'`（其 css 已由 copy 脚本就地修补 v-bind 占位）
  await import('element-plus/dist/index.css');
  //注册 DWG → 数据库 转换器（必须在打开 DWG 前完成；本函数整页只跑一次）
  const { AcDbDatabaseConverterManager, AcDbFileType } = dataModel;
  const { AcDbLibreDwgConverter } = libredwg;
  AcDbDatabaseConverterManager.instance.register(
    AcDbFileType.DWG,
    new AcDbLibreDwgConverter({
      useWorker: true,
      parserWorkerUrl: CAD_WORKER_URLS.dwgParser,
    }),
  );
  //包裹 createInstance：单例必须由 MlCadViewer 携带真实容器创建（见文件头「单例时序」），
  //这里把 worker 地址与本地字体源合并进它传来的参数，不做任何提前创建
  const docManagerClass = simpleViewer.AcApDocManager as unknown as {
    createInstance: (opts?: Record<string, unknown>) => unknown;
  };
  const origCreate = docManagerClass.createInstance.bind(docManagerClass);
  docManagerClass.createInstance = (opts = {}) =>
    origCreate({ ...opts, webworkerFileUrls: CAD_WORKER_URLS, baseUrl: cadAssetsBase });
  //安装 cad-viewer 依赖的宿主插件（element-plus / vue-i18n），与 antd 的 a-* 前缀无冲突。
  //app 必须由调用方在生命周期钩子同步段抓取后传入——本函数内部全是 await，
  //此时 getCurrentInstance() 已返回 null，插件会被静默跳过（vue-i18n 随即报
  //「Need to install with `app.use` function」）。
  app.use(elementPlus.default ?? elementPlus);
  if (cadViewer.i18n) app.use(cadViewer.i18n);
}

onMounted(async () => {
  //必须在首个 await 之前同步抓取根 app 实例（见 initCadRuntime 注释）
  const app = getCurrentInstance()?.appContext.app;
  try {
    if (!initPromise) {
      if (!app) throw new Error('无法获取应用实例');
      initPromise = initCadRuntime(app);
    }
    await initPromise;
    const { MlCadViewer } = await import('@mlightcad/cad-viewer');
    viewerComp.value = MlCadViewer;
  } catch (e) {
    console.error('[XCCadViewer] CAD 查看器初始化失败', e);
    error.value = 'CAD 查看器组件加载失败，请检查网络后重试';
    message.error(error.value);
  } finally {
    loading.value = false;
  }
});
</script>

<style scoped>
.xc-cad-viewer {
  width: 100%;
  height: 100%;
  position: relative;
  background: var(--xc-bg-container);
  /* cad-viewer 内部（.ml-cad-viewer-container、状态栏、浮动对话框）全是 position:fixed
     全页设计，嵌在弹窗里会逃逸到视口。CSS 规定 transform 非 none 即成为 fixed
     后代的包含块，一行即可把整个查看器（含浮动对话框）约束在本容器内 */
  transform: translateZ(0);
  overflow: hidden;
}

.cad-loading {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
}

.cad-canvas {
  width: 100%;
  height: 100%;
}
</style>
