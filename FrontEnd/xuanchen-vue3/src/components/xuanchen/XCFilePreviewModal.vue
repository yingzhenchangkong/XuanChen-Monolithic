<template>
  <!-- 原文件预览弹窗：图片 / PDF / 文本 / Markdown / CAD / Office（原格式）/ 视频 / 音频，带水印罩层 -->
  <XCModal v-model:open="visible" :title="fileName" :width="960" hide-footer destroy-on-close
    default-fullscreen wrap-class-name="xc-fp-modal">
    <div class="preview-body">
      <a-spin v-if="previewLoading" class="preview-spin" />
      <template v-else>
        <img v-if="previewKind === 'image'" :src="previewSrc" class="preview-image" :alt="fileName" />
        <div v-else-if="previewKind === 'text'" class="preview-text-wrap">
          <div class="preview-text-bar">
            <span class="preview-text-label">编码</span>
            <a-select v-model:value="textCharset" size="small" style="width: 150px" :options="charsetOptions"
              @change="reloadTextPreview" />
            <a-tag v-if="textTruncated" color="orange">文件较大，仅显示前 512KB</a-tag>
            <span v-else class="preview-text-meta">{{ previewText.length }} 字符 · {{ detectedCharset }}</span>
          </div>
          <a-spin v-if="textLoading" class="preview-text-loading" />
          <pre v-else class="preview-text">{{ previewText }}</pre>
        </div>
        <div v-else-if="previewKind === 'markdown'" class="preview-text-wrap">
          <div class="preview-text-bar">
            <a-radio-group v-model:value="mdViewMode" size="small" button-style="solid">
              <a-radio-button value="render">渲染</a-radio-button>
              <a-radio-button value="source">源码</a-radio-button>
            </a-radio-group>
            <span class="preview-text-label">编码</span>
            <a-select v-model:value="textCharset" size="small" style="width: 150px" :options="charsetOptions"
              @change="reloadTextPreview" />
            <a-tag v-if="textTruncated" color="orange">文件较大，仅显示前 512KB</a-tag>
            <span v-else class="preview-text-meta">{{ previewText.length }} 字符 · {{ detectedCharset }}</span>
          </div>
          <a-spin v-if="mdRenderLoading" class="preview-text-loading" />
          <pre v-else-if="mdViewMode === 'source'" class="preview-text">{{ previewText }}</pre>
          <!-- mdHtml 由 markdown-it 生成（html:false 转义内嵌 HTML），无用户可控原始 HTML -->
          <div v-else class="preview-markdown" v-html="mdHtml"></div>
        </div>
        <XCCadViewer v-else-if="previewKind === 'cad'" :url="previewSrc" class="preview-cad" />
        <XCOfficeViewer v-else-if="previewKind === 'office'" :file-id="fileId" class="preview-office" />
        <XCVideoPlayer v-else-if="previewKind === 'video'" :src="previewSrc" class="preview-video" />
        <audio v-else-if="previewKind === 'audio'" :src="previewSrc" class="preview-audio" controls
          controlslist="nodownload" preload="metadata"></audio>
        <iframe v-else :src="previewSrc" class="preview-frame"></iframe>
        <XCWatermark :text="watermarkText" />
      </template>
    </div>
  </XCModal>
</template>

<script lang="ts" setup>
/**
 * 文件原格式预览弹窗（共享组件）。
 * <p>预览逻辑提取自 views/filemanage/my/MyFileList.vue（行为保持一致）：
 * 图片/预签名内联（PDF）、服务端解码文本（可切编码）、Markdown 渲染、CAD 前端解析、
 * Office 原格式（ONLYOFFICE DS 只读）、视频/音频（浏览器原生播放），并叠加用户水印。</p>
 * <p>取数函数可注入：默认走文件中心 /fileinfo/url 与 /fileinfo/text；
 * 知识库等共享预览场景传入业务侧端点（如 /ai/kb/doc/viewUrl、/ai/kb/doc/text）。</p>
 */
import { computed, ref, watch } from 'vue';
import { message } from 'ant-design-vue';
import XCModal from './XCModal.vue';
import XCWatermark from './XCWatermark.vue';
import XCCadViewer from './XCCadViewer.vue';
import XCOfficeViewer from './XCOfficeViewer.vue';
import XCVideoPlayer from './XCVideoPlayer.vue';
import { getFileTextApi, getFileUrlApi } from '@/views/filemanage/filemanage.api';
import { isAudioExt, isImageExt, isOfficeExt, isTextExt, isVideoExt } from '@/views/filemanage/filemanage.data';
import { useAuthStore } from '@/stores';

