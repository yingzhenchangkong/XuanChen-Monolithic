/** 审批流程模块前后端契约类型（对应 com.xuanchen.businessprocess.*） */

/** 流程实例（列表行） */
export interface BpmInstanceRecord {
  id: string;
  definitionName?: string;
  definitionCode?: string;
  version?: number;
  businessType?: string;
  businessId?: string;
  businessSummary?: string;
  applyUser?: string;
  applyUserName?: string;
  /** 1审批中 2通过 3驳回 4撤回 */
  status?: number;
  currentNodeKey?: string;
  createTime?: string;
  finishTime?: string;
}

/** 审批任务 */
export interface BpmTaskRecord {
  id: string;
  instanceId: string;
  nodeKey?: string;
  nodeName?: string;
  assignee?: string;
  assigneeName?: string;
  /** 1待处理 2已处理 3已作废 */
  status?: number;
  /** 1同意 2驳回 */
  result?: number;
  opinion?: string;
  handleTime?: string;
  createTime?: string;
  businessSummary?: string;
}

/** 审批记录（时间线） */
export interface BpmRecordItem {
  id?: string;
  nodeKey?: string;
  nodeName?: string;
  operator?: string;
  operatorName?: string;
  /** 1提交 2同意 3驳回 4撤回 5转办 6抄送 7催办 */
  action?: number;
  opinion?: string;
  createTime?: string;
}

/** 可驳回目标节点（rejectTargets） */
export interface BpmRejectTarget {
  nodeKey: string;
  nodeName: string;
}

/** 审批委托规则 */
export interface BpmDelegateRecord {
  id: string;
  userName?: string;
  delegateUserName?: string;
  startTime?: string;
  endTime?: string;
  /** 1启用 0停用 */
  status?: number;
  remark?: string;
  createTime?: string;
}

/** 发起申请请求 */
export interface BpmSubmitPayload {
  definitionId: string;
  businessId?: string;
  businessSummary: string;
  formData?: Record<string, unknown>;
  chosenAssignees?: Record<string, string[]>;
}

/** 图渲染状态（diagramState） */
export interface BpmDiagramState {
  bpmnXml?: string;
  currentNodeKey?: string;
  passedNodeKeys?: string[];
  pendingNodeKeys?: string[];
  status?: number;
}

// ---------- 在线表单 ----------

/** 在线表单字段类型 */
export type FormFieldType =
  | 'input' | 'textarea' | 'number' | 'date' | 'time' | 'dateRange' | 'timeRange'
  | 'rate' | 'slider'
  | 'select' | 'radio' | 'checkbox' | 'switch' | 'cascader' | 'treeSelect' | 'transfer' | 'segmented'
  | 'upload' | 'image' | 'audio' | 'video' | 'richText'
  | 'staticText' | 'divider' | 'groupTitle' | 'card' | 'collapse' | 'tabs' | 'alert' | 'steps';

/** 无值控件：纯展示，不写入 formData、不参与必填校验 */
export const FORM_DISPLAY_TYPES: FormFieldType[] = [
  'staticText', 'divider', 'groupTitle', 'card', 'collapse', 'tabs', 'alert', 'steps',
];

/** 文件类控件：值统一为 FormFileItem[]，走文件中心 + 审批文件白名单 */
export const FORM_FILE_TYPES: FormFieldType[] = ['upload', 'image', 'audio', 'video'];

/** 文件字段里单个文件的持久化结构（不存短时效预览 URL） */
export interface FormFileItem {
  id: string;
  name: string;
}

/** 级联选择树节点（与 antd Cascader 的 label/value/children 结构一致） */
export interface FormCascaderOption {
  label: string;
  value: string;
  children?: FormCascaderOption[];
}

/** 在线表单字段设计 */
export interface FormFieldSchema {
  /** 控件类型 */
  type: FormFieldType;
  /** 显示标签（staticText 用 label 存正文；divider 用 label 存可选标题） */
  label: string;
  /** 字段名（提交进 formData 的 key） */
  key: string;
  placeholder?: string;
  required?: boolean;
  /** select/radio/checkbox 的可选项 */
  options?: string[];
  /** cascader 控件：树形选项（由设计器「每行一条 父/子/孙 路径」解析） */
  cascadeOptions?: FormCascaderOption[];
  /** upload/image/audio/video 控件：允许的文件类型（逗号分隔扩展名/MIME，留空不限制） */
  accept?: string;
  /** upload/image/audio/video 控件：最多上传数量（缺省 5） */
  maxCount?: number;
  /** richText 控件：编辑器预设（缺省 notice，支持标题/图片/颜色等完整能力） */
  richPreset?: 'notice' | 'comment' | 'kb';
  /** 展示类控件（card/collapse/tabs/alert）正文；groupTitle/steps 可留空 */
  content?: string;
  /** alert 控件：提示语气（缺省 info） */
  alertType?: 'info' | 'success' | 'warning' | 'error';
  /** rate 控件：评分满分星数（缺省 5） */
  count?: number;
  /** rate 控件：是否允许半星 */
  allowHalf?: boolean;
  /** slider 控件：最小值 / 最大值 / 步长（缺省 0 / 100 / 1） */
  min?: number;
  max?: number;
  step?: number;
  /** 占列宽度（antd 24 栅格：24整行 18=3/4 16=2/3 12=半行 8=1/3 6=1/4；缺省按类型兜底） */
  span?: number;
}

/** 判断字段是否为无值展示控件 */
export const isDisplayField = (type: FormFieldType): boolean => FORM_DISPLAY_TYPES.includes(type);

/** 判断字段是否为文件类控件 */
export const isFileField = (type: FormFieldType): boolean => FORM_FILE_TYPES.includes(type);

/** 在线表单设计（schema_json 的结构） */
export interface FormSchema {
  fields: FormFieldSchema[];
}

// ---------- 公共辅助 ----------

/** 用户下拉项 */
export interface BpmUserOption {
  userName: string;
  nickName: string;
}
