import { reactive } from 'vue';
import { formatApiDateTime } from '@/utils/timeFormat';

/** 格式化后端 LocalDateTime（ISO，如 2026-11-15T03:00:00）；接口入口已统一处理，这里兜底 */
export const formatTime = (val: string | null | undefined): string => {
  if (!val) return '';
  return formatApiDateTime(val);
};

/** 调度周期展示：cron 优先，其次固定间隔，否则尽快 */
export const formatSchedule = (record: Record<string, any> | null | undefined): string => {
  if (record?.cron) return `CRON ${record.cron}`;
  if (record?.fixedDelayMs) {
    const sec = Number(record.fixedDelayMs) / 1000;
    return `每 ${sec} 秒`;
  }
  return '尽快（无 cron）';
};

/** 最近一次执行状态文案（1 成功 2 失败 3 超时 4 跳过） */
export const lastStatusText = (val: number | null | undefined): string => {
  switch (val) {
    case 1: return '成功';
    case 2: return '失败';
    case 3: return '超时';
    case 4: return '跳过';
    default: return '—';
  }
};

/** 最近一次执行状态标签色（中性色用自定义 hex，a-tag 无 default 规则） */
export const lastStatusColor = (val: number | null | undefined): string => {
  switch (val) {
    case 1: return 'green';
    case 2: return 'red';
    case 3: return 'volcano';
    default: return '#8c8c8c';
  }
};

/** 执行日志触发类型文案（1 定时 2 手动 3 重试） */
export const triggerTypeText = (val: number | null | undefined): string => {
  switch (val) {
    case 1: return '定时';
    case 2: return '手动';
    case 3: return '重试';
    default: return '—';
  }
};

/** 执行日志状态文案（0 运行中 1 成功 2 失败 3 超时 4 跳过） */
export const logStatusText = (val: number | null | undefined): string => {
  switch (val) {
    case 0: return '运行中';
    case 1: return '成功';
    case 2: return '失败';
    case 3: return '超时';
    case 4: return '跳过';
    default: return '—';
  }
};

/** 执行日志状态标签色 */
export const logStatusColor = (val: number | null | undefined): string => {
  switch (val) {
    case 0: return 'processing';
    case 1: return 'green';
    case 2: return 'red';
    case 3: return 'volcano';
    default: return '#8c8c8c';
  }
};

/** 任务查询参数（与后端 SysJob 查询字段对齐；select 用 undefined 表示全部，axios 会剔除） */
export const queryParams = reactive({
  jobCode: '',
  jobName: '',
  jobGroup: undefined as string | undefined,
  enabled: undefined as number | undefined,
});

export const queryFormItems = reactive([
  { name: 'jobCode', label: '任务编码', type: 'input' as const, placeholder: '请输入任务编码' },
  { name: 'jobName', label: '任务名称', type: 'input' as const, placeholder: '请输入任务名称' },
  {
    name: 'jobGroup', label: '分组', type: 'select' as const, placeholder: '请选择分组',
    options: [
      { label: 'system', value: 'system' },
      { label: 'business', value: 'business' },
      { label: 'file', value: 'file' },
      { label: 'api', value: 'api' },
      { label: 'cache', value: 'cache' },
    ],
  },
  {
    name: 'enabled', label: '状态', type: 'select' as const, placeholder: '请选择状态',
    options: [
      { label: '启用', value: 1 },
      { label: '停用', value: 0 },
    ],
  },
]);

/** 任务列表列定义（scheduleDesc 为展示列，由 bodyCell 渲染）
 *  左侧 # / 任务编码 / 任务名称 连续 fixed:'left'，右侧操作列 fixed:'right'；
 *  XCListPage 按列宽合计生成 scroll.x，横向滚动时两侧保持不动。 */
export const columnsIndex = [
  {
    title: '#', dataIndex: '', key: 'rowIndex', align: 'center', width: 60, fixed: 'left' as const,
    customRender: ({ index }: { index: number }) => index + 1,
  },
  { title: '任务编码', dataIndex: 'jobCode', align: 'left', width: 150, fixed: 'left' as const },
  { title: '任务名称', dataIndex: 'jobName', align: 'left', width: 170, fixed: 'left' as const },
  { title: '分组', dataIndex: 'jobGroup', align: 'center', width: 90 },
  { title: '调度周期', dataIndex: 'scheduleDesc', align: 'left', width: 180 },
  { title: '状态', dataIndex: 'enabled', align: 'center', width: 80 },
  { title: '下次执行', dataIndex: 'nextRunTime', align: 'center', width: 165 },
  { title: '最近执行', dataIndex: 'lastRunTime', align: 'center', width: 165 },
  { title: '最近状态', dataIndex: 'lastStatus', align: 'center', width: 90 },
  { title: '失败次数', dataIndex: 'failCount', align: 'center', width: 90 },
  { title: '死信', dataIndex: 'deadFlag', align: 'center', width: 70 },
  { title: '操作', dataIndex: 'operation', align: 'center', width: 330, fixed: 'right' as const },
];

/** 日志查询参数 */
export const logQueryParams = reactive({
  jobCode: undefined as string | undefined,
  status: undefined as number | undefined,
});

export const logQueryFormItems = reactive([
  { name: 'jobCode', label: '任务编码', type: 'input' as const, placeholder: '请输入任务编码' },
  {
    name: 'status', label: '状态', type: 'select' as const, placeholder: '请选择状态',
    options: [
      { label: '成功', value: 1 },
      { label: '失败', value: 2 },
      { label: '超时', value: 3 },
      { label: '跳过', value: 4 },
    ],
  },
]);

/** 执行日志列定义 */
export const columnsLog = [
  {
    title: '#', dataIndex: '', key: 'rowIndex', align: 'center', width: 60,
    customRender: ({ index }: { index: number }) => index + 1,
  },
  { title: '任务编码', dataIndex: 'jobCode', align: 'left', width: 150 },
  { title: '触发类型', dataIndex: 'triggerType', align: 'center', width: 90 },
  { title: '状态', dataIndex: 'status', align: 'center', width: 90 },
  { title: '开始时间', dataIndex: 'startTime', align: 'center', width: 165 },
  { title: '结束时间', dataIndex: 'endTime', align: 'center', width: 165 },
  { title: '耗时(秒)', dataIndex: 'durationMs', align: 'center', width: 100 },
  { title: '错误信息', dataIndex: 'errorMsg', align: 'left', ellipsis: true },
];
