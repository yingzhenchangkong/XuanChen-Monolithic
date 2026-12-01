<template>
  <a-card>
    <!-- 查询区：与报表列表一致的 XCQueryForm 样式（名称/编码/状态） -->
    <XCQueryForm :modelValue="queryParams" :formItems="queryFormItems" @search="loadData" @reset="loadData" />

    <!-- 按钮区：独立一行蓝色「新增」按钮，与报表列表一致 -->
    <div class="btn-style">
      <a-button type="primary" @click="handleAdd">
        <template #icon>
          <PlusOutlined />
        </template>新增
      </a-button>
    </div>

    <a-spin :spinning="loading">
      <a-empty v-if="!records.length && !loading" description="还没有大屏，点击「新增」开始" style="margin: 60px 0" />
      <div class="bs-gallery">
        <div v-for="record in records" :key="record.id" class="bs-card">
          <div class="bs-card-cover" @click="handleDesign(record)">
            <img v-if="record.thumbnail" :src="getImageView(String(record.thumbnail)) || ''" alt="" />
            <div v-else class="bs-card-cover-empty">
              <FundProjectionScreenOutlined />
              <span>点击进入设计</span>
            </div>
            <a-tag class="bs-card-status" :color="screenStatusColor(record.status as number)">
              {{ screenStatusText(record.status as number) }}
            </a-tag>
            <a-tag class="bs-card-type" :color="screenTypeColor(record.screenType as number)">
              {{ screenTypeText(record.screenType as number) }}
            </a-tag>
            <a-tag v-if="Number(record.isHome) === 1" class="bs-card-home" color="geekblue">
              <HomeOutlined /> 首页
            </a-tag>
          </div>
          <div class="bs-card-info">
            <div class="bs-card-name" :title="String(record.screenName ?? '')">{{ record.screenName }}</div>
            <div class="bs-card-code">{{ record.screenCode }}</div>
            <div class="bs-card-meta">
              <span class="bs-card-publish" :class="{ 'is-empty': !record.publishTime }">
                <ClockCircleOutlined /> {{ record.publishTime ? `发布：${record.publishTime}` : '尚未发布' }}
              </span>
              <a-tooltip placement="top" :overlay-style="{ maxWidth: '320px', whiteSpace: 'pre-wrap', wordBreak: 'break-word' }">
                <template #title>{{ record.remark || '暂无备注' }}</template>
                <span class="bs-card-remark" :class="{ 'is-empty': !record.remark }">
                  <MessageOutlined />
                </span>
              </a-tooltip>
            </div>
            <div class="bs-card-actions">
              <!-- 第一行：设计 / 预览 / 发布或停用 / 编辑 -->
              <div class="bs-card-actions-row">
                <a @click="handleDesign(record)">
                  <HighlightOutlined /> 设计
                </a>
                <a-divider type="vertical" />
                <a v-if="record.status === 1" @click="handlePreview(record)">
                  <EyeOutlined /> 预览
                </a>
                <span v-else class="op-disabled">
                  <EyeOutlined /> 预览
                </span>
                <a-divider type="vertical" />
                <a-popconfirm v-if="record.status === 1" title="确定停用该大屏吗？" placement="top"
                  @confirm="() => handleUnpublish(record.id)">
                  <a>
                    <PauseCircleOutlined /> 停用
                  </a>
                </a-popconfirm>
                <a-popconfirm v-else title="确定发布该大屏吗？" placement="top"
                  @confirm="() => handlePublish(record.id)">
                  <a>
                    <SendOutlined /> 发布
                  </a>
                </a-popconfirm>
                <a-divider type="vertical" />
                <a @click="handleEdit(record)">
                  <EditOutlined /> 编辑
                </a>
              </div>
              <!-- 第二行：复制 / 删除 / 设为首页或取消首页 -->
              <div class="bs-card-actions-row">
                <a @click="handleCopy(record)">
                  <CopyOutlined /> 复制
                </a>
                <a-divider type="vertical" />
                <a-popconfirm title="删除大屏会同时删除其数据集，确定删除吗？" placement="top"
                  @confirm="() => handleDelete(record.id)">
                  <a class="op-danger">
                    <DeleteOutlined /> 删除
                  </a>
                </a-popconfirm>
                <a-divider type="vertical" />
                <a-popconfirm
                  v-if="record.status === 1 && Number(record.isHome) !== 1"
                  title="设为大屏首页？顶栏入口将跳转该屏，替换当前首页。"
                  placement="top"
                  @confirm="() => handleSetHome(record.id)"
                >
                  <a>
                    <HomeOutlined /> 设为首页
                  </a>
                </a-popconfirm>
                <a-popconfirm
                  v-else-if="Number(record.isHome) === 1"
                  title="确定取消大屏首页吗？取消后顶栏入口将回退到数据大屏列表。"
                  placement="top"
                  @confirm="handleCancelHome"
                >
                  <a>
                    <HomeOutlined /> 取消首页
                  </a>
                </a-popconfirm>
                <span v-else class="op-disabled">
                  <HomeOutlined /> 设为首页
                </span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </a-spin>

    <Operation :operation-title="operationTitle" ref="operationRef" @childOK="loadData" />
  </a-card>
