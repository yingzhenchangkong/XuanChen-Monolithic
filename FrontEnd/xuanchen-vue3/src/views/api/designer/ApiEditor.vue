<template>
  <div class="api-editor">
    <!-- 顶部工具条 -->
    <div class="toolbar">
      <div class="toolbar-left">
        <a-button size="small" @click="handleBack">
          <template #icon>
            <ArrowLeftOutlined />
          </template>返回
        </a-button>
        <a-input v-model:value="apiName" size="small" class="doc-name-input" :maxlength="100" />
        <a-tag class="xc-tag-primary">/open/api/{{ apiCode }}</a-tag>
        <a-tag :color="statusColor">{{ statusText }}</a-tag>
      </div>
      <div class="toolbar-right">
        <a-space :size="4">
          <a-button size="small" :loading="testing" @click="runTest">测试运行</a-button>
          <a-button size="small" @click="openVersions">
            <template #icon>
              <HistoryOutlined />
            </template>历史版本
          </a-button>
          <a-button v-if="status !== 1" size="small" @click="handlePublish">
            <template #icon>
              <CheckCircleOutlined />
            </template>发布
          </a-button>
          <a-button v-else size="small" danger @click="handleStop">停用</a-button>
          <a-button size="small" type="primary" :loading="saving" @click="handleSave">
            <template #icon>
              <SaveOutlined />
            </template>保存
          </a-button>
        </a-space>
      </div>
    </div>

    <div class="body">
      <!-- 左：基本信息 + 步骤链 -->
      <div class="editor-pane">
        <a-card title="基本信息" size="small" class="block">
          <a-form layout="vertical">
            <a-row :gutter="12">
              <a-col :span="8">
                <a-form-item required>
                  <template #label>接口编码 <XCTipIcon title="发布后访问 /open/api/{接口编码}" /></template>
                  <a-input v-model:value="apiCode" :disabled="!!apiId" placeholder="字母开头，字母数字-_" :maxlength="64" />
                </a-form-item>
              </a-col>
              <a-col :span="8">
                <a-form-item>
                  <template #label>访问密钥 <XCTipIcon title="留空=内部免鉴权；非空则调用须带 X-Api-Key 头" /></template>
                  <a-input v-model:value="apiKey" placeholder="留空免鉴权" :maxlength="64" />
                </a-form-item>
              </a-col>
              <a-col :span="8">
                <a-form-item>
                  <template #label>备注 <XCTipIcon title="接口用途说明" /></template>
                  <a-input v-model:value="remark" :maxlength="255" />
                </a-form-item>
              </a-col>
            </a-row>
            <a-row :gutter="12">
              <a-col :span="8">
                <a-form-item>
                  <template #label>结果缓存（秒） <XCTipIcon title="0=不缓存；仅对外分发调用生效，配置变更自动失效" /></template>
                  <a-input-number v-model:value="cacheTtl" :min="0" :max="86400" style="width: 100%" placeholder="0" />
                </a-form-item>
              </a-col>
              <a-col :span="8">
                <a-form-item>
                  <template #label>失败告警用户 <XCTipIcon title="登录名，多个用英文逗号分隔；调用失败时站内实时提醒" /></template>
                  <a-input v-model:value="alertUsers" placeholder="如 admin,zhangsan" :maxlength="500" />
                </a-form-item>
              </a-col>
              <a-col :span="8">
                <a-form-item>
                  <template #label>脱敏字段 <XCTipIcon title="逗号分隔字段路径，支持 a.b 嵌套；如 mobile,id_card" /></template>
                  <a-input v-model:value="maskFields" placeholder="如 mobile,id_card" :maxlength="500" />
                </a-form-item>
              </a-col>
            </a-row>
            <a-row :gutter="12">
              <a-col :span="24">
                <a-form-item>
                  <template #label>响应契约（JSON Schema 子集） <XCTipIcon title="非空时每次调用按契约硬校验返回结构（顶层 type=object|array，支持 properties/required/items），不符合即失败" /></template>
                  <a-textarea v-model:value="responseSchema" :rows="4" placeholder='{"type":"array","items":{"type":"object","properties":{"id":{"type":"string"},"mobile":{"type":"string"}},"required":["id"]}}' />
                </a-form-item>
              </a-col>
            </a-row>
          </a-form>
        </a-card>

        <a-card size="small" class="block">
          <template #title>
            步骤链
            <XCTipIcon :title="'自上而下执行，后续步骤可用 ' + exprHint + ' 引用前面输出'" />
          </template>
          <template #extra>
            <a-dropdown>
              <a-button size="small" type="primary">
                <template #icon>
                  <PlusOutlined />
                </template>添加步骤
              </a-button>
              <template #overlay>
                <a-menu @click="addStep">
                  <a-menu-item key="sql">SQL 查询（自己的数据库）</a-menu-item>
                  <a-menu-item key="switch">条件路由（按结果走不同分支）</a-menu-item>
                  <a-menu-item key="invoke">子流程（调用其他接口）</a-menu-item>
                  <a-menu-item key="http">HTTP 拉取（别人的 API）</a-menu-item>
                  <a-menu-item key="map">字段映射</a-menu-item>
                  <a-menu-item key="save">采集落库（api_data）</a-menu-item>
                  <a-menu-item key="collect">库表直连（写入指定表）</a-menu-item>
                </a-menu>
              </template>
            </a-dropdown>
          </template>

          <a-empty v-if="steps.length === 0" description="尚未配置步骤，请点击右上角「添加步骤」" />
          <div v-for="(step, idx) in steps" :key="idx" class="step-card">
            <div class="step-head">
              <a-tag :color="stepColor(step.type)" class="step-type">{{ stepLabel(step.type) }}</a-tag>
              <a-input v-model:value="step.name" size="small" class="step-name" placeholder="步骤名（后续引用用）" :maxlength="32" />
              <a-button size="small" :disabled="idx === 0" @click="moveStep(idx, -1)">上移</a-button>
              <a-button size="small" :disabled="idx === steps.length - 1" @click="moveStep(idx, 1)">下移</a-button>
              <a-button size="small" danger @click="removeStep(idx)">删除</a-button>
            </div>

            <!-- 按类型渲染配置表单（子组件内直接编辑草稿对象） -->
            <ApiStepForm :step="step" :datasource-list="datasourceList" />
          </div>
        </a-card>
      </div>

      <!-- 右：测试运行 -->
      <div class="test-pane">
        <a-card title="测试运行" size="small" class="block">
          <a-form-item :label="`入参（JSON 对象，对应 ${paramsHint}）`">
            <a-textarea v-model:value="testParams" :rows="3" placeholder='{ "status": 1 }' />
          </a-form-item>
          <a-button type="primary" block :loading="testing" @click="runTest">执行测试</a-button>
          <a-alert v-if="testError" class="test-result" type="error" :message="testError" show-icon />
          <template v-if="testResult !== null">
            <div class="test-meta">耗时 {{ testCostMs }} ms</div>
            <pre class="test-pre">{{ testResult }}</pre>
          </template>
        </a-card>
      </div>
    </div>

    <!-- 历史版本弹窗 -->
    <a-modal v-model:open="verOpen" title="历史版本（最多保留 50 条）" :footer="null" width="720px">
      <a-table :data-source="versions" :columns="verColumns" row-key="id" size="small" :loading="verLoading"
        :pagination="false">
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'versionNo'">v{{ (record as ApiVersionRecord).versionNo }}</template>
          <template v-else-if="column.key === 'operation'">
            <a-popconfirm title="回滚将覆盖当前步骤链/契约/脱敏/密钥（当前配置会先自动留快照），确定回滚吗？"
              placement="left" @confirm="() => handleRollback(record as ApiVersionRecord)">
              <a style="color:#faad14">回滚到此版</a>
            </a-popconfirm>
          </template>
        </template>
      </a-table>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { message } from 'ant-design-vue';
