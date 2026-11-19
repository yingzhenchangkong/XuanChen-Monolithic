<template>
  <div class="gantt-editor" :class="{ 'is-full': isEditor }">
    <!-- 顶部第一层：文档信息 + 主操作（与流程图编辑器一致） -->
    <div class="toolbar">
      <div class="toolbar-top">
        <div class="toolbar-left">
          <a-button size="small" type="text" class="back-btn" @click="handleBack">
            <template #icon><ArrowLeftOutlined /></template>返回
          </a-button>
          <span class="top-divider"></span>
          <BarChartOutlined class="doc-icon" />
          <a-input v-model:value="docName" size="small" class="doc-name-input" :maxlength="100"
            placeholder="未命名甘特图" @change="onNameChange" />
          <span v-if="dirty" class="dirty-tip" title="名称修改尚未保存">● 未保存</span>
          <span v-else class="saved-tip" title="任务与依赖的改动均即时落库">已自动保存</span>
          <a-tag v-if="readonly" color="default">只读</a-tag>
        </div>
        <div class="toolbar-right">
          <a-dropdown>
            <a-button size="small">
              <template #icon><DownloadOutlined /></template>导出
            </a-button>
            <template #overlay>
              <a-menu @click="handleExport">
                <a-menu-item key="csv">CSV 任务清单</a-menu-item>
                <a-menu-item key="json">JSON 备份（含依赖）</a-menu-item>
              </a-menu>
            </template>
          </a-dropdown>
          <a-button size="small" type="primary" :loading="saving" @click="handleSave">
            <template #icon><SaveOutlined /></template>保存
          </a-button>
        </div>
      </div>

      <!-- 顶部第二层：按功能分组的命令条 -->
      <div class="toolbar-center">
        <div class="ribbon">
          <div class="ribbon-group">
            <div class="ribbon-buttons">
              <a-tooltip title="新增任务（Ctrl+N）">
                <a-button class="ribbon-btn" type="text" @click="openNewTask"><PlusOutlined /><span>新增</span></a-button>
              </a-tooltip>
              <a-tooltip title="编辑选中任务（F2 / 双击）">
                <a-button class="ribbon-btn" type="text" :disabled="!selectedTask" @click="editSelected">
                  <EditOutlined /><span>编辑</span>
                </a-button>
              </a-tooltip>
              <a-tooltip title="复制选中任务为新任务">
                <a-button class="ribbon-btn" type="text" :disabled="!selectedTask" @click="duplicateSelected">
                  <CopyOutlined /><span>副本</span>
                </a-button>
              </a-tooltip>
              <a-tooltip title="删除选中任务（Delete）">
                <a-button class="ribbon-btn danger" type="text" :disabled="!selectedTask" @click="removeSelected">
                  <DeleteOutlined /><span>删除</span>
                </a-button>
              </a-tooltip>
            </div>
            <div class="ribbon-label">任务</div>
          </div>

          <div class="ribbon-group">
            <div class="ribbon-buttons">
              <a-button class="ribbon-btn" :class="{ active: activeView === 'gantt' }" type="text"
                @click="activeView = 'gantt'"><BarChartOutlined /><span>甘特视图</span></a-button>
              <a-button class="ribbon-btn" :class="{ active: activeView === 'list' }" type="text"
                @click="activeView = 'list'"><AppstoreOutlined /><span>任务列表</span></a-button>
              <a-tooltip title="展开全部任务分组">
                <a-button class="ribbon-btn" type="text" @click="ganttRef?.setAllOpen(true)">
                  <ExpandOutlined /><span>展开</span>
                </a-button>
              </a-tooltip>
              <a-tooltip title="折叠全部任务分组">
                <a-button class="ribbon-btn" type="text" @click="ganttRef?.setAllOpen(false)">
                  <CompressOutlined /><span>折叠</span>
                </a-button>
              </a-tooltip>
            </div>
            <div class="ribbon-label">视图</div>
          </div>

          <div class="ribbon-group">
            <div class="ribbon-buttons">
              <a-tooltip title="搜索任务名称（Ctrl+F）">
                <a-button class="ribbon-btn" :class="{ active: searchVisible }" type="text"
                  @click="openSearch"><SearchOutlined /><span>搜索</span></a-button>
              </a-tooltip>
              <a-tooltip title="显示/隐藏属性面板">
                <a-button class="ribbon-btn" :class="{ active: panelVisible }" type="text"
                  @click="panelVisible = !panelVisible"><SettingOutlined /><span>属性</span></a-button>
              </a-tooltip>
              <a-tooltip title="快捷键说明（?）">
                <a-button class="ribbon-btn" type="text" @click="shortcutVisible = true">
                  <QuestionCircleOutlined /><span>快捷键</span>
                </a-button>
              </a-tooltip>
              <a-tooltip title="回到今天">
                <a-button class="ribbon-btn" type="text" @click="scrollToToday">
                  <CalendarOutlined /><span>今天</span>
                </a-button>
              </a-tooltip>
              <a-button class="ribbon-btn" type="text" @click="loadPlan"><span>刷新</span></a-button>
            </div>
            <div class="ribbon-label">查找视图</div>
          </div>
        </div>
      </div>
    </div>

    <!-- 主体：画布 / 任务表格 + 右侧属性面板 -->
    <div class="workspace">
      <div class="canvas-wrap">
        <!-- 搜索浮层 -->
        <div v-if="searchVisible" class="search-panel">
          <div class="search-row">
            <a-input v-model:value="searchText" size="small" class="search-input" placeholder="搜索任务名称"
              allow-clear @press-enter="locateFirstResult" />
            <span class="search-count">{{ searchResults.length ? `${searchResults.length} 条` : '无匹配' }}</span>
            <a-button size="small" type="text" @click="searchVisible = false">×</a-button>
          </div>
          <div v-if="searchResults.length" class="search-results">
            <button v-for="t in searchResults" :key="t.id" type="button" @click="locateTask(t.id)">
              <span>{{ t.taskName }}</span><small>{{ t.startDate }} ~ {{ t.endDate }}</small>
            </button>
          </div>
        </div>

        <!-- 一次性操作引导 -->
        <div v-if="tipsVisible" class="hotkey-tip">
          <div class="tip-head">
            <QuestionCircleOutlined /> 操作提示
            <button type="button" class="tip-close" aria-label="关闭提示" @click="closeTips">×</button>
          </div>
          <div class="tip-body">
            <p>双击任务条编辑；拖拽任务条改期并自动落库</p>
            <p>拖动任务条之间的圆点建立依赖；点选任务看右侧属性</p>
            <p>Ctrl+F 搜索 · F2 编辑 · Delete 删除 · ? 快捷键</p>
          </div>
        </div>

        <div v-if="loading" class="loading-mask">计划加载中…</div>

        <a-alert v-if="!projectId" class="empty-alert" type="info" show-icon message="暂无甘特图"
          description="请先在列表中新建甘特图，再打开编辑（或在「项目管理」中新建项目）。" />

        <!-- v-show 而非 v-if：甘特容器不销毁，避免单例重新初始化与布局尺寸丢失 -->
        <div v-show="activeView === 'gantt' && !!projectId" ref="canvasHost" class="gantt-host">
          <XCGantt ref="ganttRef" :readonly="readonly" :height="ganttHeight" :theme="ganttTheme"
            @task-move="handleTaskMove"
            @task-dblclick="handleTaskDblClick" @task-select="handleTaskSelect" @link-add="handleLinkAdd"
            @link-delete="handleLinkDelete" />
        </div>

        <div v-show="activeView === 'list' && !!projectId" class="task-list">
          <a-table :data-source="plan?.tasks ?? []" :columns="taskColumns" row-key="id" size="small" bordered
            :pagination="false" :scroll="{ x: 1200 }">
            <template #bodyCell="{ column, record, text }">
              <template v-if="column.dataIndex === 'taskType'">
                <a-tag :color="record.taskType === 2 ? 'orange' : record.taskType === 3 ? 'purple' : 'blue'">
                  {{ taskTypeLabel(record.taskType) }}
                </a-tag>
              </template>
              <template v-else-if="column.dataIndex === 'progress'">
                <a-progress :percent="Number(record.progress ?? 0)" size="small" />
              </template>
              <template v-else-if="column.dataIndex === 'assigneeName'">
                {{ record.assigneeName || record.assigneeUserName || '-' }}
              </template>
              <template v-else-if="column.dataIndex === 'priority'">
                {{ priorityLabel(record.priority) }}
              </template>
              <template v-else-if="column.dataIndex === 'status'">
                <a-tag :color="record.status === 2 ? 'green' : 'blue'">
                  {{ record.status === 2 ? '已完成' : '进行中' }}
                </a-tag>
              </template>
              <template v-else-if="column.dataIndex === 'operation'">
                <a @click="drawerRef?.open(record as GanttTaskData)">编辑</a>
                <a-divider type="vertical" />
                <a @click="locateTask(String(record.id))">定位</a>
                <a-divider type="vertical" />
                <a-popconfirm title="确定删除该任务吗？" placement="left"
                  @confirm="() => handleTaskDelete(String(record.id))">
                  <a>删除</a>
                </a-popconfirm>
              </template>
              <template v-else>{{ text }}</template>
            </template>
            <template #emptyText>
              <a-empty description="暂无任务，点击「新增」开始排期" />
            </template>
          </a-table>
        </div>
      </div>

      <GanttInspector v-show="panelVisible" :project="plan?.project ?? null" :tasks="plan?.tasks ?? []"
        :links="plan?.links ?? []" :selected-task="selectedTask" @toggle-panel="panelVisible = false"
        @edit="(t) => drawerRef?.open(t)" @delete="removeSelected" @locate="locateTask"
        @progress-change="handleProgressChange" />
      <button v-if="!panelVisible" type="button" class="dock-rail-right" @click="panelVisible = true">
        <SettingOutlined /> 属性
      </button>
    </div>

    <!-- 底部状态栏 -->
    <div class="status-bar">
      <div class="status-left">
        任务 <b>{{ stats.tasks }}</b> · 里程碑 <b>{{ stats.milestones }}</b> · 依赖 <b>{{ stats.links }}</b>
        · 平均进度 <b>{{ stats.progress }}%</b>
        <span v-if="selectedTask" class="status-hint">· 选中：{{ selectedTask.taskName }}</span>
      </div>
      <div class="status-right">
        <div class="zoom-group">
          <button v-for="opt in scaleOptions" :key="opt.value" type="button"
            :class="{ on: scale === opt.value }" :title="`${opt.label}视图`"
            @click="changeScale(opt.value)">{{ opt.label }}</button>
        </div>
        <button type="button" class="status-btn" @click="scrollToToday">回到今天</button>
        <button type="button" class="status-btn" @click="jumpToStart">项目起点</button>
        <span class="status-divider"></span>
        <button type="button" class="status-btn" :class="{ on: readonly }" @click="toggleReadonly">只读</button>
        <button type="button" class="status-btn icon-only" title="查看快捷键" @click="shortcutVisible = true">?</button>
      </div>
    </div>

    <!-- 快捷键说明 -->
    <Teleport to="body">
      <div v-if="shortcutVisible" class="shortcut-mask" @click="shortcutVisible = false">
        <div class="shortcut-modal" @click.stop>
          <div class="shortcut-head">快捷键说明
            <a-button type="text" size="small" @click="shortcutVisible = false">关闭</a-button>
          </div>
          <div class="shortcut-grid">
            <div v-for="item in ganttShortcuts" :key="item.label" class="shortcut-item">
              <span>{{ item.label }}</span><b>{{ item.key }}</b>
            </div>
          </div>
          <div class="shortcut-foot">任务与依赖的改动即时落库，无需手动保存；「保存」用于提交文档名称修改。</div>
        </div>
      </div>
    </Teleport>

    <TaskDrawer ref="drawerRef" :project-id="projectId" :tasks="plan?.tasks ?? []"
      @saved="loadPlan" @deleted="loadPlan" />
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { onBeforeRouteLeave, useRoute, useRouter } from 'vue-router';
import { message, Modal } from 'ant-design-vue';
import {
  AppstoreOutlined, ArrowLeftOutlined, BarChartOutlined, CalendarOutlined,
  CompressOutlined, CopyOutlined, DeleteOutlined, DownloadOutlined, EditOutlined,
  ExpandOutlined, PlusOutlined, QuestionCircleOutlined, SaveOutlined, SearchOutlined,
  SettingOutlined,
} from '@ant-design/icons-vue';
import XCGantt from '@/components/xuanchen/XCGantt.vue';
import { useSettingsStore } from '@/stores';
import { getThemeByKey } from '@/themes';
import TaskDrawer from './components/TaskDrawer.vue';
import GanttInspector from './components/GanttInspector.vue';
import {
  deleteLink, deleteTask, getPlan, getProjectSelect, moveTask, saveLink, saveProject, saveTask,
} from './plan.api';
import { ganttShortcuts, priorityLabel, scaleOptions, taskColumns, taskTypeLabel } from './plan.data';
import type { GanttPlanVO, GanttProject, GanttTaskData, TaskMovePayload } from './plan.types';

