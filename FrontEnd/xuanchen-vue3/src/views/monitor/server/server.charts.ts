import * as echarts from 'echarts/core';
import { GaugeChart, LineChart } from 'echarts/charts';
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components';
import { CanvasRenderer } from 'echarts/renderers';

/**
 * 按需注册：性能监控只用到仪表盘与折线图
 * （引入方式与 views/visualization/design/chartPresets.ts 保持一致）
 */
echarts.use([GaugeChart, LineChart, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer]);

export { echarts };

import { useSettingsStore } from '@/stores';
import { getChartPalette } from '@/themes';

/**
 * 图表配色随主题切换：色值统一取自 @/themes 注册表（单一事实源）。
 * 在 option 构建函数内部调用——消费组件 watch 主题变化后重建 option 即完成联动。
 * 系列色（CPU 绿黄红等数据色）刻意不随主题，保证语义恒定。
 */
const chartPalette = () => getChartPalette(useSettingsStore().themeKey);

/** 按使用率取色：<60 绿、60~79 琥珀、>=80 红 */
export const usageColor = (value: number): string => {
  if (value < 60) return '#52c41a';
  if (value < 80) return '#faad14';
  return '#ff4d4f';
};

/** 仪表盘 option（环状进度，指针隐藏，中间显示百分比） */
export const buildGaugeOption = (value: number): any => {
  const color = usageColor(value);
  const { textSub, splitLine, axisLine, gaugeTrack } = chartPalette();
  return {
    series: [
      {
        type: 'gauge',
        startAngle: 210,
        endAngle: -30,
        min: 0,
        max: 100,
        radius: '95%',
        center: ['50%', '58%'],
        progress: { show: true, width: 10, roundCap: true, itemStyle: { color } },
        axisLine: { roundCap: true, lineStyle: { width: 10, color: [[1, gaugeTrack]] } },
        axisTick: { show: false },
        splitLine: { show: false },
        axisLabel: { show: false },
        pointer: { show: false },
        anchor: { show: false },
        title: { show: false },
        detail: {
          valueAnimation: true,
          fontSize: 20,
          fontWeight: 500,
          color,
          offsetCenter: [0, '5%'],
          formatter: '{value}%',
        },
        data: [{ value: Math.round(value * 100) / 100 }],
      },
    ],
  };
};

/** 实时趋势数据点 */
export interface TrendPoint {
  time: string;
  cpu: number;
  mem: number;
  jvm: number;
}

const TREND_SERIES = [
  { key: 'cpu' as const, name: 'CPU', color: '#1890ff' },
  { key: 'mem' as const, name: '内存', color: '#52c41a' },
  { key: 'jvm' as const, name: 'JVM', color: '#faad14' },
];

/** 实时趋势折线 option（CPU/内存/JVM 三条线，0~100%） */
export const buildTrendOption = (points: TrendPoint[]): any => {
  const { textSub, splitLine, axisLine } = chartPalette();
  return {
    tooltip: { trigger: 'axis', valueFormatter: (v: number) => `${v}%` },
    legend: { top: 0, right: 0, itemWidth: 12, itemHeight: 8, textStyle: { color: textSub, fontSize: 12 } },
    grid: { left: 40, right: 16, top: 30, bottom: 24 },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: points.map((p) => p.time),
      axisLabel: { color: textSub, fontSize: 11 },
      axisLine: { lineStyle: { color: axisLine } },
      axisTick: { show: false },
    },
    yAxis: {
      type: 'value',
      min: 0,
      max: 100,
      axisLabel: { color: textSub, fontSize: 11, formatter: '{value}%' },
      splitLine: { lineStyle: { color: splitLine } },
    },
    series: TREND_SERIES.map((s) => ({
      name: s.name,
      type: 'line',
      smooth: true,
      showSymbol: false,
      data: points.map((p) => p[s.key]),
      lineStyle: { width: 2, color: s.color },
      itemStyle: { color: s.color },
    })),
  };
};
