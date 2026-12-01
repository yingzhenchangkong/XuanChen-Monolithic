import { reactive } from 'vue';
import type { SelectOption } from '@/types/api';
import { accountOptionFilter } from '@/views/system/account/account.api';

/** 查询参数 */
export const queryParams = reactive<{
  username?: string;
  engine?: string;
  success?: string;
  timeRange: string[];
  beginTime?: string;
  endTime?: string;
}>({
  username: undefined,
  engine: undefined,
  success: undefined,
  timeRange: [],
  beginTime: undefined,
  endTime: undefined,
});

/** 成功状态选项：用字符串值，后端 Spring 可将 "true"/"false" 绑定到 Boolean */
export const STATUS_OPTIONS: SelectOption[] = [
  { label: '成功', value: 'true' },
  { label: '失败', value: 'false' },
];

/** 引擎选项（与后端默认轮询池一致） */
export const ENGINE_OPTIONS: SelectOption[] = [
  { label: 'bing', value: 'bing' },
  { label: 'sogou', value: 'sogou' },
  { label: '360search', value: '360search' },
  { label: 'mojeek', value: 'mojeek' },
  { label: 'yandex', value: 'yandex' },
  { label: 'startpage', value: 'startpage' },
];

/** 查询表单项 */
export const queryFormItems = reactive([
  {
    name: 'username',
    label: '操作人',
    type: 'select' as const,
    placeholder: '请选择操作人',
    width: '180px',
    options: [] as SelectOption[],
    showSearch: true,
    filterOption: accountOptionFilter,
  },
  {
    name: 'engine',
    label: '引擎',
    type: 'select' as const,
    placeholder: '请选择引擎',
    width: '140px',
    options: ENGINE_OPTIONS,
  },
  {
    name: 'success',
    label: '结果',
    type: 'select' as const,
    placeholder: '全部',
    width: '100px',
    options: STATUS_OPTIONS,
  },
  {
    name: 'timeRange',
    label: '检索时间',
    type: 'rangePicker' as const,
    placeholder: ['开始时间', '结束时间'],
    showTime: true,
    valueFormat: 'YYYY-MM-DD HH:mm:ss',
    displayFormat: 'YYYY-MM-DD HH:mm:ss',
  },
]);

/** 明细表列 */
export const attemptColumns = [
  { title: '引擎', dataIndex: 'engine', align: 'center' as const, width: 110 },
  { title: '状态', dataIndex: 'status', align: 'center' as const, width: 120 },
  { title: 'HTTP', dataIndex: 'httpStatus', align: 'center' as const, width: 80 },
  { title: '条数', dataIndex: 'resultCount', align: 'center' as const, width: 70 },
  { title: '耗时(ms)', dataIndex: 'costMs', align: 'center' as const, width: 90 },
  { title: 'Top URL', dataIndex: 'topUrls', align: 'left' as const, ellipsis: true },
  { title: '错误', dataIndex: 'errorMsg', align: 'left' as const, ellipsis: true },
];

/** 统计表列：引擎失败 TOP */
export const engineStatColumns = [
  { title: '引擎', dataIndex: 'engine', key: 'engine' },
  { title: '次数', dataIndex: 'calls', key: 'calls' },
  { title: '失败', dataIndex: 'fails', key: 'fails' },
  { title: '平均耗时(ms)', dataIndex: 'avgMs', key: 'avgMs' },
];

/** 统计表列：活跃用户 TOP */
export const userStatColumns = [
  { title: '用户', dataIndex: 'username', key: 'username' },
  { title: '次数', dataIndex: 'calls', key: 'calls' },
];

/** 统计表列：按天趋势 */
export const trendColumns = [
  { title: '日期', dataIndex: 'date', key: 'date' },
  { title: '次数', dataIndex: 'calls', key: 'calls' },
  { title: '成功', dataIndex: 'successes', key: 'successes' },
  { title: '平均耗时(ms)', dataIndex: 'avgMs', key: 'avgMs' },
];

/** 定义表格的列 */
export const columns = [
  {
    title: '#',
    dataIndex: '',
    key: 'rowIndex',
    align: 'center' as const,
    width: 60,
    customRender: ({ index }: { index: number }) => index + 1,
  },
  { title: '操作人', dataIndex: 'username', align: 'center' as const, width: 100 },
  { title: '原始问题', dataIndex: 'question', align: 'left' as const, ellipsis: true },
  { title: '检索词', dataIndex: 'searchQuery', align: 'left' as const, ellipsis: true },
  { title: '结果', dataIndex: 'success', align: 'center' as const, width: 80 },
  { title: '条数', dataIndex: 'resultCount', align: 'center' as const, width: 70 },
  { title: '引擎数', dataIndex: 'engineCount', align: 'center' as const, width: 75 },
  { title: '失败数', dataIndex: 'failCount', align: 'center' as const, width: 75 },
  { title: '缓存', dataIndex: 'cacheHit', align: 'center' as const, width: 70 },
  { title: '耗时(ms)', dataIndex: 'totalMs', align: 'center' as const, width: 90 },
  { title: 'traceId', dataIndex: 'traceId', align: 'left' as const, width: 130, ellipsis: true },
  { title: '检索时间', dataIndex: 'createTime', align: 'left' as const, width: 170 },
  { title: '操作', dataIndex: 'operation', key: 'operation', align: 'center' as const, width: 70, fixed: 'right' as const },
];
