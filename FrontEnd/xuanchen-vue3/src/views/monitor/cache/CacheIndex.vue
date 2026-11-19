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
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue';

import { useSettingsStore } from '@/stores';
import { getCache } from './cache.api';
import type { CacheInfo } from './cache.types';
import { columns, keyColumns } from './cache.data';
import { buildCacheTrendOption, buildGaugeOption, echarts, type CacheTrendPoint } from './cache.charts';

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
const viewMode = ref<'chart' | 'table'>('chart');
const paused = ref(false);
const intervalSec = ref(5);
const intervalOptions = [
  { label: '5 秒', value: 5 },
  { label: '10 秒', value: 10 },
  { label: '30 秒', value: 30 },
];

/** 趋势缓冲：5s 间隔 × 60 点 = 最近 5 分钟（纯数据，无需响应式） */
const MAX_POINTS = 60;
let history: CacheTrendPoint[] = [];

// ---------- 表格视图数据 ----------
const dataSource = ref<CacheInfoRow[]>([]);

// ---------- 图表实例 ----------
const trendRef = ref<HTMLDivElement | null>(null);
const gaugeEls = new Map<string, HTMLElement>();
let trendChart: any = null;
const gaugeCharts = new Map<string, any>();
let observer: ResizeObserver | null = null;

const setGaugeRef = (key: string, el: unknown) => {
  const dom = el as HTMLElement | null;
  if (dom) gaugeEls.set(key, dom);
  else gaugeEls.delete(key);
};

const initCharts = () => {
  gaugeEls.forEach((el, key) => {
    if (!gaugeCharts.has(key)) {
      gaugeCharts.set(key, echarts.init(el));
    }
  });
  if (trendRef.value && !trendChart) {
    trendChart = echarts.init(trendRef.value);
  }
  if (!observer) {
    observer = new ResizeObserver(() => {
      gaugeCharts.forEach((c) => c?.resize());
      trendChart?.resize();
    });
    gaugeEls.forEach((el) => observer?.observe(el));
    if (trendRef.value) observer.observe(trendRef.value);
  }
};

const disposeCharts = () => {
  observer?.disconnect();
  observer = null;
  gaugeCharts.forEach((c) => c?.dispose());
  gaugeCharts.clear();
  trendChart?.dispose();
  trendChart = null;
};

const updateCharts = () => {
  gaugeCards.forEach((card) => {
    const chart = gaugeCharts.get(card.key);
    chart?.setOption(buildGaugeOption(card.value(), card.color()), true);
  });
  trendChart?.setOption(buildCacheTrendOption(history), true);
};

// 图表配色随主题切换：墨夜等暗色主题下文字/网格换亮色系（见 cache.charts.ts chartPalette）
const settingsStore = useSettingsStore();
watch(() => settingsStore.themeKey, () => updateCharts());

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

// ---------- 数据获取与轮询 ----------
const pad = (n: number) => String(n).padStart(2, '0');

const pushTrend = (d: CacheInfo) => {
  const now = new Date();
  history.push({
    time: `${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`,
    ops: num(d.instantaneousOpsPerSec),
    clients: num(d.connectedClients),
    keys: num(d.dbSize),
    memMB: round2(num(d.usedMemory) / (1024 * 1024)),
  });
  if (history.length > MAX_POINTS) history.shift();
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
    updateCharts();
  } catch {
    // 拉取失败保留上一次数据，不打断轮询
  }
};

// 轮询间隔不低于 5s：Redis INFO 采集与键扫描有一定开销，避免高频请求
let timer: number | undefined;
const startTimer = () => {
  stopTimer();
  timer = window.setInterval(fetchData, intervalSec.value * 1000);
};
const stopTimer = () => {
  if (timer) {
    clearInterval(timer);
    timer = undefined;
  }
};

const togglePause = () => {
  paused.value = !paused.value;
  if (paused.value) {
    stopTimer();
  } else {
    fetchData();
    startTimer();
  }
};

watch(intervalSec, () => {
  if (!paused.value) startTimer();
});

onMounted(() => {
  nextTick(() => {
    initCharts();
    // 图表先画空坐标，轮询首帧返回后填充
    trendChart?.setOption(buildCacheTrendOption(history), true);
    gaugeCards.forEach((card) => gaugeCharts.get(card.key)?.setOption(buildGaugeOption(0, '#d9d9d9'), true));
  });
  fetchData();
  startTimer();
});

onBeforeUnmount(() => {
  stopTimer();
  disposeCharts();
});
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
