<template>
  <aside class="gantt-inspector">
    <div class="inspector-head">
      <span><SettingOutlined /> 属性</span>
      <button type="button" class="inspector-close" title="收起属性面板" @click="emit('toggle-panel')">
        <RightOutlined />
      </button>
    </div>

    <div class="inspector-body">
      <template v-if="selectedTask">
        <div class="section-title">任务属性</div>
        <div class="kv"><span>任务名称</span><b>{{ selectedTask.taskName }}</b></div>
        <div class="kv"><span>类型</span><b>{{ taskTypeLabel(selectedTask.taskType) }}</b></div>
        <div class="kv"><span>状态</span><b>{{ selectedTask.status === 2 ? '已完成' : '进行中' }}</b></div>
        <div class="kv"><span>开始日期</span><b>{{ selectedTask.startDate }}</b></div>
        <div class="kv"><span>结束日期</span><b>{{ selectedTask.endDate }}</b></div>
        <div class="kv"><span>工期</span><b>{{ selectedTask.duration }} 天</b></div>
        <div class="kv"><span>负责人</span><b>{{ selectedTask.assigneeName || selectedTask.assigneeUserName || '-' }}</b></div>
        <div class="kv"><span>优先级</span><b>{{ priorityLabel(selectedTask.priority) }}</b></div>
        <div class="kv"><span>上级任务</span><b>{{ parentName || '根任务' }}</b></div>

        <div class="section-title">进度（拖动即时保存）</div>
        <a-slider v-model:value="draftProgress" :min="0" :max="100" :marks="{ 0: '0', 50: '50', 100: '100' }"
          @after-change="onProgressChange" />
        <a-progress :percent="draftProgress" size="small" />

        <div class="section-title">依赖关系（{{ predecessorLinks.length + successorLinks.length }}）</div>
        <div v-if="!predecessorLinks.length && !successorLinks.length" class="empty-hint">暂无依赖，可在甘特视图中拖动任务条圆点建立。</div>
        <div v-for="link in predecessorLinks" :key="`p-${link.id}`" class="link-row">
          <a-tag color="blue">前置</a-tag>
          <span class="link-text" :title="taskNameOf(link.sourceTaskId)">
            {{ linkTypeLabel(link.linkType) }} · {{ taskNameOf(link.sourceTaskId) }}
            <template v-if="link.lag"> · 延迟 {{ link.lag }} 天</template>
          </span>
          <button type="button" class="link-locate" title="定位到该任务" @click="emit('locate', link.sourceTaskId)">↗</button>
        </div>
        <div v-for="link in successorLinks" :key="`s-${link.id}`" class="link-row">
          <a-tag color="green">后继</a-tag>
          <span class="link-text" :title="taskNameOf(link.targetTaskId)">
            {{ linkTypeLabel(link.linkType) }} · {{ taskNameOf(link.targetTaskId) }}
          </span>
          <button type="button" class="link-locate" title="定位到该任务" @click="emit('locate', link.targetTaskId)">↗</button>
        </div>

        <div class="inspector-actions">
          <a-button type="primary" size="small" block @click="emit('edit', selectedTask)">
            <template #icon><EditOutlined /></template>编辑任务
          </a-button>
          <a-button danger size="small" block @click="emit('delete', selectedTask)">
            <template #icon><DeleteOutlined /></template>删除任务
          </a-button>
        </div>
      </template>

      <template v-else>
        <div class="section-title">项目信息</div>
        <div class="kv"><span>项目名称</span><b>{{ project?.projectName || '-' }}</b></div>
        <div class="kv"><span>项目编号</span><b>{{ project?.projectCode || '-' }}</b></div>
        <div class="kv"><span>负责人</span><b>{{ project?.ownerUserName || '-' }}</b></div>
        <div class="kv"><span>计划周期</span><b>{{ project?.startDate || '-' }} ~ {{ project?.endDate || '-' }}</b></div>
        <div class="kv"><span>状态</span><b>{{ projectStatusLabel(project?.status) }}</b></div>

        <div class="section-title">计划统计</div>
        <div class="stat-grid">
          <div class="stat-cell"><b>{{ tasks.length }}</b><span>任务</span></div>
          <div class="stat-cell"><b>{{ milestoneCount }}</b><span>里程碑</span></div>
          <div class="stat-cell"><b>{{ links.length }}</b><span>依赖</span></div>
          <div class="stat-cell"><b>{{ avgProgress }}%</b><span>平均进度</span></div>
        </div>

        <div class="inspector-placeholder">
          <BarChartOutlined />
          <p>在甘特视图或任务列表中点选任务，这里会显示任务详情与依赖关系。</p>
        </div>
      </template>
    </div>
  </aside>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue';
