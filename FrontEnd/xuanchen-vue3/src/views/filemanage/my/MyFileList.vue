<template>
  <div class="my-file-page">
    <!-- 左侧：文件夹树（可整体收起/展开，给右侧文件列表腾出空间） -->
    <a-card size="small" class="folder-panel" :class="{ 'folder-panel-collapsed': folderCollapsed }">
      <template #title>
        <span v-if="!folderCollapsed">文件夹</span>
      </template>
      <template #extra>
        <span class="folder-panel-tools">
          <template v-if="!folderCollapsed">
            <a-tooltip title="新建文件夹">
              <a class="folder-tool" @click="openCreateFolder(0)"><PlusOutlined /></a>
            </a-tooltip>
          </template>
          <a-tooltip :title="folderCollapsed ? '展开文件夹栏' : '收起文件夹栏'">
            <a class="folder-tool" @click="folderCollapsed = !folderCollapsed">
              <MenuUnfoldOutlined v-if="folderCollapsed" />
              <MenuFoldOutlined v-else />
            </a>
          </a-tooltip>
        </span>
      </template>
      <template v-if="!folderCollapsed">
        <a-spin :spinning="folderLoading">
        <a-tree v-if="folderTreeData.length" :tree-data="folderTreeData" block-node
          :selected-keys="selectedFolderKeys" :expanded-keys="expandedKeys"
          @select="onSelectFolder" @expand="onExpandTree">
          <template #title="{ key, title }">
            <span class="folder-title" :class="{ 'tree-drop-active': treeDropKey === String(key) }"
              @dragenter="onTreeDragEnter($event, String(key))" @dragover="onTreeDragOver($event)"
              @dragleave="onTreeDragLeave($event, String(key))"
              @drop="onTreeDrop($event, String(key), String(title))">
              <component :is="expandedKeys.includes(String(key)) ? FolderOpenOutlined : FolderOutlined"
                class="folder-icon" />
              <span class="folder-name" :title="String(title)">{{ title }}</span>
              <span v-if="key !== '0'" class="folder-ops" @click.stop>
                <a-tooltip title="重命名">
                  <EditOutlined @click="openRenameFolder(String(key), String(title))" />
                </a-tooltip>
                <a-popconfirm title="删除文件夹及其下文件？文件可在回收站恢复" placement="top"
                  @confirm="() => handleDeleteFolder(String(key))">
                  <a-tooltip title="删除">
                    <DeleteOutlined class="danger-icon" />
                  </a-tooltip>
                </a-popconfirm>
              </span>
            </span>
          </template>
        </a-tree>
        </a-spin>
        <div class="tree-drop-hint">提示：文件可直接拖到左侧文件夹上传</div>
      </template>
      <div v-else class="folder-collapsed-label" @click="folderCollapsed = false">文件夹</div>
    </a-card>

    <!-- 右侧：文件列表 -->
    <div class="list-panel">
      <!-- 常驻位置条：让“上传到哪”始终可见，不必等拖起来才提示 -->
      <div class="folder-location">
        <FolderOpenOutlined class="location-icon" />
        <span class="location-label">当前位置</span>
        <template v-for="(name, index) in folderPathNames" :key="index">
          <span class="location-sep">/</span>
          <span class="location-name" :class="{ 'location-current': index === folderPathNames.length - 1 }">{{ name }}</span>
        </template>
      </div>
      <!-- 整行拖拽上传区：点击选文件 / 拖入上传到当前文件夹；列表区域不再接收拖放 -->
      <div class="upload-options">
        <a-checkbox v-model:checked="recognizeEnabled">识别图片/扫描 PDF 文字</a-checkbox>
        <template v-if="recognizeEnabled">
          <span class="upload-options-label">识别后：</span>
          <a-select v-model:value="recognizeTarget" size="small" style="width: 190px"
            :options="recognizeTargetOptions" />
          <a-select v-if="recognizeTarget === 'fileAndKb'" v-model:value="recognizeKbId" size="small"
            style="width: 170px" placeholder="选择知识库" show-search
            :options="kbOptions" :filter-option="filterKbOption" />
        </template>
      </div>
      <div class="upload-drop-wrapper" @dragenter="onDragEnter" @dragover="onDragOver" @dragleave="onDragLeave"
        @drop="onDrop">
        <a-upload :show-upload-list="false" :before-upload="handleBeforeUpload" :custom-request="handleUpload"
          :disabled="uploading">
          <div class="upload-drop-zone" :class="{ 'drop-zone-active': dragActive }">
            <UploadOutlined class="drop-zone-icon" />
            <span>点击选择文件，或直接把文件拖到这里上传</span>
          </div>
        </a-upload>
      </div>
      <XCListPage ref="listRef" :url="url" :columns="columns" :query-form-items="queryFormItems"
        :query-params="queryParams" :selection="false" export-title="我的文件" @loaded="onListLoaded">
        <!-- 类型/大小/存储列 -->
        <template #bodyCell="{ column, record }">
          <template v-if="column.dataIndex === 'ext'">
            <a-tag class="xc-file-ext-tag">{{ String(record.ext).toUpperCase() }}</a-tag>
          </template>
          <template v-else-if="column.dataIndex === 'fileSize'">
            {{ formatFileSize(record.fileSize as number) }}
          </template>
          <template v-else-if="column.dataIndex === 'storageType'">
            {{ storageTypeText(record.storageType as number) }}
          </template>
          <template v-else-if="column.dataIndex === 'ocrStatus'">
            <template v-if="isOcrSupported(record.ext)">
              <a-tag v-if="ocrRecords[record.id]?.status === 'done'" color="green">已识别</a-tag>
              <a-tag v-else-if="ocrRecords[record.id]?.status === 'processing'" color="blue">识别中</a-tag>
              <a-tag v-else-if="ocrRecords[record.id]?.status === 'failed'" color="red">失败</a-tag>
              <span v-else class="ocr-na">…</span>
            </template>
            <span v-else class="ocr-na">—</span>
          </template>
        </template>

        <!-- 操作列：预览 + 更多（识别/协同/下载/共享/删除收进下拉菜单） -->
        <template #operation="{ record }">
          <a @click="handlePreview(record as FileInfoRecord)">
            <EyeOutlined /> 预览
          </a>
          <a-divider type="vertical"></a-divider>
          <a-dropdown>
            <a @click.prevent>
              更多 <DownOutlined class="more-caret" />
            </a>
            <template #overlay>
              <a-menu>
                <template v-if="isOcrSupported(record.ext)">
                  <template v-if="ocrRecords[record.id]?.status === 'done'">
                    <a-menu-item key="ocr-view" @click="handleViewOcr(record as FileInfoRecord)">
                      <FileTextOutlined /> 识别文字
                    </a-menu-item>
                    <a-menu-item key="ocr-redo" @click="confirmRetryOcr(record as FileInfoRecord)">
                      <RedoOutlined /> 重新识别
                    </a-menu-item>
                  </template>
                  <a-menu-item v-else-if="ocrRecords[record.id]?.status === 'failed'" key="ocr-retry"
                    @click="handleRetryOcr(record as FileInfoRecord)">
                    <RedoOutlined /> 重新识别
                  </a-menu-item>
                  <a-menu-item v-else-if="ocrRecords[record.id]?.status !== 'processing'" key="ocr-run"
                    @click="handleRetryOcr(record as FileInfoRecord)">
                    <FileTextOutlined /> 识别
                  </a-menu-item>
                  <a-menu-item v-else key="ocr-busy" disabled>
                    <FileTextOutlined /> 识别中
                  </a-menu-item>
                </template>
                <a-menu-item v-if="isCoEditable(record.ext)" key="coedit"
                  @click="handleCoEdit(record as FileInfoRecord)">
                  <EditOutlined /> 协同编辑
                </a-menu-item>
                <a-menu-item key="download" @click="handleDownload(record as FileInfoRecord)">
                  <DownloadOutlined /> 下载
                </a-menu-item>
                <a-menu-item key="share" @click="handleOpenShare(record as FileInfoRecord)">
                  <ShareAltOutlined /> 共享
                </a-menu-item>
                <a-menu-item key="delete" danger @click="confirmDelete(record as FileInfoRecord)">
                  <DeleteOutlined /> 删除
                </a-menu-item>
              </a-menu>
            </template>
          </a-dropdown>
        </template>
      </XCListPage>
    </div>
  </div>

  <!-- 上传进度（大文件分片上传；多文件拖入时串行排队） -->
  <a-modal :open="uploading" :closable="false" :mask-closable="false" :keyboard="false" :footer="null"
    :width="420" :title="uploadTotal > 1 ? `正在上传（${uploadCurrent}/${uploadTotal}）` : '正在上传'">
    <div class="upload-file-name">{{ uploadFileName }}</div>
    <a-progress :percent="uploadPercent" status="active" />
    <div class="upload-hint">支持秒传与断点续传，请保持页面开启</div>
  </a-modal>

  <!-- 预览弹窗：带水印罩层（图片 / PDF / Office 转 PDF / 文本），标题栏内置全屏切换 -->
  <XCModal v-model:open="previewVisible" :title="previewName" :width="960" hide-footer destroy-on-close
    default-fullscreen wrap-class-name="preview-modal">
    <div class="preview-body">
      <a-spin v-if="previewLoading" class="preview-spin" />
      <template v-else>
        <XCImageViewer v-if="previewKind === 'image' && !previewShowImageTranscript" :src="previewSrc"
          :alt="previewName" class="preview-image-viewer" />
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
        <XCOfficeViewer v-else-if="previewKind === 'office'" :file-id="previewFileId" class="preview-office" />
        <!-- 视频/音频/OCR 图片：播放器（渲染区）在上、识别文字面板在下 -->
        <div v-else-if="previewKind === 'video' || previewKind === 'audio' || previewShowImageTranscript"
          class="media-layout with-transcript" :class="{ 'audio-only': previewKind === 'audio' }">
          <div class="media-player-wrap">
            <XCVideoPlayer v-if="previewKind === 'video'" ref="previewVideoPlayerRef" :src="previewSrc"
              class="preview-video" @timeupdate="onPreviewVideoTime" />
            <audio v-else-if="previewKind === 'audio'" ref="previewAudioRef" :src="previewSrc" class="preview-audio"
              controls controlslist="nodownload" preload="metadata" @timeupdate="onPreviewAudioTime"></audio>
            <XCImageViewer v-else :src="previewSrc" :alt="previewName" class="preview-image-viewer" />
          </div>
          <div class="transcript-panel">
            <div class="transcript-bar">
              <span class="transcript-title">识别文字</span>
              <a-tag v-if="previewOcrStatus === 'processing'" color="processing">识别中</a-tag>
              <a-tag v-else-if="previewOcrStatus === 'failed'" color="error">识别失败</a-tag>
              <a v-if="previewOcrStatus === 'failed'" @click="handlePreviewRetry(false)">重新识别</a>
              <a v-else-if="previewOcrStatus === 'done'" @click="handlePreviewRetry(true)">重新识别</a>
              <a v-else-if="previewOcrStatus" @click="handlePreviewRetry(false)">识别</a>
            </div>
            <a-spin v-if="previewTranscriptLoading" class="transcript-loading" />
            <div v-else ref="previewTranscriptLinesRef" class="transcript-lines">
              <template v-if="previewTranscriptLines.length">
                <div v-for="(line, idx) in previewTranscriptLines" :key="line.key" class="transcript-line"
                  :class="{ active: idx === previewActiveLineIndex }" :data-key="line.key" @click="line.seek()">
                  <span class="transcript-time">[{{ line.time }}]</span>
                  <span class="transcript-text">{{ line.text }}</span>
                </div>
              </template>
              <pre v-else-if="previewOcrText" class="transcript-plain">{{ previewOcrText }}</pre>
              <div v-else class="transcript-empty">暂无识别文字</div>
            </div>
          </div>
        </div>
        <iframe v-else :src="previewSrc" class="preview-frame"></iframe>
        <XCWatermark :text="watermarkText" />
      </template>
    </div>
  </XCModal>

  <!-- OCR 识别文本弹窗 -->
  <XCModal v-model:open="ocrVisible" :title="`识别文字 - ${ocrCurrentName}`" :width="860"
    hide-footer destroy-on-close>
    <div class="ocr-text-wrap">
      <a-spin v-if="ocrLoading" class="ocr-loading" />
      <pre v-else class="ocr-text">{{ ocrText }}</pre>
    </div>
  </XCModal>

  <!-- 新建/重命名文件夹弹窗 -->
  <a-modal v-model:open="folderModalVisible" :title="folderModalMode === 'create' ? '新建文件夹' : '重命名文件夹'"
    :width="420" @ok="handleFolderModalOk" :confirm-loading="folderSubmitting">
    <a-input v-model:value="folderModalName" placeholder="请输入文件夹名" :maxlength="64" allow-clear
      @press-enter="handleFolderModalOk" />
  </a-modal>

  <!-- 共享弹窗：创建新共享 + 我的共享管理（footer 操作，按约定用 a-modal） -->
  <a-modal v-model:open="shareVisible" title="文件共享" :width="680" :footer="null" destroy-on-close>
    <a-form layout="inline" class="share-form" @submit.prevent>
      <a-form-item label="有效期">
        <a-select v-model:value="shareForm.expireHours" style="width: 130px" :options="expireOptions" />
      </a-form-item>
      <a-form-item label="提取码">
        <a-input v-model:value="shareForm.shareCode" style="width: 140px" placeholder="留空则无需提取码"
          :maxlength="8" allow-clear />
      </a-form-item>
      <a-button type="primary" :loading="shareCreating" :disabled="!currentFile"
        @click="handleCreateShare">创建共享</a-button>
    </a-form>
    <div v-if="currentFile" class="share-file">
      <FileTextOutlined /> {{ currentFile.originalName }}（{{ formatFileSize(currentFile.fileSize) }}）
    </div>

    <a-divider orientation="left" plain>我的共享</a-divider>
    <a-table :data-source="shareList" :columns="shareColumns" row-key="id" size="small"
      :pagination="false" :loading="shareLoading">
      <template #bodyCell="{ column, record }">
        <template v-if="column.dataIndex === 'fileName'">
          <span :title="record.fileName">{{ record.fileName }}</span>
        </template>
        <template v-else-if="column.dataIndex === 'fileSize'">
          {{ formatFileSize(record.fileSize as number) }}
        </template>
        <template v-else-if="column.dataIndex === 'hasCode'">
          <a-tag :color="record.hasCode ? 'orange' : 'green'">{{ record.hasCode ? '需提取码' : '直接下载' }}</a-tag>
        </template>
        <template v-else-if="column.dataIndex === 'visitCount'">
          {{ record.visitCount }} 次
        </template>
        <template v-else-if="column.dataIndex === 'operation'">
          <a @click="handleCopyShareLink(record as ShareRecord)">
            <LinkOutlined /> 复制链接
          </a>
          <a-divider type="vertical"></a-divider>
          <a-popconfirm title="撤销后链接立即失效，确定撤销吗？" @confirm="() => handleRevokeShare(record.id)">
            <a class="danger-link">
              <StopOutlined /> 撤销
            </a>
          </a-popconfirm>
        </template>
      </template>
    </a-table>
  </a-modal>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, reactive, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import { Modal, message } from 'ant-design-vue';
