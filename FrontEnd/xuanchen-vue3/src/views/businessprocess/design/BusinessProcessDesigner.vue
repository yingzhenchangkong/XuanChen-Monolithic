<template>
  <div class="bpm-designer xc-bpmn-themed">
    <!-- 顶部工具栏 -->
    <div class="bpm-designer-toolbar">
      <a-button @click="handleBack">
        <ArrowLeftOutlined /> 返回
      </a-button>
      <span class="bpm-designer-title">{{ definitionName || '流程设计' }}</span>
      <a-button-group>
        <a-button @click="handleUndo" title="撤销">
          <UndoOutlined />
        </a-button>
        <a-button @click="handleRedo" title="恢复">
          <RedoOutlined />
        </a-button>
        <a-button @click="handleZoomReset" title="自适应画布">
          <CompressOutlined />
        </a-button>
      </a-button-group>
      <div class="bpm-designer-spacer"></div>
      <span class="bpm-designer-form-label">在线表单：</span>
      <a-select v-model:value="boundFormId" class="bpm-designer-form-select" allowClear placeholder="不使用在线表单"
        @change="handleBindForm">
        <a-select-option v-for="form in formOptions" :key="form.id" :value="form.id">
          {{ form.formName }}
        </a-select-option>
      </a-select>
      <a-tag v-if="dirty" color="orange">有未保存更改</a-tag>
      <a-button type="primary" :loading="saving" @click="handleSave">
        <SaveOutlined /> 保存流程图
      </a-button>
    </div>

    <div class="bpm-designer-body">
      <!-- 画布 -->
      <div ref="canvasRef" class="bpm-designer-canvas"></div>

      <!-- 属性侧栏 -->
      <div class="bpm-designer-panel">
        <template v-if="!selectedElement">
          <div class="bpm-panel-empty">
            <p>左侧调色板分两组：</p>
            <ul>
              <li><b>画布工具</b>：抓手（拖动画布）、套索（框选）、空间（拖拽留白）、连线</li>
              <li><b>流程元素</b>：开始事件 / 结束事件 / 审批节点（用户任务）/ 抄送节点 / 服务节点（调用后端代码）/ 排他网关（条件分支）/ 并行网关（多分支同时进行）</li>
              <li><b>标注元素</b>：数据对象 / 数据存储 / 分组 / 文本注释（仅画图标注，不参与流转）</li>
            </ul>
            <p><b>操作方法</b>：点击或拖拽左侧调色板图标 → 移动鼠标到画布目标位置 → 单击放置；</p>
            <p>将鼠标悬停在元素上可拖出连线（也可用画布工具组的箭头图标连线），把开始事件连到审批节点、最终连到结束事件。</p>
            <p>选中画布中的元素后在此配置属性。</p>
          </div>
        </template>
        <template v-else>
          <h4 class="bpm-panel-title">{{ panelTitle }}</h4>

          <div class="bpm-panel-field">
            <label>节点名称</label>
            <a-input v-model:value="panel.name" :maxlength="100" allowClear
              :disabled="selectedType === 'bpmn:StartEvent' || selectedType === 'bpmn:EndEvent'" @change="applyName" />
          </div>

          <!-- 用户任务：审批方式 + 审批人规则 -->
          <template v-if="selectedType === 'bpmn:UserTask'">
            <div class="bpm-panel-field">
              <label>审批方式</label>
              <a-radio-group v-model:value="panel.approvalMode" @change="applyApprovalMode">
                <a-radio :value="1">或签</a-radio>
                <a-radio :value="2">会签</a-radio>
              </a-radio-group>
              <div class="bpm-panel-hint">{{ approvalModeText(panel.approvalMode) }}</div>
            </div>
            <div class="bpm-panel-field">
              <label>审批人规则（多规则取并集）</label>
              <div v-for="(rule, idx) in panel.rules" :key="idx" class="bpm-rule-row">
                <a-select v-model:value="rule.ruleType" style="width: 130px" @change="applyRules">
                  <a-select-option :value="1">指定用户</a-select-option>
                  <a-select-option :value="2">指定角色</a-select-option>
                  <a-select-option :value="3">发起人自选</a-select-option>
                  <a-select-option :value="4">部门负责人</a-select-option>
                  <a-select-option :value="5">直属上级</a-select-option>
                  <a-select-option :value="6">表单字段</a-select-option>
                </a-select>
                <a-input v-if="rule.ruleType === 1" v-model:value="rule.ruleValue" style="flex: 1"
                  placeholder="用户名，逗号分隔" @change="applyRules" />
                <a-input v-else-if="rule.ruleType === 2" v-model:value="rule.ruleValue" style="flex: 1"
                  placeholder="角色编码" @change="applyRules" />
                <span v-else-if="rule.ruleType === 3" class="bpm-rule-hint">发起时选择</span>
                <a-input v-else-if="rule.ruleType === 4" v-model:value="rule.ruleValue" style="flex: 1"
                  placeholder="部门编码，留空=发起人所在部门" @change="applyRules" />
                <a-select v-else-if="rule.ruleType === 5" v-model:value="rule.ruleValue" style="flex: 1"
                  placeholder="第几级主管" @change="applyRules">
                  <a-select-option value="1">第1级（本部门负责人）</a-select-option>
                  <a-select-option value="2">第2级（上级部门负责人）</a-select-option>
                  <a-select-option value="3">第3级</a-select-option>
                  <a-select-option value="4">第4级</a-select-option>
                  <a-select-option value="5">第5级</a-select-option>
                </a-select>
                <a-input v-else-if="rule.ruleType === 6" v-model:value="rule.ruleValue" style="flex: 1"
                  placeholder="表单字段名（值为用户名或用户名数组）" @change="applyRules" />
                <a-input v-else v-model:value="rule.ruleValue" style="flex: 1" @change="applyRules" />
                <a @click="removeRule(idx)">
                  <MinusCircleOutlined />
                </a>
              </div>
              <a @click="addRule">
                <PlusCircleOutlined /> 添加规则
              </a>
            </div>
          </template>

          <!-- 抄送节点：抄送对象规则（仅指定用户/角色） -->
          <template v-if="selectedType === 'bpmn:SendTask'">
            <div class="bpm-panel-field">
              <label>抄送对象规则（多规则取并集）</label>
              <div v-for="(rule, idx) in panel.rules" :key="idx" class="bpm-rule-row">
                <a-select v-model:value="rule.ruleType" style="width: 130px" @change="applyRules">
                  <a-select-option :value="1">指定用户</a-select-option>
                  <a-select-option :value="2">指定角色</a-select-option>
                </a-select>
                <a-input v-model:value="rule.ruleValue" style="flex: 1"
                  :placeholder="rule.ruleType === 1 ? '用户名，逗号分隔' : '角色编码'" @change="applyRules" />
                <a @click="removeRule(idx)">
                  <MinusCircleOutlined />
                </a>
              </div>
              <a @click="addRule">
                <PlusCircleOutlined /> 添加规则
              </a>
              <div class="bpm-panel-hint">流转到该节点时向抄送对象推送通知，不影响流程推进。</div>
            </div>
          </template>

          <!-- 后端联动：服务节点 / 审批节点 / 抄送节点均可挂接后端处理器 -->
          <template v-if="supportsHandlers">
            <div class="bpm-panel-field">
              <label>后端联动（调用后端代码）
                <a-tooltip placement="right">
                  <template #title>
                    <div>为该节点挂接后端注册的处理器（Java 白名单，清单由 GET /businessprocess/handler/list 提供，设计器不能自由指定）。</div>
                    <div>服务节点：必须至少配置一个，流程走到即执行，同步失败会回滚本次流转。</div>
                    <div>结束事件：到达时实时执行（同步同事务，失败回滚）；多个结束节点可分别配置，实现不同的终止联动。</div>
                    <div>审批/抄送节点：可选「进入节点 / 审批通过 / 驳回」时机，例如审批通过后回写业务状态。</div>
                    <div>参数支持 ${form.字段名} / ${applyUser} / ${instanceId} / ${nodeKey}。</div>
                  </template>
                  <QuestionCircleOutlined class="bpm-help-icon" />
                </a-tooltip>
              </label>
              <a class="bpm-handler-add" @click="addHandler"><PlusCircleOutlined /> 添加</a>
              <div v-for="(handler, idx) in panel.handlers" :key="idx" class="bpm-handler-card">
                <div class="bpm-handler-head">
                  <a-select v-model:value="handler.code" style="flex: 1" placeholder="选择处理器"
                    show-search option-filter-prop="label" :options="handlerOptions"
                    @change="onHandlerCodeChange(handler)" />
                  <a @click="removeHandler(idx)"><MinusCircleOutlined /></a>
                </div>
                <div class="bpm-handler-row" v-if="phaseOptions.length > 1">
                  <span class="bpm-handler-label">执行时机</span>
                  <a-select v-model:value="handler.phase" style="flex: 1" :options="phaseOptions"
                    @change="applyHandlers" />
                </div>
                <div class="bpm-handler-row" v-for="spec in handlerParams(handler.code)" :key="spec.name">
                  <span class="bpm-handler-label">{{ spec.label || spec.name }}</span>
                  <a-input v-model:value="handler.params[spec.name]" style="flex: 1"
                    :placeholder="spec.defaultValue || '值，支持 ${form.字段名}'" @change="applyHandlers" />
                </div>
                <div class="bpm-handler-row">
                  <a-checkbox v-model:checked="handler.async" @change="applyHandlers">
                    事务提交后异步执行
                  </a-checkbox>
                </div>
                <div class="bpm-handler-row" v-if="!handler.async">
                  <span class="bpm-handler-label">失败策略</span>
                  <a-select v-model:value="handler.failPolicy" style="flex: 1" :options="failPolicyOptions"
                    @change="applyHandlers" />
                </div>
              </div>
            </div>
          </template>

          <!-- 顺序流：条件表达式（可视化构造 + 手工输入） + 默认流 -->
          <template v-if="selectedType === 'bpmn:SequenceFlow'">
            <div class="bpm-panel-field">
              <label>条件表达式（网关出边）</label>
              <template v-if="panel.isGatewayOut">
                <div class="bpm-cond-builder">
                  <a-input v-model:value="panel.condVar" style="flex: 1" placeholder="变量名" />
                  <a-select v-model:value="panel.condOp" style="width: 88px">
                    <a-select-option value="==">等于</a-select-option>
                    <a-select-option value="!=">不等于</a-select-option>
                    <a-select-option value="&gt;">大于</a-select-option>
                    <a-select-option value="&gt;=">大于等于</a-select-option>
                    <a-select-option value="&lt;">小于</a-select-option>
                    <a-select-option value="&lt;=">小于等于</a-select-option>
                  </a-select>
                  <a-input v-model:value="panel.condValue" style="flex: 1" placeholder="比较值" />
                  <a-button size="small" @click="buildCondition">生成</a-button>
                </div>
                <div class="bpm-panel-hint">变量为业务表单字段或 applyUser；数字不加引号，文本自动加单引号。</div>
              </template>
              <a-input v-model:value="panel.condition" placeholder="如 amount > 5000" allowClear
                :disabled="!panel.isGatewayOut" @change="applyCondition" />
              <div class="bpm-panel-hint" v-if="!panel.isGatewayOut">仅排他网关的出边支持条件表达式</div>
              <div class="bpm-panel-hint" v-else>
                也可直接手写表达式；语法在保存时校验
              </div>
            </div>
            <div class="bpm-panel-field" v-if="panel.isGatewayOut">
              <a-checkbox :checked="panel.isDefaultFlow" @change="applyDefaultFlow">
                设为网关默认流（条件均不满足时走此边）
              </a-checkbox>
            </div>
          </template>

          <template v-if="selectedType === 'bpmn:ExclusiveGateway'">
            <div class="bpm-panel-hint">
              网关按出边上的条件表达式选择路径；请为每条出边配置条件，或指定其中一条为默认流。
            </div>
          </template>

          <template v-if="selectedType === 'bpmn:ParallelGateway'">
            <div class="bpm-panel-hint">
              并行网关无需条件：多入边=汇聚（所有分支到齐才继续），多出边=分叉（所有分支同时推进）。<br />
              注意：所有并行分支必须最终汇合到同一汇聚网关后再进入结束节点，避免分支各自直达结束。
            </div>
          </template>
        </template>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, markRaw, nextTick, onBeforeUnmount, onMounted, reactive, ref, shallowRef } from 'vue';
