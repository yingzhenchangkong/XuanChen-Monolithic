<template>
  <div class="ws-audit-page">
    <!-- 统计区 -->
    <a-card size="small" class="stat-card" title="联网搜索概况">
      <template #extra>
        <a-radio-group v-model:value="days" button-style="solid" size="small" @change="loadStats">
          <a-radio-button :value="7">近 7 天</a-radio-button>
          <a-radio-button :value="30">近 30 天</a-radio-button>
          <a-radio-button :value="90">近 90 天</a-radio-button>
        </a-radio-group>
      </template>
      <a-row :gutter="16">
        <a-col :span="6">
          <a-statistic title="今日检索" :value="stats.today ?? 0" suffix="次" />
        </a-col>
        <a-col :span="6">
          <a-statistic :title="`近${stats.days ?? days}日检索`" :value="stats.range ?? 0" suffix="次" />
        </a-col>
        <a-col :span="6">
          <a-statistic title="检索成功率" :value="successRate" suffix="%" precision="1"
            :value-style="{ color: successRate >= 80 ? '#52c41a' : '#fa8c16' }" />
        </a-col>
        <a-col :span="6">
          <a-statistic title="平均耗时" :value="Math.round(avgMs)" suffix="ms" />
        </a-col>
      </a-row>
      <a-row :gutter="12" class="stat-tables">
        <a-col :span="8">
          <a-table :data-source="stats.engineStats ?? []" :columns="engineStatColumns" row-key="engine"
            size="small" :pagination="false" :scroll="{ y: 180 }" />
        </a-col>
        <a-col :span="8">
          <a-table :data-source="stats.userTop ?? []" :columns="userStatColumns" row-key="username"
            size="small" :pagination="false" :scroll="{ y: 180 }">
            <template #bodyCell="{ column, record }">
              <template v-if="column.dataIndex === 'username'">
                <span :title="record.username">{{ displayName(record.username) }}</span>
              </template>
            </template>
          </a-table>
        </a-col>
        <a-col :span="8">
          <a-table :data-source="stats.trend ?? []" :columns="trendColumns" row-key="date"
            size="small" :pagination="false" :scroll="{ y: 180 }" />
        </a-col>
      </a-row>
    </a-card>

    <!-- 审计列表 -->
    <XCListPage :url="url" :columns="columns" :query-form-items="queryFormItems" :query-params="queryParams"
      :selection="false" @search="handleSearch">
      <template #bodyCell="{ column, record }">
        <template v-if="column.dataIndex === 'username'">
          <span :title="record.username">{{ displayName(record.username) }}</span>
        </template>
        <template v-else-if="column.dataIndex === 'question'">
          <span :title="record.question">{{ record.question || '-' }}</span>
        </template>
        <template v-else-if="column.dataIndex === 'searchQuery'">
          <span :title="record.searchQuery">{{ record.searchQuery || '-' }}</span>
        </template>
        <template v-else-if="column.dataIndex === 'success'">
          <a-tag :color="record.success ? 'green' : 'red'">{{ record.success ? '成功' : '失败' }}</a-tag>
        </template>
        <template v-else-if="column.dataIndex === 'cacheHit'">
          <a-tag v-if="record.cacheHit" color="blue">命中</a-tag>
          <span v-else>-</span>
        </template>
        <template v-else-if="column.dataIndex === 'createTime'">
          <span>{{ formatTime(record.createTime) }}</span>
        </template>
      </template>
      <!-- 审计日志只读：覆盖 XCListPage 默认的「编辑/删除」，仅保留明细 -->
      <template #operation="{ record }">
        <a @click="openDetail(record)">明细</a>
      </template>
    </XCListPage>

    <!-- 明细弹窗 -->
    <a-modal v-model:open="detailOpen" title="引擎尝试明细" :footer="null" width="860px" :destroyOnClose="true">
      <div class="detail-meta" v-if="current">
        <span><b>操作人：</b>{{ displayName(current.username) }}</span>
        <span><b>原始问题：</b>{{ current.question || '-' }}</span>
        <span><b>检索词：</b>{{ current.searchQuery || '-' }}</span>
        <span><b>traceId：</b>{{ current.traceId || '-' }}</span>
      </div>
      <a-table :data-source="attempts" :columns="attemptColumns" row-key="id" size="small"
        :pagination="false" :loading="attemptLoading">
        <template #bodyCell="{ column, record }">
          <template v-if="column.dataIndex === 'engine'">
            {{ record.engine || '-' }}
          </template>
          <template v-else-if="column.dataIndex === 'status'">
            <a-tag :color="statusColor(record.status)">{{ statusText(record.status) }}</a-tag>
          </template>
          <template v-else-if="column.dataIndex === 'topUrls'">
            <template v-if="parseUrls(record.topUrls).length">
              <div v-for="(u, i) in parseUrls(record.topUrls)" :key="i" class="url-line">
                <a :href="u" target="_blank" rel="noopener noreferrer" :title="u">{{ u }}</a>
              </div>
            </template>
            <span v-else>-</span>
          </template>
          <template v-else-if="column.dataIndex === 'errorMsg'">
            <span :title="record.errorMsg">{{ record.errorMsg || '-' }}</span>
          </template>
        </template>
      </a-table>
      <div class="detail-note">
        <a-tag color="#8c8c8c">URL 已按配置脱敏（去 query/fragment）；熔断跳过不计入引擎数，仅保留明细</a-tag>
      </div>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import XCListPage from '@/components/xuanchen/XCListPage.vue';