</template>

<script setup lang="ts">
import { h, onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { Modal, message } from 'ant-design-vue';

import XCQueryForm from '@/components/xuanchen/XCQueryForm.vue';
import Operation from './modal/Operation.vue';
import {
  VisualizationApiUrl, cancelScreenHomeApi, copyScreenApi, deleteScreenApi,
  publishScreenApi, setScreenHomeApi, unpublishScreenApi,
} from './visualization.api';
import {
  screenStatusColor, screenStatusText, screenStatusOptions,
  screenTypeColor, screenTypeText,
} from './visualization.data';
import { getAction } from '@/utils/httpAction';
import { getImageView } from '@/utils/ImageUtil';
import type { VisualizationRecord } from './visualization.types';
import type { PageResult } from '@/types/api';

const router = useRouter();
const records = ref<VisualizationRecord[]>([]);
const loading = ref(false);
const operationTitle = ref('');
const operationRef = ref<{ add: () => void; edit: (record: VisualizationRecord) => void } | null>(null);

/** 查询参数（与报表列表一致：名称/编码/状态；select 字段初值 undefined） */
const queryParams = reactive<Record<string, unknown>>({
  screenName: '',
  screenCode: '',
  status: undefined as number | undefined,
});
/** 查询条件：名称、编码、状态 */
const queryFormItems = [
  { name: 'screenName', label: '大屏名称', type: 'input' as const, placeholder: '请输入大屏名称' },
  { name: 'screenCode', label: '大屏编码', type: 'input' as const, placeholder: '请输入大屏编码' },
  { name: 'status', label: '状态', type: 'select' as const, placeholder: '请选择状态', options: screenStatusOptions },
];

const loadData = async () => {
  loading.value = true;
  try {
    const res = await getAction<PageResult<VisualizationRecord>>(VisualizationApiUrl.INDEX_LIST, {
      pageNo: 1,
      pageSize: 100,
      screenName: queryParams.screenName || undefined,
      screenCode: queryParams.screenCode || undefined,
      status: queryParams.status ?? undefined,
    });
    if (res.code === 200 && res.data) {
      records.value = res.data.records ?? [];
    } else {
      message.error(res.msg || '大屏列表加载失败！');
    }
  } catch {
    // HTTP 层错误已由拦截器统一提示
  } finally {
    loading.value = false;
  }
};

const handleAdd = () => {
  operationTitle.value = '新建设计';
  operationRef.value?.add();
};

const handleEdit = (record: VisualizationRecord) => {
  operationTitle.value = '编辑大屏';
  operationRef.value?.edit(record);
};

const handleDesign = (record: VisualizationRecord) => {
  const id = String(record.id ?? '');
  if (!id) return;
  router.push({ name: 'visualizationDesigner', params: { id } });
};

const handlePreview = (record: VisualizationRecord) => {
  const code = String(record.screenCode ?? '');
  if (!code) return;
  const href = router.resolve({ name: 'visualizationViewer', params: { code } }).href;
  window.open(href, '_blank');
};

/** 发布：状态置为已发布，展示页即可访问 */
const handlePublish = async (id?: string) => {
  if (!id) return;
  const res = await publishScreenApi(id);
  if (res.code === 200) {
    message.success('发布成功！');
    loadData();
  } else {
    message.error(res.msg || '发布失败');
  }
};

/** 停用：状态置为停用，展示页不可访问 */
const handleUnpublish = async (id?: string) => {
  if (!id) return;
  const res = await unpublishScreenApi(id);
  if (res.code === 200) {
    message.success('停用成功！');
    loadData();
  } else {
    message.error(res.msg || '停用失败');
  }
};

/** 设为大屏首页（全局唯一，后端事务内顶替旧首页） */
const handleSetHome = async (id?: string) => {
  if (!id) return;
  const res = await setScreenHomeApi(id);
  if (res.code === 200) {
    message.success('已设为大屏首页！');
    loadData();
  } else {
    message.error(res.msg || '设置失败');
  }
};

/** 复制：弹窗填写新编码/名称，复制画布配置与数据集 */
const handleCopy = (record: VisualizationRecord) => {
  let code = `${String(record.screenCode ?? '')}_copy`;
  let name = `${String(record.screenName ?? '')}-副本`;
  Modal.confirm({
    title: '复制大屏',
    content: () =>
      h('div', null, [
        h('p', { style: 'margin:4px 0' }, '将复制该大屏的画布配置与数据集，请填写新大屏的编码与名称：'),
        h('input', {
          value: code,
          style: 'width:100%;margin-bottom:8px;padding:4px 8px;border:1px solid #d9d9d9;border-radius:4px',
          onInput: (e: Event) => (code = (e.target as HTMLInputElement).value),
        }),
        h('input', {
          value: name,
          style: 'width:100%;padding:4px 8px;border:1px solid #d9d9d9;border-radius:4px',
          onInput: (e: Event) => (name = (e.target as HTMLInputElement).value),
        }),
      ]),
    onOk: async () => {
      if (!code.trim() || !name.trim()) {
        message.warning('新大屏编码/名称不能为空！');
        return Promise.reject();
      }
      const res = await copyScreenApi(String(record.id), code.trim(), name.trim());
      if (res.code === 200) {
        message.success('复制成功！');
        loadData();
      } else {
        message.error(res.msg || '复制失败');
        return Promise.reject();
      }
    },
  });
};

/** 删除：连带数据集一并删除（与原列表页删除接口一致） */
const handleDelete = async (id?: string) => {
  if (!id) return;
  try {
    const res = await deleteScreenApi(id);
    if (res.code === 200) {
      message.success(res.msg || '删除成功！');
      loadData();
    } else {
      message.warning(res.msg || '删除失败');
    }
  } catch {
    message.error('删除失败！');
  }
};

/** 取消大屏首页（清除全局标记，顶栏入口回退数据大屏列表） */
const handleCancelHome = async () => {
  const res = await cancelScreenHomeApi();
  if (res.code === 200) {
    message.success('已取消大屏首页！');
    loadData();
  } else {
    message.error(res.msg || '取消失败');
  }
};

onMounted(loadData);
</script>

<style scoped>
.bs-gallery {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 16px;
}

.bs-card {
  border: 1px solid var(--xc-border);
  border-radius: 6px;
  overflow: hidden;
  transition: box-shadow 0.2s;
}

.bs-card:hover {
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
}

.bs-card-cover {
  position: relative;
  height: 158px;
  background:
    radial-gradient(circle at 30% 20%, rgba(64, 169, 255, 0.25), transparent 60%),
    #0b1020;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
}

.bs-card-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.bs-card-cover-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  color: rgba(207, 227, 255, 0.6);
  font-size: 13px;
}