import { ArrowLeftOutlined, CheckCircleOutlined, HistoryOutlined, PlusOutlined, SaveOutlined } from '@ant-design/icons-vue';

import {
  getApiDetailApi,
  getVersionListApi,
  publishApiApi,
  rollbackVersionApi,
  saveApiApi,
  stopApiApi,
  testApiApi,
  getDatasourceListApi,
} from '../designer.api';
import type { ApiDatasourceRecord, ApiRecord, ApiVersionRecord, StepDefItem } from '../designer.api';
import XCTipIcon from '@/components/xuanchen/XCTipIcon.vue';
import ApiStepForm from './ApiStepForm.vue';

interface StepDraft {
  type: StepDefItem['type'];
  name: string;
  //sql
  datasource: string;
  sqlText: string;
  paramText: string;
  //http
  url: string;
  method: string;
  headerText: string;
  bodyText: string;
  //map
  mapSource: string;
  keepSource: boolean;
  fieldsText: string;
  //save
  saveSource: string;
  //collect（库表直连）
  collectSource: string;
  collectTable: string;
  collectMode: string;
  collectKeys: string;
  //switch（条件路由）
  switchExpr: string;
  switchCasesText: string;
  //invoke（子流程）
  invokeApiCode: string;
  invokeParamsText: string;
}

