<template>
  <div class="server-monitor">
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

      <a-row :gutter="12">
        <a-col :xs="24" :lg="14">
          <a-card title="磁盘明细" size="small" class="block-card">
            <template v-if="diskList.length">
              <div v-for="d in diskList" :key="d.name" class="disk-item">
                <div class="disk-head">
                  <span>{{ d.name }}</span>
                  <span :style="{ color: usageColor(d.usagePct) }">{{ d.usagePct }}%</span>
                </div>
                <a-progress
                  :percent="d.usagePct"
                  :show-info="false"
                  :stroke-color="usageColor(d.usagePct)"
                  size="small"
                />
                <p class="disk-sub">已用 {{ d.used }}G · 剩余 {{ d.free }}G / 总 {{ d.total }}G</p>
              </div>
            </template>
            <a-empty v-else description="暂无磁盘数据" />
          </a-card>
        </a-col>
        <a-col :xs="24" :lg="10">
          <a-card title="系统信息" size="small" class="block-card">
            <a-descriptions :column="1" size="small">
              <a-descriptions-item label="服务器名">{{ info?.computerName || '-' }}</a-descriptions-item>
              <a-descriptions-item label="操作系统">{{ info?.osName || '-' }}</a-descriptions-item>
              <a-descriptions-item label="JVM">{{ jvmLabel }}</a-descriptions-item>
              <a-descriptions-item label="工作目录">{{ info?.userDir || '-' }}</a-descriptions-item>
            </a-descriptions>
          </a-card>
        </a-col>
      </a-row>
    </div>

    <!-- 表格视图（原样式保留） -->
    <div v-show="viewMode === 'table'">
      <a-tabs defaultActiveKey="1">
        <a-tab-pane key="1" tab="CPU信息">
          <a-table :columns="columns" :data-source="dataSourceCPU" :pagination="false"></a-table>
        </a-tab-pane>
        <a-tab-pane key="2" tab="内存信息">
          <a-table :columns="columns" :data-source="dataSourceMemory" :pagination="false"></a-table>
        </a-tab-pane>
        <a-tab-pane key="3" tab="磁盘信息">
          <a-table :columns="columns" :data-source="dataSourceDisk" :pagination="false"></a-table>
        </a-tab-pane>
        <a-tab-pane key="4" tab="JVM信息">
          <a-table :columns="columns" :data-source="dataSourceJVM" :pagination="false"></a-table>
        </a-tab-pane>
      </a-tabs>
    </div>
  </div>
</template>
<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue';

import { useSettingsStore } from '@/stores';
import { getServerInfoApi } from './server.api';
import type { ServerInfo } from './server.types';
import { columns } from './server.data';
import { buildGaugeOption, buildTrendOption, echarts, usageColor, type TrendPoint } from './server.charts';

/** 监控信息表格行 */
interface ServerInfoRow {
  description: string;
  value: unknown;
}

/** 未知转百分比数值 */
const pct = (v: unknown): number => {
  const n = Number(v);
  return Number.isFinite(n) ? Math.round(n * 100) / 100 : 0;
};

// ---------- 状态 ----------
const info = ref<ServerInfo>();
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
let history: TrendPoint[] = [];

// ---------- 表格视图数据 ----------
const dataSourceCPU = ref<ServerInfoRow[]>([]);
const dataSourceMemory = ref<ServerInfoRow[]>([]);
const dataSourceDisk = ref<ServerInfoRow[]>([]);
const dataSourceJVM = ref<ServerInfoRow[]>([]);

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
    chart?.setOption(buildGaugeOption(card.value()), true);
  });
  trendChart?.setOption(buildTrendOption(history), true);
};

// 图表配色随主题切换：墨夜等暗色主题下文字/网格换亮色系（见 server.charts.ts chartPalette）
const settingsStore = useSettingsStore();
watch(() => settingsStore.themeKey, () => updateCharts());

// ---------- 仪表盘卡片配置 ----------
/** 磁盘整体使用率：汇总各盘 已用/总容量 */
const diskOverall = (): { pct: number; used: number; total: number } => {
  let used = 0;
  let total = 0;
  info.value?.diskInfos?.forEach((d) => {
    total += Number(d.total) || 0;
    used += Number(d.used) || 0;
  });
  return { pct: total > 0 ? pct((used / total) * 100) : 0, used, total };
};

