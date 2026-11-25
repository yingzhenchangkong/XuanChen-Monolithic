import { reactive } from 'vue';
/** 查询参数 */
export const queryParamsIndex = reactive({
  dictName: '',
})
/** 查询配置 */
export const queryFormItemsIndex = reactive([
  {
    name: 'dictName',
    label: '字典名称',
    type: 'input' as const,
    placeholder: '请输入字典名称'
  },
]);

/** 定义表格的列 */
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
    title: '字典编码',
    dataIndex: 'dictCode',
    align: 'left',
    width: 200
  },
  {
    title: '字典名称',
    dataIndex: 'dictName',
    align: 'left',
  },
  {
    title: '排序码',
    dataIndex: 'orderNo',
    align: 'center',
    width: 80
  },
  {
    title: '状态',
    dataIndex: 'status',
    align: 'center',
    width: 80
  },
  {
    title: '操作',
    dataIndex: 'operation',
    align: 'center',
    width: 150
  },
];

/** 查询参数（项目） */
export const queryParamsItem = reactive({
  dictCode: '',
})
/** 定义表格的列（项目） */
export const columnsItem = [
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
    title: '数据值',
    dataIndex: 'dictItemValue',
    align: 'left',
    width: 150
  },
  {
    title: '名称',
    dataIndex: 'dictItemText',
    align: 'left',
  },
  {
    title: '排序码',
    dataIndex: 'orderNo',
    align: 'center',
    width: 80
  },
  {
    title: '状态',
    dataIndex: 'status',
    align: 'center',
    width: 80
  },
  {
    title: '操作',
    dataIndex: 'operation',
    align: 'center',
    width: 150
  },
];

/**
 * 标签色候选：8 组色系 × 深浅两档 = 16 色，弹窗分两行、同一色系上下对齐
 * value 直接入库并传给 a-tag 的 color；hex 仅用于圆点预览。
 * 深色优先用预设色名，保证历史数据（green/blue/volcano 等）回显时能选中；
 * 浅色 antd-vue 4 无对应色名，只能用 hex。
 * 色差约束：任意两色 CIE76 ΔE ≥ 19.5（15px 圆点人眼可辨阈值约 15）。
 * 已精简掉靛蓝（与主蓝重复）、洋红/玫瑰粉（与红粉重复）、浅黄绿（夹在浅绿浅黄间）。
 */
export const colorOptions = [
  { value: 'blue', label: '蓝色', hex: '#1677ff' },
  { value: 'cyan', label: '青色', hex: '#13c2c2' },
  { value: 'green', label: '绿色', hex: '#52c41a' },
  { value: '#fadb14', label: '亮黄', hex: '#fadb14' },
  { value: 'orange', label: '橙色', hex: '#fa8c16' },
  { value: 'volcano', label: '火山红', hex: '#fa541c' },
  { value: 'purple', label: '紫色', hex: '#722ed1' },
  { value: '#434343', label: '深灰', hex: '#434343' },
  { value: '#bae0ff', label: '浅蓝', hex: '#bae0ff' },
  { value: '#b7ebd6', label: '浅青', hex: '#b7ebd6' },
  { value: '#d9f7be', label: '浅绿', hex: '#d9f7be' },
  { value: '#ffe58f', label: '浅黄', hex: '#ffe58f' },
  { value: '#ff9c6e', label: '浅橙红', hex: '#ff9c6e' },
  { value: '#ffa39e', label: '浅红', hex: '#ffa39e' },
  { value: '#efdbff', label: '浅紫', hex: '#efdbff' },
  { value: 'default', label: '默认（灰）', hex: '#d9d9d9' },
];