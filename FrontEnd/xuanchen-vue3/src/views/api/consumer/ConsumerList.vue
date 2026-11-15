<template>
  <XCListPage ref="listRef" :url="url" :columns="columns" :query-form-items="queryFormItems"
    :query-params="queryParams" :selection="false" export-title="接入方管理">
    <template #toolbar-prepend>
      <a-button type="primary" @click="openEditModal(undefined)">
        <template #icon>
          <PlusOutlined />
        </template>新建接入方
      </a-button>
      <a-button @click="openStats">
        <template #icon>
          <BarChartOutlined />
        </template>调用统计
      </a-button>
    </template>

    <template #status="{ record }">
      <a-tag :color="(record as ApiConsumerRecord).status === 1 ? 'green' : 'red'">
        {{ (record as ApiConsumerRecord).status === 1 ? '启用' : '停用' }}
      </a-tag>
    </template>

    <template #operation="{ record }">
      <a @click="openGrantModal(record as ApiConsumerRecord)">
        <KeyOutlined /> 授权
      </a>
      <a-divider type="vertical"></a-divider>
      <a @click="handleResetSecret(record as ApiConsumerRecord)">
        <SyncOutlined /> 重置密钥
      </a>
      <a-divider type="vertical"></a-divider>
      <a v-if="(record as ApiConsumerRecord).status === 1" @click="handleStatus(record as ApiConsumerRecord, 0)">停用</a>
      <a v-else @click="handleStatus(record as ApiConsumerRecord, 1)">启用</a>
      <a-divider type="vertical"></a-divider>
      <a @click="openEditModal(record as ApiConsumerRecord)">
        <EditOutlined /> 编辑
      </a>
      <a-divider type="vertical"></a-divider>
      <a-popconfirm title="删除后该应用的全部授权一并清理，确定删除吗？" placement="left"
        @confirm="() => handleDelete((record as ApiConsumerRecord).id)">
        <a>
          <DeleteOutlined /> 删除
        </a>
      </a-popconfirm>
    </template>
  </XCListPage>

  <!-- 调用统计抽屉 -->
  <a-drawer v-model:open="statsOpen" title="开放调用统计（近 7 天）" width="860" placement="right">
    <h4 style="margin: 4px 0 8px">按应用汇总</h4>
    <a-table :data-source="statsData?.summary ?? []" row-key="app_key" size="small" :loading="statsLoading"
      :pagination="false">
      <a-table-column title="应用" dataIndex="appName" key="appName" />
      <a-table-column title="appKey" dataIndex="app_key" key="app_key">
        <template #default="{ text }"><code>{{ text }}</code></template>
      </a-table-column>
      <a-table-column title="调用量" dataIndex="calls" key="calls" :width="90" align="center" />
      <a-table-column title="成功" dataIndex="ok" key="ok" :width="80" align="center" />
      <a-table-column title="失败" dataIndex="failed" key="failed" :width="80" align="center" />
      <a-table-column title="平均耗时(ms)" dataIndex="avgCost" key="avgCost" :width="110" align="center" />
    </a-table>
    <h4 style="margin: 16px 0 8px">应用 × 接口明细</h4>
    <a-table :data-source="statsData?.detail ?? []" row-key="app_key" size="small" :loading="statsLoading"
      :pagination="false">
      <a-table-column title="应用" dataIndex="appName" key="appName" />
      <a-table-column title="接口编码" dataIndex="api_code" key="api_code">
        <template #default="{ text }"><code>{{ text }}</code></template>
      </a-table-column>
      <a-table-column title="调用量" dataIndex="calls" key="calls" :width="90" align="center" />
      <a-table-column title="成功" dataIndex="ok" key="ok" :width="80" align="center" />
      <a-table-column title="失败" dataIndex="failed" key="failed" :width="80" align="center" />
      <a-table-column title="平均耗时(ms)" dataIndex="avgCost" key="avgCost" :width="110" align="center" />
    </a-table>
  </a-drawer>

  <!-- 新建/编辑弹窗 -->
  <a-modal v-model:open="editOpen" :title="editId ? '编辑接入方' : '新建接入方'" :confirm-loading="saving" @ok="handleSave">
    <a-form layout="vertical">
      <a-form-item label="应用名称" required>
        <a-input v-model:value="editAppName" placeholder="如：MES 系统" :maxlength="100" @press-enter="handleSave" />
      </a-form-item>
      <a-form-item label="每分钟调用上限" help="0=不限流；超限返回调用频繁提示">
        <a-input-number v-model:value="editRateLimit" :min="0" :max="100000" style="width: 100%" />
      </a-form-item>
      <a-form-item label="备注">
        <a-input v-model:value="editRemark" placeholder="接入方用途说明" :maxlength="255" />
      </a-form-item>
      <a-alert v-if="!editId" type="info" show-icon
        message="保存后生成 appKey/appSecret，密钥仅展示一次，请立即复制保存！" />
    </a-form>
  </a-modal>

  <!-- 密钥展示弹窗（仅展示一次） -->
  <a-modal v-model:open="secretOpen" title="应用密钥（仅展示一次）" :footer="null" width="560px">
    <a-alert type="warning" show-icon class="secret-tip"
      message="请立即复制保存以下凭据，关闭后无法再次查看 appSecret（只能重置）。" />
    <a-form layout="vertical">
      <a-form-item label="AppKey（请求头 X-App-Key）">
        <a-input :value="secretAppKey" readonly>
          <template #addonAfter>
            <a @click="copyText(secretAppKey)">复制</a>
          </template>
        </a-input>
      </a-form-item>
      <a-form-item label="AppSecret（HMAC 签名密钥）">
        <a-input :value="secretValue" readonly>
          <template #addonAfter>
            <a @click="copyText(secretValue)">复制</a>
          </template>
        </a-input>
      </a-form-item>
    </a-form>
  </a-modal>

  <!-- 授权管理抽屉 -->
  <a-drawer v-model:open="grantOpen" :title="`接口授权 - ${grantApp?.appName ?? ''}`" width="640px">
    <a-form layout="inline" class="grant-form">
      <a-form-item label="接口" required>
        <a-select v-model:value="grantApiCode" style="width: 240px" placeholder="选择已发布接口" show-search
          option-filter-prop="label" :options="publishedOptions" />
      </a-form-item>
      <a-form-item label="过期时间">
        <a-date-picker v-model:value="grantExpire" value-format="YYYY-MM-DD" placeholder="留空=永久" />
      </a-form-item>
      <a-form-item>
        <a-button type="primary" :loading="grantSaving" @click="handleGrantSave">授权</a-button>
      </a-form-item>
    </a-form>
    <a-table :data-source="grantList" :columns="grantColumns" row-key="id" size="small" :pagination="false">
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'expire'">
          {{ (record as ApiGrantRecord).expireTime || '永久' }}
        </template>
        <template v-else-if="column.key === 'operation'">
          <a-popconfirm title="取消该接口授权？" @confirm="() => handleGrantDelete((record as ApiGrantRecord).id)">
            <a>删除</a>
          </a-popconfirm>
        </template>
      </template>
    </a-table>
  </a-drawer>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue';
