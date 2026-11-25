/**
 * 把 CAD 查看器（@mlightcad）运行所需的 Web Worker / WASM 静态资源
 * 从 node_modules 拷贝到 public/workers，供前端按固定 URL 加载。
 *
 * 为什么不直接用包内路径：libredwg 的 worker 在运行期按「与自身同目录」
 * 加载 libredwg-web.wasm，走 Vite 打包会被改名打散，放到 public 下最稳。
 * npm postinstall 钩子自动执行，也可手动 `npm run copy:cad-workers`。
 */
import { copyFileSync, mkdirSync, existsSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = join(dirname(fileURLToPath(import.meta.url)), '..');
const destDir = join(root, 'public', 'workers');
mkdirSync(destDir, { recursive: true });

const files = [
  // DWG 解析 worker（GPL，隔离在独立 worker bundle 中）+ 其同目录加载的 wasm
  'node_modules/@mlightcad/libredwg-converter/dist/libredwg-parser-worker.js',
  'node_modules/@mlightcad/libredwg-converter/dist/libredwg-web.wasm',
  // MTEXT 排版 worker（AcApDocManager.webworkerFileUrls.mtextRender 指向它）
  'node_modules/@mlightcad/cad-simple-viewer/dist/mtext-renderer-worker.js',
];

let copied = 0;
for (const rel of files) {
  const src = join(root, rel);
  if (!existsSync(src)) {
    console.warn(`[copy-cad-workers] 跳过（不存在）：${rel}`);
    continue;
  }
  copyFileSync(src, join(destDir, rel.split('/').pop()));
  copied++;
}

// DWG 解析 worker：libredwg wasm 把 DWG 里 ANSI_936(GBK) 编码的 TEXT/MTEXT
// 字节按 UTF-16LE 解成了乱码汉字（如「屻卦浩畓籮…」实际是「{\fSimSun|…;位置：…}」）。
// 图层名/块名等表字段正常，只有实体 textContent / xdata.appName 中招。
// 这里在 worker 返回解析结果前把这类字符串按 UTF-16LE 取回字节、再用 GBK 解码；
// 用可读性评分决定是否采用，正常字符串（含「风井」等本来就正确的中文）保持不变。
const dwgWorker = join(destDir, 'libredwg-parser-worker.js');
if (existsSync(dwgWorker)) {
  const { readFileSync, writeFileSync } = await import('node:fs');
  let js = readFileSync(dwgWorker, 'utf8');
  const orig = js;
  const target = 'return{model:i.database,data:i.stats}';
  const helper = `var __xcFixDwgText=(function(){var d;try{d=new TextDecoder("gbk")}catch(e){return function(o){return o}}
function score(s){var g=0,b=0,c,i;for(i=0;i<s.length;i++){c=s.charCodeAt(i);if(c===0){b+=2;continue}if((c>=32&&c<=126)||c===9||c===10||c===13||(c>=0x4e00&&c<=0x9fff)||(c>=0x3000&&c<=0x303f)||(c>=0xff00&&c<=0xffef))g++;else b++}return g-b*2}
function fix(s){if(typeof s!=="string"||s.length<2)return s;var bytes=new Uint8Array(s.length*2),c,i;for(i=0;i<s.length;i++){c=s.charCodeAt(i);bytes[2*i]=c&255;bytes[2*i+1]=(c>>8)&255}var out;try{out=d.decode(bytes)}catch(e){return s}var bad=0;for(i=0;i<out.length;i++)if(out.charCodeAt(i)===0xfffd)bad++;if(bad/out.length>0.35)return s;if(score(out)<=score(s))return s;return out.replace(/\\u0000/g,"")}
return function walk(o,depth){if(!o||depth>16)return o;var k,v;if(Array.isArray(o)){for(k=0;k<o.length;k++)o[k]=walk(o[k],depth+1);return o}if(typeof o==="object"){for(k in o){if(!Object.prototype.hasOwnProperty.call(o,k))continue;v=o[k];if((k==="textContent"||k==="appName")&&typeof v==="string")o[k]=fix(v);else if(v&&typeof v==="object")walk(v,depth+1)}}return o}})();`;
  if (js.includes(target) && !js.includes('__xcFixDwgText')) {
    js = helper + '\n' + js.replace(target, 'return{model:__xcFixDwgText(i.database),data:i.stats}');
  }
  if (js !== orig) {
    writeFileSync(dwgWorker, js);
    console.log('[copy-cad-workers] 已给 DWG 解析 worker 注入 GBK 文本解码修复');
  } else if (!js.includes('__xcFixDwgText')) {
    console.warn('[copy-cad-workers] ⚠ DWG 文本修复补丁未命中（依赖升级后需核对原文）');
  }
}

// mtext worker 的字体加载失败被静默吞掉（catch 后只置 FailedToLoad，无任何日志），
// 排查「目录有但加载失败」类问题时只能瞎猜。这里给三个吞异常点加探针日志，
// worker 的 console 会出现在浏览器主控制台（按 worker 名分组）。
const mtextWorker = join(destDir, 'mtext-renderer-worker.js');
if (existsSync(mtextWorker)) {
  const { readFileSync, writeFileSync } = await import('node:fs');
  let js = readFileSync(mtextWorker, 'utf8');
  const orig = js;
  //1) requestFont 的整体失败（含 fonts.json 拉取失败）
  js = js.replace(
    '.catch(() => (i === this.loadEpoch && this.fontRequestFailed.add(e), [',
    '.catch((xcErr) => (console.error("[XC字体探针] requestFont 失败:", e, xcErr && (xcErr.message || xcErr)), i === this.loadEpoch && this.fontRequestFailed.add(e), [',
  );
  //2) 单个字体文件加载抛错（fetch / SHX 解析）
  js = js.replace(
    `i.forEach((r, a) => {\n        const o = t[a].url,`,
    `i.forEach((r, a) => {\n        if (r.status === "rejected") console.error("[XC字体探针] loadFont 抛错:", t[a] && (t[a].file || t[a].url), r.reason && (r.reason.message || r.reason));\n        const o = t[a].url,`,
  );
  //3) setFontUrl 时目录拉取失败（baseUrl 未生效等）
  js = js.replace(
    `try {\n          await Ft.getAvailableFonts();\n        } catch {\n        }`,
    `try {\n          await Ft.getAvailableFonts();\n        } catch (xcErr) {\n          console.error("[XC字体探针] worker 端 fonts.json 拉取失败:", xcErr && (xcErr.message || xcErr));\n        }`,
  );
  //4) fontLoaded 消息按 fonts.json catalog 别名扩展。上游缺陷：worker 端加载成功后
  //   clearRequestStateForNames 已把「主名+别名」的 missed 记录清掉，但 postMessage 给
  //   主线程的 fontLoaded 只带主名（romans.shx→"romans"、ISO.shx→"iso"）；主线程桥接
  //   applyRemoteFontLoaded(fontName) 只按消息名清 missedFonts，而主线程 missedFonts 记
  //   的是图纸样式名（romans__/iso3098b 等）→ 字体明明加载成功，缺失告警却永久残留。
  //   修复：按 catalog 条目的 name[] 逐别名各发一条 fontLoaded（主线程每条都会
  //   applyRemoteFontLoaded + 触发 renderer 重绘/告警清理），并保留原主名消息。
  js = js.replace(
    `Ft.events.fontLoaded.addEventListener((s) => {\n  self.postMessage({\n    type: "fontLoaded",\n    id: "",\n    success: !0,\n    data: { fontName: s == null ? void 0 : s.fontName }\n  });\n});`,
    `Ft.events.fontLoaded.addEventListener((s) => {\n  const xcName = (s == null ? void 0 : s.fontName) || "";\n  const xcSend = (n) => self.postMessage({ type: "fontLoaded", id: "", success: !0, data: { fontName: n } });\n  xcSend(xcName);\n  try {\n    const xcLower = String(xcName).toLowerCase();\n    const xcStem = (f) => { const t = String(f || "").lastIndexOf("."); return t >= 0 ? String(f).substring(0, t) : String(f); };\n    const xcCatalog = (Ft.fontLoader && Ft.fontLoader._avaiableFonts) || [];\n    const xcEntry = xcCatalog.find((e2) => xcStem(e2.file).toLowerCase() === xcLower);\n    if (xcEntry && Array.isArray(xcEntry.name)) {\n      for (const xcAlias of xcEntry.name) {\n        if (xcAlias && String(xcAlias).toLowerCase() !== xcLower) xcSend(xcAlias);\n      }\n    }\n  } catch (xcErr) {\n    console.error("[XC字体探针] fontLoaded 别名扩展失败:", xcErr && (xcErr.message || xcErr));\n  }\n});`,
  );
  if (js !== orig) {
    writeFileSync(mtextWorker, js);
    console.log('[copy-cad-workers] 已给 mtext-renderer-worker 注入字体加载探针');
  } else {
    console.warn('[copy-cad-workers] ⚠ mtext worker 探针未命中（依赖升级后需核对原文）');
  }
}

// cad-viewer.js 内部自带 `import './cad-viewer.css'`，Vite 会解析包内原始 CSS。
// 两类问题都在 node_modules 里就地修补（postinstall 每次安装后都会执行，幂等）：
// 1) 产物含未编译的 v-bind() 媒体查询占位，lightningcss 压缩直接报错；
// 2) 产物含裸全局规则（body{margin:0;display:flex}、body,html{height:100%}、
//    html,body{overflow-x:hidden}、body{font-family:...}），预览打开后随 chunk
//    注入全页，body 变 flex 容器会把文件列表等页面布局压塌——改写为仅作用于
//    本组件容器 .xc-cad-viewer（display:flex 一并去掉，容器内部布局不需要它）。
//    :root 的 --ml-*/--el-* 变量定义与 html.dark 规则保留（只定义变量/不触发）。
const pkgCss = join(root, 'node_modules/@mlightcad/cad-viewer/dist/cad-viewer.css');
if (existsSync(pkgCss)) {
  const { readFileSync, writeFileSync } = await import('node:fs');
  let css = readFileSync(pkgCss, 'utf8');
  const orig = css;
  css = css.replace(/v-bind\([^)]*\)/g, '768px');
  css = css
    .split('body,html{height:100%}').join('.xc-cad-viewer{height:100%}')
    .split('html,body{overflow-x:hidden}').join('.xc-cad-viewer{overflow-x:hidden}')
    .split('body{margin:0;display:flex}').join('.xc-cad-viewer{margin:0}');
  css = css.replace(/(^|\})body\{font-family:([^}]*)\}/g, '$1.xc-cad-viewer{font-family:$2}');
  if (css !== orig) {
    writeFileSync(pkgCss, css);
    console.log('[copy-cad-workers] 已修补 cad-viewer.css（v-bind 占位 + 全局 body/html 规则作用域化）');
  }
  //兜底校验：补丁后不应再存在裸 body 全局规则（body[data-v-xxx] 等带作用域的不算）
  if (/(^|\})body\{/.test(css) || /(^|\})(html,)?body,html\{/.test(css)) {
    console.warn('[copy-cad-workers] ⚠ cad-viewer.css 仍含裸 body 全局规则，升级依赖后需核对该补丁');
  }
}

console.log(`[copy-cad-workers] 已拷贝 ${copied} 个文件`);
