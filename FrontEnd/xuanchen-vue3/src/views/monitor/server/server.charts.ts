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

/** 亮色管理页文本色 */
const TEXT_MAIN = 'rgba(0, 0, 0, 0.85)';
const TEXT_SUB = 'rgba(0, 0, 0, 0.45)';
const SPLIT_LINE = 'rgba(0, 0, 0, 0.08)';
const AXIS_LINE = 'rgba(0, 0, 0, 0.15)';

/** 按使用率取色：<60 绿、60~79 琥珀、>=80 红 */
export const usageColor = (value: number): string => {
  if (value < 60) return '#52c41a';
  if (value < 80) return '#faad14';
  return '#ff4d4f';
};

/** 仪表盘 option（环状进度，指针隐藏，中间显示百分比） */
export const buildGaugeOption = (value: number): any => {
  const color = usageColor(value);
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
        axisLine: { roundCap: true, lineStyle: { width: 10, color: [[1, 'rgba(0, 0, 0, 0.06)']] } },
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
export const buildTrendOption = (points: TrendPoint[]): any => ({
  tooltip: { trigger: 'axis', valueFormatter: (v: number) => `${v}%` },
  legend: { top: 0, right: 0, itemWidth: 12, itemHeight: 8, textStyle: { color: TEXT_SUB, fontSize: 12 } },
  grid: { left: 40, right: 16, top: 30, bottom: 24 },
  xAxis: {
    type: 'category',
    boundaryGap: false,
    data: points.map((p) => p.time),
    axisLabel: { color: TEXT_SUB, fontSize: 11 },
    axisLine: { lineStyle: { color: AXIS_LINE } },
    axisTick: { show: false },
  },
  yAxis: {
    type: 'value',
    min: 0,
    max: 100,
    axisLabel: { color: TEXT_SUB, fontSize: 11, formatter: '{value}%' },
    splitLine: { lineStyle: { color: SPLIT_LINE } },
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
});

export { TEXT_MAIN };
