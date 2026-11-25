<template>
  <div class="aiquota-page">
    <a-tabs v-model:active-key="activeTab" size="small">
      <a-tab-pane key="usage" tab="用量监控">
        <div class="tab-content">
        <!-- 配额统计（近 7 天，来自 ai_quota 聚合） -->
        <a-card size="small" class="stats-card">
          <a-row :gutter="16">
            <a-col :span="6">
              <a-statistic title="今日用量" :value="stats.today?.used ?? 0" suffix="次" />
            </a-col>
            <a-col :span="6">
              <a-statistic title="今日活跃用户" :value="stats.today?.users ?? 0" suffix="人" />
            </a-col>
            <a-col :span="6">
              <a-statistic :title="`近${stats.days ?? 7}日用量`" :value="stats.range?.used ?? 0" suffix="次" />
            </a-col>
            <a-col :span="6">
              <a-statistic :title="`近${stats.days ?? 7}日活跃用户`" :value="stats.range?.users ?? 0" suffix="人" />
            </a-col>
          </a-row>
          <div class="quota-note">
            <a-space wrap>
              <a-tag :color="(config.limit ?? 0) > 0 ? 'blue' : '#8c8c8c'">
                {{ (config.limit ?? 0) > 0 ? `全局上限 ${config.limit} 次` : '全局不限量' }}
              </a-tag>
              <span class="config-source">{{ config.source === 'db' ? 'GLOBAL 规则' : 'yml 默认值' }}</span>
              <a-input-number v-model:value="editLimit" :min="0" :max="100000" :step="10" size="small"
                style="width: 140px" />
              <a-button size="small" type="primary" :loading="saving" @click="handleSaveLimit">保存上限</a-button>
              <span class="config-hint">0 = 不限量；全局规则优先级最低，个人/角色/部门规则优先生效</span>
            </a-space>
          </div>
        </a-card>

        <a-row :gutter="12">
          <a-col :span="12">
            <a-card size="small" class="stats-card" title="按日趋势">
              <a-table :data-source="stats.trend ?? []" :columns="trendColumns" row-key="date" size="small"
                :pagination="false" :scroll="{ y: 200 }" />
            </a-card>
          </a-col>
          <a-col :span="12">
            <a-card size="small" class="stats-card" title="用户用量 TOP">
              <a-table :data-source="stats.userTop ?? []" :columns="userColumns" row-key="username" size="small"
                :pagination="false" :scroll="{ y: 200 }" />
            </a-card>
          </a-col>
        </a-row>

        <XCListPage :url="url" :columns="columns" :query-form-items="queryFormItems" :query-params="queryParams"
          :selection="false" @search="handleSearch">
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'usage'">
              <template v-if="record.limitCount > 0">
                <a-progress :percent="usagePercent(record)" :size="['small', 90]" :stroke-color="usageColor(record)" />
              </template>
              <span v-else class="unlimited">不限</span>
            </template>
            <template v-if="column.key === 'ruleScope'">
              <a-tag :color="scopeColor(record.ruleScope)">{{ scopeLabel(record.ruleScope) }}</a-tag>
            </template>
          </template>
        </XCListPage>
        </div>
      </a-tab-pane>

      <a-tab-pane key="rule" tab="配额规则">
        <div class="tab-content">
        <a-card size="small" class="stats-card">
          <div class="rule-toolbar">
            <a-space wrap>
              <a-select v-model:value="ruleFilter.scopeType" placeholder="维度" allow-clear style="width: 120px"
                :options="scopeTypeOptions" @change="onFilterScopeChange" />
              <a-select v-model:value="ruleFilter.scopeValue" :options="filterValueOptions"
                :disabled="!ruleFilter.scopeType" :loading="optionsLoading" show-search
                :filter-option="filterRuleOption" allow-clear placeholder="请先选择维度" style="width: 240px" />
              <a-button type="primary" @click="loadRules">查询</a-button>
              <a-button @click="resetRuleFilter">重置</a-button>
            </a-space>
          </div>
          <div class="rule-action-bar">
            <a-button type="primary" @click="openRuleModal()">
              <PlusOutlined /> 新增规则
            </a-button>
            <span class="config-hint">优先级：用户 &gt; 角色 &gt; 部门 &gt; 全局；同维度多条命中取最严格（最小正数）</span>
          </div>
          <a-table class="rule-table" :data-source="rules" :columns="ruleColumns" row-key="id" size="small"
            :pagination="false" :loading="rulesLoading">
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'scopeType'">
                <a-tag :color="scopeColor(scopeTypeCode(record.scopeType))">{{ scopeTypeLabel(record.scopeType) }}</a-tag>
              </template>
              <template v-if="column.key === 'dailyLimit'">
                <span v-if="(record.dailyLimit ?? 0) <= 0" class="unlimited">不限量</span>
                <span v-else>{{ record.dailyLimit }} 次/天</span>
              </template>
              <template v-if="column.key === 'status'">
                <a-tag :color="record.status === 1 ? 'green' : '#8c8c8c'">
                  {{ record.status === 1 ? '启用' : '停用' }}
                </a-tag>
              </template>
              <template v-if="column.key === 'action'">
                <a-space :size="4">
                  <a-button type="link" size="small" @click="openRuleModal(record)">编辑</a-button>
                  <a-button type="link" size="small" @click="handleToggleRule(record)">
                    {{ record.status === 1 ? '停用' : '启用' }}
                  </a-button>
                  <a-popconfirm title="确认删除该规则？" @confirm="handleDeleteRule(record.id)">
                    <a-button type="link" size="small" danger>删除</a-button>
                  </a-popconfirm>
                </a-space>
              </template>
            </template>
          </a-table>
        </a-card>
        </div>
      </a-tab-pane>
    </a-tabs>

    <!-- 规则新增/编辑弹窗 -->
    <a-modal v-model:open="ruleModalOpen" :title="ruleForm.id ? '编辑配额规则' : '新增配额规则'"
      :confirm-loading="ruleSaving" @ok="handleSaveRule" ok-text="保存" cancel-text="取消">
      <a-form :label-col="{ span: 6 }" :wrapper-col="{ span: 16 }" style="margin-top: 12px">
        <a-form-item label="维度" required>
          <a-select v-model:value="ruleForm.scopeType" :options="scopeTypeOptions" placeholder="请选择维度"
            @change="onScopeTypeChange" />
        </a-form-item>
        <a-form-item label="对象值" required>
          <a-select v-if="ruleForm.scopeType === 1" v-model:value="ruleForm.scopeValue"
            :options="userOptions" :loading="optionsLoading" show-search :filter-option="filterRuleOption"
            placeholder="请选择用户（登录名）" allow-clear />
          <a-select v-else-if="ruleForm.scopeType === 2" v-model:value="ruleForm.scopeValue"
            :options="roleOptions" :loading="optionsLoading" show-search :filter-option="filterRuleOption"
            placeholder="请选择角色（角色编码）" allow-clear />
          <a-select v-else-if="ruleForm.scopeType === 3" v-model:value="ruleForm.scopeValue"
            :options="deptOptions" :loading="optionsLoading" show-search :filter-option="filterRuleOption"
            placeholder="请选择部门（部门编码）" allow-clear />
          <a-input v-else v-model:value="ruleForm.scopeValue" disabled placeholder="GLOBAL" />
        </a-form-item>
        <a-form-item label="每日上限" required>
          <a-input-number v-model:value="ruleForm.dailyLimit" :min="0" :max="100000" style="width: 100%" />
          <span class="config-hint">0 = 不限量</span>
        </a-form-item>
        <a-form-item label="排序">
          <a-input-number v-model:value="ruleForm.priority" :min="0" style="width: 100%" />
        </a-form-item>
        <a-form-item label="备注">
          <a-input v-model:value="ruleForm.remark" />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import { message } from 'ant-design-vue';