const route = useRoute();
const router = useRouter();
/** 接口管理列表页路由（动态菜单 path=/apiservice/list）；写死其他前缀会返回 404 */
const API_LIST_PATH = '/apiservice/list';

const apiId = route.params.id as string;
const apiCode = ref('');
const apiName = ref('');
const apiKey = ref('');
const remark = ref('');
const cacheTtl = ref(0);
const alertUsers = ref('');
const responseSchema = ref('');
const maskFields = ref('');
const status = ref(0);
const saving = ref(false);
const testing = ref(false);

const steps = ref<StepDraft[]>([]);
const datasourceList = ref<ApiDatasourceRecord[]>([]);

const testParams = ref('');
const testResult = ref<string | null>(null);
const testError = ref('');
const testCostMs = ref(0);

const statusText = computed(() => (status.value === 1 ? '已发布' : status.value === 2 ? '已停用' : '草稿'));
const statusColor = computed(() => (status.value === 1 ? 'green' : status.value === 2 ? 'red' : 'default'));

/** 模板表达式提示文案（脚本常量，避免模板内嵌 {{ }} 提前闭合插值） */
const exprHint = '{{步骤名.路径}}';
const paramsHint = '{{params.xxx}}';

const stepLabel = (t: StepDraft['type']) =>
  ({ sql: 'SQL', http: 'HTTP', map: '映射', save: '落库', collect: '直连', switch: '路由', invoke: '子流程' })[t];
const stepColor = (t: StepDraft['type']) =>
  ({ sql: 'blue', http: 'purple', map: 'orange', save: 'green', collect: 'cyan', switch: 'volcano', invoke: 'geekblue' })[t];

onMounted(async () => {
  try {
    const [detailRes, dsRes] = await Promise.all([
      getApiDetailApi(apiId),
      getDatasourceListApi().catch(() => ({ code: 500, data: [] as ApiDatasourceRecord[] })),
    ]);
    if (dsRes.code === 200 && dsRes.data) {
      datasourceList.value = dsRes.data;
    }
    if (detailRes.code !== 200 || !detailRes.data) {
      message.error(detailRes.msg || '接口加载失败');
      router.replace(API_LIST_PATH);
      return;
    }
    const api: ApiRecord = detailRes.data;
    apiCode.value = api.apiCode;
    apiName.value = api.apiName;
    apiKey.value = api.apiKey ?? '';
    remark.value = api.remark ?? '';
    cacheTtl.value = api.cacheTtl ?? 0;
    alertUsers.value = api.alertUsers ?? '';
    responseSchema.value = api.responseSchema ?? '';
    maskFields.value = api.maskFields ?? '';
    status.value = api.status;
    steps.value = parseStepsToDraft(api.steps ?? '[]');
  } catch {
    message.error('接口加载失败');
    router.replace(API_LIST_PATH);
  }
});