import { useRoute, useRouter, onBeforeRouteLeave } from 'vue-router';
import { Modal, message } from 'ant-design-vue';
import Modeler from 'bpmn-js/lib/Modeler';
import 'bpmn-js/dist/assets/diagram-js.css';
import 'bpmn-js/dist/assets/bpmn-font/css/bpmn-embedded.css';
import '@/components/xuanchen/businessprocess/bpmn/bpmn-theme.css';
import {
  ArrowLeftOutlined, CompressOutlined, MinusCircleOutlined, PlusCircleOutlined,
  QuestionCircleOutlined, RedoOutlined, SaveOutlined, UndoOutlined,
} from '@ant-design/icons-vue';

import {
  XcModdleDescriptor, readHandlers, readRules, writeHandlers, writeRules,
} from '@/components/xuanchen/businessprocess/bpmn/xcModdle';
import { getBpmnRendererThemeConfig } from '@/components/xuanchen/businessprocess/bpmn/bpmnTheme';
import type { XcHandlerItem } from '@/components/xuanchen/businessprocess/bpmn/xcModdle';
import { XcPaletteModule, XcTranslateModule } from '@/components/xuanchen/businessprocess/bpmn/xcDesignerKit';
import { approvalModeText } from '../businessprocess.data';
import { getNodeHandlerListApi } from '../businessprocess.api';
import type { BpmNodeHandlerOption } from '../businessprocess.api';
import {
  bindDefinitionFormApi, getDiagramApi, saveDiagramApi,
} from '../definition/definition.api';
import { getFormOptionsApi } from '../form/form.api';
import type { OnlineFormRecord } from '../form/form.types';

