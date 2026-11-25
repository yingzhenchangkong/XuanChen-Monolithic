import { reactive } from 'vue';
import type { SelectOption } from '@/types/api';

/** 查询参数 */
export const queryParams = reactive({
  username: undefined,
  action: undefined,
  module: undefined,
  timeRange: [],
  beginTime: undefined,
  endTime: undefined,
});

/** 动作选项（与后端 LogAi.action / 清单注释一致） */
export const ACTION_OPTIONS: SelectOption[] = [
  { label: '对话问答', value: 'chat' },
  { label: '文档上传', value: 'doc_upload' },
  { label: '文本录入', value: 'doc_text' },
  { label: '文件中心导入', value: 'doc_import' },
  { label: '文档解析', value: 'doc_parse' },
  { label: '批量重解析', value: 'doc_reparse' },
  { label: '文档删除', value: 'doc_delete' },
  { label: '消息反馈', value: 'feedback' },
];

/** 模块选项 */
export const MODULE_OPTIONS: SelectOption[] = [
  { label: 'AI 对话', value: 'ai-chat' },
  { label: 'AI 知识库', value: 'ai-kb' },
];

/** 查询表单项 */
export const queryFormItems = reactive([
  {
    name: 'username',
    label: '操作人',
    type: 'input' as const,
    placeholder: '请输入用户名',
  },
  {
    name: 'action',
    label: '动作',
    type: 'select' as const,
    placeholder: '请选择动作',
    width: '160px',
    options: ACTION_OPTIONS,
  },
  {
    name: 'module',
    label: '模块',
    type: 'select' as const,
    placeholder: '请选择模块',
    width: '140px',
    options: MODULE_OPTIONS,
  },
  {
    name: 'timeRange',
    label: '操作时间',
    type: 'rangePicker' as const,
    placeholder: ['开始时间', '结束时间'],
    showTime: true,
    valueFormat: 'YYYY-MM-DD HH:mm:ss',
    displayFormat: 'YYYY-MM-DD HH:mm:ss',
  },
]);

/** 定义表格的列 */
export const columns = [
  {
    title: '#',
    dataIndex: '',
    key: 'rowIndex',
    align: 'center',
    width: 60,
    customRender: ({ index }: { index: number }) => index + 1,
  },
  { title: '操作人', dataIndex: 'username', align: 'center', width: 110 },
  { title: '动作', dataIndex: 'action', align: 'center', width: 130 },
  { title: '模块', dataIndex: 'module', align: 'center', width: 100 },
  { title: '业务ID', dataIndex: 'bizId', align: 'left', width: 180, ellipsis: true },
  { title: '详情', dataIndex: 'detail', align: 'left', ellipsis: true },
  { title: '客户端IP', dataIndex: 'ip', align: 'center', width: 130 },
  { title: '操作时间', dataIndex: 'createTime', align: 'left', width: 170 },
];
