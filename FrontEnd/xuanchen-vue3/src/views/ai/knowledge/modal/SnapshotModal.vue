<template>
  <a-modal v-model:open="visible" title="知识库快照" :footer="null" :width="760"
    @cancel="handleCancel">
    <a-alert type="info" show-icon style="margin-bottom: 12px"
      message="快照保存知识库配置与文档清单；回滚会恢复配置并按清单重新解析全部文档（重建向量），原文件不会丢失。" />

    <div class="snapshot-create">
      <a-input v-model:value="snapshotName" placeholder="快照名称（留空自动生成）" style="width: 220px" />
      <a-input v-model:value="remark" placeholder="备注（可选）" style="width: 220px" />
      <a-button type="primary" :loading="creating" @click="handleCreate">
        <PlusOutlined /> 创建快照
      </a-button>
    </div>

    <a-table :data-source="list" :columns="columns" row-key="id" size="small"
      :pagination="{ pageSize: 10, showSizeChanger: false }" :loading="loading">
      <template #bodyCell="{ column, record }">
        <template v-if="column.dataIndex === 'docCount'">
          {{ record.docCount ?? 0 }} 篇
        </template>
        <template v-else-if="column.dataIndex === 'config'">
          <span class="config-summary">{{ configSummary(record.configJson) }}</span>
        </template>
        <template v-else-if="column.dataIndex === 'action'">
          <a-popconfirm title="回滚会清空现有向量并按此快照重新解析全部文档，确定吗？" placement="left"
            @confirm="() => handleRollback(record)">
            <a><RollbackOutlined /> 回滚</a>
          </a-popconfirm>
          <a-divider type="vertical" />
          <a-popconfirm title="删除该快照？不影响知识库当前数据。" placement="left"
            @confirm="() => handleDelete(record)">
            <a style="color: #ff4d4f"><DeleteOutlined /> 删除</a>
          </a-popconfirm>
        </template>
      </template>
    </a-table>
  </a-modal>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { message } from 'ant-design-vue';
import { DeleteOutlined, PlusOutlined, RollbackOutlined } from '@ant-design/icons-vue';

import {
  createSnapshotApi, deleteSnapshotApi, listSnapshotsApi, rollbackSnapshotApi,
} from '../knowledge.api';
import type { AiKbSnapshotRecord } from '../knowledge.types';

const visible = ref(false);
const loading = ref(false);
const creating = ref(false);
const kbId = ref('');
const snapshotName = ref('');
const remark = ref('');
const list = ref<AiKbSnapshotRecord[]>([]);

const columns = [
  { title: '快照名称', dataIndex: 'snapshotName', ellipsis: true },
  { title: '配置', dataIndex: 'config', width: 240, ellipsis: true },
  { title: '文档', dataIndex: 'docCount', width: 80, align: 'center' as const },
  { title: '备注', dataIndex: 'remark', ellipsis: true },
  { title: '创建时间', dataIndex: 'createTime', width: 160 },
  { title: '操作', dataIndex: 'action', width: 120, align: 'center' as const },
];

const configSummary = (json: string): string => {
  try {
    const c = JSON.parse(json || '{}');
    return `分块 ${c.chunkSize ?? '-'}/${c.chunkOverlap ?? '-'} · ${c.embedModel ?? '-'}`;
  } catch {
    return '-';
  }
};

const load = async () => {
  if (!kbId.value) return;
  loading.value = true;
  try {
    const res = await listSnapshotsApi(kbId.value, 1, 100);
    if (res.code === 200 && res.data) {
      list.value = res.data.records ?? [];
    }
  } finally {
    loading.value = false;
  }
};

const show = (id: string) => {
  kbId.value = id;
  snapshotName.value = '';
  remark.value = '';
  visible.value = true;
  load();
};

const handleCancel = () => {
  visible.value = false;
};

const handleCreate = async () => {
  creating.value = true;
  try {
    const res = await createSnapshotApi({
      kbId: kbId.value,
      snapshotName: snapshotName.value.trim() || undefined,
      remark: remark.value.trim() || undefined,
    });
    if (res.code === 200) {
      message.success('快照创建成功');
      snapshotName.value = '';
      remark.value = '';
      load();
    } else {
      message.error(res.msg || '创建失败');
    }
  } finally {
    creating.value = false;
  }
};

const handleRollback = async (record: AiKbSnapshotRecord) => {
  const res = await rollbackSnapshotApi(record.id);
  if (res.code === 200) {
    message.success(res.msg || '已回滚，正在重新解析');
    load();
  } else {
    message.error(res.msg || '回滚失败');
  }
};

const handleDelete = async (record: AiKbSnapshotRecord) => {
  const res = await deleteSnapshotApi(record.id);
  if (res.code === 200) {
    message.success('删除成功');
    load();
  } else {
    message.error(res.msg || '删除失败');
  }
};

defineExpose({ show });
</script>

<style scoped>
.snapshot-create {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.config-summary {
  color: #595959;
  font-size: 12px;
}
</style>
