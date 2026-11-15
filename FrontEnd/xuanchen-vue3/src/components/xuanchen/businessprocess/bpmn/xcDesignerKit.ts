/**
 * bpmn-js 设计器中文适配（XC 约定）
 *
 * <p>1) 翻译模块：覆盖调色板、元素右键菜单、属性替换菜单中的英文文案（bpmn-js 内置英文，无官方中文包）；</p>
 * <p>2) 白名单调色板：替换 bpmn-js 默认 paletteProvider（默认含 创建任务/网关/泳池 等非白名单元素，
 * 且标题全为英文），只暴露 审批流程 允许的元素，标题为中文。</p>
 */

/** 英文 -> 中文 文案表（覆盖 palette / context-pad / replace-menu 常见文案） */
const DICT: Record<string, string> = {
  // 工具
  'Activate hand tool': '抓手工具（拖动画布）',
  'Activate the hand tool': '抓手工具（拖动画布）',
  'Activate lasso tool': '套索选择（框选元素）',
  'Activate the lasso tool': '套索选择（框选元素）',
  'Activate create/remove space tool': '空间工具（拖拽留白/压缩）',
  'Activate the create/remove space tool': '空间工具（拖拽留白/压缩）',
  'Activate global connect tool': '连线工具（点击后在两个元素间拖拽）',
  "Activate the global connect tool": '连线工具（点击后在两个元素间拖拽）',
  // 调色板创建
  'Create start event': '创建开始事件',
  'Create end event': '创建结束事件',
  'Create task': '创建任务',
  'Create service task': '创建服务节点',
  'Create gateway': '创建网关',
  'Create group': '创建分组',
  'Create data object reference': '创建数据对象',
  'Create data store reference': '创建数据存储',
  'Create intermediate/boundary event': '创建中间/边界事件',
  'Create pool/participant': '创建泳池/参与者',
  'Create expanded sub-process': '创建展开子流程',
  // 右键/追加菜单
  'Append task': '追加任务',
  'Append end event': '追加结束事件',
  'Append gateway': '追加网关',
  'Append receive task': '追加接收任务',
  'Append compensation activity': '追加补偿活动',
  'Append intermediate/boundary event': '追加中间/边界事件',
  'Append message intermediate catch event': '追加消息中间捕获事件',
  'Append signal intermediate catch event': '追加信号中间捕获事件',
  'Append timer intermediate catch event': '追加定时中间捕获事件',
  'Append conditional intermediate catch event': '追加条件中间捕获事件',
  'Add text annotation': '添加文本注释',
  'Add lane above': '在上方添加泳道',
  'Add lane below': '在下方添加泳道',
  'Divide into three lanes': '拆分为三条泳道',
  'Divide into two lanes': '拆分为两条泳道',
  'Change element': '更改元素',
  'Change type': '更改类型',
  'Connect to other element': '连接到其他元素',
  'Connect using sequence/message flow or association': '用连线连接',
  'Connect using association': '用关联连接',
  'Connect using data input association': '用数据输入关联连接',
  'Delete': '删除',
  'Collection': '集合',
  'Loop': '循环',
  'Parallel multi-instance': '并行多实例',
  'Sequential multi-instance': '串行多实例',
  'Participant multiplicity': '参与者多重性',
  'Toggle non-interrupting': '切换非中断',
  // 模板（带占位符）
  'Append {type}': '追加{type}',
  'Create {type}': '创建{type}',
  'Remove {type}': '移除{type}',
  // 元素类型名（作为 {type} 替换值被二次翻译）
  'Start event': '开始事件',
  'End event': '结束事件',
  'Task': '任务',
  'User task': '审批节点',
  'Send task': '抄送节点',
  'Service task': '服务节点',
  'Manual task': '手动任务',
  'Business rule task': '业务规则任务',
  'Script task': '脚本任务',
  'Call activity': '调用活动',
  'Sub-process': '子流程',
  'Expanded sub-process': '展开子流程',
  'Transaction': '事务',
  'Event sub-process': '事件子流程',
  'Exclusive gateway': '排他网关',
  'Parallel gateway': '并行网关',
  'Inclusive gateway': '包容网关',
  'Event-based gateway': '事件网关',
  'Complex gateway': '复杂网关',
  'Intermediate throw event': '中间抛出事件',
  'Intermediate catch event': '中间捕获事件',
  'Boundary event': '边界事件',
  'Text annotation': '文本注释',
  'Group': '分组',
  'Data object': '数据对象',
  'Data store': '数据存储',
  'Pool': '泳池',
  'Lane': '泳道',
};

