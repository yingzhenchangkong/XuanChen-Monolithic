<template>
  <a-card :bordered="false">
    <template #title>
      <div class="panel-head">
        <span class="panel-icon" style="color: #854f0b; background-color: #faeeda;">
          <AuditOutlined />
        </span>
        <span class="panel-name">待我审批</span>
        <span class="panel-count" style="color: #854f0b;">{{ total }}</span>
      </div>
    </template>
    <template #extra>
      <a-space>
        <a-button type="link" size="small" @click="goList">
          查看全部
          <ArrowRightOutlined />
        </a-button>
        <a-button type="link" size="small" @click="handleRefresh">
          <ReloadOutlined />
          刷新
        </a-button>
      </a-space>
    </template>
    <a-spin :spinning="loading">
      <a-empty v-if="!visibleTasks.length" description="暂无待审批任务" :image-style="{ height: '48px' }" />
      <div v-else class="task-list">
        <div v-for="task in visibleTasks" :key="task.id" class="task-item" @click="openApproval(task)">
          <a-tag color="blue" class="task-node">{{ task.nodeName || '审批' }}</a-tag>
          <div class="task-main">
            <a class="task-title task-title-link" :title="task.businessSummary" @click.stop="openApproval(task)">{{ task.businessSummary || '流程审批' }}</a>
            <div class="task-meta">到达：{{ task.createTime || '-' }}</div>
          </div>
        </div>
      </div>
    </a-spin>

    <!-- 点标题直接弹出与待办列表页同一个审批弹窗（同意 / 驳回 / 转办），不再跳转列表页 -->
    <BpmApprovalModal
      v-if="activeTask"
      :key="activeTask.id"
      ref="approvalRef"
      mode="approve"
      :task-id="activeTask.id"
      :task-node-name="activeTask.nodeName"
      @handled="handleHandled"
    />
  </a-card>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import BpmApprovalModal from '@/components/xuanchen/businessprocess/BpmApprovalModal.vue';
import { getTodoTasksApi } from '@/views/businessprocess/businessprocess.api';
import type { BpmTaskRecord } from '@/views/businessprocess/businessprocess.types';
import { useMenuGate } from '../menuGate';

/** 列表变化（刷新按钮或审批完成）后联动工作台欢迎横幅数量、日历与汇总 */
const emit = defineEmits<{
  (e: 'refresh'): void;
}>();

const { hasMenuPath } = useMenuGate();
const router = useRouter();

const loading = ref(false);
const tasks = ref<BpmTaskRecord[]>([]);
const total = ref(0);
/** 当前打开审批弹窗的任务；key 取任务 id，切换任务时弹窗内部状态会重新初始化 */
const activeTask = ref<BpmTaskRecord | null>(null);
const approvalRef = ref();

const visible = computed(() => hasMenuPath('/businessprocess'));
/** 工作台面板只展示前 4 条，数量仍显示接口返回的总数 */
const visibleTasks = computed(() => tasks.value.slice(0, 4));

/** 单页条数与最大页数：工作台面板要显示全部待审批任务，超出面板高度由外层滚动 */
const TASK_PAGE_SIZE = 100;
const TASK_MAX_PAGES = 20;

/** 按页拉完所有待办任务（通常一页即够），而不是只取 top5 */
const loadTasks = async () => {
  loading.value = true;
  try {
    const all: BpmTaskRecord[] = [];
    let pageNo = 1;
    let totalCount = 0;
    while (pageNo <= TASK_MAX_PAGES) {
      const res = await getTodoTasksApi({ pageNo, pageSize: TASK_PAGE_SIZE });
      if (res.code !== 200) break;
      const records = res.data?.records ?? [];
      totalCount = res.data?.total ?? 0;
      all.push(...records);
      if (records.length < TASK_PAGE_SIZE || all.length >= totalCount) break;
      pageNo++;
    }
    tasks.value = all;
    total.value = Math.max(totalCount, all.length);
  } finally {
    loading.value = false;
  }
};

/** 查看全部：跳转待办列表页（列表页仍可做委托设置等批量操作） */
const goList = () => {
  router.push('/businessprocess/todo');
};

/** 点标题 / 行：先渲染带 taskId 的审批弹窗组件，再加载实例详情与流程图 */
const openApproval = async (task: BpmTaskRecord) => {
  activeTask.value = task;
  await nextTick();
  approvalRef.value?.open(undefined, task.instanceId);
};

/** 刷新按钮：重拉面板列表 + 联动工作台其余数据源 */
const handleRefresh = () => {
  loadTasks();
  emit('refresh');
};

/** 同意 / 驳回 / 转办成功后，列表与数量立即同步 */
const handleHandled = () => {
  loadTasks();
  emit('refresh');
};

onMounted(() => {
  if (visible.value) {
    loadTasks();
  }
});
</script>

<style lang="scss" scoped>
.panel-head {
  display: flex;
  align-items: center;
  gap: 10px;
}

.panel-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  border-radius: 8px;
  font-size: 15px;
}

.panel-name {
  font-size: 15px;
}

.panel-count {
  font-size: 22px;
  font-weight: 600;
  line-height: 1;
}

.task-list {
  display: flex;
  flex-direction: column;
}

.task-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 7px 0;
  border-bottom: 1px solid var(--xc-border);
  cursor: pointer;
  transition: background-color 0.2s;

  &:hover .task-title {
    color: var(--xc-primary);
  }

  &:last-child {
    border-bottom: none;
  }
}

.task-node {
  flex-shrink: 0;
  margin-inline-end: 0;
}

.task-main {
  flex: 1;
  min-width: 0;
}

.task-title {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
  transition: color 0.2s;
}

/* 标题即审批入口：平时保持正文色，行 hover 时才提示可点 */
.task-title-link {
  color: inherit;
  cursor: pointer;
}

.task-meta {
  margin-top: 2px;
  color: var(--xc-text-sub);
  font-size: 12px;
}
</style>
