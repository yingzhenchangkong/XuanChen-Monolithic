/** 采集任务列表页配置（CollectList.vue） */
import { reactive } from 'vue';

/** 查询参数（字段名对应后端 @RequestParam：name/apiCode/enabled） */
export const queryParams = reactive<Record<string, unknown>>({
  name: '',
  apiCode: '',
  enabled: undefined,
  pageNo: 1,
  pageSize: 10,
});

/** 状态映射（0停用 1启用，与 CollectList.vue 的 enabled 列渲染一致） */
export const COLLECT_ENABLED_OPTIONS = [
  { label: '启用', value: 1 },
  { label: '停用', value: 0 },
];

/** 查询配置 */
export const queryFormItems = reactive([
  {
    name: 'name',
    label: '任务名称',
    type: 'input' as const,
    placeholder: '请输入任务名称',
  },
  {
    name: 'apiCode',
    label: '接口编码',
    type: 'input' as const,
    placeholder: '请输入接口编码',
  },
  {
    name: 'enabled',
    label: '状态',
    type: 'select' as const,
    placeholder: '请选择状态',
    options: COLLECT_ENABLED_OPTIONS,
    width: '130px',
  },
]);

/** 列表列（状态/游标/健康/操作列的渲染在 CollectList.vue 的插槽中） */
export const columns = [
  {
    title: '#',
    dataIndex: '',
    key: 'rowIndex',
    align: 'center',
    width: 60,
    customRender: ({ index }: { index: number }) => index + 1,
  },
  { title: '任务名称', dataIndex: 'name', align: 'left', ellipsis: true },
  { title: '来源接口', dataIndex: 'apiCode', align: 'left', width: 170, ellipsis: true },
  { title: '周期(cron)', dataIndex: 'cron', align: 'left', width: 140, ellipsis: true },
  { title: '状态', dataIndex: 'enabled', key: 'enabled', align: 'center', width: 80 },
  { title: '游标', key: 'cursor', align: 'center', width: 180, ellipsis: true },
  { title: '下次执行', dataIndex: 'nextRunTime', align: 'center', width: 170 },
  { title: '上次执行', dataIndex: 'lastRunTime', align: 'center', width: 170 },
  { title: '健康', key: 'fail', align: 'center', width: 90 },
  { title: '操作', dataIndex: 'operation', align: 'center', width: 300, fixed: 'right' as const },
];
