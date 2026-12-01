<template>
  <a-tabs v-model:activeKey="activeTab" class="collect-tabs">
    <a-tab-pane key="tasks" tab="采集任务">
      <div class="stat-cards">
        <div class="stat-card">
          <div class="stat-num">{{ stats?.taskSummary?.total ?? '-' }}</div>
          <div class="stat-label">任务总数</div>
        </div>
        <div class="stat-card">
          <div class="stat-num">{{ stats?.taskSummary?.enabledCnt ?? '-' }}</div>
          <div class="stat-label">启用中</div>
        </div>
        <div class="stat-card" :class="{ warn: (stats?.taskSummary?.failing ?? 0) > 0 }">
          <div class="stat-num">{{ stats?.taskSummary?.failing ?? '-' }}</div>
          <div class="stat-label">连续失败中</div>
        </div>
        <div class="stat-card" :class="{ bad: (stats?.taskSummary?.dead ?? 0) > 0 }">
          <div class="stat-num">{{ stats?.taskSummary?.dead ?? '-' }}</div>
          <div class="stat-label">死信任务</div>
        </div>
        <div class="stat-card">
          <div class="stat-num">{{ stats7Calls }}</div>
          <div class="stat-label">近7天采集次数</div>
        </div>
        <div class="stat-card" :class="{ warn: stats7Failed > 0 }">
          <div class="stat-num">{{ stats7Failed }}</div>
          <div class="stat-label">近7天失败次数</div>
        </div>
      </div>

      <XCListPage ref="listRef" :url="url" :columns="columns" :query-form-items="queryFormItems"
        :query-params="queryParams" :selection="false" export-title="采集任务">
        <template #toolbar-prepend>
          <a-button type="primary" @click="openEditModal(undefined)">
            <template #icon>
              <PlusOutlined />
            </template>新建任务
          </a-button>
        </template>

        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'enabled'">
            <a-tag :color="(record as ApiCollectRecord).enabled === 1 ? 'green' : 'default'">
              {{ (record as ApiCollectRecord).enabled === 1 ? '启用' : '停用' }}
            </a-tag>
          </template>
          <template v-else-if="column.key === 'fail'">
            <a-tooltip :title="(record as ApiCollectRecord).lastError || ''">
              <a-tag v-if="(record as ApiCollectRecord).deadFlag === 1" color="red">死信</a-tag>
              <a-tag v-else-if="(record as ApiCollectRecord).failCount" color="orange">
                失败{{ (record as ApiCollectRecord).failCount }}次
              </a-tag>
              <a-tag v-else color="green">正常</a-tag>
            </a-tooltip>
          </template>
          <template v-else-if="column.key === 'cursor'">
            <template v-if="(record as ApiCollectRecord).sourceType === 'industrial'">
              <a-tag color="purple">工业直采</a-tag>
              {{ protocolLabel((record as ApiCollectRecord)) }}
            </template>
            <template v-else-if="(record as ApiCollectRecord).cursorField">
              {{ (record as ApiCollectRecord).cursorField }}={{ (record as ApiCollectRecord).cursorValue ?? '-' }}
            </template>
            <span v-else style="color:#999">全量</span>
          </template>
        </template>

        <template #operation="{ record }">
          <a @click="handleRun(record as ApiCollectRecord)">
            <PlayCircleOutlined /> 执行
          </a>
          <a-divider type="vertical"></a-divider>
          <a v-if="(record as ApiCollectRecord).sourceType === 'industrial'"
            @click="openPoints(record as ApiCollectRecord)">
            <NodeIndexOutlined /> 位号
          </a>
          <a v-else @click="handleResetKey(record as ApiCollectRecord)">
            <KeyOutlined /> 密钥
          </a>
          <a-divider type="vertical"></a-divider>
          <a v-if="(record as ApiCollectRecord).sourceType === 'industrial'"
            @click="handleResetKey(record as ApiCollectRecord)">
            <KeyOutlined /> 上报密钥
          </a>
          <a-divider v-if="(record as ApiCollectRecord).sourceType === 'industrial'" type="vertical"></a-divider>
          <a @click="openEditModal(record as ApiCollectRecord)">
            <EditOutlined /> 编辑
          </a>
          <a-divider type="vertical"></a-divider>
          <a-popconfirm title="删除后不可恢复，确定删除吗？" placement="left"
            @confirm="() => handleDelete((record as ApiCollectRecord).id)">
            <a>
              <DeleteOutlined /> 删除
            </a>
          </a-popconfirm>
        </template>
      </XCListPage>
    </a-tab-pane>

    <a-tab-pane key="dead" tab="死信任务">
      <a-alert type="warning" show-icon style="margin-bottom: 12px"
        message="连续失败超过重试上限的任务进入死信，调度器已跳过；可重放（重置并立即执行）或恢复调度（等待 cron 到点）。" />
      <XCQueryForm v-model:model-value="deadQueryParams" :form-items="deadQueryItems" @search="onDeadSearch"
        @reset="onDeadReset" />
      <div style="display: flex; gap: 8px; margin-bottom: 12px">
        <a-button :disabled="deadSelectedIds.length === 0" :loading="deadBatchLoading"
          @click="handleBatchReplay">批量重放（{{ deadSelectedIds.length }}）</a-button>
        <a-button :disabled="deadSelectedIds.length === 0" :loading="deadBatchLoading"
          @click="handleBatchRevive">批量恢复调度（{{ deadSelectedIds.length }}）</a-button>
      </div>
      <a-table :data-source="deadRows" :columns="deadColumns" :loading="deadLoading" row-key="id" size="small"
        :pagination="deadPager" :row-selection="{ selectedRowKeys: deadSelectedIds, onChange: onDeadSelectChange }"
        @change="onDeadTableChange">
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'name'">
            {{ (record as ApiCollectRecord).name }}
            <span style="color:#999">（{{ (record as ApiCollectRecord).apiCode }}）</span>
          </template>
          <template v-else-if="column.key === 'lastError'">
            <a-tooltip :title="(record as ApiCollectRecord).lastError" placement="topLeft">
              <span class="err-text">{{ (record as ApiCollectRecord).lastError || '-' }}</span>
            </a-tooltip>
          </template>
          <template v-else-if="column.key === 'operation'">
            <a style="color:var(--xc-primary)" @click="handleReplay(record as ApiCollectRecord)">
              <PlayCircleOutlined /> 重放
            </a>
            <a-divider type="vertical"></a-divider>
            <a @click="handleRevive(record as ApiCollectRecord)">
              <UndoOutlined /> 恢复调度
            </a>
          </template>
        </template>
      </a-table>
    </a-tab-pane>
  </a-tabs>

  <!-- 上报密钥弹窗 -->
  <a-modal v-model:open="keyOpen" title="边缘上报密钥" :footer="null" width="520px">
    <a-alert type="info" show-icon style="margin-bottom: 12px"
      message="边缘网关以 POST /open/ingest/{任务ID} + 请求头 X-Ingest-Key 上报数据；密钥仅重置时展示一次，请立即保存。重置后旧密钥立即失效。" />
    <a-typography-paragraph code copyable style="word-break: break-all">{{ newIngestKey }}</a-typography-paragraph>
  </a-modal>

  <!-- 位号管理弹窗 -->
  <a-modal v-model:open="pointsOpen" :title="`位号管理 - ${pointsTask?.name ?? ''}`" :footer="null" width="980px">
    <div style="margin-bottom: 12px; display: flex; justify-content: space-between">
      <a-alert type="info" show-icon style="flex: 1; margin-right: 12px"
        :message="`协议 ${pointsTask ? protocolLabel(pointsTask) : ''}；地址示例：${addressExample}`" />
      <a-button type="primary" @click="openPointEdit(undefined)">
        <template #icon>
          <PlusOutlined />
        </template>新增位号
      </a-button>
    </div>
    <a-table :data-source="pointRows" :columns="pointColumns" :loading="pointsLoading" row-key="id" size="small"
      :pagination="false">
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'scaleInfo'">
          {{ scaleText(record as ApiPointRecord) }}
        </template>
        <template v-else-if="column.key === 'enabled'">
          <a-tag :color="(record as ApiPointRecord).enabled === 1 ? 'green' : 'default'">
            {{ (record as ApiPointRecord).enabled === 1 ? '启用' : '停用' }}
          </a-tag>
        </template>
        <template v-else-if="column.key === 'operation'">
          <a @click="openPointEdit(record as ApiPointRecord)">
            <EditOutlined /> 编辑
          </a>
          <a-divider type="vertical"></a-divider>
          <a-popconfirm title="删除后不可恢复，确定删除吗？" placement="left"
            @confirm="() => handleDeletePoint((record as ApiPointRecord).id)">
            <a>
              <DeleteOutlined /> 删除
            </a>
          </a-popconfirm>
        </template>
      </template>
    </a-table>
  </a-modal>

  <!-- 位号新建/编辑弹窗 -->
  <a-modal v-model:open="pointEditOpen" :title="pointEditId ? '编辑位号' : '新增位号'" :confirm-loading="pointSaving"
    width="640px" @ok="handleSavePoint">
    <a-form layout="vertical">
      <a-row :gutter="12">
        <a-col :span="12">
          <a-form-item label="位号编码" required help="任务内唯一，如 TIC_101.PV">
            <a-input v-model:value="pointEditCode" placeholder="TIC_101.PV" :maxlength="64" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="位号名称">
            <a-input v-model:value="pointEditName" placeholder="如 一号炉主汽温度" :maxlength="100" />
          </a-form-item>
        </a-col>
      </a-row>
      <a-row :gutter="12">
        <a-col :span="12">
          <a-form-item label="协议地址" required :help="addressExample">
            <a-input v-model:value="pointEditAddress" :placeholder="addressExample" :maxlength="128" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="字段名 fieldKey" required help="输出行 JSON 的键名，任务内唯一">
            <a-input v-model:value="pointEditFieldKey" placeholder="如 mainSteamTemp" :maxlength="64" />
          </a-form-item>
        </a-col>
      </a-row>
      <a-row :gutter="12">
        <a-col :span="8">
          <a-form-item label="数据类型" required>
            <a-select v-model:value="pointEditDataType" :options="[{ label: 'bool', value: 'bool' },
              { label: 'int', value: 'int' }, { label: 'float', value: 'float' }, { label: 'string', value: 'string' }]" />
          </a-form-item>
        </a-col>
        <a-col :span="8">
          <a-form-item label="缩放系数" help="原始值×系数，默认 1">
            <a-input v-model:value="pointEditScale" placeholder="1" />
          </a-form-item>
        </a-col>
        <a-col :span="8">
          <a-form-item label="偏移" help="结果+偏移，默认 0">
            <a-input v-model:value="pointEditOffset" placeholder="0" />
          </a-form-item>
        </a-col>
      </a-row>
      <a-row :gutter="12">
        <a-col :span="8">
          <a-form-item label="死区" help="与上次值偏差≤死区时沿用上次值">
            <a-input v-model:value="pointEditDeadZone" placeholder="可空" />
          </a-form-item>
        </a-col>
        <a-col :span="8">
          <a-form-item label="工程单位">
            <a-input v-model:value="pointEditUnit" placeholder="如 ℃ / MPa" :maxlength="32" />
          </a-form-item>
        </a-col>
        <a-col :span="8">
          <a-form-item label="启用">
            <a-switch v-model:checked="pointEditEnabled" />
          </a-form-item>
        </a-col>
      </a-row>
    </a-form>
  </a-modal>

  <!-- 新建/编辑弹窗 -->
  <a-modal v-model:open="editOpen" :title="editId ? '编辑采集任务' : '新建采集任务'" :confirm-loading="saving" width="800px"
    @ok="handleSave">
    <a-form layout="vertical">
      <!-- 第 1 行：名称 / 来源 / 启用 -->
      <a-row :gutter="12">
        <a-col :span="8">
          <a-form-item label="任务名称" required>
            <a-input v-model:value="editName" placeholder="如：设备指标采集" :maxlength="100" />
          </a-form-item>
        </a-col>
        <a-col :span="8">
          <a-form-item label="采集来源" required>
            <a-radio-group v-model:value="editSourceType" :disabled="!!editId">
              <a-radio-button value="api">接口链路</a-radio-button>
              <a-radio-button value="industrial">工业直采</a-radio-button>
            </a-radio-group>
          </a-form-item>
        </a-col>
        <a-col :span="8">
          <a-form-item label="启用">
            <a-switch v-model:checked="editEnabled" />
            <span v-if="cronNext" class="cron-next">{{ cronNext }}</span>
          </a-form-item>
        </a-col>
      </a-row>

      <!-- 第 2 行：来源配置 + 采集周期 -->
      <template v-if="editSourceType === 'api'">
        <a-row :gutter="12">
          <a-col :span="8">
            <a-form-item label="来源接口（已发布）" required>
              <a-select v-model:value="editApiCode" placeholder="选择已发布接口" show-search option-filter-prop="label"
                :options="publishedOptions" />
            </a-form-item>
          </a-col>
          <a-col :span="16">
            <a-form-item required>
              <template #label>采集周期（cron）<XCTipIcon title="Spring 6 位格式，如 0 0/30 * * * *" /></template>
              <a-input v-model:value="editCron" placeholder="0 0/30 * * * *">
                <template #addonAfter>
                  <a @click="handlePreview">预览</a>
                </template>
              </a-input>
            </a-form-item>
          </a-col>
        </a-row>
      </template>
      <template v-else>
        <a-row :gutter="12">
          <a-col :span="6">
            <a-form-item label="工业协议" required>
              <a-select v-model:value="editProtocol" :options="protocolOptions" />
            </a-form-item>
          </a-col>
          <a-col :span="10">
            <a-form-item :label="endpointLabel" required :help="protocolHelp[editProtocol] || ''">
              <a-input v-model:value="editEndpoint" :placeholder="endpointLabel" />
            </a-form-item>
          </a-col>
          <a-col :span="8">
            <a-form-item required>
              <template #label>采集周期（cron）<XCTipIcon title="Spring 6 位格式，支持秒级如 0/5 * * * * ?" /></template>
              <a-input v-model:value="editCron" placeholder="0/5 * * * * ?">
                <template #addonAfter>
                  <a @click="handlePreview">预览</a>
                </template>
              </a-input>
            </a-form-item>
          </a-col>
        </a-row>
      </template>

      <!-- 第 3 行：接口链路=游标配置；工业直采=协议参数+重试配置 -->
      <template v-if="editSourceType === 'api'">
        <a-row :gutter="12">
          <a-col :span="8">
            <a-form-item>
              <template #label>游标字段<XCTipIcon title="结果行内字段名，留空=全量采集" /></template>
              <a-input v-model:value="editCursorField" placeholder="如 id / update_time" />
            </a-form-item>
          </a-col>
          <a-col :span="8">
            <a-form-item>
              <template #label>游标入参名<XCTipIcon title="留空=同游标字段" /></template>
              <a-input v-model:value="editCursorParam" placeholder="默认同游标字段" />
            </a-form-item>
          </a-col>
          <a-col :span="8">
            <a-form-item>
              <template #label>游标当前值<XCTipIcon title="成功后按结果最大值自动推进" /></template>
              <a-input v-model:value="editCursorValue" placeholder="首采可留空" />
            </a-form-item>
          </a-col>
        </a-row>
      </template>
      <template v-else>
        <a-row :gutter="12">
          <a-col v-if="editProtocol === 'modbus' || editProtocol === 'modbusrtu'" :span="6">
            <a-form-item label="从站 unitId">
              <a-input-number v-model:value="editUnitId" :min="1" :max="247" style="width: 100%" />
            </a-form-item>
          </a-col>
          <a-col v-else-if="editProtocol === 's7'" :span="6">
            <a-form-item label="机架 rack / 插槽 slot">
              <div style="display: flex; gap: 4px">
                <a-input-number v-model:value="editRack" :min="0" :max="7" placeholder="rack" style="flex: 1" />
                <a-input-number v-model:value="editSlot" :min="0" :max="31" placeholder="slot" style="flex: 1" />
              </div>
            </a-form-item>
          </a-col>
          <a-col :span="retryFieldSpan">
            <a-form-item label="失败重试次数">
              <a-input-number v-model:value="editRetryMax" :min="0" :max="20" style="width: 100%" />
            </a-form-item>
          </a-col>
          <a-col :span="retryFieldSpan">
            <a-form-item>
              <template #label>重试退避基数（秒）<XCTipIcon title="指数递增，上限1小时" /></template>
              <a-input-number v-model:value="editRetryBackoff" :min="1" :max="3600" style="width: 100%" />
            </a-form-item>
          </a-col>
          <a-col :span="retryFieldSpan">
            <a-form-item>
              <template #label>数据保留天数<XCTipIcon title="0=永久；仅清理 api_data 采集数据" /></template>
              <a-input-number v-model:value="editTtlDays" :min="0" :max="3650" style="width: 100%" />
            </a-form-item>
          </a-col>
        </a-row>
        <!-- 扩展协议的额外参数（JSON 顶层合并到 protocolConfig） -->
        <a-row v-if="isExtendedProtocol" :gutter="12">
          <a-col :span="24">
            <a-form-item :label="`${protocolLabelOf(editProtocol)}参数（JSON）`" :help="extraHelp[editProtocol] || ''">
              <a-textarea v-model:value="editExtra" :rows="2" placeholder="留空使用协议默认值" />
            </a-form-item>
          </a-col>
        </a-row>
      </template>

      <!-- 第 4 行：接口链路的重试配置 -->
      <a-row v-if="editSourceType === 'api'" :gutter="12">
        <a-col :span="8">
          <a-form-item label="失败重试次数">
            <a-input-number v-model:value="editRetryMax" :min="0" :max="20" style="width: 100%" />
          </a-form-item>
        </a-col>
        <a-col :span="8">
          <a-form-item>
            <template #label>重试退避基数（秒）<XCTipIcon title="指数递增，上限1小时" /></template>
            <a-input-number v-model:value="editRetryBackoff" :min="1" :max="3600" style="width: 100%" />
          </a-form-item>
        </a-col>
        <a-col :span="8">
          <a-form-item>
            <template #label>数据保留天数<XCTipIcon title="0=永久；仅清理 api_data 采集数据" /></template>
            <a-input-number v-model:value="editTtlDays" :min="0" :max="3650" style="width: 100%" />
          </a-form-item>
        </a-col>
      </a-row>

      <a-form-item label="备注">
        <a-input v-model:value="editRemark" placeholder="任务用途说明" :maxlength="255" @press-enter="handleSave" />
      </a-form-item>
      <a-alert v-if="editSourceType === 'api'" type="info" show-icon
        message="目标端由接口步骤链决定：链上有「库表直连」步骤则写入指定表，否则结果归档采集数据（api_data）。" />
      <a-alert v-else type="info" show-icon
        message="工业直采：读到的位号值按行归档采集数据（api_data）并写入 Redis 最新值层；保存任务后点列表「位号」配置采集点位。" />
    </a-form>
  </a-modal>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue';
