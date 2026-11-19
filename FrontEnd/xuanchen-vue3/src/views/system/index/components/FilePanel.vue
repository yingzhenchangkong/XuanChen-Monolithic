<template>
  <a-card :bordered="false" title="文件中心">
    <template #extra>
      <a-button type="link" size="small" @click="goFiles">
        查看全部
        <ArrowRightOutlined />
      </a-button>
    </template>
    <a-spin :spinning="loading">
      <!-- 配额用量 -->
      <div v-if="quota" class="quota-row">
        <span class="quota-label">存储用量</span>
        <a-progress
          class="quota-bar"
          :percent="quotaPercent"
          :size="[undefined, 6]"
          :status="quotaPercent >= 90 ? 'exception' : 'normal'"
          :show-info="false"
        />
        <span class="quota-text">
          {{ formatFileSize(quota?.usedBytes) }} / {{ formatFileSize(quota?.quotaBytes) }}
        </span>
      </div>
      <a-empty v-if="!files.length" description="暂无文件" :image-style="{ height: '48px' }" />
      <div v-else class="file-list">
        <div v-for="file in files" :key="file.id" class="file-item" @click="openFile(file)">
          <FileOutlined class="file-icon" />
          <div class="file-main">
            <a class="file-name" :title="file.originalName" @click.stop="openFile(file)">{{ file.originalName }}</a>
            <div class="file-meta">{{ formatFileSize(file.fileSize) }} · {{ file.updateTime || file.createTime }}</div>
          </div>
        </div>
      </div>
    </a-spin>

    <!-- 点名称就地全屏预览文件内容，不跳列表页 -->
    <DashboardContentModal ref="contentRef">
      <DashboardFilePreview v-if="activeFile" :key="activeFile.id" :file="activeFile" />
    </DashboardContentModal>
  </a-card>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { getMyFilePageApi, getQuotaMyApi } from '@/views/filemanage/filemanage.api';
import { formatFileSize } from '@/views/filemanage/filemanage.data';
import type { FileInfoRecord } from '@/views/filemanage/filemanage.types';
import DashboardContentModal from './DashboardContentModal.vue';
import DashboardFilePreview from './DashboardFilePreview.vue';
import { useMenuGate } from '../menuGate';

const { hasMenuPath } = useMenuGate();
const router = useRouter();

const loading = ref(false);
const files = ref<FileInfoRecord[]>([]);
const quota = ref<{ usedBytes: number; quotaBytes: number } | null>(null);
const contentRef = ref();
const activeFile = ref<FileInfoRecord | null>(null);

const visible = computed(() => hasMenuPath('/filecenter'));

const quotaPercent = computed(() => {
  if (!quota.value || !quota.value.quotaBytes) return 0;
  return Math.min(100, Math.round((quota.value.usedBytes / quota.value.quotaBytes) * 100));
});

const loadFiles = async () => {
  loading.value = true;
  try {
    const [fileRes, quotaRes] = await Promise.all([
      getMyFilePageApi({ pageNo: 1, pageSize: 5 }),
      getQuotaMyApi(),
    ]);
    if (fileRes.code === 200) {
      files.value = fileRes.data?.records ?? [];
    }
    if (quotaRes.code === 200 && quotaRes.data) {
      quota.value = quotaRes.data;
    }
  } finally {
    loading.value = false;
  }
};

/** 点名称：全屏弹窗里直接预览文件，不跳列表页 */
const openFile = (file: FileInfoRecord) => {
  activeFile.value = file;
  contentRef.value?.open(file.originalName || '文件预览');
};

const goFiles = () => {
  router.push('/filecenter/my');
};

onMounted(() => {
  if (visible.value) {
    loadFiles();
  }
});
</script>

<style lang="scss" scoped>
.quota-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}

/* 进度条占剩余空间，用亮文字固定在行尾完整显示（不省略） */
.quota-bar {
  flex: 1;
  min-width: 0;
  margin: 0;
}

.quota-text {
  flex-shrink: 0;
  color: var(--xc-text-sub);
  font-size: 12px;
  white-space: nowrap;
}

.quota-label {
  flex-shrink: 0;
  color: var(--xc-text-sub);
  font-size: 12px;
}

.file-list {
  display: flex;
  flex-direction: column;
}

.file-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 7px 0;
  border-bottom: 1px solid var(--xc-border);
  cursor: pointer;

  &:hover .file-name {
    color: var(--xc-primary);
  }

  &:last-child {
    border-bottom: none;
  }
}

.file-icon {
  flex-shrink: 0;
  font-size: 16px;
  color: var(--xc-primary);
}

.file-main {
  flex: 1;
  min-width: 0;
}

.file-name {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
  color: inherit;
  transition: color 0.2s;
}

.file-meta {
  margin-top: 2px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--xc-text-sub);
  font-size: 12px;
}
</style>