import { message } from 'ant-design-vue';
import {
  DeleteOutlined,
  EditOutlined,
  KeyOutlined,
  PlusOutlined,
  SyncOutlined,
  BarChartOutlined,
} from '@ant-design/icons-vue';

import XCListPage from '@/components/xuanchen/XCListPage.vue';
import {
  consumerStatusApi,
  deleteConsumerApi,
  deleteGrantApi,
  getConsumerListUrl,
  getConsumerStatsApi,
  getDocsApi,
  getGrantListApi,
  resetConsumerSecretApi,
  saveConsumerApi,
  saveGrantApi,
} from '../designer.api';
import type { ApiConsumerRecord, ApiGrantRecord, ConsumerStats, OpenDocRecord } from '../designer.api';

// ---------- 调用统计 ----------
const statsOpen = ref(false);
const statsLoading = ref(false);
const statsData = ref<ConsumerStats | null>(null);

const openStats = async () => {
  statsOpen.value = true;
  statsLoading.value = true;
  try {
    const res = await getConsumerStatsApi(7);
    statsData.value = res.code === 200 && res.data ? res.data : null;
  } finally {
    statsLoading.value = false;
  }
};

const listRef = ref();

const url = {
  list: getConsumerListUrl,
};

const queryParams = reactive<Record<string, unknown>>({
  keyword: '',
  pageNo: 1,
  pageSize: 10,
});

const queryFormItems = reactive([
  {
    name: 'keyword',
    label: '关键字',
    type: 'input' as const,
    placeholder: '按应用名称/Key搜索',
  },
]);

const columns = [
  {
    title: '#',
    dataIndex: '',
    key: 'rowIndex',
    align: 'center',
    width: 60,
    customRender: ({ index }: { index: number }) => index + 1,
  },
  { title: '应用名称', dataIndex: 'appName', align: 'left', ellipsis: true },
  { title: 'AppKey', dataIndex: 'appKey', align: 'left', width: 180, ellipsis: true },
  { title: '状态', dataIndex: 'status', key: 'status', align: 'center', width: 80 },
  { title: '限流(次/分)', dataIndex: 'rateLimit', align: 'center', width: 110 },
  { title: '备注', dataIndex: 'remark', align: 'left', ellipsis: true },
  { title: '更新时间', dataIndex: 'updateTime', align: 'center', width: 170 },
  { title: '操作', dataIndex: 'operation', align: 'center', width: 300, fixed: 'right' as const },
];