import { message } from 'ant-design-vue';
import {
  DeleteOutlined,
  EditOutlined,
  KeyOutlined,
  NodeIndexOutlined,
  PlayCircleOutlined,
  PlusOutlined,
  UndoOutlined,
} from '@ant-design/icons-vue';

import XCListPage from '@/components/xuanchen/XCListPage.vue';
import XCQueryForm from '@/components/xuanchen/XCQueryForm.vue';
import XCTipIcon from '@/components/xuanchen/XCTipIcon.vue';
import {
  deleteCollectApi,
  deletePointApi,
  getCollectDeadListApi,
  getCollectStatsApi,
  getCollectListUrl,
  getDocsApi,
  getPointListApi,
  getScheduleNextApi,
  replayCollectApi,
  resetIngestKeyApi,
  reviveCollectApi,
  runCollectApi,
  saveCollectApi,
  savePointApi,
} from '../designer.api';
import type {
  ApiCollectRecord,
  ApiCollectStats,
  ApiPointRecord,
  IndustrialProtocolConfig,
  OpenDocRecord,
} from '../designer.api';
import { COLLECT_ENABLED_OPTIONS, columns, queryFormItems, queryParams } from './collect.data';

const listRef = ref();

const url = {
  list: getCollectListUrl,
};

// ---------- 统计卡片 ----------
const activeTab = ref('tasks');
const stats = ref<ApiCollectStats | null>(null);

