<template>
  <div class="ai-audit-page">
    <a-tabs v-model:active-key="activeTab" size="small">
      <a-tab-pane key="operation" tab="AI 日志">
        <div class="tab-content">
          <AiAuditTable />
        </div>
      </a-tab-pane>
      <a-tab-pane key="websearch" tab="联网审计">
        <div class="tab-content">
          <WebSearchAuditList />
        </div>
      </a-tab-pane>
    </a-tabs>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import AiAuditTable from './AiAuditTable.vue';
import WebSearchAuditList from '@/views/ai/websearch/WebSearchAuditList.vue';

const activeTab = ref('operation');
</script>

<style lang="scss" scoped>
.ai-audit-page {
  display: flex;
  flex-direction: column;
}

/* Tab 内各块之间留出垂直间距 */
.tab-content {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding-top: 12px;
}
</style>
