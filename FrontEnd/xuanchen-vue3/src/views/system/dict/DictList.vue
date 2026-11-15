<template>
  <XCListPage :url="url" :columns="columnsIndex" :query-form-items="queryFormItemsIndex"
    :query-params="queryParamsIndex" :buttons="{ add: true }" selection="radio" :default-page-size="5"
    :status-api="changeStatusApi" @selection-change="handleSelectionChange" @search="handleSearch" @reset="handleReset">
    <!-- 工具栏：手工全量重建字典 Redis 缓存（DBA 直改库后用来立即生效） -->
    <template #toolbar-prepend>
      <a-button :loading="refreshing" @click="handleRefreshCache">
        <ReloadOutlined /> 刷新缓存
      </a-button>
    </template>

    <!-- 操作列：编辑 / 删除（删除后清空下方明细的选中项） -->
    <template #operation="{ record, handleEdit, loadData }">
      <a @click="handleEdit(record)">
        <EditOutlined /> 编辑
      </a>
      <a-divider type="vertical"></a-divider>
      <a-popconfirm title="确定删除吗？" placement="left" @confirm="() => handleDelete(record.id, loadData)">
        <a>
          <DeleteOutlined /> 删除
        </a>
      </a-popconfirm>
    </template>

    <!-- 状态列 -->
    <template #bodyCell="{ column, record, index, dataSource, handleStatusChange }">
      <template v-if="column.dataIndex === 'status'">
        <a-tag :color="record.status === 1 ? 'green' : 'volcano'" :style="{ cursor: 'pointer' }"
          @click="handleStatusChange(record, index)">
          {{ dataSource[index].status === 1 ? '启用' : '停用' }}
        </a-tag>
      </template>
    </template>

    <!-- 表格下方：当前选中字典的明细 -->
    <template #footer>
      <a-tabs defaultActiveKey="1">
        <a-tab-pane tab="字典明细" key="1">
          <DictItemList :mainId="mainId" />
        </a-tab-pane>
      </a-tabs>
    </template>

    <!-- 弹窗区域 -->
    <template #modals="{ operationTitle, setOperationRef, loadData }">
      <OperationIndex :operation-title="operationTitle" :ref="setOperationRef" @childOK="loadData" />
    </template>
  </XCListPage>
</template>

<script lang="ts" setup>
import { ref } from 'vue';
import { message } from 'ant-design-vue';
import { ReloadOutlined } from '@ant-design/icons-vue';

import XCListPage from '@/components/xuanchen/XCListPage.vue';
import OperationIndex from './modal/OperationIndex.vue';
import DictItemList from './DictItemList.vue';

import { DictApiUrl, deleteDictApi, changeStatusApi, refreshDictCacheApi } from './dict.api';
import { queryParamsIndex, queryFormItemsIndex, columnsIndex } from './dict.data';

/** 列表接口 */
const url = {
  list: DictApiUrl.INDEX_LIST,
}

/** 当前选中的字典编码（驱动下方明细） */
const mainId = ref('');

/** 手工刷新字典 Redis 缓存 */
const refreshing = ref(false);
const handleRefreshCache = async () => {
  refreshing.value = true;
  try {
    const res = await refreshDictCacheApi();
    if (res.code === 200) {
      message.success(`字典缓存已刷新：${res.data?.dictCount ?? 0} 个字典 / ${res.data?.itemCount ?? 0} 个字典项`);
    } else {
      message.warning(res.msg);
    }
  } catch (e) {
    message.warning('刷新字典缓存失败');
  } finally {
    refreshing.value = false;
  }
};

/** 单选变化时同步选中字典 */
const handleSelectionChange = (keys: (string | number)[], rows: Record<string, unknown>[]) => {
  mainId.value = keys.length > 0 ? String(rows[0]?.dictCode ?? '') : '';
}
/** 搜索：清空明细选中项 */
const handleSearch = () => {
  mainId.value = '';
}
/** 重置：清空明细选中项 */
const handleReset = () => {
  mainId.value = '';
}
/** 删除字典 */
const handleDelete = async (id: string, loadData: () => void) => {
  const res = await deleteDictApi(id);
  if (res.code == 200) {
    message.success(res.msg);
    mainId.value = '';
    loadData();
  } else {
    message.warning(res.msg);
  }
}
</script>