/** 甘特图统一由「在线文档 › 甘特图」列表进入：/onlinedoc/gantt/edit/:id 为全屏编辑器，
 *  按 :id 锁定单个项目；/plan 目录菜单已于 2026-11-15 下线，不再存在无 :id 的入口。 */
const route = useRoute();
const router = useRouter();
const isEditor = computed(() => !!String(route.params.id ?? ''));

const projects = ref<GanttProject[]>([]);
const projectId = ref<string>('');
const plan = ref<GanttPlanVO | null>(null);
const loading = ref(false);
const saving = ref(false);
const readonly = ref(false);
const activeView = ref<'gantt' | 'list'>('gantt');
const scale = ref<'day' | 'week' | 'month'>('day');
const panelVisible = ref(true);
const searchVisible = ref(false);
const shortcutVisible = ref(false);
const searchText = ref('');
const selectedId = ref('');
const docName = ref('');
const originalName = ref('');
const dirty = ref(false);
const ganttHeight = ref(520);
const ganttRef = ref();
const drawerRef = ref();
const canvasHost = ref<HTMLElement | null>(null);
let resizeObserver: ResizeObserver | null = null;

/** 甘特本体跟随应用主题明暗（dhtmlx 官方 dark 皮肤 + antd 桥接变量贴合，见 XCGantt） */
const settingsStore = useSettingsStore();
const ganttTheme = computed<'light' | 'dark'>(() =>
  getThemeByKey(settingsStore.themeKey).dark ? 'dark' : 'light');

