<template>
  <div class="aiusage-page">
    <!-- 时间范围切换 -->
    <div class="range-bar">
      <span class="range-label">统计范围</span>
      <a-radio-group v-model:value="days" button-style="solid" size="small" @change="loadAll">
        <a-radio-button :value="7">近 7 天</a-radio-button>
        <a-radio-button :value="30">近 30 天</a-radio-button>
        <a-radio-button :value="90">近 90 天</a-radio-button>
      </a-radio-group>
    </div>

    <!-- 对话用量统计卡（ai_quota 聚合） -->
    <a-card size="small" class="stats-card" title="对话用量">
      <a-row :gutter="16">
        <a-col :span="6">
          <a-statistic title="今日用量" :value="quota.today?.used ?? 0" suffix="次" />
        </a-col>
        <a-col :span="6">
          <a-statistic title="今日活跃用户" :value="quota.today?.users ?? 0" suffix="人" />
        </a-col>
        <a-col :span="6">
          <a-statistic :title="`近${quota.days ?? days}日用量`" :value="quota.range?.used ?? 0" suffix="次" />
        </a-col>
        <a-col :span="6">
          <a-statistic :title="`近${quota.days ?? days}日活跃用户`" :value="quota.range?.users ?? 0" suffix="人" />
        </a-col>
      </a-row>
    </a-card>

    <!-- 反馈质量统计卡（ai_message.feedback 聚合，只统计 assistant 回答） -->
    <a-card size="small" class="stats-card" title="反馈质量">
      <a-row :gutter="16">
        <a-col :span="6">
          <a-statistic :title="`近${feedback.days ?? days}日回答数`" :value="feedback.total ?? 0" suffix="条" />
        </a-col>
        <a-col :span="6">
          <a-statistic title="点赞" :value="feedback.likes ?? 0" suffix="条"
            :value-style="{ color: '#52c41a' }" />
        </a-col>
        <a-col :span="6">
          <a-statistic title="点踩" :value="feedback.dislikes ?? 0" suffix="条"
            :value-style="{ color: '#cf1322' }" />
        </a-col>
        <a-col :span="6">
          <a-statistic title="赞踩率" :value="likeRatePercent" suffix="%" precision="1"
            :value-style="{ color: likeRateColor }" />
        </a-col>
      </a-row>
      <div class="feedback-note">
        <a-tag color="#8c8c8c">赞踩率 = 赞 /（赞 + 踩），未评价的回答不计入</a-tag>
      </div>
    </a-card>

    <!-- Token 与耗时（ai_message 新增指标列，只统计 assistant 回答） -->
    <a-card size="small" class="stats-card" title="Token 与耗时">
      <a-row :gutter="16">
        <a-col :span="4">
          <a-statistic :title="`近${metric.days ?? days}日总Token`" :value="metric.totalTokens ?? 0" />
        </a-col>
        <a-col :span="4">
          <a-statistic title="输入 Token" :value="metric.inputTokens ?? 0" />
        </a-col>
        <a-col :span="4">
          <a-statistic title="输出 Token" :value="metric.outputTokens ?? 0" />
        </a-col>
        <a-col :span="4">
          <a-statistic title="回答数" :value="metric.calls ?? 0" suffix="条" />
        </a-col>
        <a-col :span="4">
          <a-statistic title="平均首Token" :value="Math.round(metric.avgFirstTokenMs ?? 0)" suffix="ms" />
        </a-col>
        <a-col :span="4">
          <a-statistic title="平均总耗时" :value="Math.round(metric.avgTotalMs ?? 0)" suffix="ms" />
        </a-col>
      </a-row>
      <div class="feedback-note">
        <a-tag color="#8c8c8c">计时从模型流式调用发出起算，不含检索阶段；历史回答无指标值时按 0 计</a-tag>
      </div>
    </a-card>

    <!-- 趋势与 TOP -->
    <a-row :gutter="12">
      <a-col :span="12">
        <a-card size="small" class="stats-card" title="对话按日趋势">
          <a-table :data-source="quota.trend ?? []" :columns="chatTrendColumns" row-key="date" size="small"
            :pagination="false" :scroll="{ y: 220 }" />
        </a-card>
      </a-col>
      <a-col :span="12">
        <a-card size="small" class="stats-card" title="用户用量 TOP">
          <a-table :data-source="quota.userTop ?? []" :columns="chatUserColumns" row-key="username" size="small"
            :pagination="false" :scroll="{ y: 220 }" />
        </a-card>
      </a-col>
    </a-row>

    <a-row :gutter="12">
      <a-col :span="12">
        <a-card size="small" class="stats-card" title="反馈按天趋势">
          <a-table :data-source="feedback.trend ?? []" :columns="feedbackTrendColumns" row-key="date" size="small"
            :pagination="false" :scroll="{ y: 220 }" />
        </a-card>
      </a-col>
      <a-col :span="12">
        <a-card size="small" class="stats-card" title="用户反馈 TOP">
          <a-table :data-source="feedback.userTop ?? []" :columns="feedbackUserColumns" row-key="username"
            size="small" :pagination="false" :scroll="{ y: 220 }" />
        </a-card>
      </a-col>
    </a-row>

    <a-row :gutter="12">
      <a-col :span="12">
        <a-card size="small" class="stats-card" title="Token 按日趋势">
          <a-table :data-source="metric.trend ?? []" :columns="metricTrendColumns" row-key="date" size="small"
            :pagination="false" :scroll="{ y: 220 }" />
        </a-card>
      </a-col>
      <a-col :span="12">
        <a-card size="small" class="stats-card" title="模型 Token TOP">
          <a-table :data-source="metric.modelTop ?? []" :columns="metricModelColumns" row-key="modelId" size="small"
            :pagination="false" :scroll="{ y: 220 }" />
        </a-card>
      </a-col>
    </a-row>

    <a-row :gutter="12">
      <a-col :span="12">
        <a-card size="small" class="stats-card" title="用户 Token TOP">
          <a-table :data-source="metric.userTop ?? []" :columns="metricUserColumns" row-key="username" size="small"
            :pagination="false" :scroll="{ y: 220 }" />
        </a-card>
      </a-col>
      <a-col :span="12">
        <a-card size="small" class="stats-card" title="AI 操作分布（审计）">
          <a-table :data-source="audit.actionStats ?? []" :columns="auditActionColumns" row-key="action"
            size="small" :pagination="false" :scroll="{ y: 220 }" />
        </a-card>
      </a-col>
    </a-row>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';

