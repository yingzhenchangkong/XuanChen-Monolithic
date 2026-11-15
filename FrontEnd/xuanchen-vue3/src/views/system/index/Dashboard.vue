<template>
  <a-row :gutter="[20, 16]" class="dashboard-row">
    <!-- 欢迎横幅 -->
    <a-col :span="24">
      <welcome-banner
        :unread-notice-count="summary?.unreadNoticeCount"
        :pending-todo-count="summary?.pendingTodoCount"
        :pending-approve-count="approveCount"
      />
    </a-col>

    <!-- 公告 / 待办 / 待我审批：一行三列（数量指标已合并进面板头，列表全量 + 定高滚动） -->
    <a-col :span="firstRowSpan" class="dashboard-col dashboard-scroll-col">
      <notice-panel :notices="summary?.notices" :count="summary?.unreadNoticeCount" @refresh="loadSummary(true)" />
    </a-col>
    <a-col :span="firstRowSpan" class="dashboard-col dashboard-scroll-col">
      <todo-panel :todos="summary?.todos" :count="summary?.pendingTodoCount" @refresh="loadSummary(true)" />
    </a-col>
    <a-col v-if="showApprove" :span="firstRowSpan" class="dashboard-col dashboard-scroll-col">
      <approve-panel @refresh="handleApproveRefresh" />
    </a-col>

    <!-- 工作日历（待办按截止日期 / 待我审批按任务生成日期） -->
    <a-col :span="24">
      <work-calendar ref="calendarRef" @refresh="handleCalendarRefresh" />
    </a-col>

    <!-- 报表管理 / 文件中心 / 在线文档：一行三列 -->
    <a-col v-if="showReport" :span="thirdRowSpan" class="dashboard-col">
      <report-panel />
    </a-col>
    <a-col v-if="showFile" :span="thirdRowSpan" class="dashboard-col">
      <file-panel />
    </a-col>
    <a-col v-if="showOnlineDoc" :span="thirdRowSpan" class="dashboard-col">
      <online-doc-panel />
    </a-col>

    <!-- 快捷菜单（按用户菜单自动生成） -->
    <a-col :span="24">
      <quick-entry />
    </a-col>
  </a-row>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import WelcomeBanner from './components/WelcomeBanner.vue';
import NoticePanel from './components/NoticePanel.vue';
import TodoPanel from './components/TodoPanel.vue';
import ApprovePanel from './components/ApprovePanel.vue';
import ReportPanel from './components/ReportPanel.vue';
import FilePanel from './components/FilePanel.vue';
import OnlineDocPanel from './components/OnlineDocPanel.vue';
import QuickEntry from './components/QuickEntry.vue';
import WorkCalendar from './components/WorkCalendar.vue';
import { getDashboardSummaryApi } from './index.api';
import { getTodoTasksApi } from '@/views/businessprocess/businessprocess.api';
import type { DashboardSummary } from './index.types';
import { useMenuGate } from './menuGate';

const summary = ref<DashboardSummary | null>(null);
/** 待我审批数量（流程审批模块，仅角色含该菜单时加载） */
const approveCount = ref<number>(0);

/** 面板显隐完全由角色菜单驱动：勾了对应模块菜单才显示，不硬编码角色 */
const { hasMenuPath } = useMenuGate();
const showApprove = computed(() => hasMenuPath('/businessprocess'));
const showReport = computed(() => hasMenuPath('/report'));
const showFile = computed(() => hasMenuPath('/filecenter'));
const showOnlineDoc = computed(() => hasMenuPath('/onlinedoc'));

/** 第一行（公告/待办/待审批）：3 个面板各 1/3，缺一个则两列各半 */
const firstRowSpan = computed(() => (showApprove.value ? 8 : 12));
/** 第三行（报表/文件/在线文档）：按可见面板数均分整行 */
const thirdRowSpan = computed(() => {
  const n = [showReport.value, showFile.value, showOnlineDoc.value].filter(Boolean).length;
  return n === 3 ? 8 : n === 2 ? 12 : 24;
});

/** forceRefresh=true 用于面板内的写操作后刷新，绕过后端 60s 汇总缓存 */
const loadSummary = async (forceRefresh = false) => {
  summary.value = await getDashboardSummaryApi(forceRefresh);
};

const loadApproveCount = async () => {
  if (!hasMenuPath('/businessprocess')) return;
  const res = await getTodoTasksApi({ pageNo: 1, pageSize: 1 });
  if (res.code === 200) {
    approveCount.value = res.data?.total ?? 0;
  }
};

/** 日历组件暴露的当月重查入口（审批完成后日历里的待审批事项要同步消失） */
const calendarRef = ref();

/** 待我审批列表变化（刷新按钮 / 同意 / 驳回 / 转办）：横幅数量、日历与汇总一起刷新 */
const handleApproveRefresh = () => {
  loadApproveCount();
  calendarRef.value?.reload();
  loadSummary(true);
};

/** 日历内操作（公告已读 / 就地审批完成 / 刷新）：汇总与横幅待审批数一起刷新 */
const handleCalendarRefresh = () => {
  loadSummary(true);
  loadApproveCount();
};

onMounted(() => {
  loadSummary();
  loadApproveCount();
});

onBeforeUnmount(() => {
  summary.value = null;
});
</script>

<style lang="scss" scoped>
/**
 * 同一行的面板底边对齐。
 * a-row 本身是 flex-wrap 容器，同一 flex line 内的 a-col 默认会被 stretch 到该行最高，
 * 但 a-card 只按自身内容撑高：列表条数、空态、文件配额行都会造成高度差，
 * 所以这里把卡片改为填满 a-col，并让 body 吃掉剩余空间。
 * 只作用于两组多列面板，欢迎横幅 / 工作日历 / 快捷菜单等独占行不受影响。
 */
.dashboard-row {
  /** 第一行（公告 / 待办 / 待我审批）卡片统一高度，列表区由 flex 自动占满余下空间 */
  --dash-panel-height: 360px;

  :deep(.dashboard-col) {
    display: flex;
    align-items: stretch;

    > .ant-card {
      width: 100%;
      display: flex;
      flex-direction: column;

      > .ant-card-body {
        flex: 1 1 auto;
        min-height: 0;
      }
    }
  }

  /** 第一行三张面板：全量列表固定高度，内容超出时出现滚动条 */
  :deep(.dashboard-col.dashboard-scroll-col) {
    > .ant-card {
      height: var(--dash-panel-height);
    }

    /* body 变成可收缩的纵向 flex 容器，列表才能 flex:1 并在超出时滚动 */
    > .ant-card > .ant-card-body {
      display: flex;
      flex-direction: column;
      overflow: hidden;
    }

    /* 待我审批被 a-spin 包了两层，中间层同样要能收缩，否则列表撑不出滚动区 */
    .ant-spin-nested-loading,
    .ant-spin-container {
      display: flex;
      flex-direction: column;
      flex: 1 1 auto;
      min-height: 0;
    }

    .notice-list,
    .todo-list,
    .task-list {
      flex: 1 1 auto;
      min-height: 0;
      overflow-y: auto;
      overscroll-behavior: contain;
      scrollbar-width: thin;
    }

    /* 空态在剩余空间居中，不贴顶 */
    .ant-empty {
      margin: auto;
    }
  }
}
</style>
