import { reactive } from 'vue';

/** 查询参数（用户名/昵称模糊搜索） */
export const queryParams = reactive<{
  userName?: string;
  pageNo?: number;
  pageSize?: number;
}>({
  userName: undefined,
  pageNo: 1,
  pageSize: 10,
});

/** 查询表单项 */
export const queryFormItems = reactive([
  {
    name: 'userName',
    label: '用户名',
    type: 'input' as const,
    placeholder: '输入用户名搜索',
  },
]);

export const columns = [
  {
    title: '#',
    dataIndex: '',
    key: 'rowIndex',
    align: 'center',
    width: 60,
    customRender:
      ({ index }: { index: number }) => index + 1,
  },
  {
    title: '用户名',
    dataIndex: 'userName',
    align: 'left',
    width: 150
  },
  {
    title: '昵称',
    dataIndex: 'nickName',
    align: 'left',
    width: 150
  },
  {
    title: '手机号',
    dataIndex: 'mobile',
    align: 'left',
    width: 150
  },
  {
    title: '登录 IP',
    dataIndex: 'ip',
    align: 'left',
    width: 150
  },
  {
    title: '终端类型',
    dataIndex: 'deviceType',
    align: 'left',
    width: 100
  },
  {
    title: '邮箱',
    dataIndex: 'email',
    align: 'left'
  },
  {
    title: '会话 ID',
    dataIndex: 'sessionId',
    align: 'left',
    width: 140,
    ellipsis: true
  },
  {
    title: '操作',
    dataIndex: 'operation',
    align: 'center',
    width: 150
  },
];
