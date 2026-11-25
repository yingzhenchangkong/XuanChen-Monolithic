<template>
  <a-drawer v-model:open="visible" :title="`文档管理 - ${kb?.kbName ?? ''}`" placement="right" :width="860"
    :body-style="{ padding: '12px' }" @after-open-change="onOpenChange">
    <!-- 工具栏：上传 / 手动录入 / 文件中心导入 -->
    <div class="btn-style">
      <a-space wrap>
        <a-upload :customRequest="handleUpload" :show-upload-list="false" :disabled="uploading"
          accept=".pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.txt,.md,.markdown,.html,.htm,.xml,.eml,.msg,.epub,.odt,.rtf,.jpg,.jpeg,.png,.bmp,.gif,.webp,.mp4,.mov,.webm,.ogg,.mp3,.wav,.flac,.m4a">
          <a-button type="primary" :loading="uploading">
            <template #icon>
              <UploadOutlined />
            </template>上传文档
          </a-button>
        </a-upload>
        <a-button @click="textOpen = true">
          <template #icon>
            <FormOutlined />
          </template>录入内容
        </a-button>
        <a-button @click="pickerOpen = true">
          <template #icon>
            <FolderOpenOutlined />
          </template>从文件中心导入
        </a-button>
        <a-button :disabled="selectedRowKeys.length === 0 || batching" :loading="batching" @click="handleReparseBatch">
          <template #icon>
            <ReloadOutlined />
          </template>批量重解析{{ selectedRowKeys.length ? `(${selectedRowKeys.length})` : '' }}
        </a-button>
        <a-button type="link" :disabled="selectedRowKeys.length === 0" @click="clearSelection">
          清空选择
        </a-button>
      </a-space>
      <a-tooltip placement="topLeft" overlay-class-name="kb-doc-tip-overlay"
        title="支持 pdf / word / excel / ppt / txt / md / html / xml / epub / odt / rtf / eml / msg / 图片(OCR) / 音视频(ASR)；普通文件 ≤ 50MB，音视频 ≤ 1GB，识别由服务端离线引擎自动完成">
        <QuestionCircleOutlined class="doc-tip-icon" />
      </a-tooltip>
    </div>

    <!-- 手动录入弹窗 -->
    <DocTextInput v-model:open="textOpen" :kb="kb" @saved="reload" />
    <!-- 文件中心导入弹窗：docs 传全量轻量列表，避免分页后仅凭当前页误判「可导入」 -->
    <DocFilePicker v-model:open="pickerOpen" :kb="kb" :docs="allDocs" @saved="reload" />
    <!-- 原文件预览弹窗（取数走知识库共享预览端点，无文件属主校验）；开启识别面板，
         音视频展示逐句时间轴、图片展示 OCR 文本（文本/时间轴接口按文件属主或 admin 校验，
         共享预览他人文档时接口 403，面板回落为「暂无识别文字」） -->
    <XCFilePreviewModal v-model:open="previewOpen" :file-id="previewDoc?.fileId || ''"
      :file-name="previewDoc?.fileName || ''" :ext="previewDoc?.fileType" show-transcript
      :fetch-url="previewFetchUrl" :fetch-text="previewFetchText" />

    <!-- 文档表格：接入分页，后端 listDocsApi 默认只返回 50 条，不分页会丢失后续文档 -->
    <a-table :data-source="dataSource" :columns="columnsDoc" :loading="loading" row-key="id" bordered size="small"
      :pagination="pagination" :row-selection="rowSelection" @change="handleTableChange">
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.dataIndex === 'status'">
          <a-tag :color="parseStatusColor(record.status)">
            <LoadingOutlined v-if="record.status === 'parsing'" />
            {{ parseStatusText(record.status) }}
          </a-tag>
        </template>
        <template v-else-if="column.dataIndex === 'errorMsg'">
          <a-tooltip :title="record.errorMsg">
            <span>{{ record.errorMsg || '-' }}</span>
          </a-tooltip>
        </template>
        <template v-else-if="column.dataIndex === 'operation'">
          <a @click="handlePreview(record)">
            <EyeOutlined /> 预览
          </a>
          <a-divider type="vertical"></a-divider>
          <a-dropdown>
            <a @click.prevent>
              更多 <DownOutlined class="more-caret" />
            </a>
            <template #overlay>
              <a-menu>
                <template v-if="isOcrSupported(record)">
                  <a-menu-item v-if="ocrStatusOf(record) === 'done'" key="ocrView"
                    @click="handleViewOcr(record)">
                    <FileTextOutlined /> 识别文字
                  </a-menu-item>
                  <a-menu-item v-if="ocrStatusOf(record) === 'done'" key="ocrRetry"
                    @click="confirmRetryOcr(record)">
                    <RedoOutlined /> 重新识别
                  </a-menu-item>
                  <a-menu-item v-else-if="ocrStatusOf(record) !== 'processing'" key="ocrStart"
                    @click="handleOcr(record)">
                    <FileTextOutlined /> 识别
                  </a-menu-item>
                  <a-menu-item v-else key="ocrDoing" disabled>
                    <LoadingOutlined /> 识别中
                  </a-menu-item>
                </template>
                <a-menu-item key="parse" @click="confirmParse(record, index)">
                  <CloudUploadOutlined /> {{ record.status === 'ready' ? '重新解析' : '解析' }}
                </a-menu-item>
                <a-menu-item key="delete" danger @click="confirmDelete(record)">
                  <DeleteOutlined /> 删除
                </a-menu-item>
              </a-menu>
            </template>
          </a-dropdown>
        </template>
      </template>
    </a-table>
  </a-drawer>

  <!-- 识别文本弹窗：图片/PDF 展示 OCR 全文，音视频展示逐句时间轴（同一份识别结果） -->
  <XCModal v-model:open="ocrVisible" :title="`识别文字 - ${ocrName}`" :width="860"
    hide-footer destroy-on-close>
    <div class="ocr-text-wrap">
      <a-spin v-if="ocrLoading" class="ocr-loading" />
      <template v-else-if="transcriptLines.length">
        <div v-for="line in transcriptLines" :key="line.key" class="transcript-line">
          <span class="transcript-time">[{{ line.time }}]</span>
          <span class="transcript-text">{{ line.text }}</span>
        </div>
      </template>
      <pre v-else-if="ocrText" class="ocr-text">{{ ocrText }}</pre>
      <div v-else class="transcript-empty">暂无识别文字</div>
    </div>
  </XCModal>
