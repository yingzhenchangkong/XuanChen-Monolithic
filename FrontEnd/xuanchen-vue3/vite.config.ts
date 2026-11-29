import { fileURLToPath, URL } from 'node:url'
import { readFileSync } from 'node:fs'

import { defineConfig, loadEnv } from 'vite'
import type { Plugin } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'
import Components from 'unplugin-vue-components/vite'
import { AntDesignVueResolver } from 'unplugin-vue-components/resolvers'

/**
 * 全量菜单图标名（图标虚拟模块与 dev 预构建共用同一份清单）
 */
const MENU_ICON_NAMES: string[] = JSON.parse(
  readFileSync(fileURLToPath(new URL('./src/components/iconpicker/icon.json', import.meta.url)), 'utf-8')
)

/**
 * 虚拟模块 virtual:ant-icons-all：
 * 仅“菜单动态图标解析”和“图标选择器”需要按名字访问全量 antd 图标。
 * 从桶模块 import * 会把全量 700+ 图标钉死在引用它的初始 chunk 中，
 * 这里改用 788 条图标深度路径（每个图标独立 ES 模块）生成聚合模块，
 * 再让使用方以动态 import() / 懒加载页面方式引用，使全量图标只进异步 chunk
 */
const VIRTUAL_ICONS_ID = 'virtual:ant-icons-all'
const antIconsVirtual = (): Plugin => {
  const resolvedId = '\0' + VIRTUAL_ICONS_ID
  const code = [
    ...MENU_ICON_NAMES.map((name) => `import ${name} from '@ant-design/icons-vue/es/icons/${name}.js'`),
    `export const icons = { ${MENU_ICON_NAMES.join(', ')} }`,
  ].join('\n')
  return {
    name: 'ant-icons-virtual',
    resolveId(id) {
      return id === VIRTUAL_ICONS_ID ? resolvedId : null
    },
    load(id) {
      return id === resolvedId ? code : null
    },
  }
}