const diskList = computed(() =>
  (info.value?.diskInfos ?? []).map((d) => ({
    name: d.name || '-',
    total: Number(d.total) || 0,
    used: Number(d.used) || 0,
    free: Number(d.free) || 0,
    usagePct: pct(d.usage),
  })),
);

const jvmLabel = computed(() => {
  const d = info.value;
  if (!d?.jvmName && !d?.jvmVersion) return '-';
  return `${d.jvmName ?? ''} ${d.jvmVersion ?? ''}`.trim();
});

const gaugeCards = [
  {
    key: 'cpu',
    title: 'CPU 使用率',
    value: () => pct(info.value?.cpuUsed),
    sub: () => `${info.value?.cpuNum ?? '-'} 核心 · 空闲 ${pct(info.value?.cpuFree)}%`,
  },
  {
    key: 'mem',
    title: '内存使用率',
    value: () => pct(info.value?.memUsage),
    sub: () => `已用 ${info.value?.usedMem ?? '-'}G / 总 ${info.value?.totalMem ?? '-'}G`,
  },
  {
    key: 'jvm',
    title: 'JVM 使用率',
    value: () => pct(info.value?.jvmUsage),
    sub: () => `已用 ${info.value?.jvmUsed ?? '-'}M / 总 ${info.value?.jvmTotal ?? '-'}M`,
  },
  {
    key: 'disk',
    title: '磁盘使用率',
    value: () => diskOverall().pct,
    sub: () => {
      const d = diskOverall();
      return `已用 ${d.used}G / 总 ${d.total}G`;
    },
  },
];

// ---------- 数据获取与轮询 ----------
/** 填充表格视图数据（原逻辑保留） */
const fillTableData = (data: ServerInfo) => {
  dataSourceCPU.value = [
    { description: 'CPU核心数', value: data.cpuNum },
    { description: 'CPU使用率', value: data.cpuUsed },
    { description: 'CPU系统使用率', value: data.cpuSys },
    { description: 'CPU剩余率', value: data.cpuFree },
  ];
  dataSourceMemory.value = [
    { description: '总内存(G)', value: data.totalMem },
    { description: '已用内存(G)', value: data.usedMem },
    { description: '剩余内存(G)', value: data.freeMem },
    { description: '内存使用率', value: data.memUsage },
  ];
  dataSourceDisk.value =
    data.diskInfos?.flatMap((item) => [
      { description: '磁盘名称', value: item.name },
      { description: '磁盘总容量(G)', value: item.total },
      { description: '磁盘剩余容量(G)', value: item.free },
      { description: '磁盘已用容量(G)', value: item.used },
      { description: '磁盘使用率', value: item.usage },
    ]) ?? [];
  dataSourceJVM.value = [
    { description: 'JVM名称', value: data.jvmName },
    { description: 'JVM版本', value: data.jvmVersion },
    { description: 'JVM总内存(M)', value: data.jvmTotal },
    { description: 'JVM最大内存(M)', value: data.jvmMax },
    { description: 'JVM空闲内存(M)', value: data.jvmFree },
    { description: 'JVM已用内存(M)', value: data.jvmUsed },
    { description: 'JVM使用率', value: data.jvmUsage },
  ];
};

const pad = (n: number) => String(n).padStart(2, '0');

const pushTrend = (data: ServerInfo) => {
  const now = new Date();
  history.push({
    time: `${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`,
    cpu: pct(data.cpuUsed),
    mem: pct(data.memUsage),
    jvm: pct(data.jvmUsage),
  });
  if (history.length > MAX_POINTS) history.shift();
};

const fetchData = async () => {
  try {
    const res = await getServerInfoApi();
    info.value = res.data;
    fillTableData(res.data);
    pushTrend(res.data);
    updateCharts();
  } catch {
    // 拉取失败保留上一次数据，不打断轮询
  }
};

// 轮询间隔不低于 5s：后端采集 CPU 有 1s sleep，请求本身就耗时约 1s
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
    trendChart?.setOption(buildTrendOption(history), true);
    gaugeCards.forEach((card) => gaugeCharts.get(card.key)?.setOption(buildGaugeOption(0), true));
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
.server-monitor {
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

.disk-item {
  margin-bottom: 14px;
}

.disk-item:last-child {
  margin-bottom: 0;
}

.disk-head {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  margin-bottom: 2px;
}

.disk-sub {
  margin: 2px 0 0;
  font-size: 12px;
  color: var(--xc-text-sub);
}
</style>