</template>

<script lang="ts" setup>
import { ref, reactive, computed, watch, onUnmounted } from 'vue';
import { message, Modal } from 'ant-design-vue';
import type { TableProps } from 'ant-design-vue/es/table/Table';

import { uploadAction } from '@/utils/httpAction';
import { formatDurationMs as formatMs } from '@/utils/timeFormat';
import XCFilePreviewModal from '@/components/xuanchen/XCFilePreviewModal.vue';
import XCModal from '@/components/xuanchen/XCModal.vue';
import { getOcrTextApi, getMediaTranscriptApi, retryOcrApi } from '@/views/filemanage/filemanage.api';
import type { OcrTextRecord } from '@/views/filemanage/filemanage.api';
import { listDocsApi, parseDocApi, deleteDocApi, reparseBatchApi, docViewUrlApi, docTextContentApi } from './knowledge.api';
import { columnsDoc, parseStatusText, parseStatusColor } from './knowledge.data';
import type { AiKbRecord, AiDocRecord } from './knowledge.types';
import DocTextInput from './modal/TextInput.vue';
import DocFilePicker from './modal/FilePicker.vue';

/** ant-design-vue 4 未导出 UploadRequestOption，用结构化等价类型 */
interface CustomUploadOption {
  file: File | Blob | string;
}

const props = defineProps<{ kb: AiKbRecord | null }>();
const open = defineModel<boolean>('open', { default: false });

