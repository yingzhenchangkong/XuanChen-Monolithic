<template>
  <div class="cache-monitor">
    <div class="toolbar">
      <a-radio-group v-model:value="viewMode" button-style="solid" size="small">
        <a-radio-button value="chart">图表视图</a-radio-button>
        <a-radio-button value="table">表格视图</a-radio-button>
      </a-radio-group>
      <template v-if="viewMode === 'chart'">
        <span class="toolbar-label">刷新间隔</span>
        <a-select v-model:value="intervalSec" :options="intervalOptions" size="small" style="width: 96px" />
        <a-button size="small" @click="togglePause">{{ paused ? '继续' : '暂停' }}</a-button>
      </template>
    </div>

    <!-- 图表视图 -->
    <div v-show="viewMode === 'chart'">
      <div class="gauge-row">
        <div v-for="card in gaugeCards" :key="card.key" class="gauge-card">
          <p class="gauge-title">{{ card.title }}</p>
          <div :ref="(el) => setGaugeRef(card.key, el)" class="gauge-chart"></div>
          <p class="gauge-sub">{{ card.sub() }}</p>
        </div>
      </div>

      <a-card title="实时趋势（最近 5 分钟）" size="small" class="block-card">
        <div ref="trendRef" class="trend-chart"></div>
      </a-card>

      <a-card title="键明细" size="small" class="block-card">
        <a-table
          :columns="keyColumns"
          :data-source="cache?.keyDetails ?? []"
          :pagination="{ pageSize: 8, size: 'small', showSizeChanger: false }"
          size="small"
        ></a-table>
      </a-card>
    </div>

    <!-- 表格视图（原样式保留） -->
    <div v-show="viewMode === 'table'">
      <a-row :gutter="10">
        <a-col :span="8">
          <a-card title="服务器">
            <a-list item-layout="horizontal">
              <a-list-item>
                Redis版本：<span style="color: green;">{{ cache.version }}</span>
              </a-list-item>
              <a-list-item>
                操作系统：<span style="color: green;">{{ cache.os }}{{ cache.archBits }}</span>
              </a-list-item>
              <a-list-item>
                进程ID：<span style="color: green;">{{ cache.processId }}</span>
              </a-list-item>
            </a-list>
          </a-card>
        </a-col>
        <a-col :span="8">
          <a-card title="内存">
            <a-list item-layout="horizontal">
              <a-list-item>
                已用内存：<span style="color: green;">{{ cache.usedMemoryHuman }}</span>
              </a-list-item>
              <a-list-item>
                内存占用峰值：<span style="color: green;">{{ cache.usedMemoryPeakHuman }}</span>
              </a-list-item>
              <a-list-item>
                Lua占用内存：<span style="color: green;">{{ cache.usedMemoryLuaHuman }}</span>
              </a-list-item>
            </a-list>
          </a-card>
        </a-col>
        <a-col :span="8">
          <a-card title="状态">
            <a-list item-layout="horizontal">
              <a-list-item>
                客户端连接数：<span style="color: green;">{{ cache.connectedClients }}</span>
              </a-list-item>
              <a-list-item>
                历史连接数：<span style="color: green;">{{ cache.totalConnectionsReceived }}</span>
              </a-list-item>
              <a-list-item>
                历史命令数：<span style="color: green;">{{ cache.totalCommandsProcessed }}</span>
              </a-list-item>
            </a-list>
          </a-card>
        </a-col>
      </a-row>
      <a-row>
        <a-col :span="24">
          <a-card title="Redis信息全集">
            <a-table :columns="columns" :data-source="dataSource" :pagination="false"></a-table>
          </a-card>
        </a-col>
      </a-row>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';

import { getCache } from './cache.api';
import type { CacheInfo } from './cache.types';
import { columns, keyColumns } from './cache.data';
import { buildCacheTrendOption, buildGaugeOption, type CacheTrendPoint } from './cache.charts';
import { useMonitorCharts, monitorTimeLabel } from '@/hooks/useMonitorCharts';

/** Redis 信息表格行 */
interface CacheInfoRow {
  description: string;
  key: string;
  value: unknown;
}

/** 未知转数值 */
const num = (v: unknown): number => {
  const n = Number(v);
  return Number.isFinite(n) ? n : 0;
};

const round2 = (v: number): number => Math.round(v * 100) / 100;

/** 字节数转可读字符串 */
const fmtBytes = (b: unknown): string => {
  const bytes = num(b);
  if (bytes <= 0) return '0';
  const units = ['B', 'KB', 'MB', 'GB', 'TB'];
  let value = bytes;
  let i = 0;
  while (value >= 1024 && i < units.length - 1) {
    value /= 1024;
    i++;
  }
  return `${value >= 100 ? Math.round(value) : round2(value)}${units[i]}`;
};

/** 使用率配色：<60 绿、60~79 琥珀、>=80 红 */
const usageColor = (v: number): string => {
  if (v < 60) return '#52c41a';
  if (v < 80) return '#faad14';
  return '#ff4d4f';
};

// ---------- 状态 ----------
const cache = ref<CacheInfo>({});

// ---------- 表格视图数据 ----------
const dataSource = ref<CacheInfoRow[]>([]);

// ---------- 仪表盘卡片配置 ----------
const maxMemoryNum = computed(() => num(cache.value.maxMemory));
const hitTotal = computed(() => num(cache.value.keyspaceHits) + num(cache.value.keyspaceMisses));

