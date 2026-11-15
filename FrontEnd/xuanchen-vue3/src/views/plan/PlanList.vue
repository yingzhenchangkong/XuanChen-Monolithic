<template>
  <XCListPage :url="url" :columns="columnsIndex" :query-form-items="queryFormItems" :query-params="queryParams"
    :buttons="{ add: true, export: true, deleteBatch: true }" export-title="甘特图">
    <template #operation="{ record, handleEdit, handleDelete }">
      <a @click="openGantt(record)">编辑甘特图</a>
      <a-divider type="vertical"></a-divider>
      <a @click="handleEdit(record)">编辑</a>
      <a-divider type="vertical"></a-divider>
      <a-popconfirm title="确定删除该项目及其全部任务吗？" placement="left"
        @confirm="() => handleDelete(record.id)">
        <a>删除</a>
      </a-popconfirm>
    </template>

    <template #bodyCell="{ column, record }">
      <template v-if="column.dataIndex === 'status'">
        <a-tag :color="statusColor(record.status)">{{ statusText(record.status) }}</a-tag>
      </template>
    </template>

    <template #modals="{ operationTitle, setOperationRef, loadData }">
      <Operation :operation-title="operationTitle" :ref="setOperationRef" @childOK="loadData" />
    </template>
  </XCListPage>
</template>

<script setup lang="ts">
import { reactive } from 'vue';
import { useRouter } from 'vue-router';
import XCListPage from '@/components/xuanchen/XCListPage.vue';
import Operation from './modal/Operation.vue';
import { queryParams, queryFormItems, columnsIndex } from './plan.data';
import { PlanApiUrl } from './plan.api';

const router = useRouter();

const url = reactive({
  list: PlanApiUrl.INDEX_LIST,
  delete: PlanApiUrl.INDEX_DELETE,
  deleteBatch: PlanApiUrl.INDEX_DELETE_BATCH,
  exportExcel: PlanApiUrl.INDEX_EXPORT_EXCEL,
});

/** 进入在线文档下的全屏甘特图编辑器（/plan 目录菜单已于 2026-11-15 下线） */
const openGantt = (record: Record<string, unknown>) => {
  router.push(`/onlinedoc/gantt/edit/${String(record.id ?? '')}`);
};

const statusText = (status: unknown) =>
  status === 2 ? '已完成' : status === 3 ? '已归档' : '进行中';
const statusColor = (status: unknown) =>
  status === 2 ? 'green' : status === 3 ? 'default' : 'blue';
</script>