/** 取文本内容返回结构（对应后端 fileinfo/text 与 ai/kb/doc/text） */
interface FileTextData {
  content: string;
  charset: string;
  truncated: boolean;
  fileSize?: number;
}

type FetchUrl = (id: string, inline: boolean) => Promise<{ code: number; msg?: string; data: string }>;
type FetchText = (id: string, charset?: string) => Promise<{ code: number; msg?: string; data: FileTextData | null }>;

const props = defineProps<{
  fileId: string;
  fileName: string;
  /** 扩展名（缺省从 fileName 推断） */
  ext?: string;
  /** 预签名 URL 取数（默认文件中心） */
  fetchUrl?: FetchUrl;
  /** 文本内容取数（默认文件中心） */
  fetchText?: FetchText;
}>();

const open = defineModel<boolean>('open', { default: false });
const visible = open;

const previewLoading = ref(false);
const previewSrc = ref('');
const previewKind = ref<'image' | 'frame' | 'text' | 'markdown' | 'cad' | 'office' | 'video' | 'audio'>('frame');

/** 文本预览：内容由后端解码后返回，编码可手动切换（自动识别失败时兜底） */
const previewText = ref('');
const textCharset = ref<string>('');
const detectedCharset = ref('');
const textTruncated = ref(false);
const textLoading = ref(false);

/** Markdown 渲染版预览：复用文本预览的数据链路，仅多一层渲染 */
const MD_EXTS = ['md', 'markdown'];
const mdViewMode = ref<'render' | 'source'>('render');
const mdRenderLoading = ref(false);
const mdHtml = ref('');

/** markdown-it + highlight.js 体积不小，首次打开 md 预览才动态加载（懒加载单例） */
let mdRendererPromise: Promise<(src: string) => string> | null = null;
const getMdRenderer = () => {
  mdRendererPromise ??= (async () => {
    const [{ default: MarkdownIt }, { default: hljs }] = await Promise.all([
      import('markdown-it'),
      import('highlight.js/lib/common'),
    ]);
    await import('highlight.js/styles/github.css');
    //独立 escape（不引用 md.utils：在 md 自身初始化器里引用 md 会造成循环推断，
    //vue-tsc 会把 md 推断成 any 并连锁报 TS7022/TS7006）
    const escapeHtml = (s: string) =>
      s.replace(/[&<>"']/g, (c) =>
        ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c] as string,
      );
    const md = new MarkdownIt({
      //html:false：内嵌 HTML 一律转义展示（防 XSS）；linkify 自动把裸 URL 变链接
      html: false,
      linkify: true,
      breaks: false,
      highlight: (str, lang) => {
        if (lang && hljs.getLanguage(lang)) {
          try {
            return `<pre class="hljs"><code>${hljs.highlight(str, { language: lang, ignoreIllegals: true }).value}</code></pre>`;
          } catch {
            //语言解析异常时退回纯文本展示
          }
        }
        return `<pre class="hljs"><code>${escapeHtml(str)}</code></pre>`;
      },
    });
    //外链新窗口打开并断开 opener（防 Tab-nabbing）
    const fallbackLinkOpen: import('markdown-it').RendererRule = (tokens, idx, opts, _env, self) =>
      self.renderToken(tokens, idx, opts);
    const defaultLinkOpen = md.renderer.rules.link_open ?? fallbackLinkOpen;
    md.renderer.rules.link_open = (tokens, idx, opts, env, self) => {
      tokens[idx].attrSet('target', '_blank');
      tokens[idx].attrSet('rel', 'noopener noreferrer');
      return defaultLinkOpen(tokens, idx, opts, env, self);
    };
    return (src: string) => md.render(src);
  })();
  return mdRendererPromise;
};

const renderMarkdown = async () => {
  mdRenderLoading.value = true;
  try {
    const render = await getMdRenderer();
    mdHtml.value = render(previewText.value);
  } catch (e) {
    console.error('[XCFilePreviewModal] Markdown 渲染失败', e);
    mdViewMode.value = 'source';
  } finally {
    mdRenderLoading.value = false;
  }
};

const charsetOptions = [
  { label: '自动识别', value: '' },
  { label: 'UTF-8', value: 'UTF-8' },
  { label: 'GBK / GB18030', value: 'GB18030' },
  { label: 'UTF-16LE', value: 'UTF-16LE' },
  { label: 'UTF-16BE', value: 'UTF-16BE' },
];

const watermarkText = computed(() => {
  const user = useAuthStore().getUserInfo()?.userName || '';
  return `${user} ${new Date().toLocaleString('zh-CN')}`;
});

const CAD_EXTS = ['dwg', 'dxf'];
const SVG_EXTS = ['svg'];

