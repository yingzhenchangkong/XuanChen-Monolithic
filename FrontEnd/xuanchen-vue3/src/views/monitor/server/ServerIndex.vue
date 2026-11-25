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
          <a-card :title="hasPartitions ? '磁盘分区明细' : '磁盘明细'" size="small" class="block-card">
            <template v-if="diskList.length">
              <div v-for="d in diskList" :key="`${d.scope}-${d.path || d.name}`" class="disk-item">
                <div class="disk-head">
                  <span>{{ d.name }}<span v-if="d.path" class="disk-path"> {{ d.path }}{{ d.type ? ` · ${d.type}` : '' }}</span></span>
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
import { computed, ref } from 'vue';

import { getServerInfoApi } from './server.api';
import type { ServerInfo } from './server.types';
import { columns } from './server.data';
import { buildGaugeOption, buildTrendOption, usageColor, type TrendPoint } from './server.charts';
import { useMonitorCharts, monitorTimeLabel } from '@/hooks/useMonitorCharts';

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

// ---------- 表格视图数据 ----------
const dataSourceCPU = ref<ServerInfoRow[]>([]);
const dataSourceMemory = ref<ServerInfoRow[]>([]);
const dataSourceDisk = ref<ServerInfoRow[]>([]);
const dataSourceJVM = ref<ServerInfoRow[]>([]);

// ---------- 仪表盘卡片配置 ----------
/** 磁盘整体使用率：只汇总物理磁盘(scope=disk)，避免把分区明细重复计入；无汇总行时回退全量（兼容旧后端） */
const diskOverall = computed(() => {
  const all = info.value?.diskInfos ?? [];
  const disks = all.filter((d) => d.scope === 'disk');
  const rows = disks.length ? disks : all;
  let used = 0;
  let total = 0;
  rows.forEach((d) => {
    total += Number(d.total) || 0;
    used += Number(d.used) || 0;
  });
  return { pct: total > 0 ? pct((used / total) * 100) : 0, used, total };
});

/** 全部磁盘行（含物理盘汇总与分区明细） */
const allDiskRows = computed(() =>
  (info.value?.diskInfos ?? []).map((d) => ({
    scope: d.scope || 'disk',
    name: d.name || '-',
    path: d.path || '',
    type: d.type || '',
    total: Number(d.total) || 0,
    used: Number(d.used) || 0,
    free: Number(d.free) || 0,
    usagePct: pct(d.usage),
  })),
);

/** 磁盘明细卡片优先展示各分区；后端无分区数据时回退为物理盘汇总 */
const diskList = computed(() => {
  const partitions = allDiskRows.value.filter((d) => d.scope === 'partition');
  return partitions.length ? partitions : allDiskRows.value;
});
const hasPartitions = computed(() => allDiskRows.value.some((d) => d.scope === 'partition'));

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
    value: () => diskOverall.value.pct,
    sub: () => {
      const d = diskOverall.value;
      return `已用 ${d.used}G / 总 ${d.total}G`;
    },
  },
];

/** 图表生命周期与轮询统一由 hook 管理；fetchData 用闭包延迟引用，避免声明顺序问题 */
const {
  viewMode, paused, intervalSec, intervalOptions, trendRef, setGaugeRef, togglePause, updateCharts, pushTrendPoint,
} = useMonitorCharts<TrendPoint>({
  gaugeCards: () => gaugeCards,
  // server 的仪表盘配色由 option 内部按使用率计算，无需传入 color
  buildGaugeOption: (value) => buildGaugeOption(value),
  buildTrendOption,
  fetchData: () => fetchData(),
});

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
  // 物理盘汇总 + 各分区明细都平铺展示，用「口径」区分，避免总量与各分区混淆
  dataSourceDisk.value =
    data.diskInfos?.flatMap((item) => {
      const isPart = item.scope === 'partition';
      const rows: ServerInfoRow[] = [
        { description: '口径', value: isPart ? '分区' : '物理磁盘汇总' },
        { description: isPart ? '分区盘符' : '磁盘名称', value: item.name },
      ];
      if (item.path) rows.push({ description: '挂载点', value: item.path });
      if (item.type) rows.push({ description: '类型', value: item.type });
      rows.push(
        { description: '总容量(G)', value: item.total },
        { description: '剩余容量(G)', value: item.free },
        { description: '已用容量(G)', value: item.used },
        { description: '使用率', value: `${pct(item.usage)}%` },
      );
      return rows;
    }) ?? [];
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

const pushTrend = (data: ServerInfo) => {
  pushTrendPoint({
    time: monitorTimeLabel(),
    cpu: pct(data.cpuUsed),
    mem: pct(data.memUsage),
    jvm: pct(data.jvmUsage),
  });
};

const fetchData = async () => {
  try {
    const res = await getServerInfoApi();
    info.value = res.data;
    fillTableData(res.data);
    pushTrend(res.data);
    // 增量更新：趋势图不闪烁；主题切换时 hook 内部强制重建
    updateCharts();
  } catch {
    // 拉取失败保留上一次数据，不打断轮询
  }
};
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

.disk-path {
  color: var(--xc-text-sub);
  font-size: 12px;
}

.disk-sub {
  margin: 2px 0 0;
  font-size: 12px;
  color: var(--xc-text-sub);
}
</style>
