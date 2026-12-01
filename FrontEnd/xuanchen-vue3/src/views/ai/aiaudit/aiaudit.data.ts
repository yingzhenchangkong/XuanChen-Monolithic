import { reactive } from 'vue';
import type { SelectOption } from '@/types/api';
import { accountOptionFilter } from '@/views/system/account/account.api';

/** 查询参数 */
export const queryParams = reactive({
  username: undefined,
  action: undefined,
  module: undefined,
  timeRange: [],
  beginTime: undefined,
  endTime: undefined,
});

/** 动作选项：与两版后端 auditService.log 的全部写入点一致（doc_delete 无写入点，已移除） */
export const ACTION_OPTIONS: SelectOption[] = [
  { label: '对话问答', value: 'chat' },
  { label: '消息反馈', value: 'feedback' },
  { label: '会话删除（管理）', value: 'session_delete_admin' },
  { label: '文档上传', value: 'doc_upload' },
  { label: '文本录入', value: 'doc_text' },
  { label: '文件中心导入', value: 'doc_import' },
  { label: '文档解析', value: 'doc_parse' },
  { label: '批量重解析', value: 'doc_reparse' },
  { label: '文档预览', value: 'doc_preview' },
  { label: 'AI配置保存', value: 'ai_config_save' },
  { label: 'AI配置恢复默认', value: 'ai_config_reset' },
  { label: '配额配置', value: 'quota_config' },
  { label: '配额规则保存', value: 'quota_rule_save' },
  { label: '配额规则删除', value: 'quota_rule_delete' },
  { label: '配额规则启停', value: 'quota_rule_toggle' },
  { label: '快照创建', value: 'kb_snapshot_create' },
  { label: '快照回滚', value: 'kb_snapshot_rollback' },
  { label: '快照删除', value: 'kb_snapshot_delete' },
];

/** 模块选项：与后端 module 写入值一致 */
export const MODULE_OPTIONS: SelectOption[] = [
  { label: 'AI 对话', value: 'ai-chat' },
  { label: 'AI 知识库', value: 'ai-kb' },
  { label: 'AI 配置', value: 'ai-config' },
  { label: 'AI 配额', value: 'ai-quota' },
];

/** 查询表单项 */
export const queryFormItems = reactive([
  {
    name: 'username',
    label: '操作人',
    type: 'select' as const,
    placeholder: '请选择操作人',
    width: '180px',
    options: [] as SelectOption[],
    showSearch: true,
    filterOption: accountOptionFilter,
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
