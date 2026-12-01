/** 在线表单列表页配置（FormList.vue） */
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
    label: '表单名称',
    type: 'input' as const,
    placeholder: '请输入表单名称',
  },
]);

/** 列表列 */
export const columns = [
  {
    title: '#',
    dataIndex: '',
    key: 'rowIndex',
    align: 'center',
    width: 60,
    customRender: ({ index }: { index: number }) => index + 1,
  },
  { title: '表单名称', dataIndex: 'formName', align: 'left', ellipsis: true },
  { title: '备注', dataIndex: 'remark', align: 'left', ellipsis: true },
  { title: '操作', dataIndex: 'operation', align: 'center', width: 140, fixed: 'right' as const },
];
