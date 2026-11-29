<template>
  <!-- 原文件预览弹窗：图片 / PDF / 文本 / Markdown / CAD / Office（原格式）/ 视频 / 音频，带水印罩层 -->
  <XCModal v-model:open="visible" :title="fileName" :width="960" hide-footer destroy-on-close
    default-fullscreen wrap-class-name="xc-fp-modal">
    <div class="preview-body">
      <a-spin v-if="previewLoading" class="preview-spin" />
      <template v-else>
        <!-- 图片：OCR 可识别格式（jpg/png/gif/webp/bmp，svg 除外）且开启 showTranscript 时，
             与媒体一致展示「识别文字」面板；其余（svg）仅渲染图片。
             两处图片均走 XCImageViewer：滚轮缩放 / 拖拽平移 / 双击放大 / 旋转 / 重置 -->
        <XCImageViewer v-if="previewKind === 'image' && !showImageTranscript" :src="previewSrc" :alt="fileName"
          class="preview-image-viewer" />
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
        <XCOfficeViewer v-else-if="previewKind === 'office'" :file-id="fileId" :fetch-config="fetchOfficeConfig"
          class="preview-office" />
        <!-- 视频/音频：无论是否开启识别面板都用播放器渲染（iframe 兜底会触发浏览器下载媒体文件）；
             OCR 图片：开启面板时与媒体共用此布局 -->
        <div v-else-if="previewKind === 'video' || previewKind === 'audio' || showImageTranscript"
          class="media-layout"
          :class="{ 'with-transcript': showTranscriptPanel, 'audio-only': previewKind === 'audio' }">
          <div class="media-player-wrap">
            <XCVideoPlayer v-if="previewKind === 'video'" ref="videoPlayerRef" :src="previewSrc" class="preview-video"
              @timeupdate="onVideoTime" />
            <audio v-else-if="previewKind === 'audio'" ref="audioRef" :src="previewSrc" class="preview-audio" controls
              controlslist="nodownload" preload="metadata" @timeupdate="onAudioTime"></audio>
            <XCImageViewer v-else :src="previewSrc" :alt="fileName" class="preview-image-viewer" />
          </div>
          <div v-if="showTranscriptPanel" class="transcript-panel">
            <div class="transcript-bar">
              <span class="transcript-title">识别文字</span>
              <a-tag v-if="ocrStatus === 'processing'" color="processing">识别中</a-tag>
              <a-tag v-else-if="ocrStatus === 'failed'" color="error">识别失败</a-tag>
              <a v-if="ocrStatus === 'failed'" @click="handleTranscriptRetry(false)">重新识别</a>
              <a v-else-if="ocrStatus === 'done'" @click="handleTranscriptRetry(true)">重新识别</a>
              <a v-else-if="ocrStatus" @click="handleTranscriptRetry(false)">识别</a>
            </div>
            <a-spin v-if="transcriptLoading" class="transcript-loading" />
            <div v-else ref="transcriptLinesRef" class="transcript-lines">
              <template v-if="transcriptLines.length">
                <div v-for="(line, idx) in transcriptLines" :key="line.key" class="transcript-line"
                  :class="{ active: idx === activeLineIndex }" :data-key="line.key" @click="line.seek()">
                  <span class="transcript-time">[{{ line.time }}]</span>
                  <span class="transcript-text">{{ line.text }}</span>
                </div>
              </template>
              <pre v-else-if="ocrText" class="transcript-plain">{{ ocrText }}</pre>
              <div v-else class="transcript-empty">{{ ocrStatus === 'failed' ? '转写失败，可点击重新识别' : '暂无识别文字' }}</div>
            </div>
          </div>
        </div>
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
import { computed, onBeforeUnmount, ref, watch } from 'vue';
import { message } from 'ant-design-vue';
import XCModal from './XCModal.vue';
import XCWatermark from './XCWatermark.vue';
import XCCadViewer from './XCCadViewer.vue';
import XCOfficeViewer from './XCOfficeViewer.vue';
import XCVideoPlayer from './XCVideoPlayer.vue';
import XCImageViewer from './XCImageViewer.vue';
import {
  getFileTextApi,
  getFileUrlApi,
  getMediaTranscriptApi,
  getOcrTextApi,
  retryOcrApi,
} from '@/views/filemanage/filemanage.api';
import type { MediaTranscriptRecord, OcrTextRecord } from '@/views/filemanage/filemanage.api';
import { isAudioExt, isImageExt, isOfficeExt, isTextExt, isVideoExt } from '@/views/filemanage/filemanage.data';
import { useAuthStore } from '@/stores';
import { formatDurationMs as formatMs } from '@/utils/timeFormat';
import { getMarkdownRenderer, MD_EXTS } from '@/utils/markdown';