const stats7Calls = computed(() =>
  (stats.value?.trend ?? []).reduce((sum, t) => sum + Number(t.calls ?? 0), 0));
const stats7Failed = computed(() =>
  (stats.value?.trend ?? []).reduce((sum, t) => sum + Number(t.failed ?? 0), 0));

const loadStats = async () => {
  const res = await getCollectStatsApi(7);
  if (res.code === 200 && res.data) {
    stats.value = res.data;
  }
};

// ---------- 死信页签 ----------
const deadRows = ref<ApiCollectRecord[]>([]);
const deadLoading = ref(false);
const deadQueryParams = reactive<Record<string, unknown>>({
  name: undefined,
  apiCode: undefined,
  enabled: undefined,
});
/** 死信查询配置：与标准列表查询区同款（XCQueryForm 渲染） */
const deadQueryItems = [
  { name: 'name', label: '任务名称', type: 'input' as const, placeholder: '请输入任务名称' },
  { name: 'apiCode', label: '接口编码', type: 'input' as const, placeholder: '请输入接口编码' },
  {
    name: 'enabled',
    label: '状态',
    type: 'select' as const,
    placeholder: '请选择状态',
    options: COLLECT_ENABLED_OPTIONS,
    width: '130px',
  },
];
const deadSelectedIds = ref<string[]>([]);
const deadBatchLoading = ref(false);
const deadPager = reactive({
  current: 1,
  pageSize: 10,
  total: 0,
  showSizeChanger: true,
  showTotal: (t: number) => `共 ${t} 条`,
});

