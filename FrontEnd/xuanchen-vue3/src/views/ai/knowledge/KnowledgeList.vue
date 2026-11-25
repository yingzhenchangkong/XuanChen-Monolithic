<template>
  <XCListPage :url="url" :columns="columnsIndex" :query-form-items="queryFormItems" :query-params="queryParams"
    :buttons="{ add: true, recycleBin: true, deleteBatch: true }" :status-api="changeStatusApi"
    @recycle-bin="handleRecycleBin">
    <!-- 状态列：点击切换启停（组件内置 useStatusToggle，乐观更新 + 失败回滚） -->
    <template #bodyCell="{ column, record, index, dataSource, handleStatusChange }">
      <template v-if="column.dataIndex === 'status'">
        <a-tag :color="record.status === 1 ? 'green' : 'volcano'" :style="{ cursor: 'pointer' }"
          @click="handleStatusChange(record, index)">
          {{ dataSource[index].status === 1 ? '启用' : '停用' }}
        </a-tag>
      </template>
      <template v-else-if="column.dataIndex === 'visibility'">
        <a-tag :color="(record.visibility ?? 1) === 1 ? 'blue' : 'purple'">
          {{ (record.visibility ?? 1) === 1 ? '公开' : '私有' }}
        </a-tag>
      </template>
    </template>

    <!-- 操作列：文档管理平铺 + 共享/快照/编辑/删除收进「更多」菜单（与文档弹窗操作列同款） -->
    <template #operation="{ record, handleEdit, handleDelete }">
      <a @click="openDocs(record)">
        <FolderOpenOutlined /> 文档
      </a>
      <a-divider type="vertical"></a-divider>
      <a-dropdown>
        <a @click.prevent>
          更多 <DownOutlined class="more-caret" />
        </a>
        <template #overlay>
          <a-menu>
            <a-menu-item key="collab" @click="openCollabModal(record)">
              <TeamOutlined /> 共享
            </a-menu-item>
            <a-menu-item key="snapshot" @click="openSnapshotModal(record)">
              <CameraOutlined /> 快照
            </a-menu-item>
            <a-menu-item key="edit" @click="handleEdit(record)">
              <EditOutlined /> 编辑
            </a-menu-item>
            <a-menu-item key="delete" danger @click="confirmDelete(record, handleDelete)">
              <DeleteOutlined /> 删除
            </a-menu-item>
          </a-menu>
        </template>
      </a-dropdown>
    </template>

    <!-- 弹窗区域 -->
    <template #modals="{ operationTitle, setOperationRef, loadData }">
      <Operation :operation-title="operationTitle" :ref="setOperationRef" @childOK="loadData" />
      <RecycleBin ref="refRecycleBin" :url="recycleUrl" :columns="columnsRecBin" :query-form-items="queryFormItems"
        :query-params="queryParams" @childOK="loadData" />
    </template>
  </XCListPage>

  <!-- 文档管理抽屉 -->
  <DocList v-model:open="docsOpen" :kb="activeKb" />

  <!-- 快照管理弹窗 -->
  <SnapshotModal ref="refSnapshot" />

  <!-- 共享（协作者管理）弹窗 -->
  <a-modal v-model:open="collabOpen" title="知识库共享" :footer="null" :width="520">
    <div class="collab-add">
      <a-input v-model:value="collabUser" placeholder="协作者登录名" style="width: 200px" @press-enter="handleAddCollab" />
      <a-select v-model:value="collabPerm" style="width: 110px">
        <a-select-option :value="1">可编辑</a-select-option>
        <a-select-option :value="2">只读</a-select-option>
      </a-select>
      <a-button type="primary" :loading="adding" @click="handleAddCollab">添加</a-button>
    </div>
    <a-alert v-if="activeKb && (activeKb.visibility ?? 1) === 1" type="info" show-icon style="margin-bottom: 12px"
      message="当前为公开知识库：全员可见可用；协作者权限仅用于区分文档/配置的编辑权。" />
    <a-alert v-else type="warning" show-icon style="margin-bottom: 12px"
      message="当前为私有知识库：仅属主与下方协作者可见可用。" />
    <a-empty v-if="collaborators.length === 0" description="暂无协作者" />
    <a-list v-else :data-source="collaborators" size="small">
      <template #renderItem="{ item }">
        <a-list-item>
          <a-list-item-meta>
            <template #title>{{ item.username }}</template>
            <template #description>{{ item.permission === 1 ? '可编辑' : '只读' }}</template>
          </a-list-item-meta>
          <template #actions>
            <a-popconfirm title="移除后对方将无法访问（私有库）或失去编辑权，确定移除吗？" @confirm="() => handleRemoveCollab(item)">
              <a style="color: #ff4d4f"><DeleteOutlined /> 移除</a>
            </a-popconfirm>
          </template>
        </a-list-item>
      </template>
    </a-list>
  </a-modal>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue';
