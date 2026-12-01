<template>
  <XCListPage ref="listRef" :url="url" :columns="doneColumns" :query-form-items="queryFormItems"
    :query-params="queryParams" :selection="false" card-class="bpm-task-page" @search="handleSearch">
    <template #bodyCell="{ column, record }">
      <template v-if="column.dataIndex === 'result'">
        <a-tag :color="Number(record.result) === 1 ? 'green' : 'red'">
          {{ Number(record.result) === 1 ? '同意' : '驳回' }}
        </a-tag>
      </template>
      <template v-else-if="column.dataIndex === 'opinion'">
        <span :title="record.opinion">{{ record.opinion || '-' }}</span>
      </template>
      <template v-else-if="column.dataIndex === 'handleTime'">
        {{ record.handleTime || '-' }}
      </template>
    </template>

    <template #operation="{ record }">
      <a @click="handleView(record as BpmTaskRecord)">
        <EyeOutlined /> 查看
      </a>
    </template>

    <template #modals>
      <BpmApprovalModal v-if="activeInstanceId" :key="activeInstanceId" ref="approvalRef" mode="view" />
    </template>
  </XCListPage>
</template>

<script setup lang="ts">
import { nextTick, reactive, ref } from 'vue';
import { EyeOutlined } from '@ant-design/icons-vue';

import XCListPage from '@/components/xuanchen/XCListPage.vue';
import BpmApprovalModal from '@/components/xuanchen/businessprocess/BpmApprovalModal.vue';
import { BpmApiUrl } from '../businessprocess.api';
import type { BpmTaskRecord } from '../businessprocess.types';

const listRef = ref();
const url = { list: BpmApiUrl.TASK_DONE };

/** 查询区：标签 + 输入框 + 查询/重置，样式与角色管理等标准列表页一致 */
const queryParams = reactive({
  pageNo: 1,
  pageSize: 10,
  nodeName: '',
  businessSummary: '',
});
const queryFormItems = [
  { name: 'nodeName', label: '节点名称', type: 'input' as const, placeholder: '请输入节点名称' },
  { name: 'businessSummary', label: '申请摘要', type: 'input' as const, placeholder: '请输入申请摘要' },
];
/** XCListPage 的查询事件在重新请求前触发，先把页码归 1 */
const handleSearch = () => {
  queryParams.pageNo = 1;
};

const activeInstanceId = ref('');
const approvalRef = ref();

const doneColumns = [
  { title: '#', key: 'rowIndex', width: 60, customRender: ({ index }: { index: number }) => index + 1 },
  { title: '申请摘要', dataIndex: 'businessSummary', align: 'left', ellipsis: true },
  { title: '审批节点', dataIndex: 'nodeName', align: 'left', width: 140 },
  { title: '结果', dataIndex: 'result', align: 'center', width: 90 },
  { title: '意见', dataIndex: 'opinion', align: 'left', ellipsis: true },
  { title: '处理时间', dataIndex: 'handleTime', align: 'center', width: 170 },
  { title: '操作', dataIndex: 'operation', align: 'center', width: 100 },
];

const handleView = async (record: BpmTaskRecord) => {
  activeInstanceId.value = record.instanceId;
  await nextTick();
  approvalRef.value?.open({ id: record.instanceId } as any, record.instanceId);
};
</script>