const deadColumns = [
  { title: '任务名称', key: 'name', align: 'left' as const, ellipsis: true },
  { title: '失败原因', key: 'lastError', align: 'left' as const, ellipsis: true },
  { title: '失败次数', dataIndex: 'failCount', align: 'center' as const, width: 90 },
  { title: '进入死信时间', dataIndex: 'deadTime', align: 'center' as const, width: 170 },
  { title: '下次执行', dataIndex: 'nextRunTime', align: 'center' as const, width: 170 },
  { title: '操作', key: 'operation', align: 'center' as const, width: 160 },
];

const loadDead = async () => {
  deadLoading.value = true;
  try {
    const res = await getCollectDeadListApi(deadPager.current, deadPager.pageSize,
      deadQueryParams.name as string | undefined, deadQueryParams.apiCode as string | undefined,
      deadQueryParams.enabled as number | undefined);
    if (res.code === 200 && res.data) {
      deadRows.value = (res.data.records ?? []) as ApiCollectRecord[];
      deadPager.total = Number(res.data.total ?? 0);
    } else {
      deadRows.value = [];
      deadPager.total = 0;
    }
  } finally {
    deadLoading.value = false;
  }
};

const onDeadSearch = () => {
  deadPager.current = 1;
  deadSelectedIds.value = [];
  loadDead();

};