import {
  DeleteOutlined, DownOutlined, DownloadOutlined, EditOutlined, EyeOutlined, FileTextOutlined, FolderOpenOutlined,
  FolderOutlined, LinkOutlined, MenuFoldOutlined, MenuUnfoldOutlined, PlusOutlined, RedoOutlined, ShareAltOutlined,
  StopOutlined, UploadOutlined,
} from '@ant-design/icons-vue';

import XCListPage from '@/components/xuanchen/XCListPage.vue';
import XCModal from '@/components/xuanchen/XCModal.vue';
import XCCadViewer from '@/components/xuanchen/XCCadViewer.vue';
import XCOfficeViewer from '@/components/xuanchen/XCOfficeViewer.vue';
import XCVideoPlayer from '@/components/xuanchen/XCVideoPlayer.vue';
import XCImageViewer from '@/components/xuanchen/XCImageViewer.vue';
import XCWatermark from '@/components/xuanchen/XCWatermark.vue';
import { useAuthStore } from '@/stores';
import { computeFileMd5 } from '@/utils/fileMd5';
import { formatDurationMs as previewMs } from '@/utils/timeFormat';
import { getMarkdownRenderer, MD_EXTS } from '@/utils/markdown';
import {
  chunkCompleteApi, chunkInitApi, createFolderApi, createShareApi, deleteFileInfoApi, deleteFolderApi,
  getFileTextApi, getFileUrlApi, getFolderTreeApi, getMediaTranscriptApi, getMySharesApi, getOcrTextApi, renameFolderApi,
  retryOcrApi, revokeShareApi, uploadChunkApi,
} from '../filemanage.api';
import type { FileInfoRecord, FolderRecord, MediaTranscriptRecord, OcrTextRecord, ShareRecord } from '../filemanage.api';
import { getAction } from '@/utils/httpAction';
import {
  columns, formatFileSize, initFileTypeOptions, isAudioExt, isImageExt, isOfficeExt, isTextExt, isVideoExt, queryParams, queryFormItems, storageTypeText,
} from '../filemanage.data';