/** 取文本内容返回结构（对应后端 fileinfo/text 与 ai/kb/doc/text） */
interface FileTextData {
  content: string;
  charset: string;
  truncated: boolean;
  fileSize?: number;
}

type FetchUrl = (id: string, inline: boolean) => Promise<{ code: number; msg?: string; data: string }>;
type FetchText = (id: string, charset?: string) => Promise<{ code: number; msg?: string; data: FileTextData | null }>;
type FetchOfficeConfig = (id: string) => Promise<{
  code: number;
  msg?: string;
  data: { dsUrl: string; config: Record<string, unknown> } | null;
}>;

const props = defineProps<{
  fileId: string;
  fileName: string;
  /** 扩展名（缺省从 fileName 推断） */
  ext?: string;
  /** 预签名 URL 取数（默认文件中心） */
  fetchUrl?: FetchUrl;
  /** 文本内容取数（默认文件中心） */
  fetchText?: FetchText;
  /** Office 预览配置取数（默认文件中心 /office/config；共享预览需业务侧整签配置） */
  fetchOfficeConfig?: FetchOfficeConfig;
  /** 媒体预览是否展示识别文字/时间轴面板（文件中心开启，知识库共享预览默认关闭） */
  showTranscript?: boolean;
}>();

const open = defineModel<boolean>('open', { default: false });
const visible = open;

const previewLoading = ref(false);
const previewSrc = ref('');
const previewKind = ref<'image' | 'frame' | 'text' | 'markdown' | 'cad' | 'office' | 'video' | 'audio'>('frame');

/** 媒体识别文字/时间轴（P0 展示 + P1 点句跳转、进度轮询、失败重试 + 播放联动高亮） */
const videoPlayerRef = ref<InstanceType<typeof XCVideoPlayer> | null>(null);
const audioRef = ref<HTMLAudioElement | null>(null);
const ocrStatus = ref<OcrTextRecord['status'] | ''>('');
const ocrText = ref('');
const transcriptLinesRef = ref<HTMLElement | null>(null);
const transcriptLines = ref<Array<{ key: string; time: string; text: string; startMs: number; seek: () => void }>>([]);
const transcriptLoading = ref(false);
let transcriptTimer: ReturnType<typeof setTimeout> | null = null;
let transcriptRounds = 0;

/** 播放联动：当前播放位置对应的行下标（最后一个 startMs <= 播放位置的行），-1 表示未开始 */
const activeLineIndex = ref(-1);
/** 播放位置（毫秒）→ 命中行下标；变化时把该行滚动进可视区 */
const updateActiveLine = (posMs: number) => {
  const lines = transcriptLines.value;
  let idx = -1;
  for (let i = 0; i < lines.length; i++) {
    if (lines[i].startMs <= posMs) idx = i;
    else break;
  }
  if (idx === activeLineIndex.value) return;
  activeLineIndex.value = idx;
  if (idx < 0 || !transcriptLinesRef.value) return;
  const el = transcriptLinesRef.value.querySelector(`[data-key="${CSS.escape(lines[idx].key)}"]`);
  el?.scrollIntoView({ block: 'nearest' });
};
const onAudioTime = () => {
  if (audioRef.value) updateActiveLine(audioRef.value.currentTime * 1000);
};
const onVideoTime = (seconds: number) => updateActiveLine(seconds * 1000);