/** 重置：XCQueryForm 已把查询字段置为 undefined，这里只需重置分页并重查 */
const onDeadReset = () => {
  onDeadSearch();
};

const onDeadSelectChange = (keys: (string | number)[]) => {
  deadSelectedIds.value = keys.map(String);
};

const onDeadTableChange = (pager: { current?: number; pageSize?: number }) => {
  deadPager.current = pager.current ?? 1;
  deadPager.pageSize = pager.pageSize ?? 10;
  deadSelectedIds.value = [];
  loadDead();
};

/** 批量重放：串行执行（replay 会立即触发采集，并发可能打爆工业设备），逐条汇总结果 */
const handleBatchReplay = async () => {
  if (!deadSelectedIds.value.length) return;
  deadBatchLoading.value = true;
  let ok = 0;
  let fail = 0;
  try {
    for (const id of deadSelectedIds.value) {
      try {
        const res = await replayCollectApi(id);
        if (res.code === 200) ok++; else fail++;
      } catch {
        fail++;
      }
    }
    message.success(`批量重放完成：成功 ${ok} 条${fail ? `，失败 ${fail} 条` : ''}`);
    deadSelectedIds.value = [];
    loadDead();
    listRef.value?.loadData();
    loadStats();
  } finally {
    deadBatchLoading.value = false;
  }
};

/** 批量恢复调度：仅重置死信状态，等待 cron 到点 */
const handleBatchRevive = async () => {
  if (!deadSelectedIds.value.length) return;
  deadBatchLoading.value = true;
  let ok = 0;
  let fail = 0;
  try {
    for (const id of deadSelectedIds.value) {
      try {
        const res = await reviveCollectApi(id);
        if (res.code === 200) ok++; else fail++;
      } catch {
        fail++;
      }
    }
    message.success(`批量恢复完成：成功 ${ok} 条${fail ? `，失败 ${fail} 条` : ''}`);
    deadSelectedIds.value = [];
    loadDead();
    listRef.value?.loadData();
    loadStats();
  } finally {
    deadBatchLoading.value = false;
  }
};

watch(activeTab, (tab) => {
  if (tab === 'dead') {
    loadDead();
  }
});

const handleReplay = async (record: ApiCollectRecord) => {
  const res = await replayCollectApi(record.id);
  if (res.code === 200) {
    message.success('重放完成！');
  } else {
    message.error(res.msg || '重放失败');
  }
  loadDead();
  listRef.value?.loadData();
  loadStats();
};

const handleRevive = async (record: ApiCollectRecord) => {
  const res = await reviveCollectApi(record.id);
  if (res.code === 200) {
    message.success('已恢复调度！');
  } else {
    message.error(res.msg || '恢复失败');
  }
  loadDead();
  listRef.value?.loadData();
  loadStats();
};

// ---------- 边缘上报密钥 ----------
const keyOpen = ref(false);
const newIngestKey = ref('');

const handleResetKey = async (record: ApiCollectRecord) => {
  const res = await resetIngestKeyApi(record.id);
  if (res.code === 200 && res.data) {
    newIngestKey.value = res.data;
    keyOpen.value = true;
  } else {
    message.error(res.msg || '重置失败');
  }
};