/** 后端步骤 JSON → 编辑态草稿 */
function parseStepsToDraft(stepsJson: string): StepDraft[] {
  let list: StepDefItem[] = [];
  try {
    list = JSON.parse(stepsJson) as StepDefItem[];
  } catch {
    message.warning('步骤配置解析失败，已初始化为空');
    return [];
  }
  return list.map((s) => {
    const cfg = (s.config ?? {}) as Record<string, unknown>;
    const draft: StepDraft = {
      type: s.type,
      name: s.name,
      datasource: '',
      sqlText: '',
      paramText: '',
      url: '',
      method: 'GET',
      headerText: '',
      bodyText: '',
      mapSource: '',
      keepSource: false,
      fieldsText: '',
      saveSource: '',
      collectSource: '',
      collectTable: '',
      collectMode: 'insert',
      collectKeys: '',
      switchExpr: '',
      switchCasesText: '',
      invokeApiCode: '',
      invokeParamsText: '',
    };
    if (s.type === 'sql') {
      draft.datasource = cfg.datasource ? String(cfg.datasource) : '';
      draft.sqlText = String(cfg.sql ?? '');
      draft.paramText = prettyJson(cfg.params);
    } else if (s.type === 'http') {
      draft.url = String(cfg.url ?? '');
      draft.method = String(cfg.method ?? 'GET').toUpperCase();
      draft.headerText = prettyJson(cfg.headers);
      draft.paramText = prettyJson(cfg.params);
      draft.bodyText = prettyJson(cfg.body);
    } else if (s.type === 'map') {
      draft.mapSource = String(cfg.source ?? '');
      draft.keepSource = cfg.keepSource === true;
      draft.fieldsText = prettyJson(cfg.fields);
    } else if (s.type === 'save') {
      draft.saveSource = String(cfg.source ?? '');
    } else if (s.type === 'collect') {
      draft.collectSource = String(cfg.source ?? '');
      draft.datasource = cfg.datasource ? String(cfg.datasource) : '';
      draft.collectTable = String(cfg.table ?? '');
      draft.collectMode = String(cfg.mode ?? 'insert').toLowerCase();
      draft.collectKeys = String(cfg.keys ?? '');
    } else if (s.type === 'switch') {
      draft.switchExpr = String(cfg.expr ?? '');
      draft.switchCasesText = prettyJson(cfg.cases);
    } else if (s.type === 'invoke') {
      draft.invokeApiCode = String(cfg.apiCode ?? '');
      draft.invokeParamsText = prettyJson(cfg.params);
    }
    return draft;
  });
}

function prettyJson(v: unknown): string {
  if (v === undefined || v === null) return '';
  try {
    return JSON.stringify(v, null, 0);
  } catch {
    return '';
  }
}

/** 解析编辑态 JSON 文本，非法时抛出带字段名的错误 */
function parseJsonField(text: string, field: string, fallback: unknown): unknown {
  if (!text.trim()) return fallback;
  try {
    return JSON.parse(text);
  } catch {
    throw new Error(`${field} 不是合法 JSON`);
  }
}

/** 编辑态草稿 → 后端步骤 JSON（保存前调用，含校验） */
function buildStepsJson(): string {
  // 步骤名正则与后端 StepDef.validate 保持一致，避免保存时才报错；同名亦不允许
  const usedNames = new Set<string>();
  for (const s of steps.value) {
    if (!/^[a-zA-Z][a-zA-Z0-9_]{0,31}$/.test(s.name)) {
      throw new Error(`步骤名「${s.name}」不合法：须字母开头，仅字母数字下划线，长度≤32`);
    }
    if (usedNames.has(s.name)) {
      throw new Error(`步骤名重复：「${s.name}」`);
    }
    usedNames.add(s.name);
  }
  const list: StepDefItem[] = steps.value.map((s) => {
    let config: Record<string, unknown> = {};
    if (s.type === 'sql') {
      config = {
        sql: s.sqlText,
        params: parseJsonField(s.paramText, `步骤[${s.name}] 参数`, {}),
        ...(s.datasource ? { datasource: s.datasource } : {}),
      };
    } else if (s.type === 'http') {
      config = {
        url: s.url,
        method: s.method,
        headers: parseJsonField(s.headerText, `步骤[${s.name}] 请求头`, {}),
        ...(s.method === 'GET'
          ? { params: parseJsonField(s.paramText, `步骤[${s.name}] Query参数`, {}) }
          : { body: parseJsonField(s.bodyText, `步骤[${s.name}] 请求体`, {}) }),
      };
    } else if (s.type === 'map') {
      config = {
        source: s.mapSource,
        keepSource: s.keepSource,
        fields: parseJsonField(s.fieldsText, `步骤[${s.name}] 字段映射`, []),
      };
    } else if (s.type === 'save') {
      config = { source: s.saveSource };
    } else if (s.type === 'collect') {
      if (!s.collectTable.trim()) {
        throw new Error(`步骤[${s.name}] 目标表名不能为空`);
      }
      config = {
        source: s.collectSource,
        table: s.collectTable.trim(),
        mode: s.collectMode === 'upsert' ? 'upsert' : 'insert',
        ...(s.collectMode === 'upsert' ? { keys: s.collectKeys.trim() } : {}),
        ...(s.datasource ? { datasource: s.datasource } : {}),
      };
    } else if (s.type === 'switch') {
      if (!s.switchExpr.trim()) {
        throw new Error(`步骤[${s.name}] 路由表达式不能为空`);
      }
      const cases = parseJsonField(s.switchCasesText, `步骤[${s.name}] 分支`, null) as unknown;
      if (!Array.isArray(cases) || cases.length === 0 || cases.length > 8) {
        throw new Error(`步骤[${s.name}] 分支须为 1~8 个元素的 JSON 数组`);
      }
      const whens = new Set<string>();
      let defaultCnt = 0;
      for (const c of cases) {
        if (!c || typeof c !== 'object' || !(c as Record<string, unknown>).when
          || !Array.isArray((c as Record<string, unknown>).steps)) {
          throw new Error(`步骤[${s.name}] 每个分支须含 when 与 steps 数组`);
        }
        const when = String((c as Record<string, unknown>).when);
        if (whens.has(when)) {
          throw new Error(`步骤[${s.name}] 分支 when 重复：${when}`);
        }
        whens.add(when);
        if (when === 'default') defaultCnt++;
      }
      if (defaultCnt > 1) {
        throw new Error(`步骤[${s.name}] 最多只能有一个 default 分支`);
      }
      config = { expr: s.switchExpr.trim(), cases };
    } else if (s.type === 'invoke') {
      if (!/^[a-zA-Z][a-zA-Z0-9_-]{1,63}$/.test(s.invokeApiCode.trim())) {
        throw new Error(`步骤[${s.name}] 目标接口编码不合法`);
      }
      config = {
        apiCode: s.invokeApiCode.trim(),
        params: parseJsonField(s.invokeParamsText, `步骤[${s.name}] 入参`, {}),
      };
    }
    return { type: s.type, name: s.name, config };
  });
  return JSON.stringify(list);
}

