import { reactive } from 'vue';
import { getDictSelect } from '@/views/system/dict/dict.api';
import type { SelectOption } from '@/types/api';

/** 人员模块用到的字典编码。文案与标签色全部由「字典管理」维护，前端不再写死条目。 */
export const PERSON_DICT_CODE = {
  gender: 'gender',
  maritalStatus: 'marital_status',
  education: 'education',
  personType: 'person_type',
  personStatus: 'person_status',
} as const;

export type PersonDictKey = keyof typeof PERSON_DICT_CODE;

/** 字典项：在通用 SelectOption 上带出字典里配置的标签色 */
export interface PersonDictOption extends SelectOption {
  color?: string;
}

/**
 * 5 组字典的运行时数据。数组引用保持不变（splice），这样查询下拉、弹窗下拉、
 * 列表 tag 和详情标签共用同一份响应式数据，字典改完刷新页面即可生效。
 */
export const personDicts = reactive<Record<PersonDictKey, PersonDictOption[]>>({
  gender: [],
  maritalStatus: [],
  education: [],
  personType: [],
  personStatus: [],
});

let loaded = false;

/**
 * 拉取 5 组字典（只取启用且未删除的项）。
 * 人员字段在库里是 tinyint，字典值统一转成数字，保证下拉回显与提交类型一致；
 * 非纯数字的自定义项保留原字符串。接口失败保持空数组，下次进页面可重试。
 */
export const loadPersonDicts = async (): Promise<void> => {
  if (loaded) return;
  const keys = Object.keys(PERSON_DICT_CODE) as PersonDictKey[];
  const results = await Promise.all(keys.map((key) => getDictSelect(PERSON_DICT_CODE[key])));
  keys.forEach((key, index) => {
    const options = results[index]
      .filter((row) => row.status !== 0 && row.delFlag !== 1)
      .map((row) => {
        const raw = String(row.value ?? row.dictItemValue ?? '');
        return {
          label: String(row.label ?? row.dictItemText ?? ''),
          value: /^\d+$/.test(raw) ? Number(raw) : raw,
          color: row.color == null || row.color === '' ? undefined : String(row.color),
        };
      })
      .filter((opt) => opt.label && opt.value !== '');
    if (options.length) {
      personDicts[key].splice(0, personDicts[key].length, ...options);
    }
  });
  loaded = true;
};

/** 字典值 -> 显示文案；字典里没有的历史值原样显示，空值显示占位符 */
export const dictText = (key: PersonDictKey, value: unknown): string => {
  if (value === undefined || value === null || value === '') return '-';
  return personDicts[key].find((opt) => String(opt.value) === String(value))?.label ?? String(value);
};

/** 字典值 -> 标签色；没配颜色返回 undefined，由 a-tag 用默认样式 */
export const dictColor = (key: PersonDictKey, value: unknown): string | undefined =>
  personDicts[key].find((opt) => String(opt.value) === String(value))?.color;

/**
 * hex 标签色的文字色修正
 * antd-vue 4 的 a-tag 收到 hex 时只设背景、不改文字色：亮主题深底 / 暗主题浅底都会看不清。
 * 按背景相对亮度给文字色，预设色名走 antd 自身样式，无需处理。
 */
export const tagTextStyle = (color?: string): Record<string, string> => {
  if (!color?.startsWith('#')) return {};
  const hex = color.slice(1);
  if (!/^[0-9a-fA-F]{6}$/.test(hex)) return {};
  const r = parseInt(hex.slice(0, 2), 16);
  const g = parseInt(hex.slice(2, 4), 16);
  const b = parseInt(hex.slice(4, 6), 16);
  const light = (0.299 * r + 0.587 * g + 0.114 * b) / 255 > 0.6;
  return light ? { color: 'rgba(0, 0, 0, 0.85)' } : { color: '#fff' };
};

/** 查询参数 */
export const queryParams = reactive({
  realName: '',
  mobile: '',
  personCode: '',
  personType: undefined as string | number | undefined,
  status: undefined as string | number | undefined,
})

/** 查询配置 */
export const queryFormItems = reactive([
  {
    name: 'realName',
    label: '姓名',
    type: 'input' as const,
    placeholder: '请输入姓名'
  },
  {
    name: 'personCode',
    label: '人员编码',
    type: 'input' as const,
    placeholder: '请输入人员编码'
  },
  {
    name: 'mobile',
    label: '手机号',
    type: 'input' as const,
    placeholder: '请输入手机号'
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
    customRender:
      ({ index }: { index: number }) => index + 1,
  },
  {
    title: '姓名',
    dataIndex: 'realName',
    align: 'left',
    width: 125
  },
  {
    title: '照片',
    dataIndex: 'photo',
    align: 'center',
    width: 60
  },
  {
    title: '性别',
    dataIndex: 'gender',
    align: 'center',
    width: 60
  },
  {
    title: '人员编码',
    dataIndex: 'personCode',
    align: 'left',
    width: 100
  },
  {
    title: '部门',
    dataIndex: 'deptNames',
    align: 'left',
    width: 125,
    ellipsis: true
  },
  {
    title: '岗位',
    dataIndex: 'postNames',
    align: 'left',
    width: 125,
    ellipsis: true
  },
  {
    title: '手机号',
    dataIndex: 'mobile',
    align: 'left',
  },
  {
    title: '类型',
    dataIndex: 'personType',
    align: 'center',
    width: 80
  },
  {
    title: '状态',
    dataIndex: 'status',
    align: 'center',
    width: 60
  },
  {
    title: '操作',
    dataIndex: 'operation',
    align: 'center',
    width: 210,
    fixed: 'right' as const
  },
];

/** 回收站查询配置 */
export const queryFormItemsRcvBin = reactive([
  {
    name: 'realName',
    label: '姓名',
    type: 'input' as const,
    placeholder: '请输入姓名'
  },
  {
    name: 'mobile',
    label: '手机号',
    type: 'input' as const,
    placeholder: '请输入手机号'
  },
]);

/** 回收站表格的列 */
export const columnsRcvBin = [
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
    title: '姓名',
    dataIndex: 'realName',
    align: 'left',
    width: 120
  },
  {
    title: '人员编码',
    dataIndex: 'personCode',
    align: 'left',
    width: 120
  },
  {
    title: '手机号',
    dataIndex: 'mobile',
    align: 'left',
    width: 130
  },
  {
    title: '操作',
    dataIndex: 'operation',
    align: 'center',
    width: 220
  },
];
