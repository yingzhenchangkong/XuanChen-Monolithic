<template>
  <XCListPage :url="url" :columns="columnsIndex" :query-form-items="queryFormItemsIndex"
    :query-params="queryParamsIndex" :buttons="{ add: true, deleteBatch: true }">
    <!-- 优先级 / 状态列渲染为标签；其余列回退默认文本 -->
    <template #bodyCell="{ column, record, text }">
      <template v-if="column.dataIndex === 'todoType'">
        <a-tag v-if="record.todoType" :color="todoTypeColor(record.todoType)">{{ todoTypeText(record.todoType) }}</a-tag>
        <span v-else>—</span>
      </template>
      <template v-else-if="column.dataIndex === 'priority'">
        <a-tag :color="priorityColor(record.priority)">{{ priorityText(record.priority) }}</a-tag>
      </template>
      <template v-else-if="column.dataIndex === 'status'">
        <a-tag :color="statusColor(record.status)">{{ statusText(record.status) }}</a-tag>
      </template>
      <template v-else-if="column.dataIndex === 'dueDate'">
        <span :class="{ 'overdue-text': record.overdue }">{{ text || '—' }}</span>
        <a-tag v-if="record.overdue" color="red" class="overdue-tag">已逾期</a-tag>
      </template>
      <template v-else>{{ text }}</template>
    </template>

    <!-- 操作列：待办行 = 完成/编辑/删除；已完成行 = 删除，三个竖向排列 -->
    <template #operation="{ record, loadData, handleEdit, handleDelete }">
      <div class="todo-op-col">
        <template v-if="record.status === 0">
          <a-popconfirm title="标记为已完成？" placement="left" @confirm="handleFinish(record, loadData)">
            <a>
              <CheckCircleOutlined /> 完成
            </a>
          </a-popconfirm>
          <a @click="handleEdit(record)">
            <EditOutlined /> 编辑
          </a>
        </template>
        <a-popconfirm title="确定删除吗？" placement="left" @confirm="handleDelete(record.id)">
          <a>
            <DeleteOutlined /> 删除
          </a>
        </a-popconfirm>
      </div>
    </template>

    <!-- 弹窗区域 -->
    <template #modals="{ operationTitle, setOperationRef, loadData }">
      <Operation :operation-title="operationTitle" :ref="setOperationRef" @childOK="loadData" />
    </template>
  </XCListPage>
</template>

<script lang="ts" setup>
import { message } from 'ant-design-vue';
import { CheckCircleOutlined, DeleteOutlined, EditOutlined } from '@ant-design/icons-vue';

import XCListPage from '@/components/xuanchen/XCListPage.vue';
import Operation from './modal/Operation.vue';

import { queryParamsIndex, queryFormItemsIndex, columnsIndex, priorityColor, priorityText, statusColor, statusText, todoTypeColor, todoTypeText } from './todo.data';
import { TodoApiUrl, finishTodoApi } from './todo.api';

/** 列表接口（list 走 GET 分页；delete/deleteBatch 走 DELETE，均按当前用户隔离） */
const url = {
  list: TodoApiUrl.INDEX_LIST,
  delete: TodoApiUrl.INDEX_DELETE,
  deleteBatch: TodoApiUrl.INDEX_DELETE_BATCH,
};

/** 标记完成 */
const handleFinish = async (record: Record<string, any>, loadData: () => void) => {
  const res = await finishTodoApi(String(record.id));
  if (res.code === 200) {
    message.success(res.msg);
    loadData();
  } else {
    message.error(res.msg);
  }
}
</script>

<style scoped>
.overdue-text {
  color: #ff4d4f;
}

.overdue-tag {
  margin-inline-end: 0;
  margin-left: 6px;
  padding: 0 4px;
  font-size: 11px;
  line-height: 16px;
}

/** 操作列三项竖向排列，每项独占一行 */
.todo-op-col {
  display: flex;
  flex-direction: column;
  gap: 4px;
  align-items: center;
  line-height: 22px;
}

.todo-op-col a {
  white-space: nowrap;
}
</style>
