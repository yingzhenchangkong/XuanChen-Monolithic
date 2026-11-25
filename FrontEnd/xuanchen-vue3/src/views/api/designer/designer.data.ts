/** 开放接口列表页配置（ApiList.vue） */
import { reactive } from 'vue';

/** 查询参数（字段名对应后端 @RequestParam：keyword） */
export const queryParams = reactive<Record<string, unknown>>({
  keyword: '',
  pageNo: 1,
  pageSize: 10,
});

/** 查询配置 */
export const queryFormItems = reactive([
  {
    name: 'keyword',
    label: '关键字',
    type: 'input' as const,
    placeholder: '按名称/编码搜索',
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