// ---------------- 步骤操作 ----------------
const addStep = ({ key }: { key: string }) => {
  const base: StepDraft = {
    type: key as StepDraft['type'],
    name: `step${steps.value.length + 1}`,
    datasource: '',
    sqlText: '',
    paramText: '',
    url: '',
    method: 'GET',
    headerText: '',
    bodyText: '',
    mapSource: '',
    keepSource: false,
    fieldsText: '',
    saveSource: '',
    collectSource: '',
    collectTable: '',
    collectMode: 'insert',
    collectKeys: '',
    switchExpr: '',
    switchCasesText: '',
    invokeApiCode: '',
    invokeParamsText: '',
  };
  if (key === 'sql') base.sqlText = 'SELECT 1';
  if (key === 'save') base.saveSource = 'query';
  if (key === 'collect') {
    base.collectSource = 'query';
    base.collectMode = 'insert';
  }
  if (key === 'switch') {
    base.switchExpr = '{{query}}';
    base.switchCasesText = JSON.stringify([
      { when: 'default', steps: [] },
    ]);
  }
  if (key === 'invoke') {
    base.invokeApiCode = '';
    base.invokeParamsText = '{}';
  }
  steps.value.push(base);
};

const removeStep = (idx: number) => {
  steps.value.splice(idx, 1);
};

const moveStep = (idx: number, delta: number) => {
  const target = idx + delta;
  if (target < 0 || target >= steps.value.length) return;
  const arr = steps.value;
  [arr[idx], arr[target]] = [arr[target], arr[idx]];
};

// ---------------- 历史版本 ----------------
const verOpen = ref(false);
const verLoading = ref(false);
const versions = ref<ApiVersionRecord[]>([]);
const verColumns = [
  { title: '版本', key: 'versionNo', align: 'center' as const, width: 70 },
  { title: '变更说明', dataIndex: 'remark', align: 'left' as const, ellipsis: true },
  { title: '操作人', dataIndex: 'changeBy', align: 'center' as const, width: 100 },
  { title: '操作时间', dataIndex: 'changeTime', align: 'center' as const, width: 170 },
  { title: '操作', key: 'operation', align: 'center' as const, width: 110 },
];

const openVersions = async () => {
  verOpen.value = true;
  verLoading.value = true;
  try {
    const res = await getVersionListApi(apiId);
    versions.value = res.code === 200 && res.data ? res.data : [];
  } finally {
    verLoading.value = false;
  }
};