// https://vite.dev/config/
export default defineConfig(({ command, mode }) => {
  // envPrefix 为 APP_，这里用同一前缀读取（proxy target 仅供 Node 侧 dev server 使用）
  const env = loadEnv(mode, fileURLToPath(new URL('.', import.meta.url)), 'APP_')
  // 后端地址只作为 dev server 的代理目标，绝不会出现在浏览器侧，默认本地 8080，
  // 可在 .env.<mode> 或环境变量中通过 APP_PROXY_TARGET 覆盖
  const proxyTarget = env.APP_PROXY_TARGET || 'http://localhost:8080'
  // WebSocket 握手按规范必须携带 Origin，且后端有防 CSWSH 的 Origin 白名单
  //（默认仅 http://localhost:8060）。dev server 端口可能被占用而自动切换，
  // 这里由代理在 WS 升级时统一改写 Origin，使任意 dev 端口都无需改动后端 CORS 配置
  const proxyWsOrigin = env.APP_PROXY_WS_ORIGIN || 'http://localhost:8060'
  // API 文档必须原样转发（不能 rewrite 掉 /api 前缀），且与前端同源，
  // 否则 /api-docs-ui 会变成 /-docs-ui 被后端判未认证，皮肤脚本也读不到 sessionStorage.token。
  const docProxy = () => ({
    target: proxyTarget,
    changeOrigin: true,
    configure: (proxy: any) => {
      proxy.on('proxyReq', (req: any) => req.removeHeader('origin'))
    },
  })

  return {
    plugins: [
      vue(),
      // 全量图标聚合虚拟模块（仅异步 chunk 使用）
      antIconsVirtual(),
      // ant-design-vue 组件与模板中静态使用的图标按需自动引入（可 tree-shaking），
      // v4 样式由 cssinjs 在组件使用时注入，入口保留 reset.css 即可，无需 resolver 导入样式
      Components({
        resolvers: [
          // 图标走深度路径引入（独立 ES 模块），避免 resolver 从桶模块具名引入时，
          // 被“全量图标命名空间”的共享模块图钉死在初始 chunk
          (componentName: string) => {
            if (/^(?:[A-Za-z][A-Za-z0-9]*)(Outlined|Filled|TwoTone)$/.test(componentName)) {
              return {
                name: 'default',
                as: componentName,
                from: `@ant-design/icons-vue/es/icons/${componentName}.js`,
              }
            }
            return undefined
          },
          AntDesignVueResolver({ importStyle: false }),
        ],
        dts: false,
      }),
      // DevTools 仅本地开发服务启用；任何 build（pro/test）都不打包其运行时
      ...(command === 'serve' ? [vueDevTools()] : []),
    ],
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url))
      },
      // Tiptap 3 / ProseMirror 必须单实例：装出多份 @tiptap/pm 会触发 plugin key 冲突
      dedupe: ['@tiptap/core', '@tiptap/pm', 'prosemirror-model', 'prosemirror-state', 'prosemirror-view'],
    },
    envPrefix: "APP_",
    optimizeDeps: {
      // 运行期才会被发现的依赖必须全部在启动期声明，否则首次进入对应页面时
      // Vite 才发现“新依赖”，触发重新预构建并通过 HMR 强制整页 full-reload——
      // 表现为：登录后首次点击菜单长时间无响应，几秒后页面自动刷新，再点才正常。
      include: [
        // ① 菜单图标：虚拟模块 virtual:ant-icons-all 是内存生成的，启动期的 esbuild
        //    依赖扫描器扫不到它内部 788 条 @ant-design/icons-vue 深路径裸导入。
        ...MENU_ICON_NAMES.map((name) => `@ant-design/icons-vue/es/icons/${name}.js`),
        // ② unplugin-vue-components 的模板自动引入同样对扫描器不可见：
        //    AntDesignVueResolver(v4) 注入的是 'ant-design-vue/es' 桶模块（全部组件共用
        //    该入口）与日期组件内部的 'ant-design-vue/es/date-picker/dayjs'。
        'ant-design-vue/es',
        'ant-design-vue/es/locale/zh_CN',
        'ant-design-vue/es/date-picker/dayjs',
        // ③ 仅在懒加载页面/钩子中出现的依赖：首页图表、富文本编辑器、表格拖拽、
        //    日期语言包等。静态扫描虽可能命中部分，但显式声明可确保冷缓存首次启动
        //    即完成预构建，不依赖”曾被访问过”的缓存学习。
        //    注意：echarts 实际使用的是按需引入的子路径入口（echarts/core 等），
        //    它们与 'echarts' 桶模块是不同的预构建条目，必须分别声明。
        'echarts/core',
        'echarts/charts',
        'echarts/components',
        'echarts/renderers',
        '@tiptap/vue-3',
        '@tiptap/core',
        // @tiptap/pm 是「只导出子路径」的元包：package.json 的 exports 里没有 "."
        // 根入口，写裸包名会让 dev 启动预构建解析 "." 失败并直接中断启动。
        // 按 Tiptap 各扩展内部实际引用的子路径逐项声明（全量 13 个 exports，
        // 多列两个很小的包无副作用，且能覆盖后续新增扩展）。
        '@tiptap/pm/changeset',
        '@tiptap/pm/commands',
        '@tiptap/pm/dropcursor',
        '@tiptap/pm/gapcursor',
        '@tiptap/pm/history',
        '@tiptap/pm/inputrules',
        '@tiptap/pm/keymap',
        '@tiptap/pm/model',
        '@tiptap/pm/schema-list',
        '@tiptap/pm/state',
        '@tiptap/pm/tables',
        '@tiptap/pm/transform',
        '@tiptap/pm/view',
        '@tiptap/extensions',
        '@tiptap/starter-kit',
        '@tiptap/extension-image',
        '@tiptap/extension-text-align',
        '@tiptap/extension-text-style',
        '@tiptap/extension-color',
        '@tiptap/extension-text-style',
        '@tiptap/extension-text-style/background-color',
        '@tiptap/extension-placeholder',
        '@tiptap/extension-character-count',
        'sortablejs',
        'dayjs',
        'dayjs/locale/zh-cn',
        'axios',
        // ④ 思维导图：精简入口 index.js 与按需注册的各插件都是独立的预构建入口，
        //    显式声明避免首次进入编辑器才触发重新预构建 / 整页刷新
        'simple-mind-map',
        'simple-mind-map/src/plugins/Export.js',
        'simple-mind-map/src/plugins/Drag.js',
        'simple-mind-map/src/plugins/Select.js',
        'simple-mind-map/src/plugins/KeyboardNavigation.js',
        'simple-mind-map/src/plugins/Painter.js',
        'simple-mind-map/src/plugins/Search.js',
        'simple-mind-map/src/plugins/MiniMap.js',
        'simple-mind-map/src/plugins/RichText.js',
        'simple-mind-map/src/plugins/Scrollbar.js',
        // ⑤ CAD 预览（@mlightcad）：全部只在 XCCadViewer 懒加载时出现，且字体告警
        //    对账还会运行时动态 import '@mlightcad/mtext-renderer'——不声明的话
        //    首次预览必触发重新预构建 + 整页 full-reload，恰好打断字体加载过程
        '@mlightcad/cad-viewer',
        '@mlightcad/cad-simple-viewer',
        '@mlightcad/data-model',
        '@mlightcad/libredwg-converter',
        '@mlightcad/mtext-renderer',
        // ⑥ 甘特图：dhtmlx-gantt 10 Community（MIT）。XCGantt 仅在懒加载的
        //    /onlinedoc/gantt/edit/:id 全屏编辑器中出现，显式声明避免冷缓存首次进入时重新预构建 + full-reload
        'dhtmlx-gantt',
        // ⑦ 三维大屏：three 及其子路径（GLTFLoader / OrbitControls）。本工程 three 版本锁定
        //    0.186.1（与 CAD 查看器共用），必须写有 "." 根导出的包/子路径，不能写裸元包名
        //    （如 'three/examples'）；声明后避免首次进入设计器/展示页触发重新预构建 + full-reload
        'three',
        'three/examples/jsm/loaders/GLTFLoader.js',
        'three/examples/jsm/controls/OrbitControls.js',
      ],
    },
    server: {
      // 开发期预热：dev server 启动后即后台转换布局与全部视图模块（懒加载路由
      // 正是按需即时编译的，首次点击菜单要等整条模块链转换完才会渲染）。
      // 预热后首次点击与后续点击体感一致；warmup 以低优先级运行，不影响页面可用。
      warmup: {
        clientFiles: [
          './src/layout/**/*.vue',
          './src/views/**/*.vue',
        ],
      },
      port: 8060,
      proxy: {
        // Swagger UI 文档入口、规范、静态皮肤资源：原样转发到后端，不做 rewrite。
        // 必须放在 /api 规则之前——否则 /api-docs-ui 会被 /api 规则吃掉前缀变成
        // /-docs-ui，后端按未认证处理直接返回 401（页面打不开）。
        // 文档留在 dev server 同源下，皮肤脚本才能从 sessionStorage.token 自动填 token。
        '/api-docs-ui': docProxy(),
        '/api-doc-skin': docProxy(),
        '/v3/api-docs': docProxy(),
        '/swagger-ui': docProxy(),
        // 浏览器始终同源请求 /api/**，由 dev server 转发到后端并去掉 /api 前缀，
        // 开发期不再直连后端、不依赖后端 CORS 放行。
        // 注意：不能直接代理 /system、/monitor 等路径——它们同时是前端 SPA 路由前缀
        // （如页面地址 /system/user），直接代理会把浏览器的页面导航/history 回退劫持到后端，
        // 因此用独立的 /api 命名空间隔离接口与页面
        // 用 /api/（带斜杠）避免误匹配 /api-docs-ui 等非接口路径
        '/api/': {
          target: proxyTarget,
          changeOrigin: true,
          ws: true, // /api/ws WebSocket 升级请求同样转发（rewrite 对 ws 生效）
          rewrite: (path) => path.replace(/^\/api/, ''),
          configure: (proxy) => {
            // 浏览器视角这是同源请求（页面与 /api 同在 dev server 端口下），本就不存在 CORS。
            // 但 http-proxy 默认会原样转发浏览器的 Origin 头，后端 CORS 白名单若未包含
            // 当前 dev server 端口（如 8060 被占用自动切到 8061），会直接回 403
            // “Invalid CORS request”——开发期又被后端 CORS 配置绑架。
            // dev server 才是对浏览器负责的同源端点，转发时剥离 HTTP 请求的 Origin，
            // 让后端按普通同源请求处理，不再受后端 CORS 白名单约束
            proxy.on('proxyReq', (req: any) => req.removeHeader('origin'));
            // WS 不能剥离 Origin（后端强制白名单校验），改为统一改写为白名单内的 dev 来源，
            // 这样 dev server 在任意端口都能完成 WS 握手
            proxy.on('proxyReqWs', (req: any) => req.setHeader('origin', proxyWsOrigin));
          },
        },
      },
    },
  }
})
