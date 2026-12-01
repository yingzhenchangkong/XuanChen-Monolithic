/** 开放接口列表页配置（ApiList.vue） */
import { reactive } from 'vue';

/** 查询参数（字段名对应后端 @RequestParam：apiCode/apiName/status） */
export const queryParams = reactive<Record<string, unknown>>({
  apiCode: '',
  apiName: '',
  status: undefined,
  pageNo: 1,
  pageSize: 10,
});

/** 状态映射（与 ApiList.vue 的 statusText/statusColor 保持一致：0草稿 1已发布 2已停用） */
export const STATUS_OPTIONS = [
  { label: '草稿', value: 0 },
  { label: '已发布', value: 1 },
  { label: '已停用', value: 2 },
];

/** 查询配置 */
export const queryFormItems = reactive([
  {
    name: 'apiCode',
    label: '接口编码',
    type: 'input' as const,
    placeholder: '按接口编码搜索',
  },
  {
    name: 'apiName',
    label: '接口名称',
    type: 'input' as const,
    placeholder: '按接口名称搜索',
  },
  {
    name: 'status',
    label: '状态',
    type: 'select' as const,
    placeholder: '请选择状态',
    options: STATUS_OPTIONS,
    width: '130px',
  },
]);

/** 列表列（状态/操作列的渲染在 ApiList.vue 的 bodyCell/operation 插槽中） */
export const columns = [
  {
    title: '#',
    dataIndex: '',
    key: 'rowIndex',
    align: 'center',
    width: 60,
    customRender: ({ index }: { index: number }) => index + 1,
  },
  { title: '接口编码', dataIndex: 'apiCode', align: 'left', width: 150, ellipsis: true },
  { title: '接口名称', dataIndex: 'apiName', align: 'left', ellipsis: true },
  { title: '状态', dataIndex: 'status', key: 'status', align: 'center', width: 90 },
  { title: '操作', dataIndex: 'operation', align: 'center', width: 280, fixed: 'right' as const },
];