const TIPS_KEY = 'xc-gantt-tips-dismissed';
const tipsVisible = ref(!localStorage.getItem(TIPS_KEY));

const selectedTask = computed(() =>
  plan.value?.tasks.find((t) => t.id === selectedId.value) ?? null);
const searchResults = computed(() => {
  const keyword = searchText.value.trim().toLowerCase();
  if (!keyword) return [];
  return (plan.value?.tasks ?? []).filter((t) => t.taskName.toLowerCase().includes(keyword)).slice(0, 30);
});
const stats = computed(() => {
  const tasks = plan.value?.tasks ?? [];
  return {
    tasks: tasks.length,
    milestones: tasks.filter((t) => t.taskType === 2).length,
    links: plan.value?.links?.length ?? 0,
    progress: tasks.length
      ? Math.round(tasks.reduce((sum, t) => sum + Number(t.progress || 0), 0) / tasks.length)
      : 0,
  };
});

// ---------------- 文档名称与保存 ----------------
const onNameChange = () => {
  dirty.value = docName.value.trim() !== originalName.value;
};

const handleSave = async () => {
  const name = docName.value.trim();
  if (!name) {
    message.warning('请输入甘特图名称');
    return;
  }
  if (!projectId.value) return;
  saving.value = true;
  try {
    if (dirty.value) {
      const res = await saveProject({
        ...(plan.value?.project ?? {}), id: projectId.value, projectName: name,
      } as GanttProject);
      if (res.code !== 200) {
        message.error(res.msg || '保存失败');
        return;
      }
      if (plan.value?.project) plan.value.project.projectName = name;
      originalName.value = name;
      dirty.value = false;
      message.success('保存成功！');
    } else {
      await loadPlan();
      message.success('任务改动已自动保存');
    }
  } finally {
    saving.value = false;
  }
};