const listRef = ref();
const authStore = useAuthStore();
const router = useRouter();

/** 支持协同编辑的扩展名（与后端 OfficeEditService 保持一致） */
const CO_EDIT_EXTS = ['docx', 'doc', 'xlsx', 'xls', 'pptx', 'ppt', 'csv', 'txt'];
const isCoEditable = (ext?: string): boolean => !!ext && CO_EDIT_EXTS.includes(ext);

/** 进入 ONLYOFFICE 协同编辑全屏页 */
const handleCoEdit = (record: FileInfoRecord) => {
  router.push(`/fileedit/${record.id}`);
};

const url = {
  list: '/fileinfo/my',
  delete: '/fileinfo/delete',
};

/** 前端预校验：普通文件上限 50MB（与后端 xuanchen.fileinfo.max-size 一致），媒体类 1GB（media-max-size） */
const MAX_SIZE_MB = 50;
const MEDIA_MAX_SIZE_MB = 1024;
/** 单文件校验：按钮上传与拖入上传共用（后端仍有白名单 + 魔数兜底） */
const validateUploadFile = (file: File): boolean => {
  const ext = file.name.includes('.') ? file.name.split('.').pop()!.toLowerCase() : '';
  const isMedia = isVideoExt(ext) || isAudioExt(ext);
  const maxMb = isMedia ? MEDIA_MAX_SIZE_MB : MAX_SIZE_MB;
  if (file.size / 1024 / 1024 >= maxMb) {
    message.error(`「${file.name}」大小不能超过 ${maxMb}MB`);
    return false;
  }
  return true;
};
const handleBeforeUpload = (file: File) => validateUploadFile(file);

//---------------------------- 分片上传（含秒传/断点续传、多文件串行队列） ----------------------------
const CHUNK_SIZE = 5 * 1024 * 1024; // 5MB，与后端单片上限（10MB）内取整
const MAX_DROP_FILES = 20; // 一次拖入上限，避免误拖整个目录卡死页面

interface UploadTask {
  file: File;
  /** 入队瞬间锁定目标文件夹，排队期间用户切换目录不影响本批文件 */
  folderId: string;
  /** 目标文件夹名，用于上传完成后的回执提示 */
  folderName: string;
}

const uploading = ref(false);
const uploadPercent = ref(0);
const uploadFileName = ref('');
const uploadQueue = ref<UploadTask[]>([]);
const uploadTotal = ref(0);
const uploadCurrent = ref(0);

//---------------------------- OCR 识别（图片/扫描 PDF） ----------------------------
/** 默认开：上传图片/扫描件自动识别文字，仅存文件中心 */
const recognizeEnabled = ref(true);
const recognizeTarget = ref<'file' | 'fileAndKb'>('file');
const recognizeKbId = ref<string | undefined>(undefined);
const recognizeTargetOptions = [
  { label: '仅保存到文件中心', value: 'file' },
  { label: '同时保存到知识库', value: 'fileAndKb' },
];
interface KbOption { label: string; value: string }
const kbOptions = ref<KbOption[]>([]);
const filterKbOption = (input: string, option: KbOption) => option.label.toLowerCase().includes(input.toLowerCase());
const loadKbOptions = async () => {
  try {
    const res = await getAction<Array<{ id: string; kbName: string }>>('/ai/kb/list', { pageNo: 1, pageSize: 200 });
    if (res.code === 200 && Array.isArray(res.data)) {
      kbOptions.value = res.data
        .filter(kb => kb.kbName && kb.id)
        .map(kb => ({ label: kb.kbName, value: kb.id }));
      if (!recognizeKbId.value && kbOptions.value.length) {
        recognizeKbId.value = kbOptions.value[0].value;
      }
    }
  } catch {
    // 知识库列表加载失败不阻塞上传
  }
};

/** 支持 OCR 的扩展名（与后端 OCR_EXTS 保持一致） */
const OCR_EXTS = new Set([
  'jpg', 'jpeg', 'png', 'bmp', 'gif', 'webp', 'pdf',
  'mp4', 'mov', 'webm', 'ogg', 'mp3', 'wav', 'flac', 'm4a',
]);
const isOcrSupported = (ext: unknown): boolean =>
  typeof ext === 'string' && OCR_EXTS.has(ext.toLowerCase());

