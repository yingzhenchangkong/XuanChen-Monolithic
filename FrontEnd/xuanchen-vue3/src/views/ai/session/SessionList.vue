<template>
  <XCListPage :url="url" :columns="columnsIndex" :query-form-items="queryFormItems" :query-params="queryParams"
    :buttons="{ add: false }" delete-confirm-text="删除后该会话的全部问答消息一并清除，且不可恢复，确定删除吗？">
    <template #operation="{ record, handleDelete, loadData }">
      <a @click="openMessages(record)">
        <EyeOutlined /> 查看消息
      </a>
      <a-divider type="vertical"></a-divider>
      <a-popconfirm title="删除后该会话的全部问答消息一并清除，不可恢复，确定吗？" placement="left"
        @confirm="doDelete(record.id, loadData)">
        <a><DeleteOutlined /> 删除</a>
      </a-popconfirm>
    </template>
  </XCListPage>

  <!-- 消息回看抽屉 -->
  <a-drawer v-model:open="drawerOpen" :title="`会话消息 - ${currentTitle || '未命名'}`" placement="right" :width="720"
    :body-style="{ padding: '12px 16px' }">
    <div class="msg-toolbar">
      <a-tag v-if="messages.length" color="#8c8c8c">共 {{ messages.length }} 条消息</a-tag>
      <a-button size="small" :loading="msgLoading" @click="loadMessages(currentId)">
        <template #icon><ReloadOutlined /></template>刷新
      </a-button>
    </div>
    <a-spin :spinning="msgLoading">
      <div v-if="!msgLoading && messages.length === 0" class="msg-empty">该会话暂无消息</div>
      <div v-for="m in messages" :key="m.id" class="msg-row" :class="m.role === 'user' ? 'msg-user' : 'msg-assistant'">
        <div class="msg-head">
          <a-tag :color="m.role === 'user' ? 'blue' : 'green'">{{ m.role === 'user' ? '用户' : '助手' }}</a-tag>
          <span class="msg-time">{{ m.createTime || '' }}</span>
          <span v-if="m.role === 'assistant' && m.totalMs" class="msg-meta">耗时 {{ m.totalMs }}ms</span>
          <span v-if="m.role === 'assistant' && (m.inputTokens || m.outputTokens)" class="msg-meta">
            Token {{ m.inputTokens || 0 }}/{{ m.outputTokens || 0 }}
          </span>
        </div>
        <div class="msg-content">{{ m.content }}</div>
      </div>
    </a-spin>
  </a-drawer>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue';
import { message } from 'ant-design-vue';
import { EyeOutlined, DeleteOutlined, ReloadOutlined } from '@ant-design/icons-vue';

import XCListPage from '@/components/xuanchen/XCListPage.vue';
import { AiSessionApiUrl, deleteSessionApi, listSessionMessagesApi, type AiSessionMessage, type AiSessionRecord } from './session.api';
import { queryParams, queryFormItems, columnsIndex } from './session.data';

const url = reactive({
  list: AiSessionApiUrl.INDEX_LIST,
  delete: AiSessionApiUrl.OPERATION_DELETE,
});

const drawerOpen = ref(false);
const msgLoading = ref(false);
const messages = ref<AiSessionMessage[]>([]);
const currentId = ref('');
const currentTitle = ref('');

const openMessages = (record: AiSessionRecord) => {
  currentId.value = record.id;
  currentTitle.value = record.title || '';
  messages.value = [];
  drawerOpen.value = true;
  loadMessages(record.id);
};

const loadMessages = async (id: string) => {
  if (!id) return;
  msgLoading.value = true;
  try {
    const res = await listSessionMessagesApi(id);
    if (res.code === 200) {
      messages.value = res.data || [];
    }
  } finally {
    msgLoading.value = false;
  }
};

const doDelete = async (id: string, reload?: () => void) => {
  try {
    const res = await deleteSessionApi(id);
    if (res.code === 200) {
      message.success(res.msg || '删除成功');
      reload?.();
    } else {
      message.error(res.msg || '删除失败');
    }
  } catch {
    message.error('删除失败');
  }
};
</script>

<style scoped>
.msg-toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}

.msg-empty {
  padding: 40px 0;
  text-align: center;
  color: #8c8c8c;
}

.msg-row {
  padding: 10px 12px;
  margin-bottom: 10px;
  border-radius: 6px;
  border: 1px solid rgba(140, 140, 140, 0.2);
}
.msg-user {
  background: rgba(22, 119, 255, 0.06);
}
.msg-assistant {
  background: rgba(82, 196, 26, 0.06);
}

.msg-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.msg-time,
.msg-meta {
  color: #8c8c8c;
  font-size: 12px;
}

.msg-content {
  white-space: pre-wrap;
  word-break: break-word;
  font-size: 13px;
  line-height: 1.6;
}
</style>