const handleBack = () => router.push('/onlinedoc/gantt');

onBeforeRouteLeave((_to, _from, next) => {
  if (!dirty.value) {
    next();
    return;
  }
  Modal.confirm({
    title: '有未保存的修改',
    content: '文档名称尚未保存，离开将丢失这次改动，确定离开吗？',
    okText: '放弃修改并离开',
    cancelText: '继续编辑',
    onOk: () => next(),
    onCancel: () => next(false),
  });
});

const onBeforeUnload = (e: BeforeUnloadEvent) => {
  if (!dirty.value) return;
  e.preventDefault();
  e.returnValue = '';
};

// ---------------- 数据加载 ----------------
const loadProjects = async () => {
  try {
    const res = await getProjectSelect();
    if (res.code !== 200) {
      message.error(res.msg);
      return;
    }
    projects.value = res.data ?? [];
    const fromParam = String(route.params.id ?? '');
    const fromQuery = String(route.query.projectId ?? '');
    projectId.value = fromParam || fromQuery || String(projects.value[0]?.id ?? '');
  } catch {
    // 响应拦截器已统一提示
  }
};

const loadPlan = async () => {
  if (!projectId.value) {
    plan.value = null;
    return;
  }
  loading.value = true;
  try {
    const res = await getPlan(projectId.value);
    if (res.code !== 200) {
      message.error(res.msg);
      plan.value = null;
      return;
    }
    plan.value = res.data;
    if (selectedId.value && !(res.data.tasks ?? []).some((t) => t.id === selectedId.value)) {
      selectedId.value = '';
    }
    if (!dirty.value) {
      docName.value = res.data.project?.projectName ?? '';
      originalName.value = docName.value;
    }
    // XCGantt 不做 watch，由父组件显式 reload，避免拖拽回环
    await nextTick();
    ganttRef.value?.reload(res.data.tasks ?? [], res.data.links ?? []);
    ganttRef.value?.setReadonly(readonly.value);
  } finally {
    loading.value = false;
  }
};

