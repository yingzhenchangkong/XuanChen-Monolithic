import { reactive } from 'vue';
import type { OnlineDocRecord } from './mindmap.types';

/** 查询参数 */
export const queryParams = reactive({
  keyword: '',
  pageNo: 1,
  pageSize: 10,
})

/** 查询配置 */
export const queryFormItems = reactive([
  {
    name: 'keyword',
    label: '文档名称',
    type: 'input' as const,
    placeholder: '请输入文档名称'
  },
]);

/** 定义表格的列 列表页*/
export const columnsIndex = [
  {
    title: '#',
    dataIndex: '',
    key: 'rowIndex',
    align: 'center',
    width: 60,
    customRender: ({ index }: { index: number }) => index + 1,
  },
  { title: '文档名称', dataIndex: 'docName', align: 'left', ellipsis: true },
  {
    title: '创建人',
    dataIndex: 'createBy_dictText',
    align: 'center',
    width: 140,
    // 后端字典翻译出中文昵称；账号不存在或昵称为空时回落登录名，避免出现空单元格
    customRender: ({ record }: { record: OnlineDocRecord }) =>
      record.createBy_dictText || record.createBy || '—',
  },
  { title: '创建时间', dataIndex: 'createTime', align: 'center', width: 170 },
  { title: '更新时间', dataIndex: 'updateTime', align: 'center', width: 170 },
  { title: '操作', dataIndex: 'operation', align: 'center', width: 140, fixed: 'right' as const },
];
