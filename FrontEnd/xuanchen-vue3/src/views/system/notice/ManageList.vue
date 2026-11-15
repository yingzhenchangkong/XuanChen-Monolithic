<template>
  <a-card>
    <!-- 查询区域：XCQueryForm 就地修改传入对象，不派发 update:modelValue，用 :modelValue 绑定 -->
    <XCQueryForm :modelValue="queryParamsManage" :formItems="queryFormItemsManage" @search="handleSearch"
      @reset="handleReset" />
    <!--表格区域-->
    <a-table :dataSource="dataSource" :columns="columnsManage" :pagination="ipagination" :loading="loading"
      :row-selection="{ selectedRowKeys: state.selectedRowKeys, onChange: onSelectChange, type: 'radio' }" bordered
      rowKey="id" size="small" @change="handleTableChange">
      <template #bodyCell="{ column, record }">
        <template v-if="column.dataIndex === 'statusName'">
          <a-tag :color="statusColor(record.status)">{{ record.statusName || '—' }}</a-tag>
        </template>
        <template v-else-if="column.dataIndex === 'targetSummary'">
          <span :title="record.targetSummary">{{ record.targetSummary || '—' }}</span>
        </template>
        <template v-else-if="column.dataIndex === 'publishTime'">
          {{ record.publishTime || '—' }}
        </template>
        <template v-else-if="column.dataIndex === 'operation'">
          <a @click="handleDetail(record)">
            <FileTextOutlined /> 详细
          </a>
          <template v-if="record.status === 0">
            <a-divider type="vertical" />
            <a-popconfirm title="确定立即发布吗？" @confirm="() => handlePublishNow(record.id)" placement="left">
              <a><ThunderboltOutlined /> 立即发布</a>
            </a-popconfirm>
            <a-divider type="vertical" />
            <a-popconfirm title="确定取消定时发布吗？" @confirm="() => handleCancelSchedule(record.id)" placement="left">
              <a><CloseCircleOutlined /> 取消定时</a>
            </a-popconfirm>
          </template>
          <template v-else-if="record.status === 1">
            <a-divider type="vertical" />
            <a-popconfirm title="确定撤销吗？" @confirm="() => handleCancel(record.id)" placement="left">
              <a><RollbackOutlined /> 撤销</a>
            </a-popconfirm>
          </template>
          <template v-else-if="record.status === 2">
            <a-divider type="vertical" />
            <a-popconfirm title="确定恢复吗？" @confirm="() => handleRecover(record.id)" placement="left">
              <a><RollbackOutlined /> 恢复</a>
            </a-popconfirm>
          </template>
        </template>
      </template>
    </a-table>
    <!-- 子项 -->
    <a-tabs defaultActiveKey="1">
      <a-tab-pane tab="明细" key="1">
        <ManageStatus :mainId="mainId" />
      </a-tab-pane>
    </a-tabs>
    <!--弹窗区域-->
    <DetailManage ref="refDetail" />
  </a-card>
</template>

<script lang="ts" setup>
import { useList } from '@/hooks/useList'
import { ref, onMounted } from 'vue';
import { message } from 'ant-design-vue';
import DetailManage from './modal/DetailManage.vue';
import ManageStatus from './ManageStatus.vue';

import XCQueryForm from '@/components/xuanchen/XCQueryForm.vue';
import { queryParamsManage, queryFormItemsManage, columnsManage } from './notice.data';
import {
  cancelApi, recoverApi, publishNowApi, cancelScheduleApi, NoticeApiUrl
} from './notice.api';
import type { NoticeManageRecord } from './notice.types';
const mainId = ref('');

const url = {
  list: NoticeApiUrl.INDEX_MANAGE_LIST,
}
/** 搜索 */
const handleSearch = () => {
  loadData();
  mainId.value = '';
}
/** 重置 */
const handleReset = () => {
  queryParamsManage.title = '';
  mainId.value = '';
  loadData();
}

const refDetail = ref();
/** 详细 */
const handleDetail = (record: NoticeManageRecord) => {
  refDetail.value.detail(record);
}
/** 撤销（仅已发布） */
const handleCancel = async (id: string) => {
  const res = await cancelApi(id);
  if (res.code == 200) {
    message.success(res.msg);
    handleReset();
  } else {
    message.warning(res.msg);
  }
}

/** 恢复（仅已撤销） */
const handleRecover = async (id: string) => {
  const res = await recoverApi(id);
  if (res.code == 200) {
    message.success(res.msg);
    handleReset();
  } else {
    message.warning(res.msg);
  }
}

/** 立即发布待发布的定时通知 */
const handlePublishNow = async (id: string) => {
  const res = await publishNowApi(id);
  if (res.code == 200) {
    message.success(res.msg);
    handleReset();
  } else {
    message.warning(res.msg);
  }
}

/** 取消定时发布 */
const handleCancelSchedule = async (id: string) => {
  const res = await cancelScheduleApi(id);
  if (res.code == 200) {
    message.success(res.msg);
    handleReset();
  } else {
    message.warning(res.msg);
  }
}

const statusColor = (status?: number): string => {
  switch (status) {
    case 0: return 'blue';
    case 1: return 'green';
    case 2: return 'red';
    default: return 'default';
  }
};

/** 选择行改变时 改变已选择行的数组 */
const onSelectChange = (selectedRowKeys: any, selectionRows: any) => {
  state.selectedRowKeys = selectedRowKeys;
  mainId.value = selectionRows[0]?.['id'] ?? '';
};
const queryParams = queryParamsManage;
const {
  loadData,
  dataSource, loading, ipagination, handleTableChange, state
} = useList({ url, queryParams })
loadData();
onMounted(() => {
  ipagination.pageSize = 5;
});
</script>
