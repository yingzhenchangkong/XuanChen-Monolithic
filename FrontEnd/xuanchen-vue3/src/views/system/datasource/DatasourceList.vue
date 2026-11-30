<template>
  <XCListPage :url="url" :columns="columns" :query-form-items="queryFormItems" :query-params="queryParams"
    :selection="false" :buttons="{ add: true }" export-title="数据源配置">
    <template #operation="{ record, handleEdit }">
      <a @click="handleTest(record as SysDatasourceModel)">测试连接</a>
      <a-divider type="vertical"></a-divider>
      <a @click="handleEdit(record)">编辑</a>
      <a-divider type="vertical"></a-divider>
      <a-popconfirm
        :title="`确认删除「${(record as SysDatasourceModel).dsName}」？删除后其他模块将无法引用此数据源。`"
        placement="left" @confirm="() => handleDelete(record as SysDatasourceModel)">
        <a class="text-danger">删除</a>
      </a-popconfirm>
    </template>

    <template #bodyCell="{ column, record }">
      <template v-if="column.dataIndex === 'hasPassword'">
        <a-tag :color="(record as SysDatasourceModel).hasPassword ? 'blue' : 'default'">
          {{ (record as SysDatasourceModel).hasPassword ? '已配置' : '未配置' }}
        </a-tag>
      </template>
      <template v-else-if="column.dataIndex === 'status'">
        <a-tag :color="(record as SysDatasourceModel).status === 1 ? 'green' : 'volcano'">
          {{ (record as SysDatasourceModel).status === 1 ? '启用' : '停用' }}
        </a-tag>
      </template>
    </template>

    <template #modals="{ operationTitle, setOperationRef, loadData }">
      <Operation :operation-title="operationTitle" :ref="setOperationRef" @childOK="loadData" />
    </template>
  </XCListPage>
</template>

<script setup lang="ts">
import { message } from 'ant-design-vue';

import XCListPage from '@/components/xuanchen/XCListPage.vue';
import Operation from './modal/Operation.vue';
import {
  SysDatasourceApiUrl,
  deleteSysDatasourceApi,
  testSysDatasourceConnectionApi,
  type SysDatasourceModel,
} from './datasource.api';
import { columns, initDsTypeOptions, queryFormItems, queryParams } from './datasource.data';

const url = {
  list: SysDatasourceApiUrl.LIST,
};

// 数据源类型下拉取字典 ds_type_options
initDsTypeOptions();

const handleDelete = async (record: SysDatasourceModel) => {
  const res = await deleteSysDatasourceApi(record.id!);
  if (res.code === 200) {
    message.success('删除成功');
  } else {
    message.error(res.msg ?? '删除失败');
  }
};

const handleTest = async (record: SysDatasourceModel) => {
  const res = await testSysDatasourceConnectionApi({ id: record.id, jdbcUrl: record.jdbcUrl, username: record.username, password: '' });
  if (res.code === 200) {
    message.success(res.data ?? '连接成功');
  } else {
    message.error(res.msg ?? '连接失败');
  }
};
</script>
