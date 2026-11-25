<template>
  <div class="dash-file-preview">
    <a-spin v-if="loading" class="preview-spin" tip="正在加载预览…" />
    <template v-else>
      <div v-if="kind === 'unsupported'" class="preview-unsupported">
        <a-result status="info" title="该类型暂不支持在线预览" :sub-title="`${file.originalName}（.${ext || '未知格式'}）`">
          <template #extra>
            <a-button type="primary" :loading="downloading" @click="download">下载文件</a-button>
          </template>
        </a-result>
      </div>
      <img v-else-if="kind === 'image'" :src="src" class="preview-image" :alt="file.originalName" />
      <div v-else-if="kind === 'text'" class="preview-text-wrap">
        <pre class="preview-text">{{ text || '（空文件）' }}</pre>
      </div>
      <!-- Office 原格式只读预览（组件内自带 loading / 失败重试） -->
      <XCOfficeViewer v-else-if="kind === 'office'" :file-id="file.id" class="preview-office" />
      <XCCadViewer v-else-if="kind === 'cad'" :url="src" class="preview-cad" />
      <iframe v-else :src="src" class="preview-frame" :title="file.originalName" />
      <XCWatermark :text="watermarkText" />
    </template>
  </div>
</template>

<script setup lang="ts">
/**
 * 工作台「文件中心」列表项的全屏预览内容。
 * 与「我的文件」列表页保持同口径：Office→原格式只读预览、CAD→前端解析、
 * 文本→服务端解码、图片/PDF→预签名 URL，不支持的类型给下载入口。
 * 这里只做展示，不复制列表页的编码切换 / Markdown 渲染等编辑态能力。
 */
import { computed, onMounted, ref } from 'vue';
import { message } from 'ant-design-vue';
import { useAuthStore } from '@/stores';
import { getFileTextApi, getFileUrlApi } from '@/views/filemanage/filemanage.api';
import { isImageExt, isOfficeExt, isTextExt } from '@/views/filemanage/filemanage.data';
import type { FileInfoRecord } from '@/views/filemanage/filemanage.types';
import XCCadViewer from '@/components/xuanchen/XCCadViewer.vue';
import XCOfficeViewer from '@/components/xuanchen/XCOfficeViewer.vue';
import XCWatermark from '@/components/xuanchen/XCWatermark.vue';

const props = defineProps<{ file: FileInfoRecord }>();

const loading = ref(false);
const downloading = ref(false);
const src = ref('');
const text = ref('');

const ext = computed(() => (props.file.ext || '').toLowerCase());
const CAD_EXTS = ['dwg', 'dxf'];
const SVG_EXTS = ['svg'];

type PreviewKind = 'office' | 'cad' | 'text' | 'image' | 'frame' | 'unsupported';
const kind = computed<PreviewKind>(() => {
  const e = ext.value;
  if (isOfficeExt(e)) return 'office';
  if (CAD_EXTS.includes(e)) return 'cad';
  if (isTextExt(e)) return 'text';
  if (isImageExt(e) || SVG_EXTS.includes(e)) return 'image';
  if (e === 'pdf') return 'frame';
  return 'unsupported';
});

const authStore = useAuthStore();
const watermarkText = computed(
  () => `${authStore.getUserInfo()?.userName || ''} ${new Date().toLocaleString('zh-CN')}`,
);

const load = async () => {
  loading.value = true;
  src.value = '';
  text.value = '';
  try {
    // Office 走 XCOfficeViewer 自己的配置加载与错误面板
    if (kind.value === 'office' || kind.value === 'unsupported') return;
    if (kind.value === 'text') {
      const res = await getFileTextApi(props.file.id);
      if (res.code === 200 && res.data) {
        text.value = res.data.content || '';
      } else {
        message.error(res.msg || '获取文本内容失败');
      }
      return;
    }
    // 图片 / SVG / PDF / CAD：预签名 URL 有有效期，即用即取
    const res = await getFileUrlApi(props.file.id, true);
    if (res.code === 200 && res.data) {
      src.value = res.data;
    } else {
      message.error(res.msg || '获取预览地址失败');
    }
  } catch {
    // 响应拦截器已统一提示
  } finally {
    loading.value = false;
  }
};

const download = async () => {
  downloading.value = true;
  try {
    const res = await getFileUrlApi(props.file.id, false);
    if (res.code !== 200 || !res.data) {
      message.error(res.msg || '获取下载地址失败');
      return;
    }
    const link = document.createElement('a');
    link.style.display = 'none';
    link.href = res.data;
    link.setAttribute('download', props.file.originalName);
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
  } finally {
    downloading.value = false;
  }
};

onMounted(load);
</script>

<style lang="scss" scoped>
.dash-file-preview {
  position: relative;
  flex: 1 1 auto;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: var(--xc-bg-container);
}

.preview-spin,
.preview-unsupported {
  margin: auto;
  padding: 24px;
}

.preview-image {
  margin: auto;
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
}

.preview-frame,
.preview-cad,
.preview-office {
  flex: 1 1 auto;
  min-height: 0;
  width: 100%;
  border: 0;
}

.preview-text-wrap {
  flex: 1 1 auto;
  min-height: 0;
  overflow: auto;
  padding: 12px 16px;
}

.preview-text {
  margin: 0;
  color: var(--xc-text-main);
  white-space: pre-wrap;
  word-break: break-word;
  font-size: 13px;
  line-height: 1.6;
}
</style>
