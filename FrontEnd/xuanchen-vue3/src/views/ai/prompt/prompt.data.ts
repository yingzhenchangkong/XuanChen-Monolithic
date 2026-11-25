import { reactive } from 'vue';

/** 查询参数（字段名对应后端 @RequestParam：name / status） */
export const queryParams = reactive({
  name: '',
  status: undefined as number | undefined,
});

/** 查询配置 */
export const queryFormItems = reactive([
  {
    name: 'name',
    label: '模板名称',
    type: 'input' as const,
    placeholder: '请输入模板名称',
  },
  {
    name: 'status',
    label: '状态',
    type: 'select' as const,
    placeholder: '请选择状态',
    width: '140px',
    options: [
      { label: '启用', value: 1 },
      { label: '停用', value: 0 },
    ],
  },
]);

/** 列表列 */
export const columnsIndex = [
  {
    title: '模板名称',
    dataIndex: 'templateName',
    align: 'center' as const,
    width: 160,
  },
  {
    title: '用途说明',
    dataIndex: 'templateDesc',
    ellipsis: true,
  },
  {
    title: '角色设定',
    dataIndex: 'promptContent',
    ellipsis: true,
    width: 260,
  },
  {
    title: '默认',
    dataIndex: 'isDefault',
    align: 'center' as const,
    width: 90,
  },
  {
    title: '状态',
    dataIndex: 'status',
    align: 'center' as const,
    width: 100,
  },
  {
    title: '更新人',
    dataIndex: 'updateBy',
    align: 'center' as const,
    width: 120,
  },
  {
    title: '更新时间',
    dataIndex: 'updateTime',
    align: 'center' as const,
    width: 170,
  },
  {
    title: '操作',
    dataIndex: 'operation',
    key: 'operation',
    align: 'center' as const,
    width: 220,
  },
];
