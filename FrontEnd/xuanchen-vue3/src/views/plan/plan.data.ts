import { reactive, ref } from 'vue';
import { getUserSelect, accountOptionFilter } from '@/views/system/account/account.api';
import type { SelectOption } from '@/types/api';

/** 后端 /system/account/select 返回的原始字段（前端会重映射成 SelectOption） */
interface AccountCandidate {
  userName?: string;
  nickName?: string;
  personName?: string;
}

/** 账号列表下拉（value=userName, label=昵称优先，其次账号）；单例懒加载 */
let accountOptionsPromise: Promise<SelectOption[]> | null = null;
export const accountOptions = ref<SelectOption[]>([]);
/** userName → 昵称 的映射，用于列表列"账号转中文" */
export const accountNickMap = ref<Record<string, string>>({});

export const loadAccountOptions = async (): Promise<SelectOption[]> => {
  if (accountOptions.value.length) {
    return accountOptions.value;
  }
  if (accountOptionsPromise) {
    return accountOptionsPromise;
  }
  accountOptionsPromise = (async () => {
    const raw = (await getUserSelect()) as unknown as AccountCandidate[];
    const options = (raw ?? [])
      .filter((u) => !!u.userName)
      .map((u) => {
        const label = u.nickName || u.personName || u.userName as string;
        const userName = u.userName as string;
        accountNickMap.value[userName] = label;
        return { label: `${label}（${userName}）`, value: userName };
      });
    accountOptions.value = options;
    return options;
  })().finally(() => {
    accountOptionsPromise = null;
  });
  return accountOptionsPromise;
};

/** 把账号翻译成昵称显示；映射缺失时回退账号本身 */
export const accountLabelOf = (userName: unknown): string => {
  if (!userName) return '';
  const u = String(userName);
  return accountNickMap.value[u] ?? u;
};

/** 项目列表查询参数（XCQueryForm 就地修改该对象） */
export const queryParams = reactive({ projectName: '', ownerUserName: undefined as string | undefined });

export const queryFormItems = reactive([
  { name: 'projectName', label: '项目名称', type: 'input' as const, placeholder: '请输入项目名称' },
  { name: 'ownerUserName', label: '负责人', type: 'select' as const, placeholder: '请选择负责人',
    options: [] as SelectOption[], allowClear: true, showSearch: true, filterOption: accountOptionFilter },
]);

export const columnsIndex = [
  {
    title: '#', dataIndex: '', key: 'rowIndex', align: 'center', width: 60,
    customRender: ({ index }: { index: number }) => index + 1
  },
  { title: '项目编号', dataIndex: 'projectCode', align: 'left', width: 140 },
  { title: '项目名称', dataIndex: 'projectName', align: 'left' },
  { title: '负责人', dataIndex: 'ownerUserName', align: 'left', width: 120 },
  { title: '开始日期', dataIndex: 'startDate', align: 'center', width: 120 },
  { title: '结束日期', dataIndex: 'endDate', align: 'center', width: 120 },
  { title: '状态', dataIndex: 'status', align: 'center', width: 90 },
  { title: '操作', dataIndex: 'operation', align: 'center', width: 220 },
];

/** 任务类型与优先级映射（甘特页与抽屉共用） */
export const taskTypeOptions = [
  { label: '普通任务', value: 1 },
  { label: '里程碑', value: 2 },
  { label: '汇总任务', value: 3 },
];

export const priorityOptions = [
  { label: '高', value: 1 },
  { label: '中', value: 2 },
  { label: '低', value: 3 },
];

export const linkTypeOptions = [
  { label: '完成-开始 (FS)', value: 0 },
  { label: '开始-开始 (SS)', value: 1 },
  { label: '完成-完成 (FF)', value: 2 },
  { label: '开始-完成 (SF)', value: 3 },
];

/** 甘特编辑器时间刻度 */
export const scaleOptions = [
  { label: '日', value: 'day' },
  { label: '周', value: 'week' },
  { label: '月', value: 'month' },
] as const;

/** 甘特编辑器快捷键说明（与 onKeyDown 保持一致） */
export const ganttShortcuts = [
  { label: '保存文档名称', key: 'Ctrl + S' },
  { label: '新增任务', key: 'Ctrl + N' },
  { label: '搜索任务', key: 'Ctrl + F' },
  { label: '编辑选中任务', key: 'F2 / 双击' },
  { label: '删除选中任务', key: 'Delete' },
  { label: '取消选中 / 关闭浮层', key: 'Esc' },
  { label: '快捷键说明', key: '?' },
];

export const taskTypeLabel = (value: unknown) =>
  value === 2 ? '里程碑' : value === 3 ? '汇总任务' : '普通任务';
export const priorityLabel = (value: unknown) =>
  value === 1 ? '高' : value === 3 ? '低' : '中';
export const projectStatusLabel = (value: unknown) =>
  value === 2 ? '已完成' : value === 3 ? '已归档' : '进行中';
export const linkTypeLabel = (value: unknown) =>
  value === 1 ? '开始-开始' : value === 2 ? '完成-完成' : value === 3 ? '开始-完成' : '完成-开始';

/** 编辑器内「任务列表」视图的列 */
export const taskColumns = [
  { title: '任务名称', dataIndex: 'taskName', align: 'left', ellipsis: true },
  { title: '类型', dataIndex: 'taskType', align: 'center', width: 100 },
  { title: '开始日期', dataIndex: 'startDate', align: 'center', width: 120 },
  { title: '结束日期', dataIndex: 'endDate', align: 'center', width: 120 },
  { title: '工期(天)', dataIndex: 'duration', align: 'center', width: 90 },
  { title: '进度', dataIndex: 'progress', align: 'center', width: 140 },
  { title: '负责人', dataIndex: 'assigneeName', align: 'center', width: 120 },
  { title: '优先级', dataIndex: 'priority', align: 'center', width: 90 },
  { title: '状态', dataIndex: 'status', align: 'center', width: 90 },
  { title: '操作', dataIndex: 'operation', align: 'center', width: 190, fixed: 'right' as const },
];