const visible = open;
const uploading = ref(false);
const loading = ref(false);
const batching = ref(false);
const dataSource = ref<AiDocRecord[]>([]);
/** 全量轻量文档列表（仅 fileId 用于「已导入」判断）：分页后不能只拿当前页传给 FilePicker */
const allDocs = ref<AiDocRecord[]>([]);
const pagination = reactive({
  current: 1,
  pageSize: 20,
  total: 0,
  showSizeChanger: true,
  showTotal: (total: number) => `共 ${total} 条`,
});
const selectedRowKeys = ref<string[]>([]);
const textOpen = ref(false);
const pickerOpen = ref(false);

/** 原文件预览状态 */
const previewOpen = ref(false);
const previewDoc = ref<AiDocRecord | null>(null);
/** 注入共享预览组件的取数函数（走 /ai/kb/doc 内部通道）
 *  <p>组件回调传入的是 fileId，而知识库预览端点要求 docId，故统一换用当前预览文档的 id。</p> */
const previewFetchUrl = (_fileId: string, inline: boolean) => docViewUrlApi(previewDoc.value?.id || '', inline);
const previewFetchText = (_fileId: string, charset?: string) => docTextContentApi(previewDoc.value?.id || '', charset);

/** OCR 识别文本：图片/PDF/音视频文档复用文件中心的识别结果，状态按 fileId 惰性加载 */
const ocrRecords = reactive<Record<string, OcrTextRecord>>({});
const ocrLoadingIds = new Set<string>();
const OCR_EXTS = new Set(['jpg', 'jpeg', 'png', 'bmp', 'gif', 'webp', 'pdf']);
const isOcrSupported = (record: AiDocRecord): boolean =>
  !!record.fileId && (OCR_EXTS.has(getExt(record.fileName)) || KB_MEDIA_EXTS.has(getExt(record.fileName)));
const ocrStatusOf = (record: AiDocRecord): string =>
  record.fileId ? ocrRecords[record.fileId]?.status || '' : '';

/** 拉取单条识别状态；识别中的行由现有 5s 轮询继续刷新 */
const fetchOcrStatus = async (fileId: string): Promise<void> => {
  try {
    const res = await getOcrTextApi(fileId);
    if (res.code === 200 && res.data) {
      ocrRecords[fileId] = res.data;
    }
  } catch {
    // 识别状态属于辅助信息，失败不影响文档列表
  }
};
/** 列表加载后批量补状态，按 fileId 去重且不覆盖已知状态 */
const loadOcrStatuses = async (): Promise<void> => {
  const ids = [...new Set(dataSource.value
    .filter(d => !!d.fileId && (OCR_EXTS.has(getExt(d.fileName)) || KB_MEDIA_EXTS.has(getExt(d.fileName))))
    .map(d => d.fileId as string))];
  await Promise.all(ids.filter(id => !ocrRecords[id] && !ocrLoadingIds.has(id)).map(async id => {
    ocrLoadingIds.add(id);
    try {
      await fetchOcrStatus(id);
    } finally {
      ocrLoadingIds.delete(id);
    }
  }));
};

/** 查看识别文字弹窗：音视频展示逐句时间轴，图片/PDF 展示全文 */
const ocrVisible = ref(false);
const ocrLoading = ref(false);
const ocrText = ref('');
const ocrName = ref('');
const transcriptLines = ref<Array<{ key: string; time: string; text: string }>>([]);
/** 毫秒 → mm:ss（小时级显示 h:mm:ss） */
const handleViewOcr = async (record: AiDocRecord) => {
  if (!record.fileId) return;
  ocrName.value = record.fileName;
  transcriptLines.value = [];
  ocrText.value = '';
  ocrVisible.value = true;
  ocrLoading.value = true;
  try {
    if (KB_MEDIA_EXTS.has(getExt(record.fileName))) {
      // 音视频优先取逐句时间轴（含 [mm:ss]），无时间轴时回退全文
      const res = await getMediaTranscriptApi(record.fileId);
      const segs = res.code === 200 ? res.data || [] : [];
      transcriptLines.value = segs.map((s, i) => ({
        key: `${s.id || i}`,
        time: formatMs(s.startMs),
        text: s.content,
      }));
      if (!transcriptLines.value.length) {
        const fallback = await getOcrTextApi(record.fileId);
        ocrText.value = fallback.data?.ocrText || '';
      }
    } else {
      const res = await getOcrTextApi(record.fileId);
      ocrText.value = res.data?.ocrText || '';
    }
  } finally {
    ocrLoading.value = false;
  }
};
/** 识别/重新识别：复用文件中心接口，force=true 覆盖旧文本；带 kbId 让识别完成后自动重新解析入库 */
const handleOcr = async (record: AiDocRecord, force = false) => {
  if (!record.fileId) return;
  try {
    const res = await retryOcrApi(record.fileId, props.kb?.id, force);
    if (res.code === 200) {
      message.success(force ? '已重新提交识别' : '已提交识别');
      await fetchOcrStatus(record.fileId);
    } else {
      message.error(res.msg || '提交识别失败');
    }
  } catch {
    // httpAction 已统一提示网络异常
  }
};

