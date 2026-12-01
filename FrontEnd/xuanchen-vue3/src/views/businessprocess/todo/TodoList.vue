<template>
  <XCListPage ref="listRef" :url="url" :columns="todoColumns" :query-form-items="queryFormItems"
    :query-params="queryParams" :selection="false" card-class="bpm-task-page" @search="handleSearch">
    <!-- 委托设置放在操作按钮行，靠右显示 -->
    <template #toolbar>
      <a-button style="float: right;" @click="delegateRef?.open()">
        <UserSwitchOutlined /> 委托设置
      </a-button>
    </template>

    <template #bodyCell="{ column, record }">
      <template v-if="column.dataIndex === 'nodeName'">
        {{ (record as BpmTaskRecord).nodeName || '-' }}
      </template>
    </template>

    <template #operation="{ record }">
      <a @click="handleApprove(record as BpmTaskRecord)">
        <AuditOutlined /> 审批
      </a>
    </template>

    <template #modals>
      <BpmApprovalModal v-if="activeTask" :key="activeTask.id" ref="approvalRef" mode="approve"
        :task-id="activeTask.id" :task-node-name="activeTask.nodeName" @handled="handleHandled" />
      <BpmDelegateModal ref="delegateRef" />
    </template>
  </XCListPage>
</template>

<script setup lang="ts">
import { nextTick, reactive, ref } from 'vue';
import { AuditOutlined, UserSwitchOutlined } from '@ant-design/icons-vue';

import XCListPage from '@/components/xuanchen/XCListPage.vue';
import BpmApprovalModal from '@/components/xuanchen/businessprocess/BpmApprovalModal.vue';
import BpmDelegateModal from '@/components/xuanchen/businessprocess/BpmDelegateModal.vue';
import { BpmApiUrl } from '../businessprocess.api';
import type { BpmTaskRecord } from '../businessprocess.types';

const listRef = ref();
const url = { list: BpmApiUrl.TASK_TODO };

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

const activeTask = ref<BpmTaskRecord | null>(null);
const approvalRef = ref();
const delegateRef = ref();

const todoColumns = [
  { title: '#', key: 'rowIndex', width: 60, customRender: ({ index }: { index: number }) => index + 1 },
  { title: '申请摘要', dataIndex: 'businessSummary', align: 'left', ellipsis: true },
  { title: '当前节点', dataIndex: 'nodeName', align: 'left', width: 160 },
  { title: '到达时间', dataIndex: 'createTime', align: 'center', width: 170 },
  { title: '操作', dataIndex: 'operation', align: 'center', width: 100 },
];

const handleApprove = async (record: BpmTaskRecord) => {
  activeTask.value = record;
  await nextTick();
  approvalRef.value?.open({ id: record.instanceId } as any, record.instanceId);
};

/** 审批完成后只刷新本页列表，不改查询条件 */
const handleHandled = () => {
  listRef.value?.loadData();
};
</script>