/** 取扩展名：优先 props.ext，缺省从文件名推断 */
const extOf = (): string => {
  if (props.ext) return props.ext.toLowerCase();
  const idx = props.fileName.lastIndexOf('.');
  return idx >= 0 ? props.fileName.substring(idx + 1).toLowerCase() : '';
};

const loadTextPreview = async (id: string, switching = false) => {
  const fetcher = props.fetchText ?? (getFileTextApi as unknown as FetchText);
  if (switching) {
    textLoading.value = true;
  } else {
    previewLoading.value = true;
  }
  try {
    const res = await fetcher(id, textCharset.value || undefined);
    if (res.code === 200 && res.data) {
      previewText.value = res.data.content;
      detectedCharset.value = res.data.charset;
      textTruncated.value = res.data.truncated;
    } else {
      message.error(res.msg || '获取文本内容失败');
    }
  } catch {
    //拦截器已提示
  } finally {
    if (switching) {
      textLoading.value = false;
    } else {
      previewLoading.value = false;
    }
  }
};

/** 切换编码：按新编码重新取内容（旧内容保留到新内容返回） */
const reloadTextPreview = async () => {
  if (!props.fileId) return;
  await loadTextPreview(props.fileId, true);
  if (previewKind.value === 'markdown') await renderMarkdown();
};

const load = async () => {
  const ext = extOf();
  const office = isOfficeExt(ext);
  const cad = CAD_EXTS.includes(ext);
  const text = isTextExt(ext);
  const image = isImageExt(ext) || SVG_EXTS.includes(ext);
  const video = isVideoExt(ext);
  const audio = isAudioExt(ext);
  if (!office && !cad && !text && !image && !video && !audio && ext !== 'pdf') {
    message.info('该类型不支持在线预览，请下载后查看');
    visible.value = false;
    return;
  }
  previewLoading.value = true;
  //重置上一次预览的残留状态
  previewText.value = '';
  previewSrc.value = '';
  textCharset.value = '';
  detectedCharset.value = '';
  textTruncated.value = false;
  mdViewMode.value = 'render';
  mdHtml.value = '';
  const fetcher = props.fetchUrl ?? (getFileUrlApi as unknown as FetchUrl);
  if (text) {
    if (MD_EXTS.includes(ext)) {
      //Markdown：同样走服务端解码文本，取到后前端渲染（可切回源码查看）
      previewKind.value = 'markdown';
      await loadTextPreview(props.fileId);
      await renderMarkdown();
    } else {
      previewKind.value = 'text';
      await loadTextPreview(props.fileId);
    }
    return;
  }
  if (cad) {
    //CAD 图纸：前端浏览器直接解析渲染（DWG 走 LibreDWG WASM worker，DXF 内置解析器），
    //只需一个带有效期的预签名 URL
    previewKind.value = 'cad';
    try {
      const res = await fetcher(props.fileId, true);
      if (res.code === 200 && res.data) {
        previewSrc.value = res.data;
      } else {
        visible.value = false;
        message.error(res.msg || '获取预览地址失败');
      }
    } catch {
      visible.value = false;
    } finally {
      previewLoading.value = false;
    }
    return;
  }
  if (office) {
    //Office 文档：ONLYOFFICE 原格式只读预览（组件内自带失败提示与重试）
    previewKind.value = 'office';
    previewLoading.value = false;
    return;
  }
  if (video || audio) {
    //媒体文件：浏览器原生 video/audio 播放，只需一个带有效期的 inline 预签名地址
    previewKind.value = video ? 'video' : 'audio';
    try {
      const res = await fetcher(props.fileId, true);
      if (res.code === 200 && res.data) {
        previewSrc.value = res.data;
      } else {
        visible.value = false;
        message.error(res.msg || '获取预览地址失败');
      }
    } catch {
      visible.value = false;
    } finally {
      previewLoading.value = false;
    }
    return;
  }
  previewKind.value = image ? 'image' : 'frame';
  try {
    const res = await fetcher(props.fileId, true);
    if (res.code === 200 && res.data) {
      previewSrc.value = res.data;
    } else {
      visible.value = false;
      message.error(res.msg || '获取预览地址失败');
    }
  } catch {
    visible.value = false;
  } finally {
    previewLoading.value = false;
  }
};

// 打开或目标文件变化时加载
watch(() => [visible.value, props.fileId] as const, ([v]) => {
  if (v && props.fileId) load();
});
</script>

<style scoped>
/* 🔴 颜色一律走 --xc-* / --ant-* 桥接变量（App.vue 按主题写入 :root）：
   此前硬编码浅色系，暗色主题下预览区残留大片白底。唯一豁免是代码高亮块的"纸面"底色
   （见 pre.hljs 注释）。 */
