<template>
  <div class="aihealth-page">
    <a-alert type="info" show-icon message="实时探测 AI 依赖组件的连通性，数据来自后端 /ai/health 探针。"
      description="核心组件（Ollama 对话/向量模型、向量库）全部可达才算整体健康；联网搜索为可选项，展示启用与可用状态。" />

    <div class="health-status-bar">
      <a-tag :color="status.allUp ? '#52c41a' : '#ff4d4f'" class="health-badge">
        {{ status.allUp ? '运行正常' : '存在异常' }}
      </a-tag>
      <span class="health-time">探测时间：{{ status.time || '—' }}</span>
      <a-button size="small" :loading="loading" @click="load">
        <template #icon><ReloadOutlined /></template>刷新
      </a-button>
      <a-switch v-model:checked="autoRefresh" size="small" />
      <span class="health-time">自动刷新</span>
    </div>

    <a-row :gutter="12" class="health-grid">
      <a-col :xs="24" :sm="12" :md="8">
        <a-card size="small" title="Ollama 对话模型">
          <div class="health-item">
            <span class="health-label">连通性</span>
            <a-tag :color="upColor(status.ollamaChat)">{{ stateText(status.ollamaChat) }}</a-tag>
          </div>
        </a-card>
      </a-col>
      <a-col :xs="24" :sm="12" :md="8">
        <a-card size="small" title="Ollama 向量模型">
          <div class="health-item">
            <span class="health-label">连通性</span>
            <a-tag :color="upColor(status.ollamaEmbed)">{{ stateText(status.ollamaEmbed) }}</a-tag>
          </div>
        </a-card>
      </a-col>
      <a-col :xs="24" :sm="12" :md="8">
        <a-card size="small" title="向量库（pgvector）">
          <div class="health-item">
            <span class="health-label">连通性</span>
            <a-tag :color="upColor(status.vector)">{{ stateText(status.vector) }}</a-tag>
          </div>
        </a-card>
      </a-col>
      <a-col :xs="24" :sm="12" :md="8">
        <a-card size="small" title="联网搜索（SearXNG）">
          <div class="health-item">
            <span class="health-label">配置启用</span>
            <a-tag :color="boolColor(status.webSearch?.enabled)">{{ boolText(status.webSearch?.enabled) }}</a-tag>
          </div>
          <div class="health-item">
            <span class="health-label">实际可用</span>
            <a-tag :color="boolColor(status.webSearch?.available)">{{ boolText(status.webSearch?.available) }}</a-tag>
          </div>
          <div class="health-item">
            <span class="health-label">当前引擎</span>
            <span class="health-value">{{ status.webSearch?.engine || '—' }}</span>
          </div>
        </a-card>
      </a-col>
    </a-row>
  </div>
</template>

<script setup lang="ts">
import { onMounted, onUnmounted, ref, watch } from 'vue';
import { ReloadOutlined } from '@ant-design/icons-vue';

import { healthApi, type AiHealthStatus } from '../assistant/assistant.api';

const loading = ref(false);
const autoRefresh = ref(false);
const status = ref<AiHealthStatus>({
  ollamaChat: 'down',
  ollamaEmbed: 'down',
  vector: 'down',
  allUp: false,
  time: '',
});

let timer: number | null = null;

const load = async () => {
  loading.value = true;
  try {
    const res = await healthApi();
    if (res.code === 200 && res.data) {
      status.value = res.data;
    }
  } finally {
    loading.value = false;
  }
};

const startTimer = () => {
  stopTimer();
  if (autoRefresh.value) {
    timer = window.setInterval(load, 30000);
  }
};
const stopTimer = () => {
  if (timer !== null) {
    window.clearInterval(timer);
    timer = null;
  }
};

watch(autoRefresh, startTimer);
onMounted(() => {
  load();
  startTimer();
});
onUnmounted(stopTimer);

const upColor = (v?: string) => (v === 'up' ? '#52c41a' : '#ff4d4f');
const stateText = (v?: string) => (v === 'up' ? '可达' : '不可达');
const boolColor = (v?: boolean) => (v ? '#52c41a' : '#8c8c8c');
const boolText = (v?: boolean) => (v ? '是' : '否');
</script>

<style scoped>
.aihealth-page {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.health-status-bar {
  display: flex;
  align-items: center;
  gap: 10px;
}

.health-badge {
  font-size: 14px;
  padding: 2px 12px;
  margin: 0;
}

.health-time {
  color: #8c8c8c;
  font-size: 12px;
}

.health-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 6px 0;
  border-bottom: 1px solid rgba(140, 140, 140, 0.15);
}
.health-item:last-child {
  border-bottom: none;
}

.health-label {
  color: #8c8c8c;
  font-size: 13px;
}

.health-value {
  font-size: 13px;
}
</style>