/** 自定义 translate 服务：先查词典，再按 replacements 填充 {xxx} 占位符 */
export function xcTranslate(template: string, replacements?: Record<string, string>): string {
  let text = DICT[template] ?? template;
  if (replacements) {
    for (const [key, value] of Object.entries(replacements)) {
      text = text.split(`{${key}}`).join(String(value));
    }
  }
  return text;
}

/** 覆盖 bpmn-js 默认 translate（默认实现原样返回英文） */
export const XcTranslateModule = {
  translate: ['value', xcTranslate],
};

/** 白名单调色板条目（中文标题） */
function XcPaletteProvider(
  this: any,
  palette: any,
  create: any,
  elementFactory: any,
  globalConnect: any,
  handTool: any,
  lassoTool: any,
  spaceTool: any,
) {
  palette.registerProvider(this);
  this.getPaletteEntries = () => {
    const createAction = (type: string, group: string, className: string, title: string) => ({
      group,
      className,
      title,
      action: {
        dragstart: (event: any) => create.start(event, elementFactory.createShape({ type })),
        click: (event: any) => create.start(event, elementFactory.createShape({ type })),
      },
    });
    return {
      'tool-hand': {
        group: 'tools',
        className: 'bpmn-icon-hand-tool',
        title: '抓手工具（拖动画布）',
        shortcut: 'H',
        action: { click: (event: any) => handTool.activateHand(event) },
      },
      'tool-lasso': {
        group: 'tools',
        className: 'bpmn-icon-lasso-tool',
        title: '套索选择（框选元素）',
        shortcut: 'L',
        action: { click: (event: any) => lassoTool.activateSelection(event) },
      },
      'tool-space': {
        group: 'tools',
        className: 'bpmn-icon-space-tool',
        title: '空间工具（拖拽留白/压缩）',
        shortcut: 'S',
        action: { click: (event: any) => spaceTool.activateSelection(event) },
      },
      'tool-connect': {
        group: 'tools',
        className: 'bpmn-icon-connection-multi',
        title: '连线工具（点击后在两个元素间拖拽）',
        shortcut: 'C',
        action: { click: (event: any) => globalConnect.toggle(event) },
      },
      'tool-separator': { separator: true },
      'create.start-event': createAction('bpmn:StartEvent', 'event', 'bpmn-icon-start-event-none', '创建开始事件'),
      'create.end-event': createAction('bpmn:EndEvent', 'event', 'bpmn-icon-end-event-none', '创建结束事件'),
      'create.exclusive-gateway': createAction('bpmn:ExclusiveGateway', 'gateway', 'bpmn-icon-gateway-xor', '创建排他网关'),
      'create.parallel-gateway': createAction('bpmn:ParallelGateway', 'gateway', 'bpmn-icon-gateway-parallel', '创建并行网关'),
      'create.user-task': createAction('bpmn:UserTask', 'activity', 'bpmn-icon-user-task', '创建审批节点'),
      'create.send-task': createAction('bpmn:SendTask', 'activity', 'bpmn-icon-send-task', '创建抄送节点'),
      'create.service-task': createAction('bpmn:ServiceTask', 'activity', 'bpmn-icon-service-task', '创建服务节点（调用后端处理）'),
      'create.data-object': createAction('bpmn:DataObjectReference', 'data-object', 'bpmn-icon-data-object', '创建数据对象（仅展示）'),
      'create.data-store': createAction('bpmn:DataStoreReference', 'data-store', 'bpmn-icon-data-store', '创建数据存储（仅展示）'),
      'create.group': createAction('bpmn:Group', 'artifact', 'bpmn-icon-group', '创建分组（框选标注）'),
      'create.text-annotation': createAction('bpmn:TextAnnotation', 'artifact', 'bpmn-icon-text-annotation', '创建文本注释'),
    };
  };
}
XcPaletteProvider.$inject = [
  'palette', 'create', 'elementFactory', 'globalConnect', 'handTool', 'lassoTool', 'spaceTool',
];

/**
 * 覆盖式调色板模块：注册同名 paletteProvider，替换 bpmn-js 默认调色板
 * （默认条目会放行 任务/泳池/数据对象 等非白名单元素，且标题为英文）
 */
export const XcPaletteModule = {
  __init__: ['paletteProvider'],
  paletteProvider: ['type', XcPaletteProvider],
};