/** 命中率配色：越高越好，>=95 绿、>=80 琥珀、否则红；无查询记灰 */
const hitColor = (v: number, total: number): string => {
  if (total <= 0) return '#d9d9d9';
  if (v >= 95) return '#52c41a';
  if (v >= 80) return '#faad14';
  return '#ff4d4f';
};

/** 碎片率配色：90~130 健康（绿）、130~150 琥珀、其余红；无数据记灰 */
const fragColor = (v: number, used: number): string => {
  if (used <= 0) return '#d9d9d9';
  if (v >= 90 && v <= 130) return '#52c41a';
  if (v > 130 && v <= 150) return '#faad14';
  return '#ff4d4f';
};

const memUsage = (): number => {
  const max = maxMemoryNum.value;
  return max > 0 ? round2((num(cache.value.usedMemory) / max) * 100) : 0;
};

const connUsage = (): number => {
  const max = num(cache.value.maxClients);
  return max > 0 ? round2((num(cache.value.connectedClients) / max) * 100) : 0;
};

const hitRate = (): number => (hitTotal.value > 0 ? round2((num(cache.value.keyspaceHits) / hitTotal.value) * 100) : 0);

const fragRate = (): number => {
  const used = num(cache.value.usedMemory);
  return used > 0 ? round2((num(cache.value.usedMemoryRss) / used) * 100) : 0;
};

interface GaugeCard {
  key: string;
  title: string;
  value: () => number;
  color: () => string;
  sub: () => string;
}

const gaugeCards: GaugeCard[] = [
  {
    key: 'mem',
    title: '内存使用率',
    value: memUsage,
    color: () => (maxMemoryNum.value > 0 ? usageColor(memUsage()) : '#d9d9d9'),
    sub: () => `已用 ${cache.value.usedMemoryHuman ?? '-'} / 上限 ${maxMemoryNum.value > 0 ? fmtBytes(maxMemoryNum.value) : '未设置'}`,
  },
  {
    key: 'conn',
    title: '连接使用率',
    value: connUsage,
    color: () => (num(cache.value.maxClients) > 0 ? usageColor(connUsage()) : '#d9d9d9'),
    sub: () => `当前 ${cache.value.connectedClients ?? '-'} / 上限 ${cache.value.maxClients ?? '-'}`,
  },
  {
    key: 'hit',
    title: '缓存命中率',
    value: hitRate,
    color: () => hitColor(hitRate(), hitTotal.value),
    sub: () => `命中 ${cache.value.keyspaceHits ?? '-'} / 未命中 ${cache.value.keyspaceMisses ?? '-'}`,
  },
  {
    key: 'frag',
    title: '内存碎片率',
    value: fragRate,
    color: () => fragColor(fragRate(), num(cache.value.usedMemory)),
    sub: () => `RSS ${fmtBytes(cache.value.usedMemoryRss)} / 已用 ${cache.value.usedMemoryHuman ?? '-'}`,
  },
];

/** 图表生命周期与轮询统一由 hook 管理；fetchData 用闭包延迟引用，避免声明顺序问题 */
const {
  viewMode, paused, intervalSec, intervalOptions, trendRef, setGaugeRef, togglePause, updateCharts, pushTrendPoint,
} = useMonitorCharts<CacheTrendPoint>({
  gaugeCards: () => gaugeCards,
  buildGaugeOption: (value, color) => buildGaugeOption(value, color ?? '#d9d9d9'),
  buildTrendOption: buildCacheTrendOption,
  fetchData: () => fetchData(),
});

// ---------- 数据获取与轮询 ----------
const pushTrend = (d: CacheInfo) => {
  pushTrendPoint({
    time: monitorTimeLabel(),
    ops: num(d.instantaneousOpsPerSec),
    clients: num(d.connectedClients),
    keys: num(d.dbSize),
    memMB: round2(num(d.usedMemory) / (1024 * 1024)),
  });
};

const fetchData = async () => {
  try {
    const res = await getCache();
    cache.value = res.data ?? {};
    // 表格视图数据（重建数组，避免 concat 追加导致重复）
    dataSource.value = [
      { description: '运行模式', key: 'redis_mode', value: cache.value.mode },
      { description: '最大内存配置值', key: 'max_memory', value: cache.value.maxMemory },
      { description: '最大客户端连接数', key: 'max_clients', value: cache.value.maxClients },
      { description: '数据库大小', key: 'db_size', value: cache.value.dbSize },
    ];
    pushTrend(cache.value);
    // 增量更新：趋势图不闪烁；主题切换时 hook 内部强制重建
    updateCharts();
  } catch {
    // 拉取失败保留上一次数据，不打断轮询
  }
};
</script>

<style scoped>
.cache-monitor {
  padding: 4px;
}

.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.toolbar-label {
  margin-left: auto;
  font-size: 13px;
  color: var(--xc-text-sub);
}

.gauge-row {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 12px;
}

.gauge-card {
  background: var(--xc-bg-container);
  border: 1px solid var(--xc-border);
  border-radius: 8px;
  padding: 12px;
  text-align: center;
}

.gauge-title {
  margin: 0;
  font-size: 13px;
  color: var(--xc-text-sub);
}

.gauge-chart {
  width: 100%;
  height: 110px;
}

.gauge-sub {
  margin: 0;
  font-size: 12px;
  color: var(--xc-text-sub);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.block-card {
  margin-bottom: 12px;
}

.trend-chart {
  width: 100%;
  height: 220px;
}
</style>