const EMPTY_DIAGRAM_XML = `<?xml version="1.0" encoding="UTF-8"?>
<bpmn:definitions xmlns:bpmn="http://www.omg.org/spec/BPMN/20100524/MODEL"
  xmlns:bpmndi="http://www.omg.org/spec/BPMN/20100524/DI"
  xmlns:dc="http://www.omg.org/spec/DD/20100524/DC"
  xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
  xmlns:xc="http://xuanchen-monolithic.cn/schema/bpmn/xc"
  id="xc-definitions" targetNamespace="http://bpmn.io/schema/bpmn">
  <bpmn:process id="xc-process" isExecutable="false">
    <bpmn:startEvent id="StartEvent_1" name="开始" />
  </bpmn:process>
  <bpmndi:BPMNDiagram id="xc-diagram">
    <bpmndi:BPMNPlane id="xc-plane" bpmnElement="xc-process">
      <bpmndi:BPMNShape id="StartEvent_1_di" bpmnElement="StartEvent_1">
        <dc:Bounds x="182" y="182" width="36" height="36" />
      </bpmndi:BPMNShape>
    </bpmndi:BPMNPlane>
  </bpmndi:BPMNDiagram>
</bpmn:definitions>`;

const route = useRoute();
const router = useRouter();
const definitionId = String(route.params.id ?? '');

