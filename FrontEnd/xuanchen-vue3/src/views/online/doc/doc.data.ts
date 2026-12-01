import { reactive } from 'vue';
import type { OnlineFileInfo } from './doc.types';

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
  { title: '文档名称', dataIndex: 'originalName', align: 'left', ellipsis: true },
  { title: '类型', dataIndex: 'ext', align: 'center', width: 90 },
  { title: '我的角色', dataIndex: 'role', align: 'center', width: 100 },
  { title: '协作权限', dataIndex: 'permission', align: 'center', width: 100 },
  {
    title: '属主',
    dataIndex: 'username_dictText',
    align: 'center',
    width: 130,
    // 后端字典翻译出中文昵称；账号不存在或昵称为空时回落登录名，避免出现空单元格
    customRender: ({ record }: { record: OnlineFileInfo }) =>
      record.username_dictText || record.username || '—',
  },
  { title: '操作', dataIndex: 'operation', align: 'center', width: 300, fixed: 'right' as const },
];