// ---------------- 甘特交互 ----------------
const handleTaskMove = async (payload: TaskMovePayload) => {
  try {
    const res = await moveTask(payload);
    if (res.code !== 200) {
      message.error(res.msg);
      await loadPlan();
      return;
    }
    const target = plan.value?.tasks.find((t) => t.id === payload.id);
    if (target) {
      target.startDate = payload.startDate;
      target.endDate = payload.endDate;
      target.duration = payload.duration;
    }
  } catch {
    await loadPlan();
  }
};

const handleTaskDblClick = (id: string) => {
  const task = plan.value?.tasks.find((t) => t.id === id);
  drawerRef.value?.open(task);
};

const handleTaskSelect = (id: string) => {
  selectedId.value = id;
};

const handleLinkAdd = async (payload: {
  sourceTaskId: string; targetTaskId: string; linkType: number; lag: number;
}) => {
  const res = await saveLink({ projectId: projectId.value, ...payload });
  if (res.code !== 200) message.error(res.msg);
  await loadPlan();
};

const handleLinkDelete = async (id: string) => {
  if (!id || id.startsWith('temp')) return;
  const res = await deleteLink(id);
  if (res.code !== 200) message.error(res.msg);
  await loadPlan();
};

// ---------------- 任务命令 ----------------
const openNewTask = () => drawerRef.value?.open();
const editSelected = () => {
  if (!selectedTask.value) {
    message.warning('请先选中一个任务');
    return;
  }
  drawerRef.value?.open(selectedTask.value);
};

const duplicateSelected = async () => {
  const task = selectedTask.value;
  if (!task) {
    message.warning('请先选中一个任务');
    return;
  }
  const payload: Partial<GanttTaskData> = {
    ...task, id: '', taskName: `${task.taskName}（副本）`, progress: 0, status: 1,
  };
  const res = await saveTask(payload);
  if (res.code !== 200) {
    message.error(res.msg);
    return;
  }
  message.success('已创建任务副本');
  await loadPlan();
};

const removeSelected = () => {
  const task = selectedTask.value;
  if (!task) {
    message.warning('请先选中一个任务');
    return;
  }
  Modal.confirm({
    title: '删除任务',
    content: `确定删除「${task.taskName}」吗？该任务的依赖关系也会一并移除。`,
    okText: '删除',
    okType: 'danger',
    cancelText: '取消',
    onOk: async () => {
      const res = await deleteTask(task.id);
      if (res.code !== 200) {
        message.error(res.msg);
        return;
      }
      message.success('任务已删除');
      selectedId.value = '';
      await loadPlan();
    },
  });
};

const handleTaskDelete = async (id: string) => {
  const res = await deleteTask(id);
  if (res.code !== 200) {
    message.error(res.msg);
    return;
  }
  message.success('任务已删除');
  if (selectedId.value === id) selectedId.value = '';
  await loadPlan();
};

/** 属性面板进度滑块：保存后局部更新甘特，避免全量重绘 */
const handleProgressChange = async (id: string, value: number) => {
  const task = plan.value?.tasks.find((t) => t.id === id);
  if (!task || Number(task.progress || 0) === value) return;
  const res = await saveTask({ ...task, progress: value });
  if (res.code !== 200) {
    message.error(res.msg);
    await loadPlan();
    return;
  }
  task.progress = value;
  ganttRef.value?.updateTaskProgress(id, value);
};

// ---------------- 视图命令 ----------------
const scrollToToday = () => ganttRef.value?.scrollToToday();
const jumpToStart = () => {
  const dates = (plan.value?.tasks ?? []).map((t) => t.startDate).filter(Boolean).sort();
  const first = dates[0] || plan.value?.project?.startDate || '';
  if (first) ganttRef.value?.showDateAt(first);
};
const changeScale = (value: 'day' | 'week' | 'month') => {
  scale.value = value;
  ganttRef.value?.setScale(value);
};
const toggleReadonly = () => {
  readonly.value = !readonly.value;
  ganttRef.value?.setReadonly(readonly.value);
};
const openSearch = () => {
  searchVisible.value = true;
  searchText.value = '';
};
const locateTask = async (id: string) => {
  selectedId.value = id;
  activeView.value = 'gantt';
  await nextTick();
  ganttRef.value?.focusTask(id);
};
const locateFirstResult = () => {
  if (searchResults.value.length) void locateTask(searchResults.value[0].id);
};
const closeTips = () => {
  tipsVisible.value = false;
  localStorage.setItem(TIPS_KEY, '1');
};

