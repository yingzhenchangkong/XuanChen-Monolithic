/** 采集数据列表页配置（DataList.vue） */
import { reactive } from 'vue';

/** 查询参数（字段名对应后端 @RequestParam：apiCode） */
export const queryParams = reactive<Record<string, unknown>>({
  apiCode: '',
  pageNo: 1,
  pageSize: 10,
});

/** 查询配置 */
export const queryFormItems = reactive([
  {
    name: 'apiCode',
    label: '接口编码',
    type: 'input' as const,
    placeholder: '按来源接口编码筛选',
  },
]);

/** 列表列（数据/操作列的渲染在 DataList.vue 的插槽中） */
export const columns = [
  {
    title: '#',
    dataIndex: '',
    key: 'rowIndex',
    align: 'center',
    width: 60,
    customRender: ({ index }: { index: number }) => index + 1,
  },
  { title: '接口编码', dataIndex: 'apiCode', align: 'left', width: 180, ellipsis: true },
  { title: '数据', key: 'data', align: 'left', ellipsis: true },
  { title: '采集时间', dataIndex: 'createTime', align: 'center', width: 170 },
  { title: '操作', dataIndex: 'operation', align: 'center', width: 130, fixed: 'right' as const },
];