/** 列表每行的识别状态（渲染时惰性加载，去重集合防同页重复请求） */
const ocrRecords = reactive<Record<string, OcrTextRecord>>({});
const ocrLoadingIds = new Set<string>();
const ocrPollTimers = new Map<string, ReturnType<typeof setTimeout>>();
const ocrPollRounds = new Map<string, number>();
/** 拉取状态并刷新视图；识别中最多轮询 20 次（约 60 秒），完成后自动停 */
const refreshOcrStatus = async (fileId: string): Promise<OcrTextRecord | null> => {
  try {
    const res = await getOcrTextApi(fileId);
    if (res.code === 200 && res.data) {
      ocrRecords[fileId] = res.data;
      const rounds = ocrPollRounds.get(fileId) ?? 0;
      if (res.data.status === 'processing' && rounds < 20) {
        ocrPollRounds.set(fileId, rounds + 1);
        ocrPollTimers.set(fileId, setTimeout(() => void refreshOcrStatus(fileId), 3000));
      } else {
        ocrPollTimers.delete(fileId);
      }
      return res.data;
    }
  } catch {
    // 状态和查看入口属于辅助信息，失败不影响主流程
  }
  return null;
};
/** 列表加载完成后批量拉取识别状态：不在模板渲染期间发请求，也不会因重渲染重复触发 */
const onListLoaded = (rows: Record<string, unknown>[]) => {
  rows.forEach((row) => {
    const fileId = String(row.id ?? '');
    // 只处理支持 OCR 且尚未发起加载的行，避免翻页/轮询期间重复请求
    if (!fileId || !isOcrSupported(row.ext) || ocrRecords[fileId] || ocrLoadingIds.has(fileId)) return;
    ocrLoadingIds.add(fileId);
    void refreshOcrStatus(fileId).finally(() => ocrLoadingIds.delete(fileId));
  });
};
const ocrVisible = ref(false);
const ocrLoading = ref(false);
const ocrText = ref('');
const ocrCurrentName = ref('');
const handleViewOcr = async (record: FileInfoRecord) => {
  ocrCurrentName.value = record.originalName;
  ocrVisible.value = true;
  ocrLoading.value = true;
  try {
    const res = await getOcrTextApi(record.id);
    ocrText.value = res.data?.ocrText || '';
  } finally {
    ocrLoading.value = false;
  }
};
const handleRetryOcr = async (record: FileInfoRecord, force = false) => {
  try {
    const res = await retryOcrApi(record.id, undefined, force);
    if (res.code === 200) {
      message.success(force ? '已重新提交识别' : '已提交识别');
      ocrPollRounds.set(record.id, 0);
      await refreshOcrStatus(record.id);
    } else {
      message.error(res.msg || '提交识别失败');
    }
  } catch {
    // httpAction 已统一提示网络异常
  }
};

/** 下拉菜单里 popconfirm 会一点确认即关菜单，确认类操作统一 Modal.confirm */
const confirmRetryOcr = (record: FileInfoRecord) => {
  Modal.confirm({
    title: '重新识别',
    content: '重新识别会覆盖已有文本，确定继续吗？',
    onOk: () => handleRetryOcr(record, true),
  });
};
const confirmDelete = (record: FileInfoRecord) => {
  Modal.confirm({
    title: '删除文件',
    content: '删除后可在回收站恢复，确定删除吗？',
    onOk: () => handleDelete(record.id),
  });
};

/** 上传单个文件（分片 init → 分片 → complete），错误均在内部消化，不中断队列 */
const uploadOne = async (task: UploadTask) => {
  const file = task.file;
  uploadPercent.value = 0;
  try {
    //1、init：秒传命中直接完成；命中断点续传返回已传分片
    const md5 = await computeFileMd5(file);
    const totalChunks = Math.max(1, Math.ceil(file.size / CHUNK_SIZE));
    const recognizeMode = recognizeEnabled.value ? recognizeTarget.value : 'none';
    const kbId = recognizeTarget.value === 'fileAndKb' ? recognizeKbId.value : undefined;
    const initRes = await chunkInitApi({
      fileName: file.name,
      fileSize: file.size,
      md5,
      bizType: 'common',
      folderId: task.folderId,
      totalChunks,
      chunkSize: CHUNK_SIZE,
      recognizeMode,
      kbId: kbId || '',
    });
    if (initRes.code !== 200 || !initRes.data) {
      message.error(initRes.msg || `「${file.name}」上传初始化失败`);
      return;
    }
    if (initRes.data.instant && initRes.data.file) {
      message.success(`「${initRes.data.file.name}」已秒传至「${task.folderName}」`);
      void refreshOcrStatus(initRes.data.file.id);
      listRef.value?.loadData();
      return;
    }
    const uploadId = initRes.data.uploadId!;
    const uploadedSet = new Set(initRes.data.uploaded || []);
    //2、逐片上传（已传的跳过 = 断点续传）
    for (let i = 0; i < totalChunks; i++) {
      if (uploadedSet.has(i)) {
        uploadPercent.value = Math.round(((i + 1) / totalChunks) * 100);
        continue;
      }
      const start = i * CHUNK_SIZE;
      const blob = file.slice(start, Math.min(start + CHUNK_SIZE, file.size));
      const form = new FormData();
      form.append('uploadId', uploadId);
      form.append('index', String(i));
      form.append('file', blob, `chunk-${i}`);
      const chunkRes = await uploadChunkApi(form);
      if (chunkRes.code !== 200) {
        message.warning(chunkRes.msg || `「${file.name}」第 ${i + 1} 片上传失败，重新上传同名文件可续传`);
        return;
      }
      uploadPercent.value = Math.round(((i + 1) / totalChunks) * 100);
    }
    //3、complete：服务端合并 + MD5 复核 + 落存储
    const completeRes = await chunkCompleteApi(uploadId, kbId);
    if (completeRes.code === 200 && completeRes.data?.file) {
      message.success(`「${completeRes.data.file.name}」已上传至「${task.folderName}」`);
      void refreshOcrStatus(completeRes.data.file.id);
      listRef.value?.loadData();
    } else {
      message.error(completeRes.msg || `「${file.name}」上传完成处理失败`);
    }
  } catch {
    // HTTP 错误已由响应拦截器统一提示
  }
};

/** 串行消费队列：同时只允许一个分片任务在跑，避免进度与 Redis 任务互相覆盖 */
const runUploadQueue = async () => {
  if (uploading.value) {
    return;
  }
  uploading.value = true;
  try {
    while (uploadQueue.value.length) {
      const task = uploadQueue.value.shift()!;
      uploadCurrent.value += 1;
      uploadFileName.value = task.file.name;
      await uploadOne(task);
    }
  } finally {
    uploading.value = false;
  }
};

/** 按钮选择、列表拖放、文件夹树拖放共用的入队入口；后两个参数用于树节点指定目录 */
const enqueueUploads = (files: File[], targetFolderId?: string, targetFolderName?: string) => {
  const accepted = files.filter(validateUploadFile);
  if (!accepted.length) {
    return;
  }
  if (accepted.length > MAX_DROP_FILES) {
    message.error(`一次最多上传 ${MAX_DROP_FILES} 个文件，请分批拖入`);
    return;
  }
  const folderId = targetFolderId ?? (queryParams.folderId as string) ?? '0';
  const folderName = targetFolderName || currentFolderName.value;
  const tasks: UploadTask[] = accepted.map((file) => ({ file, folderId, folderName }));
  if (uploading.value) {
    uploadTotal.value += tasks.length;
  } else {
    uploadTotal.value = tasks.length;
    uploadCurrent.value = 0;
  }
  uploadQueue.value.push(...tasks);
  void runUploadQueue();
};

const handleUpload = async (option: { file: File }) => {
  enqueueUploads([option.file]);
};