import { PlusOutlined } from '@ant-design/icons-vue';

import XCListPage from '@/components/xuanchen/XCListPage.vue';
import type { SelectOption } from '@/types/api';
import { getUserSelect } from '@/views/system/account/account.api';
import { getRoleSelect } from '@/views/system/role/role.api';
import { getDeptTreeApi } from '@/views/masterdata/dept/dept.api';
import { queryParams, queryFormItems, columns } from './aiquota.data';
import {
  AiQuotaApiUrl, getAiQuotaStatsApi, getAiQuotaConfigApi, saveAiQuotaConfigApi,
  listQuotaRulesApi, saveQuotaRuleApi, deleteQuotaRuleApi, toggleQuotaRuleApi,
  type AiQuotaStats, type AiQuotaConfig, type AiQuotaRule,
} from './aiquota.api';

interface QuotaRow {
  usedCount?: number;
  limitCount?: number;
  ruleScope?: string;
}

const url = { list: AiQuotaApiUrl.INDEX_LIST };
const activeTab = ref('usage');

// ---------- 统计 ----------
const stats = ref<AiQuotaStats>({} as AiQuotaStats);

const trendColumns = [
  { title: '日期', dataIndex: 'date', width: 120 },
  { title: '用量', dataIndex: 'used', align: 'center', width: 90 },
  { title: '活跃用户', dataIndex: 'users', align: 'center', width: 100 },
];
const userColumns = [
  { title: '用户', dataIndex: 'username', ellipsis: true },
  { title: '用量', dataIndex: 'used', align: 'center', width: 90 },
  { title: '使用天数', dataIndex: 'days', align: 'center', width: 90 },
];

