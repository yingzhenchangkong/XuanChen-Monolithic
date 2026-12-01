import { reactive } from 'vue';
import type { SelectOption } from '@/types/api';
import { accountOptionFilter } from '@/views/system/account/account.api';
/** 查询参数 */
export const queryParams = reactive({
  userName: undefined,
  timeRange: [],
  beginTime: undefined,
  endTime: undefined,
  status: undefined,
})
/** 查询参数 */
export const queryFormItems = reactive([
  {
    name: 'userName',
    label: '用户名',
    type: 'select' as const,
    placeholder: '请选择用户名',
    width: '180px',
    options: [] as SelectOption[],
    showSearch: true,
    filterOption: accountOptionFilter,
  },
  {
    name: 'timeRange',
    label: '时间范围',
    type: 'rangePicker' as const,
    placeholder: ['开始日期', '结束日期'],
    showTime: false,
    valueFormat: 'YYYY-MM-DD',
    displayFormat: 'YYYY-MM-DD',
  },
  {
    name: 'status',
    label: '状态',
    type: 'select' as const,
    placeholder: '请选择状态',
    options: [] as SelectOption[],
    fieldNames: {
      label: 'dictItemText',
      value: 'dictItemValue'
    },
    showSearch: true,
    optionFilterProp: 'dictItemText',
  }
]);

/** 定义表格的列 列表页*/
export const columns = [
  {
    title: '#',
    dataIndex: '',
    key: 'rowIndex',
    align: 'center',
    width: 60,
    customRender:
      ({ index }: { index: number }) => index + 1,
  },
  {
    title: '操作用户',
    dataIndex: 'userName_dictText',
    align: 'left',
    width: 100
  },
  {
    title: '模块',
    dataIndex: 'module',
    align: 'left',
    width: 80
  },
  {
    title: '操作时间',
    dataIndex: 'operationTime',
    align: 'left',
    width: 100
  },
  {
    title: '操作类型',
    dataIndex: 'operationType',
    align: 'left',
    width: 80
  },
  {
    title: '请求URL',
    dataIndex: 'requestUrl',
    align: 'left',
    ellipsis: true,
    width: 150
  },
  {
    title: '请求参数',
    dataIndex: 'requestParams',
    align: 'left',
    ellipsis: true,
    width: 150
  },
  {
    title: 'IP地址',
    dataIndex: 'ipAddress',
    align: 'left',
    width: 120
  },
  {
    title: '状态',
    dataIndex: 'status',
    align: 'left',
    width: 80
  },
  {
    title: '操作描述',
    dataIndex: 'description',
    align: 'left'
  }
];