<template>
  <div class="logapi-page">
    <!-- 调用量统计（近 7 天，来自 log_api 聚合） -->
    <a-card size="small" class="stats-card">
      <a-row :gutter="16">
        <a-col :span="6">
          <a-statistic title="今日调用" :value="stats.todayCalls ?? 0" />
        </a-col>
        <a-col :span="6">
          <a-statistic title="今日成功率" :value="stats.todaySuccessRate ?? '-'" :suffix="stats.todaySuccessRate == null ? '' : '%'" />
        </a-col>
        <a-col :span="6">
          <a-statistic title="今日平均耗时" :value="stats.todayAvgCost ?? 0" suffix="ms" />
        </a-col>
        <a-col :span="6">
          <a-statistic :title="`近${stats.days ?? 7}日调用 / 失败`" :value="stats.rangeCalls ?? 0"
            :suffix="`/ ${stats.rangeFailed ?? 0} 失败`" />
        </a-col>
      </a-row>
    </a-card>

    <a-row :gutter="12">
      <a-col :span="12">
        <a-card size="small" class="stats-card" title="按日趋势">
          <a-table :data-source="stats.trend ?? []" :columns="trendColumns" row-key="date" size="small"
            :pagination="false" :scroll="{ y: 220 }">
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'failed'">
                <a-tag v-if="(record as TrendRow).failed > 0" color="red">{{ (record as TrendRow).failed }}</a-tag>
                <span v-else>0</span>
              </template>
              <template v-else-if="column.key === 'avgCost'">
                {{ (record as TrendRow).avgCost }} ms
              </template>
            </template>
          </a-table>
        </a-card>
      </a-col>
      <a-col :span="12">
        <a-card size="small" class="stats-card" title="TOP 排行">
          <a-tabs size="small">
            <a-tab-pane key="slow" tab="慢接口">
              <a-table :data-source="stats.slowTop ?? []" :columns="slowColumns" row-key="api_code" size="small"
                :pagination="false" :scroll="{ y: 180 }">
                <template #bodyCell="{ column, record }">
                  <template v-if="column.key === 'name'">
                    <span>{{ (record as TopRow).apiName || (record as TopRow).api_code }}</span>
                  </template>
                  <template v-else-if="column.key === 'avgCost'">
                    {{ (record as TopRow).avgCost }} ms
                  </template>
                  <template v-else-if="column.key === 'maxCost'">
                    {{ (record as TopRow).maxCost }} ms
                  </template>
                </template>
              </a-table>
            </a-tab-pane>
            <a-tab-pane key="fail" tab="失败最多">
              <a-table :data-source="stats.failTop ?? []" :columns="failColumns" row-key="api_code" size="small"
                :pagination="false" :scroll="{ y: 180 }">
                <template #bodyCell="{ column, record }">
                  <template v-if="column.key === 'name'">
                    <span>{{ (record as TopRow).apiName || (record as TopRow).api_code }}</span>
                  </template>
                  <template v-else-if="column.key === 'failed'">
                    <a-tag color="red">{{ (record as TopRow).failed }}</a-tag>
                  </template>
                </template>
              </a-table>
            </a-tab-pane>
          </a-tabs>
        </a-card>
      </a-col>
    </a-row>

    <XCListPage :url="url" :columns="columns" :query-form-items="queryFormItems" :query-params="queryParams"
      :selection="false" @search="handleSearch">
      <template #bodyCell="{ column, record }">
        <!-- 接口列：名称 + 编码（接口被删除时只剩编码，名称留空） -->
        <template v-if="column.dataIndex === 'apiName'">
          <div class="api-cell">
            <span class="api-name">{{ record.apiName || '（接口已删除）' }}</span>
            <span class="api-code">{{ record.apiCode }}</span>
          </div>
        </template>
        <template v-else-if="column.dataIndex === 'triggerType'">
          {{ triggerText(record.triggerType) }}
        </template>
        <template v-else-if="column.dataIndex === 'success'">
          <a-tag :color="record.success === 1 ? 'green' : 'red'">
            {{ record.success === 1 ? '成功' : '失败' }}
          </a-tag>
        </template>
        <template v-else-if="column.dataIndex === 'costMs'">
          {{ record.costMs == null ? '-' : `${record.costMs} ms` }}
        </template>
        <template v-else-if="column.dataIndex === 'errorMsg'">
          <span class="log-message" :title="record.errorMsg">{{ record.errorMsg || '-' }}</span>
        </template>
      </template>
    </XCListPage>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';