// ---------- 新建 / 编辑 ----------
const editOpen = ref(false);
const editId = ref<string | undefined>(undefined);
const editName = ref('');
const editSourceType = ref<'api' | 'industrial'>('api');
const editApiCode = ref<string>('');
type IndustrialProtocol = IndustrialProtocolConfig['protocol'];
const editProtocol = ref<IndustrialProtocol>('modbus');
const editEndpoint = ref('');
/** 扩展协议（modbusrtu/mqtt/iec104）的额外参数，JSON 解析后顶层合并进 protocolConfig */
const editExtra = ref('');
const editUnitId = ref(1);
const editRack = ref(0);
const editSlot = ref(1);
const editCron = ref('');
const editEnabled = ref(true);
const editCursorField = ref('');
const editCursorParam = ref('');
const editCursorValue = ref('');
const editRetryMax = ref(3);
const editRetryBackoff = ref(60);
const editTtlDays = ref(0);
const editRemark = ref('');
const saving = ref(false);
const cronNext = ref('');
const publishedOptions = ref<{ label: string; value: string }[]>([]);

/** 工业协议选项与地址示例 */
const protocolOptions = [
  { label: 'Modbus TCP', value: 'modbus' },
  { label: 'OPC UA', value: 'opcua' },
  { label: '西门子 S7', value: 's7' },
  { label: 'Modbus RTU（串口）', value: 'modbusrtu' },
  { label: 'MQTT', value: 'mqtt' },
  { label: 'IEC 60870-5-104', value: 'iec104' },
];
const protocolNames: Record<string, string> = {
  modbus: 'Modbus TCP', opcua: 'OPC UA', s7: 'S7',
  modbusrtu: 'Modbus RTU', mqtt: 'MQTT', iec104: 'IEC 104',
};
const protocolLabelOf = (p: string) => protocolNames[p] ?? p;
const protocolHelp: Record<string, string> = {
  modbus: '如 192.168.0.10:502',
  opcua: '如 opc.tcp://192.168.0.10:4840',
  s7: '如 192.168.0.10:102（机架/插槽在下方配置）',
  modbusrtu: '如 COM3 或 /dev/ttyUSB0（串口参数在下方）',
  mqtt: '如 tcp://127.0.0.1:1883（位号地址填 topic）',
  iec104: '如 192.168.1.10:2404（端口可省略，默认 2404）',
};
/** 扩展协议的额外参数示例（JSON 顶层字段，留空用后端默认值） */
const extraHelp: Record<string, string> = {
  modbusrtu: '{"baudRate":9600,"dataBits":8,"stopBits":1,"parity":"N","timeoutMs":1000}（parity: N/E/O）',
  mqtt: '{"username":"u","password":"p","qos":0,"timeoutMs":2000}（订阅位号 topic，等待窗口内取最新值）',
  iec104: '{"commonAddress":1,"timeoutMs":3000}（位号地址填十进制 IOA）',
};
const addressExampleMap: Record<string, string> = {
  modbus: 'HR:100 保持寄存器 / IR:100 输入寄存器 / CO:0 线圈 / DI:0 离散输入（裸数字=HR）',
  opcua: 'NodeId，如 ns=2;s=Temperature 或 ns=2;i=1001',
  s7: 'DB1.DBX0.3 / DB1.DBW2 / MW12 / I0.0（bool 须位地址，float 须 4 字节地址）',
  modbusrtu: '同 Modbus TCP：HR:100 / IR:100 / CO:0 / DI:0',
  mqtt: '订阅 topic，如 factory/line1/temperature（payload 按位号类型解析为数值/bool）',
  iec104: '信息对象地址 IOA，如 100（十进制整数，靠总召唤返回匹配）',
};
/** 只有这三个协议需要「协议参数（JSON）」输入框 */
const isExtendedProtocol = computed(() =>
  ['modbusrtu', 'mqtt', 'iec104'].includes(editProtocol.value));
const addressExample = computed(() => addressExampleMap[editProtocol.value] ?? '');
const endpointLabel = computed(() => {
  switch (editProtocol.value) {
    case 'opcua': return '连接串 endpoint';
    case 'mqtt': return 'MQTT broker 连接串';
    case 'modbusrtu': return '串口名称';
    default: return '主机地址 endpoint';
  }
});
/** 工业直采重试字段列宽：无协议参数列的协议三列铺满；modbus/modbusrtu/s7 有参数列占 6 */
const retryFieldSpan = computed(() =>
  ['opcua', 'mqtt', 'iec104'].includes(editProtocol.value) ? 8 : 6);

const protocolLabel = (record: ApiCollectRecord) => {
  if (record.sourceType !== 'industrial') return record.apiCode;
  try {
    const cfg = JSON.parse(record.protocolConfig ?? '{}') as IndustrialProtocolConfig;
    return `${protocolLabelOf(cfg.protocol)} @ ${cfg.endpoint}`;
  } catch {
    return record.protocolConfig || '-';
  }
};

/** 解析任务的协议配置到编辑表单：已知字段单列，其余字段收进「协议参数 JSON」 */
const parseProtocol = (record?: ApiCollectRecord) => {
  const def = { protocol: 'modbus' as IndustrialProtocol, endpoint: '', unitId: 1, rack: 0, slot: 1, extra: '' };
  if (record?.sourceType !== 'industrial' || !record.protocolConfig) return def;
  try {
    const cfg = JSON.parse(record.protocolConfig) as Record<string, unknown>;
    const known = new Set(['protocol', 'endpoint', 'unitId', 'port', 'rack', 'slot']);
    const extra: Record<string, unknown> = {};
    Object.keys(cfg).forEach(k => { if (!known.has(k)) extra[k] = cfg[k]; });
    return {
      protocol: (cfg.protocol ?? 'modbus') as IndustrialProtocol,
      endpoint: String(cfg.endpoint ?? ''),
      unitId: Number(cfg.unitId ?? 1),
      rack: Number(cfg.rack ?? 0),
      slot: Number(cfg.slot ?? 1),
      extra: Object.keys(extra).length ? JSON.stringify(extra, null, 2) : '',
    };
  } catch {
    return def;
  }
};