/** 预览原文件：fileId 缺失（异常数据）时提示 */
const handlePreview = (record: AiDocRecord) => {
  if (!record.fileId) {
    message.warning('该文档缺少关联的原始文件，无法预览');
    return;
  }
  previewDoc.value = record;
  previewOpen.value = true;
};

/** 行选择：批量重解析用 */
const rowSelection = computed(() => ({
  selectedRowKeys: selectedRowKeys.value,
  onChange: (keys: (string | number)[]) => {
    selectedRowKeys.value = keys as string[];
  },
}));
const clearSelection = () => {
  selectedRowKeys.value = [];
};

/** 打开时加载并启动解析状态轮询 */
const onOpenChange = (opened: boolean) => {
  if (opened) {
    loadData();
    void loadAllDocs();
    startPolling();
  } else {
    stopPolling();
  }
};

/** 列表请求序号：轮询/翻页并发时只接受最新响应，防止旧页数据覆盖新页 */
let listReqSeq = 0;
const loadData = async () => {
  if (!props.kb?.id) return;
  const seq = ++listReqSeq;
  loading.value = true;
  try {
    const res = await listDocsApi(props.kb.id, pagination.current, pagination.pageSize);
    if (seq !== listReqSeq) return; // 过期响应丢弃，也不覆盖 loading
    if (res.code === 200) {
      dataSource.value = res.data?.records || [];
      pagination.total = res.data?.total || 0;
      // 数据刷新后剔除已被删除/不存在的选择项，避免选中失效项
      const valid = new Set(dataSource.value.map((d) => d.id));
      selectedRowKeys.value = selectedRowKeys.value.filter((k) => valid.has(k));
      void loadOcrStatuses();
    }
  } finally {
    if (seq === listReqSeq) loading.value = false;
  }
};

/** 分页切换：更新分页参数后重新拉取 */
const handleTableChange: TableProps['onChange'] = (pag) => {
  pagination.current = pag.current ?? 1;
  pagination.pageSize = pag.pageSize ?? 20;
  loadData();
};

/** 上传/导入/录入成功后的刷新：回到第一页并同步全量 fileId 列表 */
const reload = () => {
  pagination.current = 1;
  loadData();
  void loadAllDocs();
};

/** 仅取 fileId 的全量列表（大 pageSize），供 FilePicker 准确标记「已导入」；
 *  后端 importFromCenter 已有去重兜底，此处只影响 UI 提示，失败不影响主流程 */
const loadAllDocs = async () => {
  if (!props.kb?.id) return;
  try {
    const res = await listDocsApi(props.kb.id, 1, 100000);
    if (res.code === 200) {
      allDocs.value = (res.data?.records || []).map((d) => ({ id: d.id, fileId: d.fileId } as AiDocRecord));
    }
  } catch {
    // 辅助数据：失败时 FilePicker 退化为按当前页判断，后端仍会去重
  }
};

