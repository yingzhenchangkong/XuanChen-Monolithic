<template>
  <XCListPage :url="url" :columns="columns" :query-form-items="queryFormItems" :query-params="queryParams"
    :selection="false" @search="handleSearch">
    <template #bodyCell="{ column, record }">
      <template v-if="column.dataIndex === 'action'">
        <a-tag :color="actionColor(record.action)">{{ actionText(record.action) }}</a-tag>
      </template>
      <template v-else-if="column.dataIndex === 'module'">
        {{ moduleText(record.module) }}
      </template>
      <template v-else-if="column.dataIndex === 'detail'">
        <span class="log-detail" :title="record.detail">{{ record.detail || '-' }}</span>
      </template>
    </template>
  </XCListPage>
</template>

<script setup lang="ts">
import XCListPage from '@/components/xuanchen/XCListPage.vue';
import { queryParams, queryFormItems, columns, ACTION_OPTIONS, MODULE_OPTIONS } from './aiaudit.data';
import { AiAuditApiUrl } from './aiaudit.api';
import { getUserSelectOptions } from '@/views/system/account/account.api';

const url = {
  list: AiAuditApiUrl.INDEX_LIST,
};

/** 操作人下拉：显示中文昵称，查询值仍为登录名 */
void getUserSelectOptions().then((options) => {
  const item = queryFormItems.find((it) => it.name === 'username');
  if (item) item.options = options;
});

// ---------- 文案映射 ----------
const actionText = (action?: string) =>
  ACTION_OPTIONS.find((o) => o.value === action)?.label ?? action ?? '-';
const moduleText = (module?: string) =>
  MODULE_OPTIONS.find((o) => o.value === module)?.label ?? module ?? '-';
const actionColor = (action?: string) => {
  if (action === 'chat') return 'blue';
  if (action?.startsWith('doc_')) return 'green';
  if (action === 'feedback') return 'purple';
  if (action === 'session_delete_admin') return 'red';
  if (action?.startsWith('ai_config_') || action?.startsWith('quota_')) return 'orange';
  if (action?.startsWith('kb_snapshot_')) return 'gold';
  return '#8c8c8c';
};

/** 时间范围拆解为 beginTime / endTime */
const handleSearch = () => {
  if (queryParams.timeRange.length > 0) {
    queryParams.beginTime = queryParams.timeRange[0];
    queryParams.endTime = queryParams.timeRange[1];
  }
};
</script>

<style lang="scss" scoped>
.log-detail {
  display: inline-block;
  max-width: 340px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