import XCListPage from '@/components/xuanchen/XCListPage.vue';

import { queryParams, queryFormItems, columns } from './logapi.data';
import { LogApiApiUrl, getApiStatsApi, type ApiStats } from './logapi.api';
import { getDictSelect } from '@/views/system/dict/dict.api';

interface TrendRow {
  date: string;
  calls: number;
  failed: number;
  avgCost: number;
}
interface TopRow {
  api_code: string;
  apiName?: string;
  calls?: number;
  avgCost?: number;
  maxCost?: number;
  failed?: number;
}

/** 列表接口（日志只读：无新增/删除/导出） */
const url = {
  list: LogApiApiUrl.INDEX_LIST,
};

// ---------- 调用量统计 ----------
const stats = ref<ApiStats>({} as ApiStats);

const trendColumns = [
  { title: '日期', dataIndex: 'date', width: 110 },
  { title: '调用量', dataIndex: 'calls', align: 'center', width: 90 },
  { title: '失败', key: 'failed', align: 'center', width: 80 },
  { title: '平均耗时', key: 'avgCost', align: 'center', width: 100 },
];
const slowColumns = [
  { title: '接口', key: 'name', ellipsis: true },
  { title: '调用', dataIndex: 'calls', align: 'center', width: 70 },
  { title: '平均耗时', key: 'avgCost', align: 'center', width: 100 },
  { title: '最大耗时', key: 'maxCost', align: 'center', width: 100 },
];
const failColumns = [
  { title: '接口', key: 'name', ellipsis: true },
  { title: '失败次数', key: 'failed', align: 'center', width: 100 },
];

const loadStats = async () => {
  try {
    const res = await getApiStatsApi(7);
    if (res.code === 200 && res.data) {
      stats.value = res.data;
    }
  } catch {
    // 统计加载失败不影响日志列表
  }
};
onMounted(loadStats);

/** 触发方式文案（与后端 ApiInvokeServiceImpl 的 TRIGGER_* 常量对应） */
const triggerText = (triggerType?: number) => {
  if (triggerType === 1) return '手动调用';
  if (triggerType === 2) return '定时采集';
  if (triggerType === 3) return '测试运行';
  if (triggerType === 4) return '边缘推送';
  if (triggerType === 5) return '子流程';
  return '-';
};

/**
 * 时间范围拆解为 beginTime / endTime。
 * 请求由组件在 emit('search') 之后立刻发起（同步走到 axios，params 在此刻被快照），
 * 因此这里先临时置空 timeRange，避免原始数组随请求发出；本同步流程结束后再还原。
 */
const handleSearch = () => {
  if (queryParams.timeRange.length > 0) {
    queryParams.beginTime = queryParams.timeRange[0];
    queryParams.endTime = queryParams.timeRange[1];
  }
  const temp = queryParams.timeRange;
  queryParams.timeRange = [];
  queueMicrotask(() => {
    queryParams.timeRange = temp;
  });
};

const loadStatus = async () => {
  queryFormItems[2]!.options = await getDictSelect('succ_fail');
};
loadStatus();
</script>

<style lang="scss" scoped>
.logapi-page {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.stats-card {
  :deep(.ant-statistic-content) {
    font-size: 20px;
  }
}

.api-cell {
  display: flex;
  flex-direction: column;
  line-height: 18px;

  .api-name {
    font-weight: 500;
  }

  .api-code {
    color: #8c8c8c;
    font-size: 12px;
  }
}

.log-message {
  display: inline-block;
  max-width: 280px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