/** 文本预览：内容由后端解码后返回，编码可手动切换（自动识别失败时兜底） */
const previewText = ref('');
const textCharset = ref<string>('');
const detectedCharset = ref('');
const textTruncated = ref(false);
const textLoading = ref(false);

/** Markdown 渲染版预览：复用文本预览的数据链路，仅多一层渲染 */
const mdViewMode = ref<'render' | 'source'>('render');
const mdRenderLoading = ref(false);
const mdHtml = ref('');

const renderMarkdown = async () => {
  mdRenderLoading.value = true;
  try {
    const render = await getMarkdownRenderer();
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

/**
 * 识别面板可见性：
 * - 视频/音频：showTranscript 开启即显示（逐句时间轴，可点跳）
 * - 图片：仅 OCR 可识别的位图（svg 无识别链路）且 showTranscript 开启时显示（纯文本，无时间轴）
 */
const showTranscriptPanel = computed(() => {
  if (!props.showTranscript) return false;
  if (previewKind.value === 'video' || previewKind.value === 'audio') return true;
  return previewKind.value === 'image' && !SVG_EXTS.includes(extOf());
});
const showImageTranscript = computed(() =>
  previewKind.value === 'image' && showTranscriptPanel.value);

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

/** 毫秒 → [mm:ss]，与后端时间轴格式一致 */
/** 点时间轴跳到对应播放位置：video 走自定义播放器暴露的 seek，audio 直接改 currentTime */
const seek = (ms: number) => {
  if (previewKind.value === 'video') {
    videoPlayerRef.value?.seek(ms);
  } else if (audioRef.value) {
    audioRef.value.currentTime = Math.max(0, ms / 1000);
  }
};
defineExpose({ seek });

const clearTranscriptTimer = () => {
  if (transcriptTimer) {
    clearTimeout(transcriptTimer);
    transcriptTimer = null;
  }
};
onBeforeUnmount(clearTranscriptTimer);

/** 拉取识别状态 + 逐句时间轴；processing 时每 3 秒轮询，最多 60 轮（约 3 分钟） */
const applyTranscript = async () => {
  const [ocrRes, segRes] = await Promise.all([
    getOcrTextApi(props.fileId),
    getMediaTranscriptApi(props.fileId),
  ]);
  if (ocrRes.code === 200) {
    ocrStatus.value = ocrRes.data?.status ?? '';
    ocrText.value = ocrRes.data?.ocrText ?? '';
  }
  if (segRes.code === 200 && Array.isArray(segRes.data)) {
    transcriptLines.value = segRes.data.map((row: MediaTranscriptRecord) => ({
      key: `${row.fileId}-${row.seq}`,
      time: formatMs(row.startMs),
      text: row.content,
      startMs: row.startMs,
      seek: () => seek(row.startMs),
    }));
  }
};
const pollTranscript = async () => {
  try {
    await applyTranscript();
    if (ocrStatus.value === 'processing' && transcriptRounds < 60) {
      transcriptRounds += 1;
      transcriptTimer = setTimeout(() => void pollTranscript(), 3000);
      return;
    }
  } catch {
    // 查询失败不打断预览，用户可点「识别」重试
  }
  transcriptLoading.value = false;
};
const loadTranscript = () => {
  clearTranscriptTimer();
  ocrStatus.value = '';
  ocrText.value = '';
  transcriptLines.value = [];
  activeLineIndex.value = -1;
  transcriptRounds = 0;
  if (!props.showTranscript || !props.fileId) return;
  transcriptLoading.value = true;
  void pollTranscript();
};

const handleTranscriptRetry = async (force = false) => {
  if (!props.fileId) return;
  try {
    const res = await retryOcrApi(props.fileId, undefined, force);
    if (res.code === 200) {
      message.success('已提交识别，识别中…');
      void loadTranscript();
    } else {
      message.error(res.msg || '提交识别失败');
    }
  } catch {
    message.error('提交识别失败');
  }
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
        loadTranscript();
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
      //图片（OCR 可识别格式）与媒体一致：预览页内嵌识别文字面板
      if (showImageTranscript.value) loadTranscript();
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
  if (v && props.fileId) {
    load();
  } else {
    clearTranscriptTimer();
  }
});
</script>

<style scoped>
/* 🔴 颜色一律走 --xc-* / --ant-* 桥接变量（App.vue 按主题写入 :root）：
   此前硬编码浅色系，暗色主题下预览区残留大片白底。唯一豁免是代码高亮块的"纸面"底色
   （见 pre.hljs 注释）。 */
.preview-body {
  position: relative;
  /* 全屏弹窗下 .ant-modal-body 是 flex:1 的确定高度，height:100% 正好铺满；
     非全屏弹窗 body 高度为 auto，百分比失效，由 min-height 保留原 70vh 观感。 */
  height: 100%;
  min-height: 70vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--ant-color-bg-layout);
  overflow: hidden;
}