const handleRollback = async (record: ApiVersionRecord) => {
  const res = await rollbackVersionApi(record.id);
  if (res.code === 200) {
    message.success('回滚成功，已重新加载配置');
    verOpen.value = false;
    const detailRes = await getApiDetailApi(apiId);
    if (detailRes.code === 200 && detailRes.data) {
      const api: ApiRecord = detailRes.data;
      status.value = api.status;
      steps.value = parseStepsToDraft(api.steps ?? '[]');
      responseSchema.value = api.responseSchema ?? '';
      maskFields.value = api.maskFields ?? '';
      apiKey.value = api.apiKey ?? '';
    }
  } else {
    message.error(res.msg || '回滚失败');
  }
};

// ---------------- 保存 / 发布 / 测试 ----------------
const handleSave = async () => {
  if (!apiCode.value.trim() || !apiName.value.trim()) {
    message.warning('请填写接口编码与名称');
    return;
  }
  let stepsJson: string;
  try {
    stepsJson = buildStepsJson();
  } catch (e) {
    message.error((e as Error).message);
    return;
  }
  saving.value = true;
  try {
    const res = await saveApiApi(apiId, apiCode.value.trim(), apiName.value.trim(), apiKey.value.trim(), stepsJson, remark.value, cacheTtl.value ?? 0, alertUsers.value.trim(), responseSchema.value.trim(), maskFields.value.trim());
    if (res.code === 200) {
      message.success('保存成功！');
      // 后端 saveDoc 更新时不改 status，前端须保留原状态（已发布接口保存后不能退回草稿）
    } else {
      message.error(res.msg || '保存失败');
    }
  } finally {
    saving.value = false;
  }
};

const handlePublish = async () => {
  const res = await publishApiApi(apiId);
  if (res.code === 200) {
    status.value = 1;
    message.success('发布成功！');
  } else {
    message.error(res.msg || '发布失败');
  }
};

const handleStop = async () => {
  const res = await stopApiApi(apiId);
  if (res.code === 200) {
    status.value = 2;
    message.success('停用成功！');
  } else {
    message.error(res.msg || '停用失败');
  }
};

const runTest = async () => {
  testError.value = '';
  testResult.value = null;
  const paramsText = testParams.value.trim();
  if (paramsText) {
    try {
      JSON.parse(paramsText);
    } catch {
      testError.value = '入参不是合法 JSON';
      return;
    }
  }
  testing.value = true;
  try {
    const res = await testApiApi(apiId, paramsText);
    if (res.code === 200 && res.data) {
      testCostMs.value = res.data.costMs ?? 0;
      testResult.value = JSON.stringify(res.data.data, null, 2);
    } else {
      testError.value = res.msg || '测试运行失败';
    }
  } finally {
    testing.value = false;
  }
};

const handleBack = () => {
  router.push(API_LIST_PATH);
};
</script>

<style scoped>
.api-editor {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: var(--ant-color-bg-layout, #f5f5f5);
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 8px 16px;
  background: var(--ant-color-bg-container, #fff);
  border-bottom: 1px solid var(--ant-color-border-secondary, #f0f0f0);
}

.toolbar-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.toolbar-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.doc-name-input {
  width: 220px;
}

/* 主色标签：antd 预设 blue 是固定色，不随主题切换，改用注册表桥接的主题变量 */
.xc-tag-primary {
  color: var(--xc-primary, #1677ff);
  background: var(--xc-primary-bg, #e6f4ff);
  border-color: var(--xc-primary, #1677ff);
}

.body {
  display: flex;
  flex: 1;
  gap: 12px;
  padding: 12px;
  overflow: hidden;
}

.editor-pane {
  flex: 1.6;
  overflow: auto;
}

.test-pane {
  flex: 1;
  overflow: auto;
  min-width: 320px;
}

.block {
  margin-bottom: 12px;
}

.step-card {
  border: 1px solid var(--ant-color-border-secondary, #e5e6eb);
  border-radius: 6px;
  padding: 10px 12px;
  margin-bottom: 10px;
  background: var(--ant-color-bg-container, #fff);
}

.step-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.step-type {
  flex-shrink: 0;
}

.step-name {
  width: 180px;
}

.step-field {
  margin-bottom: 8px;
}

.test-meta {
  margin: 8px 0 4px;
  font-size: 12px;
  color: var(--ant-color-text-tertiary, #999);
}

.test-result {
  margin-top: 10px;
}

.test-pre {
  max-height: 50vh;
  overflow: auto;
  background: var(--ant-color-fill-quaternary, #f6f6f6);
  border-radius: 6px;
  padding: 8px;
  font-size: 12px;
  white-space: pre-wrap;
  word-break: break-all;
}
</style>
