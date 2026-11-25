import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import * as echarts from 'echarts/core';
import { GaugeChart, LineChart } from 'echarts/charts';
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components';
import { CanvasRenderer } from 'echarts/renderers';

import { useSettingsStore } from '@/stores';

// 仪表盘 + 折线图按需注册（与 views/monitor/*/*.charts.ts 同源，重复 use 幂等）
echarts.use([GaugeChart, LineChart, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer]);

/** 监控仪表盘卡片定义 */
export interface MonitorGaugeCard {
  key: string;
  value: () => number;
  color?: () => string;
  sub: () => string;
}

export interface UseMonitorChartsOptions<T> {
  /** 仪表盘卡片（getter 形式，避免依赖页面状态的初始化顺序） */
  gaugeCards: () => MonitorGaugeCard[];
  /** 构建仪表盘 option：color 由卡片可选提供 */
  buildGaugeOption: (value: number, color?: string) => any;
  /** 构建趋势 option */
  buildTrendOption: (history: T[]) => any;
  /** 拉取数据并填充趋势缓冲；由页面实现（表格数据也在此填充） */
  fetchData: () => Promise<void>;
  /** 趋势缓冲点数上限，默认 60（5s × 60 = 5 分钟） */
  maxPoints?: number;
  /** 默认刷新间隔秒数 */
  defaultIntervalSec?: number;
}

/**
 * 系统监控 / 缓存监控共用的图表生命周期与轮询逻辑。
 * 轮询时 setOption 走增量合并（不传 notMerge=true），避免趋势图每 5 秒全量重绘闪烁；
 * 主题切换时强制重建（配色整体变化，必须清空旧 option）。
 */
export const useMonitorCharts = <T>(opts: UseMonitorChartsOptions<T>) => {
  const maxPoints = opts.maxPoints ?? 60;
  const viewMode = ref<'chart' | 'table'>('chart');
  const paused = ref(false);
  const intervalSec = ref(opts.defaultIntervalSec ?? 5);
  const intervalOptions = [
    { label: '5 秒', value: 5 },
    { label: '10 秒', value: 10 },
    { label: '30 秒', value: 30 },
  ];

  /** 趋势缓冲：纯数据，不进响应式，避免每个点触发组件更新 */
  let history: T[] = [];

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
      if (!gaugeCharts.has(key)) gaugeCharts.set(key, echarts.init(el));
    });
    if (trendRef.value && !trendChart) trendChart = echarts.init(trendRef.value);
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

  /** force=true 用于主题切换/首帧，正常轮询走增量合并 */
  const updateCharts = (force = false) => {
    opts.gaugeCards().forEach((card) => {
      const chart = gaugeCharts.get(card.key);
      chart?.setOption(opts.buildGaugeOption(card.value(), card.color?.()), force);
    });
    trendChart?.setOption(opts.buildTrendOption(history), force);
  };

  const settingsStore = useSettingsStore();
  watch(() => settingsStore.themeKey, () => updateCharts(true));

  /** 追加趋势点（页面 fetchData 内调用），超出容量丢弃最旧点 */
  const pushTrendPoint = (point: T) => {
    history.push(point);
    if (history.length > maxPoints) history.shift();
  };

  // ---------- 轮询 ----------
  let timer: number | undefined;
  const stopTimer = () => {
    if (timer) {
      clearInterval(timer);
      timer = undefined;
    }
  };
  const startTimer = () => {
    stopTimer();
    timer = window.setInterval(() => void opts.fetchData(), intervalSec.value * 1000);
  };

  const togglePause = () => {
    paused.value = !paused.value;
    if (paused.value) {
      stopTimer();
    } else {
      void opts.fetchData();
      startTimer();
    }
  };

  watch(intervalSec, () => {
    if (!paused.value) startTimer();
  });

  onMounted(() => {
    nextTick(() => {
      initCharts();
      // 首帧画空坐标，轮询返回后增量填充
      updateCharts(true);
    });
    void opts.fetchData();
    startTimer();
  });

  onBeforeUnmount(() => {
    stopTimer();
    disposeCharts();
  });

  return {
    viewMode, paused, intervalSec, intervalOptions,
    trendRef, setGaugeRef, togglePause, updateCharts, pushTrendPoint,
  };
};

/** 趋势图时间标签：HH:mm:ss */
export const monitorTimeLabel = (d = new Date()): string => {
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`;
};