const loadStats = async () => {
  try {
    const res = await getAiQuotaStatsApi(7);
    if (res.code === 200 && res.data) stats.value = res.data;
  } catch {
    // 统计加载失败不影响配额列表
  }
};

// ---------- 全局上限配置 ----------
const config = ref<AiQuotaConfig>({ limit: 0, source: 'yml', ymlDefault: 0 });
const editLimit = ref<number>(0);
const saving = ref(false);

const loadConfig = async () => {
  try {
    const res = await getAiQuotaConfigApi();
    if (res.code === 200 && res.data) {
      config.value = res.data;
      editLimit.value = res.data.limit;
    }
  } catch {
    // 配置读取失败不影响页面其余部分
  }
};

const handleSaveLimit = async () => {
  saving.value = true;
  try {
    const res = await saveAiQuotaConfigApi(editLimit.value ?? 0);
    if (res.code === 200) {
      message.success(res.msg || '已保存');
      await loadConfig();
      loadStats();
    } else {
      message.error(res.msg || '保存失败');
    }
  } catch {
    message.error('保存失败');
  } finally {
    saving.value = false;
  }
};

// ---------- 差异化规则 ----------
const rules = ref<AiQuotaRule[]>([]);
const rulesLoading = ref(false);
const ruleFilter = reactive<{ scopeType?: number; scopeValue?: string }>({ scopeType: undefined, scopeValue: undefined });

const scopeTypeOptions = [
  { label: '用户', value: 1 },
  { label: '角色', value: 2 },
  { label: '部门', value: 3 },
  { label: '全局', value: 99 },
];

const scopeTypeCode = (v: unknown): string => String(v ?? '');
const scopeTypeLabel = (v: unknown) => {
  const found = scopeTypeOptions.find((o) => o.value === Number(v));
  return found?.label ?? '未知';
};
const scopeColor = (v?: string) => {
  const map: Record<string, string> = {
    USER: 'blue', ROLE: 'purple', DEPT: 'cyan', GLOBAL: '#8c8c8c', ADMIN: 'green', YML: '#8c8c8c',
  };
  return map[String(v ?? '')] ?? '#8c8c8c';
};
const scopeLabel = (v?: string) => {
  const map: Record<string, string> = {
    USER: '用户规则', ROLE: '角色规则', DEPT: '部门规则', GLOBAL: '全局规则', ADMIN: '管理员豁免', YML: 'yml 默认',
  };
  return map[String(v ?? '')] ?? '未知';
};

