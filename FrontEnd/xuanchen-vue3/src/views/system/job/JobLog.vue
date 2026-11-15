<template>
  <!-- 近 7 天执行统计（P2 耗时看板） -->
  <a-card size="small" :loading="statsLoading" :style="{ marginBottom: '12px' }">
    <template #title>
      <span>近 7 天执行统计</span>
      <a-button type="link" size="small" @click="loadStats">刷新</a-button>
    </template>
    <a-table :dataSource="stats" :columns="statsColumns" :pagination="false" size="small" bordered rowKey="job_code">
      <template #bodyCell="{ column, text }">
        <template v-if="column.dataIndex === 'failRate'">
          <a-tag :color="failRateColor(text)">{{ text }}</a-tag>
        </template>
      </template>
    </a-table>
  </a-card>

  <XCListPage :url="url" :columns="columnsLog" :query-form-items="logQueryFormItems" :query-params="logQueryParams"
    :buttons="{}">
    <!-- 工具栏：清理保留期之外的日志 -->
    <template #toolbar-prepend>
      <a-popconfirm title="确定按保留天数清理执行日志？（默认 30 天）" @confirm="onClean">
        <a-button>
          <template #icon>
            <DeleteOutlined />
          </template>清理日志
        </a-button>
      </a-popconfirm>
    </template>

    <!-- 自定义渲染列（未命中的列由 a-table 回退默认文本渲染） -->
    <template #bodyCell="{ column, record, text }">
      <template v-if="column.dataIndex === 'triggerType'">
        {{ triggerTypeText(record.triggerType) }}
      </template>
      <template v-else-if="column.dataIndex === 'status'">
        <a-tag :color="logStatusColor(record.status)">{{ logStatusText(record.status) }}</a-tag>
      </template>
      <template v-else-if="column.dataIndex === 'startTime' || column.dataIndex === 'endTime'">
        {{ formatTime(text) || '—' }}
      </template>
      <template v-else-if="column.dataIndex === 'durationMs'">
        {{ text != null ? (Number(text) / 1000).toFixed(2) : '—' }}
      </template>
      <template v-else-if="column.dataIndex === 'errorMsg'">
        <a-tooltip v-if="text" :title="text" placement="topLeft">
          <span class="err-ellipsis">{{ text }}</span>
        </a-tooltip>
        <span v-else>—</span>
      </template>
    </template>
  </XCListPage>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { reactive } from 'vue';
import { message } from 'ant-design-vue';
import { DeleteOutlined } from '@ant-design/icons-vue';

import XCListPage from '@/components/xuanchen/XCListPage.vue';

import { JobApiUrl, cleanJobLogApi, jobLogStatsApi } from './job.api';
import type { JobLogStat } from './job.api';
import {
  logQueryParams, logQueryFormItems, columnsLog,
  formatTime, triggerTypeText, logStatusText, logStatusColor,
} from './job.data';

/** 日志列表接口 */
const url = reactive({
  list: JobApiUrl.LOG_LIST,
});

/** 统计表列 */
const statsColumns = [
  { title: '任务', dataIndex: 'job_code', align: 'left' },
  { title: '总次数', dataIndex: 'total', align: 'center', width: 90 },
  { title: '成功', dataIndex: 'success', align: 'center', width: 90 },
  { title: '失败(含超时)', dataIndex: 'fail', align: 'center', width: 110 },
  { title: '失败率', dataIndex: 'failRate', align: 'center', width: 90 },
  { title: '平均耗时(ms)', dataIndex: 'avg_ms', align: 'center', width: 120 },
  { title: '最大耗时(ms)', dataIndex: 'max_ms', align: 'center', width: 120 },
];

const stats = ref<JobLogStat[]>([]);
const statsLoading = ref(false);

/** 失败率标签色（>10% 红，>0 橙，0 绿） */
const failRateColor = (rate: string) => {
  const v = parseFloat(rate);
  if (v > 10) return 'red';
  if (v > 0) return 'volcano';
  return 'green';
};

/** 拉取近 7 天统计（后端按 job_code 聚合） */
const loadStats = async () => {
  statsLoading.value = true;
  try {
    const res = await jobLogStatsApi(7);
    if (res.code === 200 && Array.isArray(res.data)) {
      stats.value = res.data.map((row) => ({
        ...row,
        failRate: row.total > 0 ? ((row.fail / row.total) * 100).toFixed(1) + '%' : '0%',
      }));
    }
  } catch {
    // 已由响应拦截器统一提示
  } finally {
    statsLoading.value = false;
  }
};

onMounted(loadStats);

/** 清理日志（不传 days 时后端按保留天数配置清理） */
const onClean = async () => {
  try {
    const res = await cleanJobLogApi();
    if (res.code === 200) {
      message.success(res.msg || '已清理');
    } else {
      message.error(res.msg || '清理失败');
    }
  } catch {
    // 已由响应拦截器统一提示
  }
};
</script>

<style scoped>
.err-ellipsis {
  display: inline-block;
  max-width: 320px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  vertical-align: bottom;
}
</style>
