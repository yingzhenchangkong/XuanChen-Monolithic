import { reactive } from 'vue';
import type { SelectOption } from '@/types/api';
import { getDictSelect } from '@/views/system/dict/dict.api';

/** 数据源类型字典编码（sys_dict，运维可在字典管理中增删类型） */
export const DS_TYPE_DICT_CODE = 'ds_type_options';

/** 查询参数 */
export const queryParams = reactive({
  pageNo: 1,
  pageSize: 10,
  dsName: '',
  dsType: undefined as string | undefined,
});

/** 查询配置 */
export const queryFormItems = reactive([
  { name: 'dsName', label: '数据源名称', type: 'input' as const, placeholder: '请输入数据源名称' },
  {
    name: 'dsType',
    label: '数据源类型',
    type: 'select' as const,
    placeholder: '请选择类型',
    options: [] as SelectOption[],
    fieldNames: { label: 'dictItemText', value: 'dictItemValue' },
    width: '150px',
  },
]);

/** 从字典加载数据源类型下拉（页面 onMounted 调用一次）；只取启用项，停用类型不出现在下拉 */
export const initDsTypeOptions = async () => {
  const item = queryFormItems.find((i) => i.name === 'dsType');
  if (item) {
    item.options = (await getDictSelect(DS_TYPE_DICT_CODE)).filter((o) => Number(o.status ?? 1) === 1);
  }
};

/** 列表页列定义 */
export const columns = [
  { title: '数据源名称', dataIndex: 'dsName', width: 180 },
  { title: '类型', dataIndex: 'dsType', width: 110 },
  { title: 'JDBC 连接串', dataIndex: 'jdbcUrl', ellipsis: true, tooltip: true },
  { title: '用户名', dataIndex: 'username', width: 140 },
  { title: '密码', dataIndex: 'hasPassword', width: 90 },
  { title: '状态', dataIndex: 'status', width: 80 },
  { title: '操作', dataIndex: 'operation', width: 220, fixed: 'right' as const },
];