//---------------------------- 整行拖拽上传区（列表区域不再接收拖放） ----------------------------
const dragActive = ref(false);
const treeDropKey = ref<string | null>(null); // 当前高亮的文件夹树节点
let dragDepth = 0; // 拖动经过子元素会反复触发 enter/leave，用计数器避免高亮闪烁

const containsFiles = (e: DragEvent): boolean =>
  Array.from(e.dataTransfer?.types ?? []).includes('Files');

const onDragEnter = (e: DragEvent) => {
  if (!containsFiles(e)) {
    return;
  }
  dragDepth += 1;
  dragActive.value = true;
};

const onDragOver = (e: DragEvent) => {
  if (!containsFiles(e)) {
    return;
  }
  e.preventDefault(); // 允许 drop
  if (e.dataTransfer) {
    e.dataTransfer.dropEffect = 'copy';
  }
};

const onDragLeave = () => {
  dragDepth = Math.max(0, dragDepth - 1);
  if (dragDepth === 0) {
    dragActive.value = false;
  }
};

const onDrop = (e: DragEvent) => {
  dragDepth = 0;
  dragActive.value = false;
  if (!containsFiles(e)) {
    return;
  }
  e.preventDefault();
  e.stopPropagation();
  enqueueUploads(Array.from(e.dataTransfer?.files ?? []));
};

/** 文件夹树节点投放：拖到哪个节点就传到哪个文件夹，无需先点选 */
const onTreeDragEnter = (e: DragEvent, key: string) => {
  if (!containsFiles(e)) {
    return;
  }
  e.preventDefault();
  treeDropKey.value = key;
};

const onTreeDragOver = (e: DragEvent) => {
  if (!containsFiles(e)) {
    return;
  }
  e.preventDefault();
  if (e.dataTransfer) {
    e.dataTransfer.dropEffect = 'copy';
  }
};

const onTreeDragLeave = (e: DragEvent, key: string) => {
  // 经过节点内部子元素时不清除高亮
  const next = e.relatedTarget as Node | null;
  if (next && (e.currentTarget as HTMLElement).contains(next)) {
    return;
  }
  if (treeDropKey.value === key) {
    treeDropKey.value = null;
  }
};

const onTreeDrop = (e: DragEvent, key: string, title: string) => {
  treeDropKey.value = null;
  if (!containsFiles(e)) {
    return;
  }
  e.preventDefault();
  e.stopPropagation();
  enqueueUploads(Array.from(e.dataTransfer?.files ?? []), key, key === '0' ? '我的文件' : title);
};

/** 页面非投放区禁止浏览器直接打开文件，但不接收上传 */
const preventWindowFileDrop = (e: DragEvent) => {
  if (containsFiles(e)) {
    e.preventDefault();
  }
};

//---------------------------- 文件夹树（三期） ----------------------------
const folderLoading = ref(false);
const folders = ref<FolderRecord[]>([]);
const selectedFolderKeys = ref<string[]>(['0']);
const expandedKeys = ref<string[]>([]);

interface FolderNode {
  title: string;
  key: string;
  children: FolderNode[];
}

const folderTreeData = computed<FolderNode[]>(() => {
  const nodeMap = new Map<string, FolderNode>();
  folders.value.forEach((f) => nodeMap.set(f.id, { title: f.folderName, key: f.id, children: [] }));
  const roots: FolderNode[] = [];
  folders.value.forEach((f) => {
    const node = nodeMap.get(f.id)!;
    const parent = f.parentId && f.parentId !== '0' ? nodeMap.get(f.parentId) : undefined;
    if (parent) {
      parent.children.push(node);
    } else {
      roots.push(node);
    }
  });
  return [{ title: '我的文件', key: '0', children: roots }];
});

/** 拖放提示用的当前文件夹名（与 queryParams.folderId 保持一致） */
const currentFolderName = computed(() => {
  const find = (nodes: FolderNode[], id: string): string | undefined => {
    for (const node of nodes) {
      if (node.key === id) {
        return node.title;
      }
      const hit = find(node.children, id);
      if (hit) {
        return hit;
      }
    }
    return undefined;
  };
  const id = (queryParams.folderId as string) || '0';
  return id === '0' ? '我的文件' : (find(folderTreeData.value, id) || '当前文件夹');
});

/** 常驻位置条用的完整路径：我的文件 / 父文件夹 / 当前文件夹 */
const folderPathNames = computed<string[]>(() => {
  const id = (queryParams.folderId as string) || '0';
  if (id === '0') {
    return ['我的文件'];
  }
  const map = new Map(folders.value.map((f) => [f.id, f]));
  const names: string[] = [];
  let current = map.get(id);
  let guard = 0; // 数据异常时防止环形 parentId 死循环
  while (current && guard++ < 50) {
    names.unshift(current.folderName);
    if (!current.parentId || current.parentId === '0') {
      break;
    }
    current = map.get(current.parentId);
  }
  return ['我的文件', ...names];
});

const loadFolders = async () => {
  folderLoading.value = true;
  try {
    const res = await getFolderTreeApi();
    if (res.code === 200) {
      folders.value = res.data || [];
    }
  } finally {
    folderLoading.value = false;
  }
};

const onSelectFolder = (keys: (string | number)[]) => {
  if (!keys.length) {
    return;
  }
  selectedFolderKeys.value = [String(keys[0])];
  //根节点 '0'=根目录文件；子文件夹=该文件夹内文件
  queryParams.folderId = String(keys[0]);
  queryParams.pageNo = 1;
  listRef.value?.loadData();
};

const onExpandTree = (keys: (string | number)[]) => {
  expandedKeys.value = keys.map(String);
};

/** 整个文件夹栏的收起/展开（收起后文件列表占满整行） */
const folderCollapsed = ref(false);

//新建/重命名弹窗
const folderModalVisible = ref(false);
const folderModalMode = ref<'create' | 'rename'>('create');
const folderModalName = ref('');
const folderSubmitting = ref(false);
const renameTargetId = ref('');

const openCreateFolder = (parentKey: number | string) => {
  //工具栏按钮 parentKey=0：当前选中文件夹为根时挂根目录，否则挂当前文件夹
  const parent = selectedFolderKeys.value[0] || String(parentKey);
  folderModalMode.value = 'create';
  folderModalName.value = '';
  //存到临时变量供提交时使用
  createParentId.value = parent;
  folderModalVisible.value = true;
};
const createParentId = ref('0');

const openRenameFolder = (id: string, name: string) => {
  folderModalMode.value = 'rename';
  folderModalName.value = name;
  renameTargetId.value = id;
  folderModalVisible.value = true;
};

const handleFolderModalOk = async () => {
  const name = folderModalName.value.trim();
  if (!name) {
    message.warning('文件夹名不能为空');
    return;
  }
  folderSubmitting.value = true;
  try {
    const res = folderModalMode.value === 'create'
      ? await createFolderApi(createParentId.value, name)
      : await renameFolderApi(renameTargetId.value, name);
    if (res.code === 200) {
      message.success(folderModalMode.value === 'create' ? '创建成功！' : '重命名成功！');
      folderModalVisible.value = false;
      await loadFolders();
    } else {
      message.error(res.msg || '操作失败');
    }
  } finally {
    folderSubmitting.value = false;
  }
};

