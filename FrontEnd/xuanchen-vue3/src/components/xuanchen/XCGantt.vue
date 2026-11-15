<template>
  <div ref="container" class="xc-gantt" :class="{ 'xc-gantt--dark': theme === 'dark' }"
    :style="{ height: `${height}px` }"></div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue';
import dayjs from 'dayjs';
import { gantt } from 'dhtmlx-gantt';
import 'dhtmlx-gantt/codebase/dhtmlxgantt.css';
import type { GanttLinkData, GanttTaskData, TaskMovePayload } from '@/views/plan/plan.types';

/**
 * 甘特图共享组件（封装 dhtmlx-gantt 10 Community Edition / MIT）
 *
 * 设计要点：
 * 1. gantt 是模块级单例，只在 onMounted 初始化，绝不提前创建（同 XCCadViewer 的 AcApDocManager 坑）；
 * 2. 不用 watch 监听数据做全量重建——拖拽后父组件回写数据会再次触发渲染，形成事件回环；
 *    改由父组件在数据加载/保存成功后显式调用 reload()，组件本身只负责渲染与派发事件；
 * 3. 卸载时 clearAll + detachEvent 全部事件，避免多页签切换后旧监听重复触发。
 */
const props = withDefaults(defineProps<{
  readonly?: boolean;
  height?: number;
  theme?: 'light' | 'dark';
}>(), { readonly: false, height: 520, theme: 'light' });

const emit = defineEmits<{
  (e: 'task-move', payload: TaskMovePayload): void;
  (e: 'task-dblclick', id: string): void;
  (e: 'task-select', id: string): void;
  (e: 'link-add', payload: { sourceTaskId: string; targetTaskId: string; linkType: number; lag: number }): void;
  (e: 'link-delete', id: string): void;
}>();

/** 时间刻度预设：不依赖 ext.zoom（Community 不保证内置），直接改 scale 配置后 render */
type GanttScale = 'day' | 'week' | 'month';
const SCALE_PRESETS: Record<GanttScale, {
  scaleUnit: string;
  subscales: Array<{ unit: string; step: number; date: string }>;
}> = {
  day: { scaleUnit: 'month', subscales: [{ unit: 'day', step: 1, date: '%d' }] },
  week: { scaleUnit: 'month', subscales: [{ unit: 'week', step: 1, date: '第%W周' }] },
  month: { scaleUnit: 'year', subscales: [{ unit: 'month', step: 1, date: '%m月' }] },
};

const container = ref<HTMLElement | null>(null);
const eventIds: string[] = [];
let inited = false;
let currentScale: GanttScale = 'day';

function toGanttTask(t: GanttTaskData) {
  const isMilestone = t.taskType === 2;
  return {
    id: t.id,
    text: t.taskName,
    start_date: t.startDate,
    duration: isMilestone ? 1 : (t.duration || 1),
    progress: (t.progress || 0) / 100,
    parent: t.parentId || 0,
    type: isMilestone ? 'milestone' : (t.taskType === 3 ? 'project' : 'task'),
    open: true,
    assignee: t.assigneeName || t.assigneeUserName || '',
    taskType: t.taskType,
    priority: t.priority,
    sortNo: t.sortNo,
    status: t.status,
  };
}

function toGanttLink(l: GanttLinkData) {
  return {
    id: l.id,
    source: l.sourceTaskId,
    target: l.targetTaskId,
    type: String(l.linkType ?? 0),
    lag: l.lag ?? 0,
  };
}

function initGantt() {
  if (!container.value) return;
  const cfg = gantt.config as unknown as Record<string, unknown>;
  cfg.date_format = '%Y-%m-%d';
  cfg.duration_unit = 'day';
  cfg.work_time = false;
  cfg.scale_unit = SCALE_PRESETS[currentScale].scaleUnit;
  cfg.subscales = SCALE_PRESETS[currentScale].subscales;
  cfg.columns = [
    { name: 'text', label: '任务名称', tree: true, width: 240 },
    { name: 'start_date', label: '开始', align: 'center', width: 100 },
    { name: 'duration', label: '工期', align: 'center', width: 60 },
    { name: 'assignee', label: '负责人', align: 'center', width: 100 },
  ];
  cfg.readonly = props.readonly;
  cfg.drag_move = !props.readonly;
  cfg.drag_resize = !props.readonly;
  cfg.drag_progress = false;
  cfg.drag_links = !props.readonly;
  cfg.smart_rendering = true;

  try {
    (gantt as unknown as { i18n?: { setLocale?: (l: string) => void } })
      .i18n?.setLocale?.('cn');
  } catch {
    // v10 内置简体中文；异常时保留英文，不影响功能
  }

  eventIds.push(gantt.attachEvent('onAfterTaskDrag', (id: string | number) => {
    const task = gantt.getTask(id);
    const startDate = dayjs(task.start_date as unknown as string).format('YYYY-MM-DD');
    const duration = Number(task.duration || 1);
    const endDate = dayjs(startDate).add(duration - 1, 'day').format('YYYY-MM-DD');
    emit('task-move', { id: String(id), startDate, endDate, duration });
  }));

  eventIds.push(gantt.attachEvent('onTaskDblClick', (id: string) => {
    emit('task-dblclick', String(id));
    return false;
  }));

  eventIds.push(gantt.attachEvent('onTaskSelected', (id: string | number) => {
    emit('task-select', String(id ?? ''));
  }));

  eventIds.push(gantt.attachEvent('onTaskUnselected', () => {
    emit('task-select', '');
  }));

  eventIds.push(gantt.attachEvent('onAfterLinkAdd', (_id: string | number, link: {
    id?: string | number; source: string | number; target: string | number; type?: string | number; lag?: number;
  }) => {
    emit('link-add', {
      sourceTaskId: String(link.source),
      targetTaskId: String(link.target),
      linkType: Number(link.type ?? 0),
      lag: Number(link.lag ?? 0),
    });
  }));

  eventIds.push(gantt.attachEvent('onAfterLinkDelete', (id: string | number, link: {
    id?: string | number;
  }) => {
    emit('link-delete', String(link.id ?? id));
  }));

  gantt.init(container.value);
  inited = true;
}