const canvasRef = ref<HTMLDivElement>();
const definitionName = ref('');
/** 绑定的在线表单（空 = 不使用在线表单） */
const boundFormId = ref('');
const formOptions = ref<OnlineFormRecord[]>([]);
const saving = ref(false);
const dirty = ref(false);
/** 选中的 bpmn-js 元素：必须用 shallowRef + markRaw，否则 Vue 深层代理会污染 bpmn-js 内部状态（labels 只读属性报错） */
const selectedElement = shallowRef<any>(null);
const selectedType = ref('');

/** 属性侧栏标题 */
const panelTitle = computed(() => {
  switch (selectedType.value) {
    case 'bpmn:StartEvent': return '开始事件';
    case 'bpmn:EndEvent': return '结束事件';
    case 'bpmn:UserTask': return '审批节点';
    case 'bpmn:SendTask': return '抄送节点';
    case 'bpmn:ServiceTask': return '服务节点';
    case 'bpmn:ExclusiveGateway': return '排他网关';
    case 'bpmn:ParallelGateway': return '并行网关';
    case 'bpmn:SequenceFlow': return '连线';
    case 'bpmn:TextAnnotation': return '文本注释';
    case 'bpmn:Group': return '分组';
    case 'bpmn:DataObjectReference': return '数据对象';
    case 'bpmn:DataStoreReference': return '数据存储';
    default: return '属性';
  }
});