/** 批量重解析：提交选中文档，成功后刷新并清空选择 */
const handleReparseBatch = async () => {
  if (selectedRowKeys.value.length === 0) return;
  batching.value = true;
  try {
    const res = await reparseBatchApi(selectedRowKeys.value);
    if (res.code === 200) {
      message.success(res.msg || '已提交批量重新解析');
      selectedRowKeys.value = [];
      loadData();
    } else {
      message.error(res.msg || '批量重新解析失败');
    }
  } finally {
    batching.value = false;
  }
};

/** 解析是分钟级异步任务：有 parsing/pending 行时每 5 秒轮询刷新 */
let timer: number | null = null;
const startPolling = () => {
  stopPolling();
  timer = window.setInterval(() => {
    if (dataSource.value.some((d) => d.status === 'parsing' || d.status === 'pending')) {
      loadData();
    }
    // 识别中的行随轮询刷新，完成后操作列自动出现「识别文字」
    Object.values(ocrRecords).filter(r => r.status === 'processing').forEach(r => void fetchOcrStatus(r.id));
  }, 5000);
};
const stopPolling = () => {
  if (timer !== null) {
    window.clearInterval(timer);
    timer = null;
  }
};
onUnmounted(stopPolling);

/** 知识库支持解析的文件扩展名白名单（与后端 KB_PARSEABLE_EXTS 保持一致） */
const KB_PARSEABLE_EXTS = ['pdf', 'doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx', 'txt', 'md', 'markdown',
  'html', 'htm', 'xml', 'eml', 'msg', 'epub', 'odt', 'rtf',
  'jpg', 'jpeg', 'png', 'bmp', 'gif', 'webp',  // 图片走 OCR（服务端 RapidOcr ONNX 引擎）
  'mp4', 'mov', 'webm', 'ogg', 'mp3', 'wav', 'flac', 'm4a'];  // 音视频走 ASR
/** 媒体文件与文件中心一致放宽到 1GB；普通文档仍限 50MB */
const KB_MEDIA_EXTS = new Set(['mp4', 'mov', 'webm', 'ogg', 'mp3', 'wav', 'flac', 'm4a']);
const KB_MAX_SIZE = 50 * 1024 * 1024; // 50MB
const KB_MEDIA_MAX_SIZE = 1024 * 1024 * 1024; // 1GB

/** 从文件名提取小写扩展名 */
const getExt = (filename: string): string => {
  const idx = filename.lastIndexOf('.');
  return idx >= 0 ? filename.substring(idx + 1).toLowerCase() : '';
};

const handleUpload = async (options: CustomUploadOption) => {
  const { file } = options;
  if (!props.kb?.id) return;
  const fileObj = file as File;
  // 前端扩展名校验（双重保障：accept 属性可能被绕过）
  const filename = fileObj.name || '';
  const ext = getExt(filename);
  if (!KB_PARSEABLE_EXTS.includes(ext)) {
    message.error(`不支持上传该格式（${ext || '无扩展名'}），仅支持：${KB_PARSEABLE_EXTS.join(' / ')}`);
    return;
  }
  // 前端大小校验：媒体 1GB，普通文档 50MB
  const maxSize = KB_MEDIA_EXTS.has(ext) ? KB_MEDIA_MAX_SIZE : KB_MAX_SIZE;
  if (fileObj.size && fileObj.size > maxSize) {
    message.error(`文件大小超出 ${KB_MEDIA_EXTS.has(ext) ? '1GB' : '50MB'} 限制！`);
    return;
  }
  uploading.value = true;
  try {
    const form = new FormData();
    form.append('file', file as File);
    form.append('kbId', props.kb.id);
    form.append('bizType', 'ai-kb');
    const res = await uploadAction<null>('/ai/kb/doc/upload', form);
    if (res.code === 200) {
      message.success('上传成功');
      loadData();
    } else {
      message.error(res.msg || '上传失败');
    }
  } finally {
    uploading.value = false;
  }
};

/** 提交中标记（按文档 id）：防止同一行重复提交解析/删除，异常时也要释放 */
const parseSubmitting = ref<Record<string, boolean>>({});
const deleteSubmitting = ref<Record<string, boolean>>({});

