/** 接入方列表页配置（ConsumerList.vue） */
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
    placeholder: '按应用名称/Key搜索',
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