.bs-card-cover-empty :deep(.anticon) {
  font-size: 34px;
}

.bs-card-status {
  position: absolute;
  right: 6px;
  top: 6px;
}

.bs-card-type {
  position: absolute;
  right: 6px;
  top: 32px;
}

.bs-card-home {
  position: absolute;
  left: 6px;
  top: 6px;
}

.bs-card-info {
  padding: 10px 12px;
}

.bs-card-name {
  font-size: 14px;
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.bs-card-code {
  margin-top: 2px;
  font-size: 12px;
  color: var(--xc-text-sub);
}

.bs-card-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-top: 6px;
  font-size: 12px;
  color: var(--xc-text-sub);
}

.bs-card-publish {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.bs-card-publish.is-empty {
  color: var(--xc-text-muted);
}

.bs-card-remark {
  flex: 0 0 auto;
  font-size: 14px;
  line-height: 1;
  color: var(--xc-primary);
  cursor: default;
}

.bs-card-remark.is-empty {
  color: var(--xc-text-muted);
}

.bs-card-actions {
  margin-top: 8px;
  font-size: 13px;
}

/* 每项独立成行，整行不折行：避免「复制」等两字操作被挤成上下两个字 */
.bs-card-actions-row {
  display: flex;
  align-items: center;
  flex-wrap: nowrap;
  min-height: 24px;
  white-space: nowrap;
}

.bs-card-actions-row > * {
  flex: 0 0 auto;
}

.bs-card-actions-row :deep(.ant-divider-vertical) {
  margin: 0 6px;
}

.op-danger {
  color: #ff4d4f;
}

.op-danger:hover {
  color: #ff7875;
}

.op-disabled {
  opacity: 0.45;
  cursor: not-allowed;
}
</style>
