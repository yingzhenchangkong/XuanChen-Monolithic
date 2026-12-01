<template>
  <XCListPage ref="listRef" :url="url" :columns="mineColumns" :query-form-items="queryFormItems"
    :query-params="queryParams" :selection="false" card-class="bpm-task-page" @search="handleSearch">
    <template #bodyCell="{ column, record }">
      <template v-if="column.dataIndex === 'status'">
        <a-tag :color="instanceStatusColor(record.status)">
          {{ instanceStatusText(record.status) }}
        </a-tag>
      </template>
      <template v-else-if="column.dataIndex === 'finishTime'">
        {{ record.finishTime || '-' }}
      </template>
    </template>

    <template #operation="{ record }">
      <a @click="handleView(record as BpmInstanceRecord)">
        <EyeOutlined /> 详情
      </a>
      <template v-if="Number(record.status) === 1">
        <a-divider type="vertical" />
        <a-popconfirm title="确定催办吗？将向当前审批人发送提醒。" placement="left"
          @confirm="() => handleUrge(record as BpmInstanceRecord)">
          <a>
            <NotificationOutlined /> 催办
          </a>
        </a-popconfirm>
        <a-divider type="vertical" />
        <a-popconfirm title="确定撤回该申请吗？仅当前节点无人处理时可撤回。"
          @confirm="() => handleRevoke(record as BpmInstanceRecord)">
          <a>
            <RollbackOutlined /> 撤回
          </a>
        </a-popconfirm>
      </template>
    </template>

    <template #modals>
      <BpmApprovalModal v-if="activeInstanceId" :key="activeInstanceId" ref="approvalRef" mode="view" />
    </template>
  </XCListPage>
</template>

<script setup lang="ts">
import { nextTick, reactive, ref } from 'vue';
import { message } from 'ant-design-vue';
import { EyeOutlined, NotificationOutlined, RollbackOutlined } from '@ant-design/icons-vue';

import XCListPage from '@/components/xuanchen/XCListPage.vue';
import BpmApprovalModal from '@/components/xuanchen/businessprocess/BpmApprovalModal.vue';
import { BpmApiUrl, revokeInstanceApi, urgeInstanceApi } from '../businessprocess.api';
import { instanceStatusColor, instanceStatusOptions, instanceStatusText } from '../businessprocess.data';
import type { BpmInstanceRecord } from '../businessprocess.types';

const listRef = ref();
const url = { list: BpmApiUrl.INSTANCE_MINE };

/** 查询区：标签 + 输入框/下拉 + 查询/重置，样式与角色管理等标准列表页一致 */
const queryParams = reactive({
  pageNo: 1,
  pageSize: 10,
  definitionName: '',
  businessSummary: '',
  status: undefined as number | undefined,
});
const queryFormItems = [
  { name: 'definitionName', label: '流程名称', type: 'input' as const, placeholder: '请输入流程名称' },
  { name: 'businessSummary', label: '申请摘要', type: 'input' as const, placeholder: '请输入申请摘要' },
  {
    name: 'status',
    label: '状态',
    type: 'select' as const,
    placeholder: '请选择状态',
    options: instanceStatusOptions,
    width: '150px',
  },
];
/** XCListPage 的查询事件在重新请求前触发，先把页码归 1 */
const handleSearch = () => {
  queryParams.pageNo = 1;
};

const activeInstanceId = ref('');
const approvalRef = ref();

const mineColumns = [
  { title: '#', key: 'rowIndex', width: 60, customRender: ({ index }: { index: number }) => index + 1 },
  { title: '申请摘要', dataIndex: 'businessSummary', align: 'left', ellipsis: true },
  { title: '流程名称', dataIndex: 'definitionName', align: 'left', width: 160 },
  { title: '状态', dataIndex: 'status', align: 'center', width: 100 },
  { title: '发起时间', dataIndex: 'createTime', align: 'center', width: 170 },
  { title: '办结时间', dataIndex: 'finishTime', align: 'center', width: 170 },
  { title: '操作', dataIndex: 'operation', align: 'center', width: 200 },
];

const handleView = async (record: BpmInstanceRecord) => {
  activeInstanceId.value = record.id;
  await nextTick();
  approvalRef.value?.open(record, record.id);
};

const handleRevoke = async (record: BpmInstanceRecord) => {
  const res = await revokeInstanceApi(record.id);
  if (res.code === 200) {
    message.success('撤回成功！');
    listRef.value?.loadData();
  } else {
    message.error(res.msg || '撤回失败');
  }
};

const handleUrge = async (record: BpmInstanceRecord) => {
  const res = await urgeInstanceApi(record.id);
  if (res.code === 200) {
    message.success(res.msg || '已催办！');
  } else {
    message.error(res.msg || '催办失败');
  }
};
</script>