const panel = reactive({
  name: '',
  approvalMode: 1 as number,
  rules: [] as Array<{ ruleType: number; ruleValue: string }>,
  handlers: [] as XcHandlerItem[],
  condition: '',
  isGatewayOut: false,
  isDefaultFlow: false,
  condVar: '',
  condOp: '==' as string,
  condValue: '',
});

/** 后端可选处理器（白名单，来自 /businessprocess/handler/list） */
const handlerCatalog = ref<BpmNodeHandlerOption[]>([]);
const handlerOptions = computed(() =>
  handlerCatalog.value.map((item) => ({ value: item.code, label: item.name })),
);
/** 当前节点是否支持后端联动 */
const supportsHandlers = computed(() =>
  ['bpmn:UserTask', 'bpmn:SendTask', 'bpmn:ServiceTask', 'bpmn:EndEvent'].includes(selectedType.value),
);
/** 执行时机：服务节点只有 SERVICE；结束事件只有 ON_END；审批/抄送节点可挂事件钩子 */
const phaseOptions = computed(() => {
  if (selectedType.value === 'bpmn:ServiceTask') {
    return [{ value: 'SERVICE', label: '节点执行' }];
  }
  if (selectedType.value === 'bpmn:EndEvent') {
    return [{ value: 'ON_END', label: '到达结束节点（实时执行）' }];
  }
  return [
    { value: 'ON_ENTER', label: '进入节点（生成待办前）' },
    { value: 'ON_APPROVE', label: '审批通过（真正推进时）' },
    { value: 'ON_REJECT', label: '审批驳回' },
  ];
});
const failPolicyOptions = [
  { value: 1, label: '中止本节点（回滚本次流转）' },
  { value: 2, label: '重试 3 次后中止' },
  { value: 3, label: '忽略（仅记录日志）' },
];

/** 取指定处理器的参数定义 */
const handlerParams = (code: string) =>
  handlerCatalog.value.find((item) => item.code === code)?.params ?? [];

let modeler: any = null;
let modeling: any = null;

/**
 * 面板自身触发的属性写入标记：写入期间 element.changed 不回读刷新面板。
 * 否则「添加未选处理器的卡片 → 删除任一卡片」时，writeHandlers 会过滤空码条目，
 * element.changed 回读后 panel.handlers 被清空，表现为两张卡片同时消失。
 */
let panelWriting = false;
const withPanelWrite = (fn: () => void) => {
  panelWriting = true;
  try {
    fn();
  } finally {
    // bpmn-js 同步派发 element.changed，宏任务结束后复位
    setTimeout(() => { panelWriting = false; }, 0);
  }
};

const refreshPanel = (element: any) => {
  selectedElement.value = element ? markRaw(element) : null;
  if (!element || !element.businessObject) {
    selectedType.value = '';
    return;
  }
  selectedType.value = element.type;
  // 文本注释显示文本存于 text 属性，其余元素存于 name
  panel.name = element.type === 'bpmn:TextAnnotation'
    ? (element.businessObject.text ?? '')
    : (element.businessObject.name ?? '');
  panel.approvalMode = Number(element.businessObject.get('xc:approvalMode') ?? 1) || 1;
  panel.rules = readRules(element).map((r: { ruleType: number; ruleValue?: string }) => ({
    ruleType: r.ruleType, ruleValue: r.ruleValue ?? '',
  }));
  panel.handlers = readHandlers(element);
  // 各节点只允许自己的合法阶段：结束事件固定 ON_END；审批/抄送不支持 SERVICE，历史脏值按"审批通过"兜底
  if (element.type === 'bpmn:EndEvent') {
    panel.handlers.forEach((handler) => {
      handler.phase = 'ON_END';
    });
  } else if (element.type !== 'bpmn:ServiceTask') {
    panel.handlers.forEach((handler) => {
      if (handler.phase === 'SERVICE' || handler.phase === 'ON_END') {
        handler.phase = 'ON_APPROVE';
      }
    });
  }
  panel.condition = element.businessObject.get('xc:condition') ?? '';
  // 是否网关出边 + 是否默认流
  const source = element.source;
  panel.isGatewayOut = !!source && source.type === 'bpmn:ExclusiveGateway';
  panel.isDefaultFlow = !!(source?.businessObject?.default && source.businessObject.default === element.businessObject.id);
};