.preview-spin {
  margin: auto;
}

/* 图片查看器：占满预览区，内部自适应缩放 + 缩放/平移/旋转交互 */
.preview-image-viewer {
  width: 100%;
  height: 100%;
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

/* 媒体 + 识别文字面板：播放器在上、时间轴在下，暗色主题走 --xc-* 变量 */
.media-layout {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
}
.media-player-wrap {
  flex: 1;
  min-height: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

/* 音频：原生控件只有一条控制栏——播放器区收缩为控件自然高度贴顶，
   识别面板占其余全部高度（🔴 面板必须 min-height:0：否则其自动最小高度=全部文字
   内容高度，会把布局撑到超出预览区，配合垂直居中把播放器裁出可视区）。
   min-height:70vh 兜底非全屏弹窗（height:100% 对 auto 父高不生效，flex:1 会塌缩） */
.media-layout.audio-only {
  min-height: 70vh;
}
.media-layout.audio-only .media-player-wrap {
  flex: none;
}
.media-layout.audio-only .preview-audio {
  margin: 16px 0;
}
.media-layout.audio-only .transcript-panel {
  flex: 1 1 0;
  min-height: 0;
  height: auto;
}
.transcript-panel {
  flex: none;
  height: 260px;
  display: flex;
  flex-direction: column;
  border-top: 1px solid var(--xc-border);
  background: var(--xc-bg-container);
}
.transcript-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 14px;
  border-bottom: 1px solid var(--xc-border);
  color: var(--xc-text-main);
}
.transcript-title {
  font-weight: 600;
}
.transcript-loading,
.transcript-empty {
  margin: auto;
  color: var(--xc-text-sub);
  font-size: 13px;
}
.transcript-lines {
  flex: 1;
  min-height: 0;
  overflow: auto;
  padding: 8px 14px;
}
.transcript-line {
  display: flex;
  gap: 10px;
  padding: 4px 6px;
  border-radius: 4px;
  cursor: pointer;
  color: var(--xc-text-main);
  line-height: 1.6;
}
.transcript-line:hover {
  background: var(--xc-primary-bg);
}

/* 播放联动：当前播放位置对应的句子高亮 */
.transcript-line.active {
  background: var(--xc-primary-bg);
}

.transcript-line.active .transcript-time {
  font-weight: 600;
}
.transcript-time {
  flex: none;
  color: var(--xc-primary);
  font-variant-numeric: tabular-nums;
}
.transcript-plain {
  margin: 0;
  white-space: pre-wrap;
  color: var(--xc-text-main);
  line-height: 1.6;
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
