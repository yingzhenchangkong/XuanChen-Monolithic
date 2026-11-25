/** 查询参数（字段名对应后端 @RequestParam：userName / title） */
export const queryParams = {
  userName: '',
  title: '',
};

/** 查询配置 */
export const queryFormItems = [
  {
    name: 'userName',
    label: '所属用户',
    type: 'input' as const,
    placeholder: '登录名模糊匹配',
  },
  {
    name: 'title',
    label: '会话标题',
    type: 'input' as const,
    placeholder: '标题模糊匹配',
  },
];

/** 列表列 */
export const columnsIndex = [
  {
    title: '会话标题',
    dataIndex: 'title',
    ellipsis: true,
  },
  {
    title: '所属用户',
    dataIndex: 'userName',
    align: 'center' as const,
    width: 140,
  },
  {
    title: '消息数',
    dataIndex: 'messageCount',
    align: 'center' as const,
    width: 90,
  },
  {
    title: '创建时间',
    dataIndex: 'createTime',
    align: 'center' as const,
    width: 170,
  },
  {
    title: '最后活跃',
    dataIndex: 'updateTime',
    align: 'center' as const,
    width: 170,
  },
  {
    title: '操作',
    dataIndex: 'operation',
    key: 'operation',
    align: 'center' as const,
    width: 150,
  },
];