const applyName = () => {
  if (!modeling || !selectedElement.value) return;
  // 文本注释的显示文本是 text 属性（BPMN 规范），其余元素用 name
  withPanelWrite(() => {
    if (selectedType.value === 'bpmn:TextAnnotation') {
      modeling.updateProperties(selectedElement.value, { text: panel.name });
    } else {
      modeling.updateProperties(selectedElement.value, { name: panel.name });
    }
  });
};

const applyApprovalMode = () => {
  if (!modeling || !selectedElement.value) return;
  withPanelWrite(() =>
    modeling.updateProperties(selectedElement.value, { 'xc:approvalMode': String(panel.approvalMode) }));
};

const applyRules = () => {
  if (!modeling || !selectedElement.value) return;
  withPanelWrite(() =>
    writeRules(modeling, selectedElement.value, panel.rules.filter((r) => r.ruleType)));
};

const addRule = () => {
  panel.rules.push({ ruleType: 1, ruleValue: '' });
};

const removeRule = (idx: number) => {
  panel.rules.splice(idx, 1);
  applyRules();
};

// ==================== 后端联动 ====================

const applyHandlers = () => {
  if (!modeling || !selectedElement.value) return;
  withPanelWrite(() =>
    writeHandlers(modeling, selectedElement.value, panel.handlers));
};

/** 新增一条处理器的默认阶段：服务节点固定 SERVICE，结束事件固定 ON_END，其余默认审批通过 */
const defaultPhase = () =>
  selectedType.value === 'bpmn:ServiceTask' ? 'SERVICE'
    : selectedType.value === 'bpmn:EndEvent' ? 'ON_END'
      : 'ON_APPROVE';

const addHandler = () => {
  panel.handlers.push({
    code: '',
    phase: defaultPhase(),
    params: {},
    async: false,
    failPolicy: 1,
  });
};

const removeHandler = (idx: number) => {
  panel.handlers.splice(idx, 1);
  applyHandlers();
};

/** 切换处理器：按参数定义重建参数表（保留同名已填值） */
const onHandlerCodeChange = (handler: XcHandlerItem) => {
  const specs = handlerParams(handler.code);
  const next: Record<string, string> = {};
  specs.forEach((spec) => {
    next[spec.name] = handler.params?.[spec.name] ?? spec.defaultValue ?? '';
  });
  handler.params = next;
  applyHandlers();
};

const applyCondition = () => {
  if (!modeling || !selectedElement.value) return;
  withPanelWrite(() =>
    modeling.updateProperties(selectedElement.value, { 'xc:condition': panel.condition }));
};

/** 可视化条件构造：变量/操作符/值 -> SpEL（数字不加引号，其余加单引号） */
const buildCondition = () => {
  if (!panel.condVar.trim()) {
    message.warning('请先输入变量名');
    return;
  }
  const raw = panel.condValue.trim();
  const literal = raw !== '' && !Number.isNaN(Number(raw)) ? raw : `'${raw.replaceAll("'", "\\'")}'`;
  panel.condition = `${panel.condVar.trim()} ${panel.condOp} ${literal}`;
  applyCondition();
};

const applyDefaultFlow = () => {
  if (!modeling || !selectedElement.value) return;
  const flow = selectedElement.value;
  const source = flow.source;
  if (!source) return;
  if (panel.isDefaultFlow) {
    modeling.updateProperties(source, { default: flow.businessObject.id });
  } else if (source.businessObject?.default === flow.businessObject.id) {
    modeling.updateProperties(source, { default: undefined });
  }
};