const openEditModal = (record?: ApiCollectRecord) => {
  editId.value = record?.id;
  editName.value = record?.name ?? '';
  editSourceType.value = record?.sourceType === 'industrial' ? 'industrial' : 'api';
  editApiCode.value = record?.apiCode ?? '';
  const proto = parseProtocol(record);
  editProtocol.value = proto.protocol;
  editEndpoint.value = proto.endpoint;
  editUnitId.value = proto.unitId;
  editRack.value = proto.rack;
  editSlot.value = proto.slot;
  editExtra.value = proto.extra;
  editCron.value = record?.cron ?? '';
  editEnabled.value = record ? record.enabled === 1 : true;
  editCursorField.value = record?.cursorField ?? '';
  editCursorParam.value = record?.cursorParam ?? '';
  editCursorValue.value = record?.cursorValue ?? '';
  editRetryMax.value = record?.retryMax ?? 3;
  editRetryBackoff.value = record?.retryBackoff ?? 60;
  editTtlDays.value = record?.ttlDays ?? 0;
  editRemark.value = record?.remark ?? '';
  cronNext.value = '';
  editOpen.value = true;
  if (publishedOptions.value.length === 0) {
    loadPublished();
  }
};

const loadPublished = async () => {
  const res = await getDocsApi();
  if (res.code === 200 && res.data) {
    publishedOptions.value = res.data.map((a: OpenDocRecord) => ({
      label: `${a.apiName}（${a.apiCode}）`,
      value: a.apiCode,
    }));
  } else {
    publishedOptions.value = [];
  }
};

/** 预览 cron 下次执行时间 */
const handlePreview = async () => {
  if (!editCron.value.trim()) {
    message.warning('请先填写 cron 表达式');
    return;
  }
  const res = await getScheduleNextApi(editCron.value.trim());
  if (res.code === 200 && res.data) {
    cronNext.value = `下次：${res.data}`;
  } else {
    cronNext.value = '';
    message.warning(res.msg || 'cron 表达式不合法');
  }
};

const handleSave = async () => {
  if (!editName.value.trim()) {
    message.warning('请填写任务名称');
    return;
  }
  let protocolConfig = '';
  if (editSourceType.value === 'industrial') {
    if (!editEndpoint.value.trim()) {
      message.warning('请填写协议连接串 endpoint');
      return;
    }
    const cfg: Record<string, unknown> = { protocol: editProtocol.value, endpoint: editEndpoint.value.trim() };
    if (editProtocol.value === 'modbus' || editProtocol.value === 'modbusrtu') {
      cfg.unitId = editUnitId.value ?? 1;
    }
    if (editProtocol.value === 's7') {
      cfg.port = 102;
      cfg.rack = editRack.value ?? 0;
      cfg.slot = editSlot.value ?? 1;
    }
    if (isExtendedProtocol.value && editExtra.value.trim()) {
      try {
        const extra = JSON.parse(editExtra.value);
        if (!extra || typeof extra !== 'object' || Array.isArray(extra)) {
          throw new Error('not an object');
        }
        Object.assign(cfg, extra);
      } catch {
        message.warning('协议参数必须是合法 JSON 对象');
        return;
      }
    }
    protocolConfig = JSON.stringify(cfg);
  } else if (!editApiCode.value) {
    message.warning('请选择来源接口');
    return;
  }
  if (!editCron.value.trim()) {
    message.warning('请填写 cron 表达式');
    return;
  }
  saving.value = true;
  try {
    const res = await saveCollectApi(
      editId.value,
      editName.value.trim(),
      editApiCode.value,
      editCron.value.trim(),
      editEnabled.value,
      editSourceType.value === 'api' ? editCursorField.value.trim() : '',
      editSourceType.value === 'api' ? editCursorParam.value.trim() : '',
      editSourceType.value === 'api' ? editCursorValue.value.trim() : '',
      editRetryMax.value ?? 3,
      editRetryBackoff.value ?? 60,
      editTtlDays.value ?? 0,
      editRemark.value.trim(),
      editSourceType.value,
      protocolConfig,
    );
    if (res.code === 200) {
      editOpen.value = false;
      message.success('保存成功！');
      listRef.value?.loadData();
      loadStats();
    } else {
      message.error(res.msg || '保存失败');
    }
  } finally {
    saving.value = false;
  }
};

// ---------- 执行 / 删除 ----------
const handleRun = async (record: ApiCollectRecord) => {
  const res = await runCollectApi(record.id);
  if (res.code === 200) {
    message.success('执行完成！');
  } else {
    message.error(res.msg || '执行失败');
  }
  listRef.value?.loadData();
  loadStats();
};

const handleDelete = async (id: string) => {
  const res = await deleteCollectApi(id);
  if (res.code === 200) {
    message.success('删除成功！');
    listRef.value?.loadData();
    loadStats();
  } else {
    message.error(res.msg || '删除失败');
  }
};