// ---------- 新建 / 编辑 ----------
const editOpen = ref(false);
const editId = ref<string | undefined>(undefined);
const editAppName = ref('');
const editRateLimit = ref(60);
const editRemark = ref('');
const saving = ref(false);

const openEditModal = (record?: ApiConsumerRecord) => {
  editId.value = record?.id;
  editAppName.value = record?.appName ?? '';
  editRateLimit.value = record?.rateLimit ?? 60;
  editRemark.value = record?.remark ?? '';
  editOpen.value = true;
};

const handleSave = async () => {
  if (!editAppName.value.trim()) {
    message.warning('请填写应用名称');
    return;
  }
  saving.value = true;
  try {
    const res = await saveConsumerApi(editId.value, editAppName.value.trim(), editRateLimit.value ?? 0, editRemark.value.trim());
    if (res.code === 200 && res.data) {
      editOpen.value = false;
      listRef.value?.loadData();
      if (!editId.value && res.data.appSecret) {
        //新建：密钥仅此一次明文展示
        secretAppKey.value = res.data.appKey;
        secretValue.value = res.data.appSecret;
        secretOpen.value = true;
      } else {
        message.success('保存成功！');
      }
    } else {
      message.error(res.msg || '保存失败');
    }
  } finally {
    saving.value = false;
  }
};

// ---------- 密钥 ----------
const secretOpen = ref(false);
const secretAppKey = ref('');
const secretValue = ref('');

const copyText = async (text: string) => {
  try {
    await navigator.clipboard.writeText(text);
    message.success('已复制');
  } catch {
    message.warning('复制失败，请手动选择复制');
  }
};

const handleResetSecret = async (record: ApiConsumerRecord) => {
  const res = await resetConsumerSecretApi(record.id);
  if (res.code === 200 && res.data) {
    secretAppKey.value = record.appKey;
    secretValue.value = res.data;
    secretOpen.value = true;
  } else {
    message.error(res.msg || '重置失败');
  }
};

// ---------- 启停 / 删除 ----------
const handleStatus = async (record: ApiConsumerRecord, status: number) => {
  const res = await consumerStatusApi(record.id, status);
  if (res.code === 200) {
    message.success('操作成功！');
    listRef.value?.loadData();
  } else {
    message.error(res.msg || '操作失败');
  }
};

const handleDelete = async (id: string) => {
  const res = await deleteConsumerApi(id);
  if (res.code === 200) {
    message.success('删除成功！');
    listRef.value?.loadData();
  } else {
    message.error(res.msg || '删除失败');
  }
};

// ---------- 授权 ----------
const grantOpen = ref(false);
const grantApp = ref<ApiConsumerRecord | null>(null);
const grantList = ref<ApiGrantRecord[]>([]);
const grantApiCode = ref<string>('');
const grantExpire = ref<string>('');
const grantSaving = ref(false);
const publishedOptions = ref<{ label: string; value: string }[]>([]);

const grantColumns = [
  { title: '接口编码', dataIndex: 'apiCode', width: 180 },
  { title: '过期时间', key: 'expire', width: 180 },
  { title: '授权时间', dataIndex: 'createTime', width: 170 },
  { title: '操作', key: 'operation', width: 80 },
];

const openGrantModal = async (record: ApiConsumerRecord) => {
  grantApp.value = record;
  grantApiCode.value = '';
  grantExpire.value = '';
  grantOpen.value = true;
  await Promise.all([loadGrants(record.appKey), loadPublished()]);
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

const loadGrants = async (appKey: string) => {
  const res = await getGrantListApi(appKey);
  grantList.value = res.code === 200 && res.data ? res.data.records ?? [] : [];
};

const handleGrantSave = async () => {
  if (!grantApp.value) return;
  if (!grantApiCode.value) {
    message.warning('请选择接口');
    return;
  }
  grantSaving.value = true;
  try {
    const res = await saveGrantApi(grantApp.value.appKey, grantApiCode.value, grantExpire.value ?? '');
    if (res.code === 200) {
      message.success('授权成功！');
      grantApiCode.value = '';
      grantExpire.value = '';
      await loadGrants(grantApp.value.appKey);
    } else {
      message.error(res.msg || '授权失败');
    }
  } finally {
    grantSaving.value = false;
  }
};

const handleGrantDelete = async (id: string) => {
  const res = await deleteGrantApi(id);
  if (res.code === 200) {
    message.success('删除成功！');
    if (grantApp.value) await loadGrants(grantApp.value.appKey);
  } else {
    message.error(res.msg || '删除失败');
  }
};
</script>

<style scoped>
.secret-tip {
  margin-bottom: 12px;
}

.grant-form {
  margin-bottom: 12px;
}
</style>