const handleUndo = () => modeler?.get('commandStack')?.undo();
const handleRedo = () => modeler?.get('commandStack')?.redo();
const handleZoomReset = () => modeler?.get('canvas')?.zoom('fit-viewport', 'auto');

const handleSave = async () => {
  if (!modeler) return;
  saving.value = true;
  try {
    const { xml } = await modeler.saveXML({ format: true });
    const res = await saveDiagramApi(definitionId, xml);
    if (res.code !== 200) {
      Modal.error({ title: '保存失败（服务端校验未通过）', content: res.msg || '流程图校验失败' });
      return;
    }
    message.success('保存成功！');
    dirty.value = false;
  } catch (e: any) {
    // saveXML 抛错通常是 XML 生成问题（如悬空元素）
    Modal.error({ title: '保存失败', content: e?.message || '流程图导出失败，请检查画布元素' });
  } finally {
    saving.value = false;
  }
};

const handleBack = () => {
  if (dirty.value) {
    Modal.confirm({
      title: '有未保存的更改',
      content: '离开将丢失未保存的流程图修改，确定离开吗？',
      okText: '离开',
      cancelText: '继续编辑',
      onOk: () => router.back(),
    });
  } else {
    router.back();
  }
};

onBeforeRouteLeave((_to, _from, next) => {
  if (!dirty.value) {
    next();
    return;
  }
  Modal.confirm({
    title: '有未保存的更改',
    content: '离开将丢失未保存的流程图修改，确定离开吗？',
    okText: '离开',
    cancelText: '继续编辑',
    onOk: () => next(),
    onCancel: () => next(false),
  });
});

onMounted(async () => {
  await nextTick();
  if (!canvasRef.value || !definitionId) return;
  modeler = new Modeler({
    container: canvasRef.value,
    // bpmn-js 把图形默认色以字面量写进 SVG，需按当前主题注入（浅色白底黑线 / 暗色深底亮线）
    // 🔴 构造 options 本身就是 DI config，bpmnRenderer 必须平铺，不能包一层 config
    bpmnRenderer: getBpmnRendererThemeConfig(),
    // bpmn-js 18 起键盘绑定为隐式（默认绑定到 document），显式 bindTo 会告警且失效
    additionalModules: [XcPaletteModule, XcTranslateModule],
    moddleExtensions: { xc: XcModdleDescriptor },
  });
  modeling = modeler.get('modeling');
  modeler.on('commandStack.changed', () => {
    dirty.value = true;
  });
  modeler.on('selection.changed', (event: any) => {
    refreshPanel(event.newSelection?.[0] ?? null);
  });
  modeler.on('element.changed', (event: any) => {
    // 面板自身写入引起的变化不回读，避免未保存的编辑态被元素状态覆盖
    if (panelWriting) return;
    if (selectedElement.value && event.element?.id === selectedElement.value.id) {
      refreshPanel(event.element);
    }
  });
  try {
    const { bpmnXml, name, onlineFormId } = await getDiagramApi(definitionId);
    definitionName.value = name;
    boundFormId.value = onlineFormId || '';
    // 历史 XML 曾用另一个 xc 命名空间 URI；导入前归一化，否则 moddle 不认扩展属性，
    // 写规则时会导出成 xc_1:rules，后端读不到并误报「未配置审批人规则」。
    const rawXml = bpmnXml && bpmnXml.trim() ? bpmnXml : EMPTY_DIAGRAM_XML;
    const normalizedXml = rawXml.replace(
      /http:\/\/xuanchen\.workbuddy\.cn\/schema\/bpmn\/xc/g,
      'http://xuanchen-monolithic.cn/schema/bpmn/xc',
    );
    await modeler.importXML(normalizedXml);
    modeler.get('canvas').zoom('fit-viewport', 'auto');
    dirty.value = false;
  } catch (e: any) {
    message.error(e?.message || '流程图加载失败');
  }
  // 撤销/恢复后同步 commandStack 基线
  modeler.get('commandStack')?.clear?.();
  // 在线表单下拉选项（加载失败不阻塞设计器）
  try {
    const res = await getFormOptionsApi();
    if (res.code === 200) {
      formOptions.value = res.data ?? [];
    }
  } catch {
    /* 忽略：表单下拉为空仅影响绑定 */
  }
  // 可选节点处理器（加载失败不阻塞设计器，仅后端联动下拉为空）
  try {
    handlerCatalog.value = await getNodeHandlerListApi();
  } catch {
    handlerCatalog.value = [];
  }
});