const ruleColumns = [
  { title: '维度', key: 'scopeType', width: 90, align: 'center' },
  { title: '对象值', dataIndex: 'scopeValue', ellipsis: true },
  { title: '每日上限', key: 'dailyLimit', width: 120, align: 'center' },
  { title: '排序', dataIndex: 'priority', width: 70, align: 'center' },
  { title: '状态', key: 'status', width: 90, align: 'center' },
  { title: '备注', dataIndex: 'remark', ellipsis: true },
  { title: '操作', key: 'action', width: 170, align: 'center' },
];

/** 查询区对象值下拉：与新增弹窗共用同一批候选，随维度切换 */
const filterValueOptions = computed<SelectOption[]>(() => {
  if (ruleFilter.scopeType === 1) return userOptions.value;
  if (ruleFilter.scopeType === 2) return roleOptions.value;
  if (ruleFilter.scopeType === 3) return deptOptions.value;
  return [];
});

const onFilterScopeChange = () => {
  ruleFilter.scopeValue = undefined;
};

const resetRuleFilter = () => {
  ruleFilter.scopeType = undefined;
  ruleFilter.scopeValue = undefined;
  loadRules();
};

const loadRules = async () => {
  rulesLoading.value = true;
  try {
    // 后端按 keyword 对 scope_value 做模糊匹配；选中具体对象后等价于精确筛选
    const res = await listQuotaRulesApi({
      scopeType: ruleFilter.scopeType,
      keyword: ruleFilter.scopeValue || undefined,
    });
    if (res.code === 200 && res.data) rules.value = res.data;
  } catch {
    message.error('规则加载失败');
  } finally {
    rulesLoading.value = false;
  }
};

const ruleModalOpen = ref(false);
const ruleSaving = ref(false);
const ruleForm = reactive<AiQuotaRule>({
  scopeType: 1, scopeValue: '', dailyLimit: 0, priority: 0, remark: undefined,
});

// ---------- 对象值候选（随维度切换） ----------
// 三个下拉接口的原始响应并非 SelectOption：账号返回 SysAccountView、角色返回 SysRole、
// 部门返回裸树 {title,key,children}。这里统一映射为 {label,value}，
// value 取规则实际匹配口径：登录名 / 角色编码 / 部门编码（与后端身份 SPI 一致）。
interface AccountCandidate { userName?: string; nickName?: string; personName?: string; }
interface RoleCandidate { roleCode?: string; roleName?: string; }
interface DeptCandidate { title?: string; key?: string; children?: DeptCandidate[]; }

const userOptions = ref<SelectOption[]>([]);
const roleOptions = ref<SelectOption[]>([]);
const deptOptions = ref<SelectOption[]>([]);
const optionsLoading = ref(false);

const flattenDepts = (nodes: DeptCandidate[], prefix = ''): SelectOption[] => {
  const out: SelectOption[] = [];
  for (const node of nodes ?? []) {
    if (!node.key) continue;
    out.push({ label: `${prefix}${node.title ?? node.key}`, value: node.key });
    if (node.children?.length) {
      out.push(...flattenDepts(node.children, `${prefix}　└ `));
    }
  }
  return out;
};

const loadRuleOptions = async () => {
  optionsLoading.value = true;
  try {
    const [users, roles, depts] = await Promise.all([
      getUserSelect().catch(() => []),
      getRoleSelect().catch(() => []),
      getDeptTreeApi().catch(() => []),
    ]);
    userOptions.value = (users as unknown as AccountCandidate[])
      .filter((u) => !!u.userName)
      .map((u) => ({
        label: `${u.nickName || u.personName || u.userName}（${u.userName}）`,
        value: u.userName as string,
      }));
    roleOptions.value = (roles as unknown as RoleCandidate[])
      .filter((r) => !!r.roleCode)
      .map((r) => ({ label: `${r.roleName || r.roleCode}（${r.roleCode}）`, value: r.roleCode as string }));
    deptOptions.value = flattenDepts(depts as unknown as DeptCandidate[]);
  } finally {
    optionsLoading.value = false;
  }
};

