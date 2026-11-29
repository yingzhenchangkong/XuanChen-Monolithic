/**
 * XuanChen BPMN 扩展描述符（与后端 BpmnDiagramParser 的 xc 命名空间一致）
 *
 * - bpmn:UserTask    追加 xc:approvalMode（1或签 2会签）、xc:rules（JSON 数组字符串）、
 *                    xc:handlers（节点后端联动，JSON 数组字符串）
 * - bpmn:SendTask    追加 xc:rules（抄送对象规则，仅指定用户/指定角色）、xc:handlers
 * - bpmn:ServiceTask 追加 xc:handlers（服务节点必须配置处理器）
 * - bpmn:EndEvent    追加 xc:handlers（结束联动，token 到达时实时同步执行，可选）
 * - bpmn:SequenceFlow 追加 xc:condition（条件表达式；网关默认流用 BPMN 标准 default 属性）
 */
export const XcModdleDescriptor = {
  name: 'XuanChen BusinessProcess',
  // 🔴 必须与后端 BpmnDiagramParser.XC_NS 完全一致：不一致时 bpmn-js 会把写入的属性
  // 导出成 xc_1:rules（自动分配新前缀），后端 getAttributeNS/getAttribute("xc:rules") 都读不到，
  // 保存时误报「未配置审批人规则」。历史 XML 里的旧 URI 由设计器导入前归一化。
  uri: 'http://xuanchen-monolithic.cn/schema/bpmn/xc',
  prefix: 'xc',
  xml: { tagAlias: 'lowerCase' },
  types: [
    {
      name: 'XcUserTaskExt',
      extends: ['bpmn:UserTask'],
      properties: [
        { name: 'approvalMode', isAttr: true, type: 'String' },
        { name: 'rules', isAttr: true, type: 'String' },
        { name: 'handlers', isAttr: true, type: 'String' },
      ],
    },
    {
      name: 'XcSendTaskExt',
      extends: ['bpmn:SendTask'],
      properties: [
        { name: 'rules', isAttr: true, type: 'String' },
        { name: 'handlers', isAttr: true, type: 'String' },
      ],
    },
    {
      name: 'XcServiceTaskExt',
      extends: ['bpmn:ServiceTask'],
      properties: [{ name: 'handlers', isAttr: true, type: 'String' }],
    },
    {
      name: 'XcEndEventExt',
      extends: ['bpmn:EndEvent'],
      properties: [{ name: 'handlers', isAttr: true, type: 'String' }],
    },
    {
      name: 'XcSequenceFlowExt',
      extends: ['bpmn:SequenceFlow'],
      properties: [{ name: 'condition', isAttr: true, type: 'String' }],
    },
  ],
  enumerations: [],
  associations: [],
};

/** 审批人规则项（随 xc:rules JSON 存于用户任务） */
export interface XcRuleItem {
  ruleType: number; // 1指定用户 2指定角色 3发起人自选 4部门负责人 5直属上级(第N级主管) 6表单字段指定
  ruleValue: string;
}

/** 从用户任务元素读取规则（容错） */
export const readRules = (element: any): XcRuleItem[] => {
  try {
    const raw = element?.businessObject?.get?.('xc:rules') ?? element?.businessObject?.rules;
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
};

/** 写入用户任务规则 */
export const writeRules = (modeling: any, element: any, rules: XcRuleItem[]) => {
  modeling.updateProperties(element, { 'xc:rules': JSON.stringify(rules) });
};

/** 节点后端联动处理器（随 xc:handlers JSON 存于节点，后端 BpmNodeExecutor 执行） */
export interface XcHandlerItem {
  /** 处理器标识（后端 BpmNodeHandler.code，白名单内） */
  code: string;
  /** 执行阶段：SERVICE / ON_ENTER / ON_APPROVE / ON_REJECT / ON_END */
  phase: string;
  /** 参数（键值对，值支持 ${form.xxx} 变量引用） */
  params: Record<string, string>;
  /** 是否事务提交后异步执行（失败不阻断流转） */
  async: boolean;
  /** 失败策略：1中止 2重试后中止 3忽略 */
  failPolicy: number;
}

/** 从节点读取后端联动配置（容错：params 兼容对象与字符串两种存法） */
export const readHandlers = (element: any): XcHandlerItem[] => {
  try {
    const raw = element?.businessObject?.get?.('xc:handlers') ?? element?.businessObject?.handlers;
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    if (!Array.isArray(parsed)) return [];
    return parsed.map((item: any) => {
      let params: Record<string, string> = {};
      if (item?.params) {
        if (typeof item.params === 'string') {
          try {
            params = JSON.parse(item.params) ?? {};
          } catch {
            params = {};
          }
        } else if (typeof item.params === 'object') {
          params = item.params;
        }
      }
      return {
        code: item?.code ?? '',
        phase: item?.phase || 'SERVICE',
        params,
        async: !!item?.async,
        failPolicy: Number(item?.failPolicy) || 1,
      };
    });
  } catch {
    return [];
  }
};

/** 写入节点后端联动配置（无处理器时移除属性，避免残留空数组） */
export const writeHandlers = (modeling: any, element: any, handlers: XcHandlerItem[]) => {
  const payload = handlers
    .filter((handler) => handler.code)
    .map((handler) => ({
      code: handler.code,
      phase: handler.phase || 'SERVICE',
      params: JSON.stringify(handler.params ?? {}),
      async: !!handler.async,
      failPolicy: handler.failPolicy || 1,
    }));
  modeling.updateProperties(element, {
    'xc:handlers': payload.length ? JSON.stringify(payload) : undefined,
  });
};