const handleParse = async (record: AiDocRecord, index: number) => {
  if (parseSubmitting.value[record.id]) return;
  parseSubmitting.value[record.id] = true;
  try {
    const res = await parseDocApi(record.id);
    if (res.code === 200) {
      message.success('已提交解析任务');
      const row = dataSource.value[index];
      if (row) row.status = 'parsing';
      void loadData();
    } else {
      message.error(res.msg || '提交失败');
    }
  } catch {
    message.error('提交解析失败!');
  } finally {
    delete parseSubmitting.value[record.id];
  }
};

/** 解析确认文案：parsing 状态允许强制重试（后端有 10 分钟卡死看护，未超时会拒绝） */
const parseConfirmTitle = (record: AiDocRecord): string => {
  if (record.status === 'parsing') {
    return '该文档解析中。若长时间无进展（线程被挂起/中断），可强制重新解析？';
  }
  return record.status === 'ready' ? '确认重新解析？（先清旧向量，大文档为分钟级异步任务）' : '确认解析该文档？（大文档为分钟级异步任务）';
};

/** 「更多」菜单内的确认类操作：dropdown 里 popconfirm 不可靠，统一走 Modal.confirm */
const confirmRetryOcr = (record: AiDocRecord) => {
  Modal.confirm({
    title: '重新识别',
    content: '重新识别会重新转写并覆盖文稿，完成后自动刷新知识库向量，确定继续吗？',
    onOk: () => handleOcr(record, true),
  });
};
const confirmParse = (record: AiDocRecord, index: number) => {
  Modal.confirm({
    title: '提交解析',
    content: parseConfirmTitle(record),
    onOk: () => handleParse(record, index),
  });
};
const confirmDelete = (record: AiDocRecord) => {
  Modal.confirm({
    title: '删除文档',
    content: '确定删除该文档吗？（向量同步清理）',
    okType: 'danger',
    onOk: () => handleDelete(record),
  });
};

const handleDelete = async (record: AiDocRecord) => {
  if (deleteSubmitting.value[record.id]) return;
  deleteSubmitting.value[record.id] = true;
  try {
    const res = await deleteDocApi(record.id);
    if (res.code === 200) {
      message.success('删除成功');
      void loadData();
      void loadAllDocs();
    } else {
      message.error(res.msg || '删除失败');
    }
  } catch {
    message.error('删除失败!');
  } finally {
    delete deleteSubmitting.value[record.id];
  }
};

// kb 变化时重置到第一页并刷新
watch(() => props.kb?.id, (val) => {
  if (val && visible.value) {
    pagination.current = 1;
    loadData();
    void loadAllDocs();
  }
});
</script>

<style scoped>
.doc-tip-icon {
  color: var(--xc-text-sub, #999);
  font-size: 15px;
  margin-left: 8px;
  cursor: help;
  vertical-align: -2px;
}
.more-caret {
  font-size: 11px;
  margin-left: 2px;
  vertical-align: -1px;
}
.ocr-text-wrap {
  min-height: 260px;
  max-height: 60vh;
  overflow: auto;
}
.ocr-text {
  margin: 0;
  white-space: pre-wrap;
  word-break: break-word;
  font-size: 13px;
  line-height: 1.7;
}
.ocr-loading {
  display: block;
  padding: 24px;
  text-align: center;
}
/* 音视频逐句时间轴（无播放器，仅展示，不提供点击跳转） */
.transcript-line {
  display: flex;
  gap: 10px;
  padding: 4px 6px;
  border-radius: 4px;
  line-height: 1.7;
  font-size: 13px;
}
.transcript-time {
  flex: none;
  color: var(--xc-primary, #1677ff);
  font-variant-numeric: tabular-nums;
}
.transcript-text {
  word-break: break-word;
  white-space: pre-wrap;
}
.transcript-empty {
  margin: auto;
  padding: 24px;
  text-align: center;
  color: var(--xc-text-sub, #999);
  font-size: 13px;
}
</style>

<!-- 格式提示 tooltip 挂在 body 下，需全局样式放宽默认 250px 宽度 -->
<style>
.kb-doc-tip-overlay {
  max-width: 480px;
}
</style>
