<template>
  <div class="aiaudit-page">
    <!-- AI 操作统计（近 7 天，来自 log_ai 聚合） -->
    <a-card size="small" class="stats-card">
      <a-row :gutter="16">
        <a-col :span="8">
          <a-statistic :title="`近${stats.days ?? 7}日操作总数`" :value="totalCalls" />
        </a-col>
        <a-col :span="8">
          <a-statistic title="操作类型数" :value="stats.actionStats?.length ?? 0" />
        </a-col>
        <a-col :span="8">
          <a-statistic title="活跃用户数" :value="stats.userTop?.length ?? 0" />
        </a-col>
      </a-row>
    </a-card>

    <a-row :gutter="12">
      <a-col :span="12">
        <a-card size="small" class="stats-card" title="动作分布">
          <a-table :data-source="stats.actionStats ?? []" :columns="actionColumns" row-key="action" size="small"
            :pagination="false" :scroll="{ y: 200 }">
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'action'">
                {{ actionText((record as StatRow).action) }}
              </template>
            </template>
          </a-table>
        </a-card>
      </a-col>
      <a-col :span="12">
        <a-card size="small" class="stats-card" title="活跃用户 TOP">
          <a-table :data-source="stats.userTop ?? []" :columns="userColumns" row-key="username" size="small"
            :pagination="false" :scroll="{ y: 200 }" />
        </a-card>
      </a-col>
    </a-row>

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
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';

import XCListPage from '@/components/xuanchen/XCListPage.vue';
import { queryParams, queryFormItems, columns, ACTION_OPTIONS, MODULE_OPTIONS } from './aiaudit.data';
import { AiAuditApiUrl, getAiAuditStatsApi, type AiAuditStats } from './aiaudit.api';

interface StatRow {
  action: string;
  calls: number;
}

const url = {
  list: AiAuditApiUrl.INDEX_LIST,
};

// ---------- 统计 ----------
const stats = ref<AiAuditStats>({} as AiAuditStats);
const totalCalls = computed(() =>
  (stats.value.actionStats ?? []).reduce((sum, row) => sum + (row.calls || 0), 0)
);

const actionColumns = [
  { title: '动作', key: 'action', ellipsis: true },
  { title: '次数', dataIndex: 'calls', align: 'center', width: 90 },
];
const userColumns = [
  { title: '用户', dataIndex: 'username', ellipsis: true },
  { title: '次数', dataIndex: 'calls', align: 'center', width: 90 },
];

const loadStats = async () => {
  try {
    const res = await getAiAuditStatsApi(7);
    if (res.code === 200 && res.data) {
      stats.value = res.data;
    }
  } catch {
    // 统计加载失败不影响日志列表
  }
};
onMounted(loadStats);

// ---------- 文案映射 ----------
const actionText = (action?: string) =>
  ACTION_OPTIONS.find((o) => o.value === action)?.label ?? action ?? '-';
const moduleText = (module?: string) =>
  MODULE_OPTIONS.find((o) => o.value === module)?.label ?? module ?? '-';
const actionColor = (action?: string) => {
  if (action === 'chat') return 'blue';
  if (action?.startsWith('doc_')) return 'green';
  if (action === 'feedback') return 'purple';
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
.aiaudit-page {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.stats-card {
  :deep(.ant-statistic-content) {
    font-size: 20px;
  }
}

.log-detail {
  display: inline-block;
  max-width: 340px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
