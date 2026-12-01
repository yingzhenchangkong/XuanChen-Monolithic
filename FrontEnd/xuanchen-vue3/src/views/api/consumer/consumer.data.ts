/** 接入方列表页配置（ConsumerList.vue） */
import { reactive } from 'vue';

/** 查询参数（字段名对应后端 @RequestParam：appName/appKey/status） */
export const queryParams = reactive<Record<string, unknown>>({
  appName: '',
  appKey: '',
  status: undefined,
  pageNo: 1,
  pageSize: 10,
});

/** 状态映射（0停用 1启用，与 ConsumerList.vue 插槽渲染保持一致） */
export const CONSUMER_STATUS_OPTIONS = [
  { label: '启用', value: 1 },
  { label: '停用', value: 0 },
];

/** 查询配置 */
export const queryFormItems = reactive([
  {
    name: 'appName',
    label: '应用名称',
    type: 'input' as const,
    placeholder: '按应用名称搜索',
  },
  {
    name: 'appKey',
    label: 'AppKey',
    type: 'input' as const,
    placeholder: '按 AppKey 搜索',
  },
  {
    name: 'status',
    label: '状态',
    type: 'select' as const,
    placeholder: '请选择状态',
    options: CONSUMER_STATUS_OPTIONS,
    width: '130px',
  },
]);

/** 列表列（状态/操作列的渲染在 ConsumerList.vue 的插槽中） */
export const columns = [
  {
    title: '#',
    dataIndex: '',
    key: 'rowIndex',
    align: 'center',
    width: 60,
    customRender: ({ index }: { index: number }) => index + 1,
  },
  { title: '应用名称', dataIndex: 'appName', align: 'left', ellipsis: true },
  { title: 'AppKey', dataIndex: 'appKey', align: 'left', width: 180, ellipsis: true },
  { title: '状态', dataIndex: 'status', key: 'status', align: 'center', width: 80 },
  { title: '限流(次/分)', dataIndex: 'rateLimit', align: 'center', width: 110 },
  { title: '备注', dataIndex: 'remark', align: 'left', ellipsis: true },
  { title: '更新时间', dataIndex: 'updateTime', align: 'center', width: 170 },
  { title: '操作', dataIndex: 'operation', align: 'center', width: 300, fixed: 'right' as const },
];