import {
  queryParams, queryFormItems, columns, attemptColumns,
  engineStatColumns, userStatColumns, trendColumns,
} from './websearch.data';
import { WebSearchAuditApiUrl, getWebSearchDetailApi, getWebSearchStatsApi } from './websearch.api';
import type { WebSearchAuditRecord, WebSearchAttemptRecord, WebSearchAuditStats } from './websearch.types';
import { getUserSelect, toAccountSelectOptions } from '@/views/system/account/account.api';
import { formatApiDateTime } from '@/utils/timeFormat';

const url = {
  list: WebSearchAuditApiUrl.LIST,
};

/** 账号接口返回 SysAccountView[]（userName 登录名 / nickName 昵称 / personName 姓名），把登录名映射为中文名 */
interface AccountCandidate { userName?: string; nickName?: string; personName?: string; }
const userNameMap = ref<Record<string, string>>({});
const displayName = (userName?: string): string => {
  if (!userName) return '-';
  const label = userNameMap.value[userName];
  return label ? `${label}（${userName}）` : userName;
};
const loadUserNames = () => {
  getUserSelect().then((list) => {
    const map: Record<string, string> = {};
    for (const u of list as unknown as AccountCandidate[]) {
      if (u.userName) map[u.userName] = u.nickName || u.personName || u.userName;
    }
    userNameMap.value = map;
    // 操作人查询下拉复用同一份账号数据，避免二次请求
    const item = queryFormItems.find((it) => it.name === 'username');
    if (item) item.options = toAccountSelectOptions(list);
  }).catch(() => { /* 账号接口不可用时保留登录名 */ });
};

/** 日期时间去掉 ISO 的 T；接口入口已统一处理，这里兜底兼容本地构造的 ISO 串 */
const formatTime = (raw?: string): string => (raw ? formatApiDateTime(raw) : '-');

const days = ref(7);
const stats = ref<WebSearchAuditStats>({} as WebSearchAuditStats);
const detailOpen = ref(false);
const current = ref<WebSearchAuditRecord | null>(null);
const attempts = ref<WebSearchAttemptRecord[]>([]);
const attemptLoading = ref(false);

/** 成功率 = 趋势中成功次数 / 总次数 */
const successRate = computed(() => {
  const trend = stats.value.trend ?? [];
  const calls = trend.reduce((s, t) => s + (t.calls ?? 0), 0);
  const successes = trend.reduce((s, t) => s + (t.successes ?? 0), 0);
  return calls > 0 ? (successes / calls) * 100 : 0;
});

/** 平均耗时 = 趋势中各天平均耗时的加权平均 */
const avgMs = computed(() => {
  const trend = stats.value.trend ?? [];
  const calls = trend.reduce((s, t) => s + (t.calls ?? 0), 0);
  if (calls === 0) return 0;
  return trend.reduce((s, t) => s + (t.avgMs ?? 0) * (t.calls ?? 0), 0) / calls;
});

const STATUS_TEXT: Record<string, string> = {
  success: '成功',
  empty: '无结果',
  fail: '失败',
  cooldown_skip: '熔断跳过',
  cache: '缓存命中',
};
const statusText = (s?: string) => STATUS_TEXT[s ?? ''] ?? s ?? '-';
const statusColor = (s?: string) => {
  if (s === 'success') return 'green';
  if (s === 'fail') return 'red';
  if (s === 'cache') return 'blue';
  if (s === 'cooldown_skip') return '#8c8c8c';
  return 'orange';
};

/** topUrls 是 JSON 数组字符串 */
const parseUrls = (raw?: string): string[] => {
  if (!raw) return [];
  try {
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed.filter((u) => typeof u === 'string') : [];
  } catch {
    return [];
  }
};

const handleSearch = () => {
  if (queryParams.timeRange?.length === 2) {
    queryParams.beginTime = queryParams.timeRange[0];
    queryParams.endTime = queryParams.timeRange[1];
  }
};

const loadStats = () => {
  getWebSearchStatsApi(days.value).then((res) => {
    if (res.code === 200 && res.data) stats.value = res.data;
  }).catch(() => { /* 忽略 */ });
};

const openDetail = (record: WebSearchAuditRecord) => {
  current.value = record;
  attempts.value = [];
  detailOpen.value = true;
  attemptLoading.value = true;
  getWebSearchDetailApi(record.id).then((res) => {
    if (res.code === 200 && res.data) attempts.value = res.data;
  }).catch(() => { /* 忽略 */ }).finally(() => {
    attemptLoading.value = false;
  });
};

onMounted(() => {
  loadStats();
  loadUserNames();
});
</script>

<style lang="scss" scoped>
.ws-audit-page {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.stat-card {
  :deep(.ant-statistic-content) {
    font-size: 20px;
  }
}

.stat-tables {
  margin-top: 12px;
}

.detail-meta {
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin-bottom: 12px;
  font-size: 13px;
  color: #595959;
}

.url-line {
  max-width: 320px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.detail-note {
  margin-top: 12px;
}
</style>