const filterRuleOption = (input: string, option: SelectOption) => {
  const kw = input.toLowerCase();
  return String(option.label ?? '').toLowerCase().includes(kw)
    || String(option.value ?? '').toLowerCase().includes(kw);
};

// 用户主动切换维度时清空旧对象值，避免把用户名误存成角色编码；全局维度固定 GLOBAL
// 用 change 事件而非 watch：编辑回填时 Object.assign 会同时写两个字段，watch 的异步回调会误清回填值
const onScopeTypeChange = () => {
  ruleForm.scopeValue = ruleForm.scopeType === 99 ? 'GLOBAL' : '';
};

const openRuleModal = (record?: AiQuotaRule) => {
  void loadRuleOptions();
  if (record) {
    Object.assign(ruleForm, {
      id: record.id, scopeType: record.scopeType, scopeValue: record.scopeValue,
      dailyLimit: record.dailyLimit, priority: record.priority ?? 0, remark: record.remark,
    });
  } else {
    Object.assign(ruleForm, {
      id: undefined, scopeType: 1, scopeValue: '', dailyLimit: 0, priority: 0, remark: undefined,
    });
  }
  ruleModalOpen.value = true;
};

const handleSaveRule = async () => {
  const scopeValue = ruleForm.scopeType === 99 ? 'GLOBAL' : ruleForm.scopeValue?.trim();
  if (!scopeValue) {
    message.warning('请选择对象值');
    return;
  }
  ruleSaving.value = true;
  try {
    const res = await saveQuotaRuleApi({ ...ruleForm, scopeValue });
    if (res.code === 200) {
      message.success(res.msg || '已保存');
      ruleModalOpen.value = false;
      loadRules();
    } else {
      message.error(res.msg || '保存失败');
    }
  } catch {
    message.error('保存失败');
  } finally {
    ruleSaving.value = false;
  }
};

const handleDeleteRule = async (id?: string) => {
  if (!id) return;
  const res = await deleteQuotaRuleApi(id);
  if (res.code === 200) {
    message.success('已删除');
    loadRules();
  } else {
    message.error(res.msg || '删除失败');
  }
};

const handleToggleRule = async (record: AiQuotaRule) => {
  if (!record.id) return;
  const res = await toggleQuotaRuleApi(record.id, record.status === 1 ? 0 : 1);
  if (res.code === 200) {
    message.success(res.msg || '已更新');
    loadRules();
  } else {
    message.error(res.msg || '操作失败');
  }
};

onMounted(() => {
  loadStats();
  loadConfig();
  loadRules();
  loadRuleOptions();
});

// ---------- 使用率 ----------
const usagePercent = (row: QuotaRow) => {
  const used = row.usedCount ?? 0;
  const limit = row.limitCount ?? 0;
  if (limit <= 0) return 0;
  return Math.min(100, Math.round((used / limit) * 100));
};
const usageColor = (row: QuotaRow) => {
  const pct = usagePercent(row);
  if (pct >= 90) return '#cf1322';
  if (pct >= 70) return '#fa8c16';
  return '#52c41a';
};

/** 时间范围拆解为 beginDate / endDate */
const handleSearch = () => {
  if (queryParams.timeRange.length > 0) {
    queryParams.beginDate = queryParams.timeRange[0];
    queryParams.endDate = queryParams.timeRange[1];
  }
};
</script>

<style lang="scss" scoped>
.aiquota-page {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

/* Tab 内各块之间留出垂直间距 */
.tab-content {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

/* 新增规则工具栏与列表之间留出间距 */
.rule-table {
  margin-top: 12px;
}

.stats-card {
  :deep(.ant-statistic-content) {
    font-size: 20px;
  }
}

.quota-note,
.rule-toolbar,
.rule-action-bar {
  margin-top: 12px;
}

/* 操作行：新增规则在左，优先级说明在右 */
.rule-action-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

.config-source {
  color: #8c8c8c;
  font-size: 12px;
}

.config-hint {
  color: #8c8c8c;
  font-size: 12px;
}

.unlimited {
  color: #8c8c8c;
}
</style>