import {
  chatTrendColumns, chatUserColumns, feedbackTrendColumns, feedbackUserColumns,
  auditActionColumns, metricTrendColumns, metricModelColumns, metricUserColumns,
} from './aiusage.data';
import {
  getAuditStatsApi, getFeedbackStatsApi, getQuotaStatsApi, getMetricStatsApi,
  type AiAuditStats, type AiFeedbackStats, type AiMetricStats, type AiQuotaStats,
} from './aiusage.api';

/** 统计范围（天），与三个 stats 接口的 days 参数一致 */
const days = ref(7);

const quota = ref<AiQuotaStats>({} as AiQuotaStats);
const audit = ref<AiAuditStats>({} as AiAuditStats);
const feedback = ref<AiFeedbackStats>({} as AiFeedbackStats);
const metric = ref<AiMetricStats>({} as AiMetricStats);

const likeRatePercent = computed(() => (feedback.value.likeRate ?? 0) * 100);
const likeRateColor = computed(() => {
  const rate = feedback.value.likeRate;
  if (rate == null) return '#8c8c8c';
  if (rate >= 0.8) return '#52c41a';
  if (rate >= 0.6) return '#fa8c16';
  return '#cf1322';
});

const loadAll = async () => {
  const d = days.value;
  // 四个接口互不阻塞，任一失败不影响其余卡片
  getQuotaStatsApi(d).then((res) => {
    if (res.code === 200 && res.data) quota.value = res.data;
  }).catch(() => { /* 忽略 */ });
  getAuditStatsApi(d).then((res) => {
    if (res.code === 200 && res.data) audit.value = res.data;
  }).catch(() => { /* 忽略 */ });
  getFeedbackStatsApi(d).then((res) => {
    if (res.code === 200 && res.data) feedback.value = res.data;
  }).catch(() => { /* 忽略 */ });
  getMetricStatsApi(d).then((res) => {
    if (res.code === 200 && res.data) metric.value = res.data;
  }).catch(() => { /* 忽略 */ });
};

onMounted(loadAll);
</script>

<style lang="scss" scoped>
.aiusage-page {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.range-bar {
  display: flex;
  align-items: center;
  gap: 8px;
}

.range-label {
  color: #8c8c8c;
}

.stats-card {
  :deep(.ant-statistic-content) {
    font-size: 20px;
  }
}

.feedback-note {
  margin-top: 12px;
}
</style>