const handleDeleteFolder = async (id: string) => {
  const res = await deleteFolderApi(id);
  if (res.code === 200) {
    message.success('删除成功！文件夹下文件已移入回收站');
    //若删除的是当前所在文件夹，回到根目录
    if (selectedFolderKeys.value[0] === id) {
      selectedFolderKeys.value = ['0'];
      queryParams.folderId = '0';
    }
    await loadFolders();
    listRef.value?.loadData();
  } else {
    message.error(res.msg || '删除失败');
  }
};

//---------------------------- 预览（水印罩层，Office 转 PDF，文本服务端解码） ----------------------------
const previewVisible = ref(false);
const previewLoading = ref(false);
const previewSrc = ref('');
const previewName = ref('');
/** 当前预览文件扩展名（识别面板可见性判断用） */
const previewExt = ref('');
const previewKind = ref<'image' | 'frame' | 'text' | 'markdown' | 'cad' | 'office' | 'video' | 'audio'>('frame');

/** 媒体预览中的识别文字/时间轴：点句跳转 + 进度轮询 + 失败重试 */
const previewVideoPlayerRef = ref<InstanceType<typeof XCVideoPlayer> | null>(null);
const previewAudioRef = ref<HTMLAudioElement | null>(null);
const previewOcrStatus = ref<OcrTextRecord['status'] | ''>('');
const previewOcrText = ref('');
const previewTranscriptLines = ref<Array<{ key: string; time: string; text: string; startMs: number; seek: () => void }>>([]);
const previewTranscriptLoading = ref(false);
let previewTranscriptTimer: ReturnType<typeof setTimeout> | null = null;
let previewTranscriptRounds = 0;

/** 文本预览：内容由后端解码后返回，编码可手动切换（自动识别失败时兜底） */
const previewText = ref('');
const textCharset = ref<string>('');
const detectedCharset = ref('');
const textTruncated = ref(false);
/** 切换编码时的独立 loading：不遮挡编码下拉，避免用户看到工具栏闪掉 */
const textLoading = ref(false);

/** Markdown 渲染版预览：复用文本预览的数据链路（/fileinfo/text），仅多一层渲染 */
const mdViewMode = ref<'render' | 'source'>('render');
const mdRenderLoading = ref(false);
const mdHtml = ref('');

