import { reactive } from 'vue';

/** 查询参数 */
export const queryParams = reactive({
  username: undefined,
  timeRange: [],
  beginDate: undefined,
  endDate: undefined,
});

/** 查询表单项 */
export const queryFormItems = reactive([
  {
    name: 'username',
    label: '用户',
    type: 'input' as const,
    placeholder: '请输入用户名',
  },
  {
    name: 'timeRange',
    label: '配额日期',
    type: 'rangePicker' as const,
    placeholder: ['开始日期', '结束日期'],
    showTime: false,
    valueFormat: 'YYYY-MM-DD',
    displayFormat: 'YYYY-MM-DD',
  },
]);

/** 定义表格的列 */
export const columns = [
  {
    title: '#',
    dataIndex: '',
    key: 'rowIndex',
    align: 'center',
    width: 60,
    customRender: ({ index }: { index: number }) => index + 1,
  },
  { title: '用户', dataIndex: 'username', align: 'center', width: 140 },
  { title: '配额日期', dataIndex: 'quotaDate', align: 'center', width: 130 },
  { title: '已用次数', dataIndex: 'usedCount', align: 'center', width: 110 },
  { title: '当日上限', dataIndex: 'limitCount', align: 'center', width: 110 },
  { title: '额度来源', key: 'ruleScope', align: 'center', width: 110 },
  { title: '使用率', key: 'usage', align: 'center', width: 140 },
  { title: '更新时间', dataIndex: 'updateTime', align: 'left', width: 170 },
];
