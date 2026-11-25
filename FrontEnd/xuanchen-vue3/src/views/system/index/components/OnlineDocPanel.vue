<template>
  <a-card :bordered="false" title="在线文档">
    <template #extra>
      <a-button type="link" size="small" @click="goList">
        查看全部
        <ArrowRightOutlined />
      </a-button>
    </template>
    <a-spin :spinning="loading">
      <a-empty v-if="!docs.length" description="暂无在线文档，去新建一个吧" :image-style="{ height: '48px' }" />
      <div v-else class="doc-list">
        <div v-for="doc in docs" :key="doc.id" class="doc-item" @click="openDoc(doc)">
          <FileWordOutlined v-if="doc.ext === 'docx'" class="doc-icon doc-icon-word" />
          <FileExcelOutlined v-else-if="doc.ext === 'xlsx'" class="doc-icon doc-icon-excel" />
          <FilePptOutlined v-else class="doc-icon doc-icon-ppt" />
          <div class="doc-main">
            <a class="doc-name" :title="doc.originalName" @click.stop="openDoc(doc)">{{ doc.originalName }}</a>
            <div class="doc-meta">{{ doc.updateTime || doc.createTime || '' }}</div>
          </div>
          <a-tag v-if="doc.role === 'collaborator'" class="xc-tag-member">
            {{ doc.permission === 2 ? '协作·只读' : '协作·可编辑' }}
          </a-tag>
        </div>
      </div>
    </a-spin>

    <!-- 点名称就地全屏打开协同文档，不跳列表页；与文档中心列表页用同一个编辑器 -->
    <DashboardContentModal ref="contentRef">
      <OfficeEditor v-if="activeDoc" :key="activeDoc.id" :file-id="activeDoc.id" embedded />
    </DashboardContentModal>
  </a-card>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { getAction } from '@/utils/httpAction';
import { DocApiUrl } from '@/views/online/doc/doc.api';
import type { OnlineFileInfo } from '@/views/online/doc/doc.types';
import type { PageResult } from '@/types/api';
import OfficeEditor from '@/views/filemanage/OfficeEditor.vue';
import DashboardContentModal from './DashboardContentModal.vue';
import { useMenuGate } from '../menuGate';

const { hasMenuPath } = useMenuGate();
const router = useRouter();

const loading = ref(false);
const docs = ref<OnlineFileInfo[]>([]);
const contentRef = ref();
const activeDoc = ref<OnlineFileInfo | null>(null);

const visible = computed(() => hasMenuPath('/onlinedoc'));

const loadDocs = async () => {
  loading.value = true;
  try {
    const res = await getAction<PageResult<OnlineFileInfo>>(DocApiUrl.INDEX_LIST, { pageNo: 1, pageSize: 5 });
    if (res.code === 200) {
      docs.value = res.data?.records ?? [];
    }
  } finally {
    loading.value = false;
  }
};

/** 点名称：全屏弹窗里嵌入协同编辑器，不跳列表页 */
const openDoc = (doc: OnlineFileInfo) => {
  activeDoc.value = doc;
  contentRef.value?.open(doc.originalName || '在线文档');
};

const goList = () => {
  router.push('/onlinedoc/doc');
};

onMounted(() => {
  if (visible.value) {
    loadDocs();
  }
});
</script>

<style lang="scss" scoped>
.doc-list {
  display: flex;
  flex-direction: column;
}

.doc-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 7px 0;
  border-bottom: 1px solid var(--xc-border);
  cursor: pointer;

  &:hover .doc-name {
    color: var(--xc-primary);
  }

  &:last-child {
    border-bottom: none;
  }
}

.doc-icon {
  flex-shrink: 0;
  font-size: 16px;

  &.doc-icon-word {
    color: #2f54eb;
  }

  &.doc-icon-excel {
    color: #237804;
  }

  &.doc-icon-ppt {
    color: #d4380d;
  }
}

.doc-main {
  flex: 1;
  min-width: 0;
}

.doc-name {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
  color: inherit;
  transition: color 0.2s;
}

.doc-meta {
  margin-top: 2px;
  color: var(--xc-text-sub);
  font-size: 12px;
}
</style>