const renderMarkdown = async () => {
  mdRenderLoading.value = true;
  try {
    const render = await getMarkdownRenderer();
    mdHtml.value = render(previewText.value);
  } catch (e) {
    console.error('[MyFileList] Markdown 渲染失败', e);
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

/** 当前预览的文件 id（切换编码时重新取内容） */
const previewFileId = ref('');

const watermarkText = computed(() => {
  const user = authStore.getUserInfo()?.userName || '';
  return `${user} ${new Date().toLocaleString('zh-CN')}`;
});

const CAD_EXTS = ['dwg', 'dxf'];
const SVG_EXTS = ['svg'];

/** 图片预览是否带「识别文字」面板：仅 OCR 可识别的位图（svg 无识别链路） */
const previewShowImageTranscript = computed(() =>
  previewKind.value === 'image' && !SVG_EXTS.includes(previewExt.value));

/** 毫秒 → mm:ss（与后端时间轴一致） */
/** 点文稿跳到对应播放位置 */
const previewSeek = (ms: number) => {
  if (previewKind.value === 'video') {
    previewVideoPlayerRef.value?.seek(ms);
  } else if (previewAudioRef.value) {
    previewAudioRef.value.currentTime = Math.max(0, ms / 1000);
  }
};

/** 播放联动：当前播放位置对应的行下标（最后一个 startMs <= 播放位置的行），-1 表示未开始 */
const previewTranscriptLinesRef = ref<HTMLElement | null>(null);
const previewActiveLineIndex = ref(-1);
const updatePreviewActiveLine = (posMs: number) => {
  const lines = previewTranscriptLines.value;
  let idx = -1;
  for (let i = 0; i < lines.length; i++) {
    if (lines[i].startMs <= posMs) idx = i;
    else break;
  }
  if (idx === previewActiveLineIndex.value) return;
  previewActiveLineIndex.value = idx;
  if (idx < 0 || !previewTranscriptLinesRef.value) return;
  const el = previewTranscriptLinesRef.value.querySelector(`[data-key="${CSS.escape(lines[idx].key)}"]`);
  el?.scrollIntoView({ block: 'nearest' });
};
const onPreviewAudioTime = () => {
  if (previewAudioRef.value) updatePreviewActiveLine(previewAudioRef.value.currentTime * 1000);
};
const onPreviewVideoTime = (seconds: number) => updatePreviewActiveLine(seconds * 1000);
const clearPreviewTranscriptTimer = () => {
  if (previewTranscriptTimer) {
    clearTimeout(previewTranscriptTimer);
    previewTranscriptTimer = null;
  }
};
watch(previewVisible, (open) => {
  if (!open) clearPreviewTranscriptTimer();
});
onUnmounted(clearPreviewTranscriptTimer);

/** 预览弹窗内拉取识别状态和时间轴，processing 每 3 秒轮询，最多 60 轮 */
const applyPreviewTranscript = async (fileId: string) => {
  const [ocrRes, segRes] = await Promise.all([
    getOcrTextApi(fileId),
    getMediaTranscriptApi(fileId),
  ]);
  if (ocrRes.code === 200) {
    previewOcrStatus.value = ocrRes.data?.status ?? '';
    previewOcrText.value = ocrRes.data?.ocrText ?? '';
  }
  if (segRes.code === 200 && Array.isArray(segRes.data)) {
    previewTranscriptLines.value = segRes.data.map((row: MediaTranscriptRecord) => ({
      key: `${row.fileId}-${row.seq}`,
      time: previewMs(row.startMs),
      text: row.content,
      startMs: row.startMs,
      seek: () => previewSeek(row.startMs),
    }));
  }
};
const pollPreviewTranscript = async (fileId: string) => {
  try {
    await applyPreviewTranscript(fileId);
    if (previewOcrStatus.value === 'processing' && previewTranscriptRounds < 60) {
      previewTranscriptRounds += 1;
      previewTranscriptTimer = setTimeout(() => void pollPreviewTranscript(fileId), 3000);
      return;
    }
  } catch {
    // 查询失败不打断预览
  }
  previewTranscriptLoading.value = false;
};
const loadPreviewTranscript = (fileId: string) => {
  clearPreviewTranscriptTimer();
  previewOcrStatus.value = '';
  previewOcrText.value = '';
  previewTranscriptLines.value = [];
  previewActiveLineIndex.value = -1;
  previewTranscriptRounds = 0;
  previewTranscriptLoading.value = true;
  void pollPreviewTranscript(fileId);
};
const handlePreviewRetry = async (force = false) => {
  if (!previewFileId.value) return;
  const res = await retryOcrApi(previewFileId.value, undefined, force);
  if (res.code === 200) {
    message.success('已提交识别，识别中…');
    void loadPreviewTranscript(previewFileId.value);
  } else {
    message.error(res.msg || '提交识别失败');
  }
};

const loadTextPreview = async (id: string, switching = false) => {
  if (switching) {
    textLoading.value = true;
  } else {
    previewLoading.value = true;
  }
  try {
    const res = await getFileTextApi(id, textCharset.value || undefined);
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
  if (!previewFileId.value) return;
  await loadTextPreview(previewFileId.value, true);
  if (previewKind.value === 'markdown') await renderMarkdown();
};

const handlePreview = async (record: FileInfoRecord) => {
  const office = isOfficeExt(record.ext);
  const cad = CAD_EXTS.includes(record.ext);
  const text = isTextExt(record.ext);
  if (!office && !cad && !text && !isImageExt(record.ext) && !SVG_EXTS.includes(record.ext)
    && !isVideoExt(record.ext) && !isAudioExt(record.ext) && record.ext !== 'pdf') {
    message.info('该类型不支持在线预览，请下载后查看');
    return;
  }
  previewName.value = record.originalName;
  previewExt.value = record.ext;
  previewFileId.value = record.id;
  previewVisible.value = true;
  previewLoading.value = true;
  //重置上一次预览的残留状态
  previewText.value = '';
  previewSrc.value = '';
  textCharset.value = '';
  detectedCharset.value = '';
  textTruncated.value = false;
  mdViewMode.value = 'render';
  mdHtml.value = '';
  if (text) {
    if (MD_EXTS.includes(record.ext)) {
      //Markdown：同样走服务端解码文本，取到后前端渲染（可切回源码查看）
      previewKind.value = 'markdown';
      await loadTextPreview(record.id);
      await renderMarkdown();
    } else {
      previewKind.value = 'text';
      await loadTextPreview(record.id);
    }
    return;
  }
  if (cad) {
    //CAD 图纸：前端浏览器直接解析渲染（DWG 走 LibreDWG WASM worker，DXF 内置解析器），
    //只需一个带有效期的预签名 URL；后端 LibreDWG 转链路保留作兜底
    previewKind.value = 'cad';
    try {
      const res = await getFileUrlApi(record.id, true);
      if (res.code === 200 && res.data) {
        previewSrc.value = res.data;
      } else {
        previewVisible.value = false;
        message.error(res.msg || '获取预览地址失败');
      }
    } catch {
      previewVisible.value = false;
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
  if (isVideoExt(record.ext) || isAudioExt(record.ext)) {
    //媒体文件：浏览器原生 video/audio 播放，只需一个带有效期的 inline 预签名地址
    previewKind.value = isVideoExt(record.ext) ? 'video' : 'audio';
    try {
      const res = await getFileUrlApi(record.id, true);
      if (res.code === 200 && res.data) {
        previewSrc.value = res.data;
        loadPreviewTranscript(record.id);
      } else {
        previewVisible.value = false;
        message.error(res.msg || '获取预览地址失败');
      }
    } catch {
      previewVisible.value = false;
    } finally {
      previewLoading.value = false;
    }
    return;
  }
  previewKind.value = isImageExt(record.ext) || SVG_EXTS.includes(record.ext) ? 'image' : 'frame';
  try {
    const res = await getFileUrlApi(record.id, true);
    if (res.code === 200 && res.data) {
      previewSrc.value = res.data;
      //OCR 可识别图片：预览页内嵌识别文字面板（与媒体一致）
      if (previewShowImageTranscript.value) loadPreviewTranscript(record.id);
    } else {
      previewVisible.value = false;
      message.error(res.msg || '获取预览地址失败');
    }
  } catch {
    previewVisible.value = false;
  } finally {
    previewLoading.value = false;
  }
};

//---------------------------- 下载 / 删除 ----------------------------
const handleDownload = async (record: FileInfoRecord) => {
  const res = await getFileUrlApi(record.id, false);
  if (res.code !== 200 || !res.data) {
    message.error(res.msg || '获取文件地址失败');
    return;
  }
  const link = document.createElement('a');
  link.style.display = 'none';
  link.href = res.data;
  link.setAttribute('download', record.originalName);
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
};

const handleDelete = async (id: string) => {
  const res = await deleteFileInfoApi(id);
  if (res.code === 200) {
    message.success('已移入回收站！');
    listRef.value?.loadData();
  } else {
    message.error(res.msg || '删除失败');
  }
};

//---------------------------- 共享 ----------------------------
const shareVisible = ref(false);
const shareCreating = ref(false);
const shareLoading = ref(false);
const currentFile = ref<FileInfoRecord | null>(null);
const shareList = ref<ShareRecord[]>([]);
const shareForm = reactive({ expireHours: 24, shareCode: '' });
const expireOptions = [
  { label: '1 小时', value: 1 },
  { label: '24 小时', value: 24 },
  { label: '3 天', value: 72 },
  { label: '7 天', value: 168 },
  { label: '30 天', value: 720 },
];

const shareColumns = [
  { title: '文件', dataIndex: 'fileName', ellipsis: true, width: 200 },
  { title: '大小', dataIndex: 'fileSize', width: 90, align: 'center' as const },
  { title: '提取码', dataIndex: 'hasCode', width: 90, align: 'center' as const },
  { title: '下载', dataIndex: 'visitCount', width: 80, align: 'center' as const },
  { title: '失效时间', dataIndex: 'expireTime', width: 160, align: 'center' as const },
  { title: '操作', dataIndex: 'operation', width: 140, align: 'center' as const },
];

const handleOpenShare = async (record: FileInfoRecord) => {
  currentFile.value = record;
  shareForm.expireHours = 24;
  shareForm.shareCode = '';
  shareVisible.value = true;
  await loadShares();
};

const loadShares = async () => {
  shareLoading.value = true;
  try {
    const res = await getMySharesApi();
    if (res.code === 200) {
      shareList.value = res.data || [];
    }
  } finally {
    shareLoading.value = false;
  }
};

const buildShareLink = (shareNo: string) => `${window.location.origin}/share/${shareNo}`;

const handleCreateShare = async () => {
  if (!currentFile.value) return;
  const code = shareForm.shareCode.trim();
  if (code && !/^[A-Za-z0-9]{4,8}$/.test(code)) {
    message.error('提取码须为 4~8 位字母或数字');
    return;
  }
  shareCreating.value = true;
  try {
    const res = await createShareApi(currentFile.value.id, shareForm.expireHours, code || undefined);
    if (res.code === 200 && res.data) {
      message.success('共享创建成功，链接已生成');
      await navigator.clipboard.writeText(buildShareLink(res.data.shareNo));
      message.info('链接已复制到剪贴板');
      await loadShares();
    } else {
      message.error(res.msg || '共享创建失败');
    }
  } finally {
    shareCreating.value = false;
  }
};

//局部别名：保持原有 import 列表可读

const handleCopyShareLink = async (record: ShareRecord) => {
  try {
    await navigator.clipboard.writeText(buildShareLink(record.shareNo));
    message.success('链接已复制到剪贴板');
  } catch {
    message.warning(`请手动复制：${buildShareLink(record.shareNo)}`);
  }
};

const handleRevokeShare = async (id: string) => {
  const res = await revokeShareApi(id);
  if (res.code === 200) {
    message.success('已撤销！');
    await loadShares();
  } else {
    message.error(res.msg || '撤销失败');
  }
};

onMounted(() => {
  //queryParams.folderId 默认 '0'（data.ts），与树默认选中"我的文件"根节点一致
  loadFolders();
  loadKbOptions();
  // 类型筛选下拉改走字典 file_type_options
  void initFileTypeOptions();
  // 拖偏到页面其它位置时阻止浏览器直接打开文件（不接收上传）
  window.addEventListener('dragover', preventWindowFileDrop);
  window.addEventListener('drop', preventWindowFileDrop);
});

onUnmounted(() => {
  window.removeEventListener('dragover', preventWindowFileDrop);
  window.removeEventListener('drop', preventWindowFileDrop);
  ocrPollTimers.forEach(timer => clearTimeout(timer));
  ocrPollTimers.clear();
});
</script>

<style scoped>
.my-file-page {
  display: flex;
  gap: 12px;
  align-items: stretch;
}

.folder-panel {
  width: 230px;
  flex-shrink: 0;
  align-self: flex-start;
  transition: width 0.2s;
}

/* 文件夹栏整体收起：只留一条窄栏，右侧文件列表占满 */
.folder-panel.folder-panel-collapsed {
  width: 44px;
}

.folder-panel-collapsed :deep(.ant-card-head) {
  padding: 0 6px;
}

.folder-panel-collapsed :deep(.ant-card-head-title) {
  display: none;
}

.folder-panel-collapsed :deep(.ant-card-extra) {
  margin-left: 0;
}

.folder-panel-collapsed :deep(.ant-card-body) {
  padding: 10px 0;
}

.folder-collapsed-label {
  writing-mode: vertical-rl;
  letter-spacing: 3px;
  text-align: center;
  color: var(--ant-color-text-tertiary, #8c8c8c);
  font-size: 12px;
  cursor: pointer;
}

.folder-panel-tools {
  display: inline-flex;
  align-items: center;
  gap: 12px;
}

.folder-tool {
  color: var(--ant-color-text-secondary, #595959);
  font-size: 14px;
}

.folder-tool:hover {
  color: var(--xc-primary);
}

.tree-drop-hint {
  margin-top: 8px;
  color: var(--ant-color-text-tertiary, #8c8c8c);
  font-size: 12px;
  line-height: 1.5;
}

.list-panel {
  position: relative;
  flex: 1;
  min-width: 0;
}

/* 常驻位置条 */
.folder-location {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 8px;
  padding: 8px 12px;
  border: 1px solid var(--ant-color-border, #f0f0f0);
  border-radius: 6px;
  background: var(--ant-color-bg-container, #fff);
  font-size: 13px;
}

.location-icon {
  color: var(--xc-primary);
}

.location-label {
  color: var(--ant-color-text-tertiary, #8c8c8c);
}

.location-sep {
  color: var(--ant-color-text-quaternary, #bfbfbf);
}

.location-name {
  color: var(--ant-color-text, #262626);
}

.location-current {
  font-weight: 600;
}

/* 上传识别选项行：默认开，图片/扫描 PDF 上传后自动识别文字 */
.upload-options {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 8px;
  font-size: 13px;
  color: var(--color-text-secondary, #595959);
}

.upload-options-label {
  color: var(--color-text-tertiary, #8c8c8c);
}

.ocr-na {
  color: var(--color-text-tertiary, #bfbfbf);
}

/* 更多下拉箭头：小号右置，与知识库列表/文档弹窗同款 */
.more-caret {
  margin-left: 2px;
  font-size: 11px;
  vertical-align: 1px;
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

/* 整行拖拽上传区：点击选文件 / 拖入上传，拖入时自身高亮（列表区域不再接收拖放） */
.upload-drop-wrapper {
  margin-bottom: 8px;
}

/* antd Upload 内部有两层 inline-block 的 span，只设 wrapper 不够，需逐层撑满整行 */
.upload-drop-wrapper :deep(.ant-upload-wrapper),
.upload-drop-wrapper :deep(.ant-upload),
.upload-drop-wrapper :deep(.ant-upload-select) {
  display: block;
  width: 100%;
}

.upload-drop-zone {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  box-sizing: border-box;
  width: 100%;
  min-height: 56px;
  padding: 12px 16px;
  /* 默认即展示 hover 配色：主题主色虚线 + 主色淡底 + 主色文字 */
  border: 1px dashed var(--xc-primary, var(--xc-primary));
  border-radius: 6px;
  background: var(--xc-primary-bg, #e6f4ff);
  color: var(--xc-primary, var(--xc-primary));
  font-size: 14px;
  cursor: pointer;
  transition: box-shadow 0.15s;
}

/* hover / 拖入时只做轻微加深，不改配色，跨亮暗主题都“略深一点” */
.upload-drop-zone:hover,
.upload-drop-zone.drop-zone-active {
  box-shadow: inset 0 0 0 9999px rgba(0, 0, 0, 0.05);
}

.drop-zone-icon {
  font-size: 18px;
}

.folder-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 2px 4px;
  margin: -2px -4px;
  border-radius: 4px;
  transition: background 0.15s;
}

/* 文件拖到树节点上时的投放高亮 */
.folder-title.tree-drop-active {
  background: var(--xc-primary-bg);
  outline: 1px dashed var(--xc-primary);
}

.folder-title.tree-drop-active .folder-name::after {
  content: '（放到这里）';
  color: var(--xc-primary);
  font-size: 12px;
}

.folder-icon {
  flex-shrink: 0;
  margin-right: 6px;
  color: #faad14;
}

.folder-name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.folder-ops {
  display: none;
  gap: 8px;
}

.folder-title:hover .folder-ops {
  display: inline-flex;
}

.danger-icon {
  color: #ff4d4f;
}

.upload-file-name {
  margin-bottom: 8px;
  color: #666;
  font-size: 13px;
  word-break: break-all;
}

.upload-hint {
  margin-top: 8px;
  color: #999;
  font-size: 12px;
  text-align: center;
}

/* 🔴 预览区颜色一律走 --xc-* / --ant-* 桥接变量（App.vue 按主题写入 :root），
   与共享组件 XCFilePreviewModal.vue 保持一致；此前硬编码浅色，暗色主题下残留大片白底。
   唯一豁免是 Markdown 代码高亮块的"纸面"底色（highlight.js 语法色固定为亮色配色）。 */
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

/* 媒体 + 识别文字面板（颜色走 --xc-* 主题变量） */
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
   内容高度，会把布局撑到超出预览区，把播放器裁出可视区）。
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
/* 代码块"纸面"豁免：highlight.js 用亮色语法配色（token 色固定），
   底色随主题变暗会让语法色糊进背景，故保留亮色纸面 + 深色文字，明暗主题都可读。 */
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
  font-weight: 600;
}
.preview-markdown :deep(img) {
  max-width: 100%;
}
.preview-markdown :deep(hr) {
  margin: 1.2em 0;
  border: none;
  border-top: 1px solid var(--xc-border);
}

.share-form {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 16px;
  margin-bottom: 12px;
}

.share-file {
  margin-bottom: 4px;
  color: #666;
  font-size: 13px;
}

.danger-link {
  color: #ff4d4f;
}
</style>

<style>
/*
 * 全屏预览：内容区必须跟着弹窗撑满视口。
 * 必须放在非 scoped 块：XCModal 把弹窗 teleport 到 body，scoped 的属性选择器命不中包裹层；
 * 且用 `.xc-full-modal.preview-modal` 双类限定，避免影响其它全屏 XCModal（表单类弹窗要保留 body 内边距）。
 */
.xc-full-modal.preview-modal .ant-modal-body {
  display: flex;
  flex-direction: column;
  padding: 0;
}

/* 非全屏时 .preview-body 固定 70vh，全屏时改为吃掉剩余高度（依次高于 scoped 里的 70vh） */
.xc-full-modal.preview-modal .preview-body {
  flex: 1;
  min-height: 0;
  height: auto;
}
</style>