import { message, Modal } from 'ant-design-vue';
import { CameraOutlined, DeleteOutlined, DownOutlined, EditOutlined, FolderOpenOutlined, TeamOutlined } from '@ant-design/icons-vue';

import XCListPage from '@/components/xuanchen/XCListPage.vue';
import RecycleBin from '@/components/xuanchen/XCRecycleBin.vue';
import Operation from './modal/Operation.vue';
import DocList from './DocList.vue';
import SnapshotModal from './modal/SnapshotModal.vue';

import {
  AiKbUrl, changeStatusApi, listCollaboratorsApi, addCollaboratorApi, removeCollaboratorApi,
} from './knowledge.api';
import { queryParams, queryFormItems, columnsIndex, columnsRecBin } from './knowledge.data';
import type { AiKbCollaboratorRecord, AiKbRecord } from './knowledge.types';

/** 列表接口 */
const url = reactive({
  list: AiKbUrl.INDEX_LIST,
  delete: AiKbUrl.OPERATION_DELETE,
  deleteBatch: AiKbUrl.OPERATION_DELETE_BATCH,
});

/** 回收站接口 */
const recycleUrl = {
  list: AiKbUrl.RECBIN_LIST,
  delete: AiKbUrl.RECBIN_DELETE,
  deleteBatch: AiKbUrl.RECBIN_DELETE_BATCH,
  revert: AiKbUrl.RECBIN_REVERT,
  revertBatch: AiKbUrl.RECBIN_REVERT_BATCH,
};

const refRecycleBin = ref();
/** 回收站 */
const handleRecycleBin = () => {
  refRecycleBin.value.show();
};

/** 「更多」菜单内删除确认：dropdown 里 popconfirm 不可靠，统一 Modal.confirm */
const confirmDelete = (record: Record<string, any>, handleDelete: (id: string) => void) => {
  Modal.confirm({
    title: '删除知识库',
    content: '删除知识库会同时清理其下文档向量，确定删除吗？',
    okType: 'danger',
    onOk: () => handleDelete(record.id),
  });
};

/** 文档管理抽屉 */
const docsOpen = ref(false);
const activeKb = ref<AiKbRecord | null>(null);
const openDocs = (record: Record<string, any>) => {
  activeKb.value = record as AiKbRecord;
  docsOpen.value = true;
};

/** 快照管理弹窗 */
const refSnapshot = ref();
const openSnapshotModal = (record: Record<string, any>) => {
  refSnapshot.value?.show(record.id);
};

/** ---------- 共享（协作者管理） ---------- */
const collabOpen = ref(false);
const collabKbId = ref('');
const collabUser = ref('');
const collabPerm = ref(1);
const adding = ref(false);
const collaborators = ref<AiKbCollaboratorRecord[]>([]);

const openCollabModal = async (record: Record<string, any>) => {
  activeKb.value = record as AiKbRecord;
  collabKbId.value = record.id;
  collabUser.value = '';
  collabPerm.value = 1;
  collaborators.value = [];
  collabOpen.value = true;
  const res = await listCollaboratorsApi(record.id);
  if (res.code === 200 && res.data) {
    collaborators.value = res.data;
  } else {
    message.error(res.msg || '获取协作者失败');
  }
};

const handleAddCollab = async () => {
  if (!collabUser.value.trim()) {
    message.warning('请输入协作者登录名');
    return;
  }
  adding.value = true;
  try {
    const res = await addCollaboratorApi(collabKbId.value, collabUser.value.trim(), collabPerm.value);
    if (res.code === 200) {
      message.success('添加成功！');
      collabUser.value = '';
      const listRes = await listCollaboratorsApi(collabKbId.value);
      if (listRes.code === 200 && listRes.data) {
        collaborators.value = listRes.data;
      }
    } else {
      message.error(res.msg || '添加失败');
    }
  } finally {
    adding.value = false;
  }
};

const handleRemoveCollab = async (item: AiKbCollaboratorRecord) => {
  const res = await removeCollaboratorApi(collabKbId.value, item.username);
  if (res.code === 200) {
    message.success('移除成功！');
    collaborators.value = collaborators.value.filter((c) => c.id !== item.id);
  } else {
    message.error(res.msg || '移除失败');
  }
};
</script>

<style scoped>
.collab-add {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
}
.more-caret {
  font-size: 11px;
  margin-left: 2px;
  vertical-align: -1px;
}
</style>