/** 父组件显式调用：全量重绘（切换项目 / 保存后刷新） */
function reload(tasks: GanttTaskData[], links: GanttLinkData[]) {
  if (!inited) return;
  gantt.clearAll();
  gantt.parse({
    data: tasks.map(toGanttTask),
    links: links.map(toGanttLink),
  } as never);
}

function setReadonly(value: boolean) {
  const cfg = gantt.config as unknown as Record<string, unknown>;
  cfg.readonly = value;
  cfg.drag_move = !value;
  cfg.drag_resize = !value;
  cfg.drag_links = !value;
  if (inited) gantt.render();
}

function scrollToToday() {
  (gantt as unknown as { showDate?: (d: Date) => void }).showDate?.(new Date());
}

/** 父组件从隐藏态（任务列表 tab）切回、或容器尺寸变化时重绘 */
function refresh() {
  if (!inited) return;
  (gantt as unknown as { setSizes?: () => void }).setSizes?.();
  gantt.render();
}

function setScale(scale: GanttScale) {
  currentScale = SCALE_PRESETS[scale] ? scale : 'day';
  const preset = SCALE_PRESETS[currentScale];
  const cfg = gantt.config as unknown as Record<string, unknown>;
  cfg.scale_unit = preset.scaleUnit;
  cfg.subscales = preset.subscales;
  if (inited) gantt.render();
}

function setAllOpen(open: boolean) {
  if (!inited) return;
  gantt.batchUpdate(() => {
    gantt.eachTask((task) => {
      const id = (task as unknown as { id: string | number }).id;
      if (id != null && gantt.hasChild(id)) {
        if (open) gantt.open(id);
        else gantt.close(id);
      }
    });
  });
}

/** 搜索结果定位：选中并把该任务滚动进可视区 */
function focusTask(id: string) {
  if (!inited || !id) return;
  gantt.selectTask(id);
  (gantt as unknown as { showTask?: (id: string) => void }).showTask?.(id);
}

function getSelectedId(): string {
  if (!inited) return '';
  const id = gantt.getSelectedId();
  return id == null ? '' : String(id);
}

function unselectTask() {
  if (inited) gantt.unselectTask();
}

function showDateAt(date: string) {
  if (!inited || !date) return;
  gantt.showDate(new Date(`${date}T00:00:00`));
}

/** 属性面板改进度：局部更新单条，避免全量 reload 打断交互 */
function updateTaskProgress(id: string, progress: number) {
  if (!inited || !id) return;
  const task = gantt.getTask(id);
  if (!task) return;
  task.progress = Math.max(0, Math.min(100, progress)) / 100;
  gantt.updateTask(id);
}

defineExpose({
  reload, setReadonly, scrollToToday, refresh, setScale, setAllOpen,
  focusTask, getSelectedId, unselectTask, showDateAt, updateTaskProgress,
});

onMounted(initGantt);
onBeforeUnmount(() => {
  eventIds.forEach((id) => gantt.detachEvent(id));
  eventIds.length = 0;
  if (inited) gantt.clearAll();
  inited = false;
});
</script>

<style scoped>
.xc-gantt {
  width: 100%;
  background: var(--ant-color-bg-container, #fff);
}

.xc-gantt :deep(.gantt_container) {
  border-color: var(--ant-color-border-secondary, #f0f0f0);
  font-family: inherit;
}

.xc-gantt :deep(.gantt_grid_scale),
.xc-gantt :deep(.gantt_task_scale) {
  color: var(--ant-color-text-primary, rgba(0, 0, 0, .88));
  background: var(--ant-color-bg-layout, #f5f5f5);
}

.xc-gantt--dark {
  --dhx-gantt-base-colors-background: #1f1f1f;
  --dhx-gantt-base-colors-font: #e6e6e6;
  --dhx-gantt-base-colors-border: #3a3a3a;
  --dhx-gantt-grid-color: #1f1f1f;
  --dhx-gantt-task-color: #1f1f1f;
  background: #1f1f1f;
  color: #e6e6e6;
}
</style>
