import * as echarts from 'echarts/core';
import { GaugeChart, LineChart } from 'echarts/charts';
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components';
import { CanvasRenderer } from 'echarts/renderers';

/**
 * 按需注册：缓存监控只用到仪表盘与折线图
 * （引入方式与 views/monitor/server/server.charts.ts 保持一致）
 */
echarts.use([GaugeChart, LineChart, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer]);

export { echarts };

const TEXT_SUB = 'rgba(0, 0, 0, 0.45)';
const SPLIT_LINE = 'rgba(0, 0, 0, 0.08)';
const AXIS_LINE = 'rgba(0, 0, 0, 0.15)';

/** 仪表盘 option（环状进度，指针隐藏，中间显示数值；颜色由调用方按语义传入） */
export const buildGaugeOption = (value: number, color: string, unit = '%'): any => {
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
          formatter: unit === '%' ? '{value}%' : '{value}',
        },
        data: [{ value: Math.round(value * 100) / 100 }],
      },
    ],
  };
};

/** 缓存实时趋势数据点 */
export interface CacheTrendPoint {
  time: string;
  ops: number;
  clients: number;
  keys: number;
  memMB: number;
}

const TREND_SERIES = [
  { key: 'ops' as const, name: 'OPS/秒', color: '#1890ff', axis: 0 },
  { key: 'clients' as const, name: '客户端连接', color: '#52c41a', axis: 0 },
  { key: 'keys' as const, name: '键数量', color: '#722ed1', axis: 0 },
  { key: 'memMB' as const, name: '内存(MB)', color: '#faad14', axis: 1 },
];

/** 缓存实时趋势折线 option：左轴计数（OPS/连接/键），右轴内存 MB */
export const buildCacheTrendOption = (points: CacheTrendPoint[]): any => ({
  tooltip: { trigger: 'axis' },
  legend: { top: 0, right: 0, itemWidth: 12, itemHeight: 8, textStyle: { color: TEXT_SUB, fontSize: 12 } },
  grid: { left: 48, right: 48, top: 30, bottom: 24 },
  xAxis: {
    type: 'category',
    boundaryGap: false,
    data: points.map((p) => p.time),
    axisLabel: { color: TEXT_SUB, fontSize: 11 },
    axisLine: { lineStyle: { color: AXIS_LINE } },
    axisTick: { show: false },
  },
  yAxis: [
    {
      type: 'value',
      name: '次数',
      nameTextStyle: { color: TEXT_SUB, fontSize: 11 },
      axisLabel: { color: TEXT_SUB, fontSize: 11 },
      splitLine: { lineStyle: { color: SPLIT_LINE } },
    },
    {
      type: 'value',
      name: 'MB',
      nameTextStyle: { color: TEXT_SUB, fontSize: 11 },
      axisLabel: { color: TEXT_SUB, fontSize: 11 },
      splitLine: { show: false },
    },
  ],
  series: TREND_SERIES.map((s) => ({
    name: s.name,
    type: 'line',
    smooth: true,
    showSymbol: false,
    yAxisIndex: s.axis,
    data: points.map((p) => p[s.key]),
    lineStyle: { width: 2, color: s.color },
    itemStyle: { color: s.color },
  })),
});