.preview-body {
  position: relative;
  height: 70vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--ant-color-bg-layout);
  overflow: hidden;
}

.preview-spin {
  margin: auto;
}

.preview-image {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
}

.preview-frame {
  width: 100%;
  height: 100%;
  border: none;
}

/* 视频播放器：占满预览区，内部自适应缩放无滚动条 */
.preview-video {
  width: 100%;
  height: 100%;
}

/* 音频：固定宽度居中（原生控件只有一条控制栏） */
.preview-audio {
  width: min(560px, 90%);
}

.preview-office {
  width: 100%;
  height: 100%;
}

/* CAD 查看器：撑满预览区，canvas 自适应容器 */
.preview-cad {
  width: 100%;
  height: 100%;
}

/* 文本预览：撑满容器、等宽字体、长行自动换行 */
.preview-text-wrap {
  display: flex;
  flex-direction: column;
  width: 100%;
  height: 100%;
  background: var(--xc-bg-container);
}

.preview-text-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  border-bottom: 1px solid var(--xc-border);
}

.preview-text-label {
  color: var(--xc-text-sub);
  font-size: 13px;
}

.preview-text-loading {
  display: flex;
  flex: 1;
  align-items: center;
  justify-content: center;
}

.preview-text-meta {
  color: var(--xc-text-muted);
  font-size: 12px;
}

.preview-text {
  flex: 1;
  min-height: 0;
  margin: 0;
  padding: 12px 16px;
  overflow: auto;
  color: var(--xc-text-main);
  font-family: Consolas, Monaco, 'Courier New', monospace;
  font-size: 13px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-word;
  tab-size: 4;
}

/* Markdown 渲染区（v-html 注入的节点无 scoped 属性，内部元素必须 :deep 穿透） */
.preview-markdown {
  flex: 1;
  min-height: 0;
  padding: 16px 28px 32px;
  overflow: auto;
  color: var(--xc-text-main);
  font-size: 14px;
  line-height: 1.75;
  word-break: break-word;
}

.preview-markdown :deep(h1),
.preview-markdown :deep(h2),
.preview-markdown :deep(h3),
.preview-markdown :deep(h4) {
  margin: 1.2em 0 0.6em;
  font-weight: 600;
  line-height: 1.4;
}

.preview-markdown :deep(h1) {
  font-size: 1.7em;
  padding-bottom: 0.3em;
  border-bottom: 1px solid var(--xc-border);
}

.preview-markdown :deep(h2) {
  font-size: 1.4em;
  padding-bottom: 0.3em;
  border-bottom: 1px solid var(--xc-border);
}

.preview-markdown :deep(h3) {
  font-size: 1.2em;
}

.preview-markdown :deep(p) {
  margin: 0.6em 0;
}

.preview-markdown :deep(a) {
  color: var(--xc-primary);
  text-decoration: none;
}

.preview-markdown :deep(a:hover) {
  text-decoration: underline;
}

.preview-markdown :deep(ul),
.preview-markdown :deep(ol) {
  margin: 0.6em 0;
  padding-left: 1.6em;
}

.preview-markdown :deep(blockquote) {
  margin: 0.8em 0;
  padding: 4px 16px;
  color: var(--xc-text-sub);
  border-left: 4px solid var(--xc-border);
  background: var(--ant-color-fill-quaternary);
}

/* 代码块"纸面"豁免：highlight.js 用的是 github 亮色语法配色（token 色固定），
   底色若随主题变暗，语法色会糊进背景。故代码块保持亮色纸面、深色文字，明暗主题都可靠可读。 */
.preview-markdown :deep(code) {
  padding: 2px 5px;
  border-radius: 4px;
  background: #f2f2f3;
  color: #24292f;
  font-family: Consolas, Monaco, 'Courier New', monospace;
  font-size: 0.9em;
}

.preview-markdown :deep(pre.hljs) {
  margin: 0.8em 0;
  padding: 12px 16px;
  border-radius: 6px;
  background: #f6f8fa;
  overflow: auto;
}

.preview-markdown :deep(pre.hljs code) {
  padding: 0;
  background: none;
  font-size: 13px;
  line-height: 1.6;
  white-space: pre;
}

.preview-markdown :deep(table) {
  margin: 0.8em 0;
  border-collapse: collapse;
  display: block;
  max-width: 100%;
  overflow: auto;
}

.preview-markdown :deep(th),
.preview-markdown :deep(td) {
  padding: 6px 14px;
  border: 1px solid var(--xc-border);
}

.preview-markdown :deep(th) {
  background: var(--ant-color-fill-quaternary);
}
</style>
