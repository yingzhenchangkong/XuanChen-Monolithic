import { reactive } from 'vue';
import { getDictSelect } from '@/views/system/dict/dict.api';
import type { SelectOption } from '@/types/api';

/** 优先级选项（1高 2中 3低） */
export const TODO_PRIORITY_OPTIONS = [
  { label: '高', value: 1 },
  { label: '中', value: 2 },
  { label: '低', value: 3 },
] as const;

/** 优先级 -> 显示文案 */
export const priorityText = (priority?: number): string =>
  TODO_PRIORITY_OPTIONS.find((item) => item.value === priority)?.label ?? '中';

/** 优先级 -> 标签色 */
export const priorityColor = (priority?: number): string => {
  switch (priority) {
    case 1:
      return 'red';
    case 3:
      return 'blue';
    default:
      return 'orange';
  }
}

/** 状态 -> 显示文案 */
export const statusText = (status?: number): string => (status === 1 ? '已完成' : '待办');

/** 状态 -> 标签色 */
export const statusColor = (status?: number): string => (status === 1 ? 'green' : 'processing');

/* ------------------------------ 待办类型 ------------------------------ */

/** 待办类型字典编码（管理员可在「字典管理」中扩充分类） */
export const TODO_TYPE_DICT_CODE = 'todo_type';

/** 字典未配置 / 接口不可用时的兜底选项，与字典初始值保持一致 */
export const TODO_TYPE_FALLBACK: SelectOption[] = [
  { label: '个人', value: 'personal' },
  { label: '公司', value: 'company' },
  { label: '生活', value: 'life' },
  { label: '运动', value: 'sport' },
  { label: '其他', value: 'other' },
];

/**
 * 运行时类型选项：字典驱动，reactive 保证查询下拉、弹窗下拉同步刷新。
 * 保持数组引用不变（splice 而非整体赋值），列表页 queryFormItems 直接持有它。
 */
export const todoTypeOptions = reactive<SelectOption[]>([...TODO_TYPE_FALLBACK]);

let todoTypeLoaded = false;

/** 拉取字典 todo_type（仅取启用且未删除的项）；失败或字典为空时保留兜底选项，下次可重试 */
export const loadTodoTypeOptions = async (): Promise<void> => {
  if (todoTypeLoaded) return;
  const rows = await getDictSelect(TODO_TYPE_DICT_CODE);
  const options = rows
    .filter((row) => row.status !== 0 && row.delFlag !== 1)
    .map((row) => ({
      label: String(row.label ?? row.dictItemText ?? ''),
      value: String(row.value ?? row.dictItemValue ?? ''),
    }))
    .filter((opt) => opt.label && opt.value);
  if (!options.length) return;
  todoTypeLoaded = true;
  todoTypeOptions.splice(0, todoTypeOptions.length, ...options);
};

/** 类型值 -> 显示文案（字典里没有的历史值原样显示，空值显示占位符） */
export const todoTypeText = (todoType?: string | null): string =>
  todoType ? (todoTypeOptions.find((opt) => opt.value === todoType)?.label ?? String(todoType)) : '—';

/** 类型值 -> ant-design-vue 标签色（自定义字典项走默认灰） */
export const todoTypeColor = (todoType?: string | null): string => {
  switch (todoType) {
    case 'personal':
      return 'blue';
    case 'company':
      return 'purple';
    case 'life':
      return 'orange';
    case 'sport':
      return 'green';
    case 'other':
      return 'default';
    default:
      return 'default';
  }
};

// 模块首次被引入时即加载字典；弹窗打开时会再次调用（失败可重试）
void loadTodoTypeOptions();

/** 查询参数（我的待办） */
export const queryParamsIndex = reactive({
  title: '',
  todoType: undefined as string | undefined,
  priority: undefined,
  status: undefined,
})

/** 查询配置（我的待办） */
export const queryFormItemsIndex = reactive([
  {
    name: 'todoType',
    label: '待办类型',
    type: 'select' as const,
    placeholder: '请选择待办类型',
    width: '160px',
    options: todoTypeOptions,
  },
  {
    name: 'title',
    label: '待办事项',
    type: 'input' as const,
    placeholder: '请输入待办事项',
  },
  {
    name: 'priority',
    label: '优先级',
    type: 'select' as const,
    placeholder: '请选择优先级',
    width: '160px',
    options: TODO_PRIORITY_OPTIONS.map(({ label, value }) => ({ label, value })),
  },
  {
    name: 'status',
    label: '状态',
    type: 'select' as const,
    placeholder: '请选择状态',
    width: '160px',
    options: [
      { label: '待办', value: 0 },
      { label: '已完成', value: 1 },
    ],
  },
]);

/** 定义表格的列（我的待办） */
export const columnsIndex = [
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
    title: '待办类型',
    dataIndex: 'todoType',
    align: 'center',
    width: 100,
  },
  {
    title: '待办事项',
    dataIndex: 'title',
    align: 'left',
  },
  {
    title: '优先级',
    dataIndex: 'priority',
    align: 'center',
    width: 90,
  },
  {
    title: '状态',
    dataIndex: 'status',
    align: 'center',
    width: 90,
  },
  {
    title: '创建时间',
    dataIndex: 'createTime',
    align: 'center',
    width: 100,
  },
  {
    title: '完成时间',
    dataIndex: 'finishTime',
    align: 'center',
    width: 100,
  },
  {
    title: '截止时间',
    dataIndex: 'dueDate',
    align: 'center',
    width: 100,
  },
  {
    title: '操作',
    dataIndex: 'operation',
    align: 'center',
    width: 120,
  },
];