watch(activeView, async (view) => {
  if (view !== 'gantt') return;
  await nextTick();
  ganttRef.value?.refresh();
});

// ---------------- 导出 ----------------
const csvCell = (value: unknown) => {
  const text = value == null ? '' : String(value);
  return /[",\r\n]/.test(text) ? `"${text.replace(/"/g, '""')}"` : text;
};

const triggerDownload = (blob: Blob, filename: string) => {
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.setAttribute('download', filename);
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  URL.revokeObjectURL(url);
};

const handleExport = ({ key }: { key: string | number }) => {
  const name = docName.value.trim() || '甘特图';
  const tasks = plan.value?.tasks ?? [];
  if (String(key) === 'csv') {
    const header = ['任务名称', '类型', '开始日期', '结束日期', '工期(天)', '进度(%)',
      '负责人', '优先级', '状态', '上级任务ID'];
    const rows = tasks.map((t) => [
      t.taskName, taskTypeLabel(t.taskType), t.startDate, t.endDate, t.duration,
      t.progress, t.assigneeName || t.assigneeUserName || '', priorityLabel(t.priority),
      t.status === 2 ? '已完成' : '进行中', t.parentId || '',
    ].map(csvCell).join(','));
    const csv = `\uFEFF${[header.join(','), ...rows].join('\r\n')}`;
    triggerDownload(new Blob([csv], { type: 'text/csv;charset=utf-8' }), `${name}-任务清单.csv`);
    message.success('已导出任务清单');
    return;
  }
  const payload = {
    version: 1, exportedAt: new Date().toISOString(),
    project: plan.value?.project ?? null, tasks, links: plan.value?.links ?? [],
  };
  triggerDownload(new Blob([JSON.stringify(payload, null, 2)],
    { type: 'application/json;charset=utf-8' }), `${name}-备份.json`);
  message.success('已导出 JSON 备份');
};

// ---------------- 快捷键 ----------------
function onKeyDown(e: KeyboardEvent) {
  const target = e.target as HTMLElement | null;
  if (target && (['INPUT', 'TEXTAREA', 'SELECT'].includes(target.tagName) || target.isContentEditable)) return;
  const key = e.key.toLowerCase();
  const ctrl = e.ctrlKey || e.metaKey;

  if (ctrl && key === 's') { e.preventDefault(); void handleSave(); return; }
  if (ctrl && key === 'f') { e.preventDefault(); openSearch(); return; }
  if (ctrl && key === 'n') { e.preventDefault(); openNewTask(); return; }
  if (key === 'delete' || key === 'backspace') { e.preventDefault(); removeSelected(); return; }
  if (key === 'f2') { e.preventDefault(); editSelected(); return; }
  if (key === 'escape') {
    searchVisible.value = false;
    shortcutVisible.value = false;
    ganttRef.value?.unselectTask();
    selectedId.value = '';
    return;
  }
  if (key === '?') { e.preventDefault(); shortcutVisible.value = true; }
}

// ---------------- 生命周期 ----------------
const syncHeight = () => {
  const available = canvasHost.value?.clientHeight ?? 0;
  if (!available) return;
  const next = Math.max(320, available - 4);
  if (Math.abs(next - ganttHeight.value) < 2) return;
  ganttHeight.value = next;
  ganttRef.value?.refresh();
};

onMounted(async () => {
  document.addEventListener('keydown', onKeyDown);
  window.addEventListener('beforeunload', onBeforeUnload);
  await loadProjects();
  await loadPlan();
  resizeObserver = new ResizeObserver(syncHeight);
  if (canvasHost.value) resizeObserver.observe(canvasHost.value);
  syncHeight();
});

onBeforeUnmount(() => {
  document.removeEventListener('keydown', onKeyDown);
  window.removeEventListener('beforeunload', onBeforeUnload);
  resizeObserver?.disconnect();
  resizeObserver = null;
});
</script>

<style scoped>
.gantt-editor {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 120px);
  min-height: 620px;
  background: var(--ant-color-bg-layout, #f7f8fa);
  color: var(--ant-color-text, #1d2129);
}
.gantt-editor.is-full { height: 100vh; min-height: 0; }

/* ---------- 顶部两层：文档栏 + 分组命令条 ---------- */
.toolbar {
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background: var(--ant-color-bg-container, #fff);
  box-shadow: 0 1px 0 rgba(29, 33, 41, .06);
  z-index: 3;
}
.toolbar-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  height: 48px;
  padding: 0 14px;
}
.toolbar-left, .toolbar-right { display: flex; align-items: center; gap: 8px; min-width: 0; }
.toolbar-left { flex: 1; }
.toolbar-right { flex-shrink: 0; }
.back-btn { color: var(--ant-color-text-secondary, #4e5969) !important; padding: 0 6px !important; }
.top-divider { width: 1px; height: 18px; background: var(--ant-color-border, #e5e6eb); margin: 0 4px; flex-shrink: 0; }
.doc-icon { color: var(--xc-primary); font-size: 16px; flex-shrink: 0; }
.doc-name-input {
  width: 260px;
  border: none !important;
  border-bottom: 1px solid transparent !important;
  border-radius: 0 !important;
  background: transparent !important;
  box-shadow: none !important;
  font-size: 15px;
  font-weight: 600;
  padding: 2px 4px;
}
.doc-name-input:hover, .doc-name-input:focus { border-bottom-color: var(--xc-primary) !important; }
.dirty-tip { color: #fa8c16; font-size: 12px; white-space: nowrap; }
.saved-tip { color: var(--ant-color-text-tertiary, #a6b0bf); font-size: 12px; white-space: nowrap; }
.toolbar-center {
  height: 62px;
  padding: 3px 10px 2px;
  background: var(--ant-color-bg-layout, #fafbfc);
  border-top: 1px solid var(--ant-color-border-secondary, #f2f3f5);
  border-bottom: 1px solid var(--ant-color-border, #e5e6eb);
  overflow-x: auto;
  overflow-y: hidden;
}
.ribbon { display: flex; align-items: stretch; height: 100%; min-width: max-content; }
.ribbon-group {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: flex-start;
  padding: 0 10px;
  border-right: 1px solid var(--ant-color-border-secondary, #e8eaee);
  flex-shrink: 0;
}
.ribbon-group:first-child { padding-left: 4px; }
.ribbon-group:last-child { border-right: none; }
.ribbon-buttons { display: flex; align-items: center; gap: 2px; flex: 1; }
.ribbon-label {
  font-size: 10px;
  color: var(--ant-color-text-tertiary, #a6b0bf);
  line-height: 12px;
  letter-spacing: 1px;
  padding-bottom: 2px;
}
.ribbon-btn.ant-btn {
  display: inline-flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 3px;
  height: 40px;
  min-width: 46px;
  padding: 0 6px;
  color: var(--ant-color-text-secondary, #4e5969);
}
.ribbon-btn.ant-btn span { font-size: 11px; line-height: 1; }
.ribbon-btn.ant-btn:hover, .ribbon-btn.ant-btn.active { color: var(--xc-primary); background: var(--xc-primary-bg, #e8f0ff); }
.ribbon-btn.danger:hover { color: #ff4d4f; background: var(--ant-color-error-bg, #fff1f0); }

/* ---------- 工作区 ---------- */
.workspace { flex: 1; display: flex; min-height: 0; position: relative; }
.canvas-wrap { flex: 1; min-width: 0; position: relative; display: flex; flex-direction: column; padding: 10px; }
.gantt-host {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  background: var(--ant-color-bg-container, #fff);
  border: 1px solid var(--ant-color-border-secondary, #e5e6eb);
  border-radius: 4px;
}
.task-list {
  flex: 1;
  min-height: 0;
  overflow: auto;
  background: var(--ant-color-bg-container, #fff);
  border: 1px solid var(--ant-color-border-secondary, #e5e6eb);
  border-radius: 4px;
  padding: 10px;
}
.loading-mask {
  position: absolute;
  inset: 10px;
  z-index: 5;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, .62);
  font-size: 13px;
  color: var(--ant-color-text-secondary, #4e5969);
}
.empty-alert { margin: 10px; }
.dock-rail-right {
  align-self: center;
  margin-right: 8px;
  border: 1px solid var(--ant-color-border, #e5e6eb);
  background: var(--ant-color-bg-container, #fff);
  color: var(--ant-color-text-secondary, #4e5969);
  border-radius: 4px 0 0 4px;
  padding: 10px 6px;
  cursor: pointer;
  writing-mode: vertical-rl;
  font-size: 12px;
}
.dock-rail-right:hover { color: var(--xc-primary); border-color: var(--xc-primary); }

/* 浮层 */
.search-panel {
  position: absolute;
  top: 16px;
  right: 20px;
  z-index: 6;
  width: 300px;
  background: var(--ant-color-bg-container, #fff);
  border: 1px solid var(--ant-color-border, #e5e6eb);
  border-radius: 4px;
  box-shadow: 0 6px 16px rgba(0, 0, 0, .12);
  padding: 8px;
}
.search-row { display: flex; align-items: center; gap: 6px; }
.search-input { flex: 1; }
.search-count { font-size: 11px; color: var(--ant-color-text-tertiary, #86909c); white-space: nowrap; }
.search-results { margin-top: 6px; max-height: 220px; overflow-y: auto; }
.search-results button {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  width: 100%;
  border: none;
  background: transparent;
  padding: 5px 6px;
  font-size: 12px;
  text-align: left;
  cursor: pointer;
  color: var(--ant-color-text, #1d2129);
  border-radius: 3px;
}
.search-results button:hover { background: var(--xc-primary-bg, #e8f0ff); }
.search-results small { color: var(--ant-color-text-tertiary, #a6b0bf); white-space: nowrap; }
.hotkey-tip {
  position: absolute;
  right: 20px;
  bottom: 18px;
  z-index: 4;
  width: 310px;
  background: var(--ant-color-bg-container, #fff);
  border: 1px solid var(--ant-color-border, #e5e6eb);
  border-radius: 4px;
  box-shadow: 0 4px 14px rgba(0, 0, 0, .08);
  font-size: 12px;
}
.tip-head {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 7px 10px;
  font-weight: 600;
  border-bottom: 1px solid var(--ant-color-border-secondary, #f2f3f5);
}
.tip-close { margin-left: auto; border: none; background: transparent; cursor: pointer; font-size: 14px; }
.tip-body { padding: 8px 12px 10px; color: var(--ant-color-text-secondary, #4e5969); }
.tip-body p { margin: 0 0 4px; line-height: 1.5; }
.tip-body p:last-child { margin: 0; }

/* ---------- 底部状态栏 ---------- */
.status-bar {
  flex-shrink: 0;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 0 12px;
  background: var(--ant-color-bg-container, #fff);
  border-top: 1px solid var(--ant-color-border, #e5e6eb);
  font-size: 12px;
  color: var(--ant-color-text-secondary, #4e5969);
}
.status-left, .status-right { display: flex; align-items: center; gap: 6px; min-width: 0; }
.status-left b { color: var(--ant-color-text, #1d2129); font-weight: 600; }
.status-hint { color: var(--xc-primary); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.zoom-group { display: flex; align-items: center; border: 1px solid var(--ant-color-border, #e5e6eb); border-radius: 3px; }
.zoom-group button {
  border: none;
  background: transparent;
  padding: 1px 9px;
  font-size: 12px;
  cursor: pointer;
  color: var(--ant-color-text-secondary, #4e5969);
}
.zoom-group button.on { background: var(--xc-primary-bg, #e8f0ff); color: var(--xc-primary); }
.status-btn {
  border: 1px solid transparent;
  background: transparent;
  color: var(--ant-color-text-secondary, #4e5969);
  border-radius: 3px;
  padding: 1px 8px;
  font-size: 12px;
  cursor: pointer;
  white-space: nowrap;
}
.status-btn:hover { background: var(--xc-primary-bg, #f3f7ff); color: var(--xc-primary); }
.status-btn.on { background: var(--xc-primary-bg, #e8f0ff); color: var(--xc-primary); }
.status-btn.icon-only { width: 22px; padding: 0; border-color: var(--ant-color-border, #e5e6eb); font-weight: 600; }
.status-divider { width: 1px; height: 14px; background: var(--ant-color-border, #e5e6eb); }
</style>

<style>
/* Teleport 到 body 的弹层不受 scoped 影响 */
.shortcut-mask {
  position: fixed;
  inset: 0;
  z-index: 1000;
  background: rgba(0, 0, 0, .35);
  display: flex;
  align-items: center;
  justify-content: center;
}
.shortcut-modal {
  width: 460px;
  max-width: 92vw;
  background: var(--ant-color-bg-container, #fff);
  border-radius: 6px;
  padding: 14px 18px 18px;
  box-shadow: 0 8px 30px rgba(0, 0, 0, .18);
}
.shortcut-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 15px;
  font-weight: 600;
  color: #1d2129;
  margin-bottom: 12px;
}
.shortcut-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 8px 18px; }
.shortcut-item { display: flex; justify-content: space-between; font-size: 12px; color: #4e5969; }
.shortcut-item b { color: var(--xc-primary); font-weight: 600; }
.shortcut-foot { margin-top: 14px; font-size: 11px; color: #86909c; line-height: 1.6; }
</style>