import {
  BarChartOutlined, DeleteOutlined, EditOutlined, RightOutlined, SettingOutlined,
} from '@ant-design/icons-vue';
import {
  linkTypeLabel, priorityLabel, projectStatusLabel, taskTypeLabel,
} from '../plan.data';
import type { GanttLinkData, GanttProject, GanttTaskData } from '../plan.types';

const props = defineProps<{
  project: GanttProject | null;
  tasks: GanttTaskData[];
  links: GanttLinkData[];
  selectedTask: GanttTaskData | null;
}>();

const emit = defineEmits<{
  (e: 'toggle-panel'): void;
  (e: 'edit', task: GanttTaskData): void;
  (e: 'delete', task: GanttTaskData): void;
  (e: 'locate', id: string): void;
  (e: 'progress-change', id: string, value: number): void;
}>();

const draftProgress = ref(0);
watch(() => [props.selectedTask?.id, props.selectedTask?.progress], () => {
  draftProgress.value = Number(props.selectedTask?.progress ?? 0);
}, { immediate: true });

const onProgressChange = (value: number) => {
  if (props.selectedTask) emit('progress-change', props.selectedTask.id, Number(value));
};

const parentName = computed(() => {
  const id = props.selectedTask?.parentId;
  return id ? (props.tasks.find((t) => t.id === id)?.taskName ?? String(id)) : '';
});
const predecessorLinks = computed(() =>
  props.links.filter((l) => l.targetTaskId === props.selectedTask?.id));
const successorLinks = computed(() =>
  props.links.filter((l) => l.sourceTaskId === props.selectedTask?.id));
const milestoneCount = computed(() => props.tasks.filter((t) => t.taskType === 2).length);
const avgProgress = computed(() => props.tasks.length
  ? Math.round(props.tasks.reduce((sum, t) => sum + Number(t.progress || 0), 0) / props.tasks.length)
  : 0);

const taskNameOf = (id: string) => props.tasks.find((t) => t.id === id)?.taskName ?? id;
</script>

<style scoped>
.gantt-inspector {
  width: 288px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background: var(--ant-color-bg-container, #fff);
  border-left: 1px solid var(--ant-color-border-secondary, #e5e6eb);
  z-index: 2;
}

.inspector-head {
  height: 40px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 12px;
  font-size: 13px;
  font-weight: 600;
  color: var(--ant-color-text, #1d2129);
  border-bottom: 1px solid var(--ant-color-border-secondary, #f0f0f0);
}

.inspector-close {
  border: none;
  background: transparent;
  cursor: pointer;
  color: var(--ant-color-text-secondary, #86909c);
  font-size: 12px;
  padding: 4px;
}
.inspector-close:hover { color: var(--xc-primary); }

.inspector-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 10px 12px 16px;
}

.section-title {
  font-size: 12px;
  font-weight: 600;
  color: var(--ant-color-text-secondary, #4e5969);
  margin: 14px 0 8px;
  padding-bottom: 5px;
  border-bottom: 1px solid var(--ant-color-border-secondary, #f2f3f5);
}
.section-title:first-child { margin-top: 0; }

.kv {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
  font-size: 12px;
  line-height: 1.8;
}
.kv > span { color: var(--ant-color-text-tertiary, #86909c); flex-shrink: 0; }
.kv > b {
  font-weight: 500;
  color: var(--ant-color-text, #1d2129);
  text-align: right;
  word-break: break-all;
}

.link-row {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  margin-bottom: 6px;
}
.link-text {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--ant-color-text-secondary, #4e5969);
}
.link-locate {
  border: none;
  background: transparent;
  color: var(--xc-primary);
  cursor: pointer;
  font-size: 13px;
  padding: 0 2px;
}
.empty-hint {
  font-size: 11px;
  color: var(--ant-color-text-tertiary, #a6b0bf);
  line-height: 1.6;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px;
}
.stat-cell {
  background: var(--ant-color-bg-layout, #f7f8fa);
  border-radius: 4px;
  padding: 8px 10px;
  display: flex;
  flex-direction: column;
}
.stat-cell b { font-size: 16px; color: var(--xc-primary); }
.stat-cell span { font-size: 11px; color: var(--ant-color-text-tertiary, #86909c); }

.inspector-actions {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 18px;
}

.inspector-placeholder {
  margin-top: 24px;
  text-align: center;
  color: var(--ant-color-text-tertiary, #a6b0bf);
  font-size: 12px;
}
.inspector-placeholder > :first-child { font-size: 26px; color: var(--ant-color-text-quaternary, #c9cdd4); }
.inspector-placeholder p { margin: 8px 0 0; line-height: 1.6; }
</style>
