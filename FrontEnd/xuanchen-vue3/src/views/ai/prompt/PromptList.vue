<template>
  <XCListPage :url="url" :columns="columnsIndex" :query-form-items="queryFormItems" :query-params="queryParams"
    :buttons="{ add: true }" :status-api="changeStatusApi">
    <!-- 默认标记 / 状态列 / 角色设定预览 -->
    <template #bodyCell="{ column, record, index, dataSource, handleStatusChange }">
      <template v-if="column.dataIndex === 'isDefault'">
        <a-tag v-if="record.isDefault === 1" color="blue">默认</a-tag>
        <span v-else>-</span>
      </template>
      <template v-else-if="column.dataIndex === 'status'">
        <a-tag :color="record.status === 1 ? 'green' : 'volcano'" :style="{ cursor: 'pointer' }"
          @click="handleStatusChange(record, index)">
          {{ dataSource[index].status === 1 ? '启用' : '停用' }}
        </a-tag>
      </template>
      <template v-else-if="column.dataIndex === 'promptContent'">
        <a-tooltip :title="record.promptContent" placement="topLeft">
          <span class="prompt-preview">{{ record.promptContent || '-' }}</span>
        </a-tooltip>
      </template>
    </template>

    <!-- 操作列：设为默认 + 编辑 + 删除 -->
    <template #operation="{ record, handleEdit, handleDelete, loadData }">
      <a v-if="record.isDefault !== 1" @click="doSetDefault(record, loadData)">
        <StarOutlined /> 设为默认
      </a>
      <a-tag v-else color="blue">当前默认</a-tag>
      <a-divider type="vertical"></a-divider>
      <a @click="handleEdit(record)">
        <EditOutlined /> 编辑
      </a>
      <a-divider type="vertical"></a-divider>
      <a-popconfirm title="删除后使用该模板的助手将回退默认角色，确定删除吗？" placement="left"
        @confirm="handleDelete(record.id)">
        <a>
          <DeleteOutlined /> 删除
        </a>
      </a-popconfirm>
    </template>

    <template #modals="{ operationTitle, setOperationRef, loadData }">
      <Operation :operation-title="operationTitle" :ref="setOperationRef" @childOK="loadData" />
    </template>
  </XCListPage>
</template>

<script setup lang="ts">
import { message } from 'ant-design-vue';
import { reactive } from 'vue';

import XCListPage from '@/components/xuanchen/XCListPage.vue';
import Operation from './modal/Operation.vue';
import { AiPromptApiUrl, changeStatusApi, setDefaultApi } from './prompt.api';
import { queryParams, queryFormItems, columnsIndex } from './prompt.data';

const url = reactive({
  list: AiPromptApiUrl.INDEX_LIST,
  delete: AiPromptApiUrl.OPERATION_DELETE,
});

const doSetDefault = async (record: Record<string, any>, reload?: () => void) => {
  try {
    const res = await setDefaultApi(record.id);
    if (res.code === 200) {
      message.success(res.msg || '已设为默认');
      reload?.();
    } else {
      message.error(res.msg || '设置失败');
    }
  } catch {
    message.error('设置失败');
  }
};
</script>

<style scoped>
.prompt-preview {
  display: inline-block;
  max-width: 240px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  vertical-align: bottom;
}
</style>