// ---------- 位号管理 ----------
const pointsOpen = ref(false);
const pointsTask = ref<ApiCollectRecord | null>(null);
const pointRows = ref<ApiPointRecord[]>([]);
const pointsLoading = ref(false);

const pointColumns = [
  { title: '位号编码', dataIndex: 'pointCode', align: 'left' as const, width: 130, ellipsis: true },
  { title: '名称', dataIndex: 'pointName', align: 'left' as const, width: 120, ellipsis: true },
  { title: '协议地址', dataIndex: 'address', align: 'left' as const, width: 150, ellipsis: true },
  { title: '字段名', dataIndex: 'fieldKey', align: 'left' as const, width: 120, ellipsis: true },
  { title: '类型', dataIndex: 'dataType', align: 'center' as const, width: 70 },
  { title: '定标', key: 'scaleInfo', align: 'left' as const, width: 150, ellipsis: true },
  { title: '单位', dataIndex: 'unit', align: 'center' as const, width: 70 },
  { title: '状态', key: 'enabled', align: 'center' as const, width: 70 },
  { title: '操作', key: 'operation', align: 'center' as const, width: 130 },
];

const scaleText = (p: ApiPointRecord) => {
  const scale = p.scale ?? 1;
  const offset = p.offset ?? 0;
  const base = `${scale}x+${offset}`;
  return p.deadZone ? `${base} 死区${p.deadZone}` : base;
};

const openPoints = async (record: ApiCollectRecord) => {
  pointsTask.value = record;
  pointsOpen.value = true;
  await loadPoints();
};

const loadPoints = async () => {
  if (!pointsTask.value) return;
  pointsLoading.value = true;
  try {
    const res = await getPointListApi(pointsTask.value.id);
    if (res.code === 200 && res.data) {
      pointRows.value = (res.data.records ?? []) as ApiPointRecord[];
    } else {
      pointRows.value = [];
      message.error(res.msg || '位号加载失败');
    }
  } finally {
    pointsLoading.value = false;
  }
};

const pointEditOpen = ref(false);
const pointSaving = ref(false);
const pointEditId = ref<string | undefined>(undefined);
const pointEditCode = ref('');
const pointEditName = ref('');
const pointEditAddress = ref('');
const pointEditFieldKey = ref('');
const pointEditDataType = ref('float');
const pointEditScale = ref('1');
const pointEditOffset = ref('0');
const pointEditDeadZone = ref('');
const pointEditUnit = ref('');
const pointEditEnabled = ref(true);

const openPointEdit = (record?: ApiPointRecord) => {
  pointEditId.value = record?.id;
  pointEditCode.value = record?.pointCode ?? '';
  pointEditName.value = record?.pointName ?? '';
  pointEditAddress.value = record?.address ?? '';
  pointEditFieldKey.value = record?.fieldKey ?? '';
  pointEditDataType.value = record?.dataType ?? 'float';
  pointEditScale.value = record?.scale != null ? String(record.scale) : '1';
  pointEditOffset.value = record?.offset != null ? String(record.offset) : '0';
  pointEditDeadZone.value = record?.deadZone != null ? String(record.deadZone) : '';
  pointEditUnit.value = record?.unit ?? '';
  pointEditEnabled.value = record ? record.enabled === 1 : true;
  pointEditOpen.value = true;
};

const handleSavePoint = async () => {
  if (!pointsTask.value) return;
  if (!pointEditCode.value.trim() || !pointEditAddress.value.trim() || !pointEditFieldKey.value.trim()) {
    message.warning('请填写位号编码、协议地址与字段名');
    return;
  }
  pointSaving.value = true;
  try {
    const res = await savePointApi(
      pointEditId.value,
      pointsTask.value.id,
      pointEditCode.value.trim(),
      pointEditName.value.trim(),
      pointEditAddress.value.trim(),
      pointEditFieldKey.value.trim(),
      pointEditDataType.value,
      pointEditScale.value.trim(),
      pointEditOffset.value.trim(),
      pointEditDeadZone.value.trim(),
      pointEditUnit.value.trim(),
      pointEditEnabled.value,
    );
    if (res.code === 200) {
      pointEditOpen.value = false;
      message.success('保存成功！');
      await loadPoints();
    } else {
      message.error(res.msg || '保存失败');
    }
  } finally {
    pointSaving.value = false;
  }
};

const handleDeletePoint = async (id: string) => {
  const res = await deletePointApi(id);
  if (res.code === 200) {
    message.success('删除成功！');
    await loadPoints();
  } else {
    message.error(res.msg || '删除失败');
  }
};

onMounted(() => {
  loadPublished();
  loadStats();
});
</script>

<style scoped>
.collect-tabs {
  padding: 0 16px;
}

.stat-cards {
  display: flex;
  gap: 12px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.stat-card {
  flex: 1;
  min-width: 130px;
  padding: 12px 16px;
  border: 1px solid rgba(128, 128, 128, 0.25);
  border-radius: 8px;
  background: rgba(128, 128, 128, 0.06);
}

.stat-num {
  font-size: 22px;
  font-weight: 500;
  line-height: 1.3;
}

.stat-label {
  font-size: 12px;
  color: #999;
}

.stat-card.warn .stat-num {
  color: #faad14;
}

.stat-card.bad .stat-num {
  color: #ff4d4f;
}

.err-text {
  color: #ff4d4f;
}
</style>