/** 绑定/解绑在线表单（独立保存，不影响 BPMN 未保存状态） */
const handleBindForm = async () => {
  try {
    const res = await bindDefinitionFormApi(definitionId, boundFormId.value || '');
    if (res.code !== 200) {
      message.error(res.msg || '绑定失败');
    }
  } catch {
    message.error('绑定失败，请重试');
  }
};

onBeforeUnmount(() => {
  modeler?.destroy?.();
  modeler = null;
});
</script>

<style>
/* 全屏设计器（非 scoped：需覆盖 bpmn-js 内部样式与 body 滚动） */
.bpm-designer {
  position: fixed;
  inset: 0;
  display: flex;
  flex-direction: column;
  background: var(--ant-color-bg-layout, #f0f2f5);
  /* 全屏页无 antd 文字色兜底：纯文字元素继承根容器色，避免暗色主题下黑字 */
  color: var(--xc-text-main);
  z-index: 100;
}

.bpm-designer-toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 16px;
  background: var(--xc-bg-container);
  border-bottom: 1px solid var(--xc-border);
}

.bpm-designer-title {
  color: var(--xc-text-main);
  font-weight: 600;
  font-size: 15px;
}

.bpm-designer-form-label {
  font-size: 13px;
  color: var(--xc-text-main);
  white-space: nowrap;
}

.bpm-designer-form-select {
  width: 220px;
}

.bpm-designer-spacer {
  flex: 1;
}

.bpm-designer-body {
  flex: 1;
  display: flex;
  min-height: 0;
}

.bpm-designer-canvas {
  flex: 1;
  min-width: 0;
  height: 100%;
}

/* 画布底色由 bpmn-theme.css 的 --ant-color-bg-layout 统一提供，随主题切换 */

.bpm-designer-panel {
  width: 320px;
  background: var(--xc-bg-container);
  border-left: 1px solid var(--xc-border);
  padding: 16px;
  overflow-y: auto;
}

.bpm-panel-title {
  margin: 0 0 12px;
  font-size: 14px;
  font-weight: 600;
  border-bottom: 1px solid var(--xc-border);
  padding-bottom: 8px;
}

.bpm-panel-empty {
  font-size: 12px;
  color: var(--xc-text-sub);
  line-height: 2;
}

.bpm-panel-field {
  margin-bottom: 16px;
}

.bpm-panel-field>label {
  display: block;
  font-size: 12px;
  color: var(--xc-text-sub);
  margin-bottom: 6px;
}

.bpm-panel-hint {
  font-size: 12px;
  color: var(--xc-text-sub);
  margin-top: 4px;
  line-height: 1.6;
}

.bpm-rule-row {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 8px;
}

.bpm-cond-builder {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 6px;
}

/* 后端联动：处理器卡片 */
.bpm-help-icon {
  color: var(--xc-text-sub);
  font-size: 13px;
  margin-left: 4px;
  cursor: help;
}

.bpm-help-icon:hover {
  color: var(--xc-primary);
}

.bpm-handler-add {
  display: inline-block;
  margin-bottom: 8px;
}

.bpm-handler-card {
  border: 1px solid var(--xc-border);
  border-radius: 6px;
  padding: 8px;
  margin-bottom: 8px;
  background: var(--xc-primary-bg);
}

.bpm-handler-head {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 6px;
}

.bpm-handler-row {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 6px;
}

.bpm-handler-label {
  flex: 0 0 64px;
  font-size: 12px;
  color: var(--xc-text-sub);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.bpm-panel-hint code {
  background: var(--ant-color-fill-quaternary, #f5f5f5);
  border-radius: 3px;
  padding: 0 3px;
  /* 语法片段保留语义红，不随主题变色 */
  color: #d4380d;
}
</style>
