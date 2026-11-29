<template>
  <a-badge :count="count" :overflow-count="99" :title="badgeTitle">
    <a-popover trigger="click" placement="bottomRight" @openChange="onOpenChange">
      <template #content>
        <div class="notice-menu">
          <div class="notice-row" @click="goNoticeList">
            <BellOutlined class="row-icon notice-color" />
            <span class="row-title">通知公告</span>
            <span class="row-count">{{ noticeCount }} 条未读</span>
          </div>
          <template v-if="showApprove">
            <div class="notice-row" @click="goTodo">
              <AuditOutlined class="row-icon approve-color" />
              <span class="row-title">待我审批</span>
              <span class="row-count">{{ approveCount }} 项待处理</span>
            </div>
          </template>
          <div class="notice-row" @click="goMyTodo">
            <CarryOutOutlined class="row-icon todo-color" />
            <span class="row-title">我的待办</span>
            <span class="row-count">
              {{ pendingCount }} 项未完成
              <span v-if="overdueCount > 0" class="overdue-text">· {{ overdueCount }} 项逾期</span>
            </span>
          </div>
        </div>
      </template>
      <span @click.prevent class="bell-wrap">
        <BellOutlined class="icon" />
      </span>
    </a-popover>
  </a-badge>
</template>

<script lang="ts" setup>
import { computed, ref, onMounted, onUnmounted } from 'vue';
import { notification } from 'ant-design-vue';
import { getAction } from '@/utils/httpAction';
import { useAuthStore, useWebSocketStore } from '@/stores';
import { useMenuGate } from '@/views/system/index/menuGate';
import { getTodoCountApi } from '@/views/system/index/index.api';
import { getTodoTasksApi } from '@/views/businessprocess/businessprocess.api';
import router from '@/router';

/** WebSocket 推送的未读通知条目（后端推送载荷） */
interface WsNoticeItem {
  userName?: string;
  count?: number;
}

/** 工作流/接口推送载荷（bpmTask 新审批任务 / bpmUrge 催办 / bpmCc 抄送 / apiAlert 接口调用失败 / collectAlert 采集死信） */
interface BpmWsMessage {
  type?: string;
  userName?: string;
  title?: string;
  error?: string;
}

const userStore = useAuthStore();
const webSocketStore = useWebSocketStore();
const { hasMenuPath } = useMenuGate();

const noticeCount = ref(0);
const approveCount = ref(0);
const pendingCount = ref(0);
const overdueCount = ref(0);

/** 有流程审批菜单才展示审批入口与角标计数 */
const showApprove = computed(() => hasMenuPath('/businessprocess'));

/**
 * 「我的待办」常显，与工作台 StatCards 的待办卡片口径一致：
 * 待办是登录用户自己的数据（后端按 user_name 隔离），不该因为角色没勾到
 * sys_menu 的 /todo 节点就从铃铛里消失；「待我审批」仍按流程菜单显隐。
 */

/**
 * 角标 = 未读通知 + 待我审批 + 逾期待办，但不含「未完成待办」总数：
 * 1) overdue 是 pending 的子集，两者都加进来会把同一条逾期待办算两次；
 * 2) 待办存量是用户自己记的备忘录，全部塞进角标会变成持续打扰；
 *    只有「已超时需要立即处理」的逾期部分值得用角标常驻打断用户。
 * 面板里仍完整展示「N 项未完成 · M 项逾期」，角标只承担其中要紧的部分。
 */
const count = computed(
  () => noticeCount.value + (showApprove.value ? approveCount.value : 0) + overdueCount.value,
);

/** 三个维度合成一个数字，hover 时分项说明，避免「X 条消息」把逾期待办说成消息 */
const badgeTitle = computed(() => {
  const parts = [`未读通知 ${noticeCount.value} 条`];
  if (showApprove.value) parts.push(`待我审批 ${approveCount.value} 项`);
  if (overdueCount.value > 0) parts.push(`逾期待办 ${overdueCount.value} 项`);
  return parts.join(' · ');
});

const url = {
  getNoticeCount: '/system/notice/getNoticeCount',
}

/** 展开面板会重复调用，失败时保留上一次计数，不要抛出未捕获的 Promise 异常 */
const getNoticeCount = async () => {
  try {
    const res = await getAction<{ count: number }>(url.getNoticeCount);
    if (res.code === 200) {
      noticeCount.value = res.data?.count ?? 0;
    }
  } catch {
    // 响应拦截器已统一提示
  }
};
getNoticeCount();

const getApproveCount = async () => {
  if (!showApprove.value) return;
  try {
    const res = await getTodoTasksApi({ pageNo: 1, pageSize: 1 });
    if (res.code === 200) {
      approveCount.value = res.data?.total ?? 0;
    }
  } catch {
    // 响应拦截器已统一提示
  }
};
getApproveCount();

/** 未完成 / 逾期数：走 /system/todo/count 一次取两个数，口径与服务端 overdue 派生一致 */
const getTodoCount = async () => {
  try {
    const data = await getTodoCountApi();
    if (data) {
      pendingCount.value = data.pending ?? 0;
      overdueCount.value = data.overdue ?? 0;
    }
  } catch {
    // 响应拦截器已统一提示，保留上一次计数即可
  }
};

/** 入口常显，初始化即取一次计数（与通知数、审批数一样在 setup 阶段发起） */
void getTodoCount();

/**
 * 逾期由 due_date 随时间自动产生，没有 WebSocket 推送；低频轮询让角标能自己
 * 从「0 项逾期」变成「N 项逾期」，而不是一直停在进入页面时的旧值。
 * 展开面板仍会立即刷新一次，用户点开时看到的始终是最新的。
 */
const todoCountTimer = window.setInterval(() => void getTodoCount(), 60_000);

/** 每次展开面板重新取数，保证在待办中心新增/完成/删除后回到这里看到的是最新值 */
const onOpenChange = (open: boolean) => {
  if (!open) return;
  void getNoticeCount();
  void getApproveCount();
  void getTodoCount();
};

const handleMessage = (data: unknown) => {
  // 直接读响应式 store 的当前用户名，不再手动解析 sessionStorage
  const currentUserName = userStore.getUserInfo()?.userName;
  // 工作流业务推送（对象载荷，与通知角标的数组载荷互不干扰）
  if (data && !Array.isArray(data)) {
    handleBpmMessage(data as BpmWsMessage);
    return;
  }
  if (!Array.isArray(data)) return;
  (data as WsNoticeItem[]).forEach((element) => {
    if (element.userName === currentUserName) {
      noticeCount.value = element.count ?? 0;
    }
  });
};

/** 工作流/接口推送 → 右下角实时提醒；新任务/催办同时刷新审批角标；接口告警用错误样式并停留更久 */
const handleBpmMessage = (payload: BpmWsMessage) => {
  const typeMap: Record<string, { title: string; isError?: boolean }> = {
    bpmTask: { title: '新的审批任务' },
    bpmUrge: { title: '审批催办' },
    bpmCc: { title: '抄送知会' },
    apiAlert: { title: '接口调用失败', isError: true },
    collectAlert: { title: '采集任务死信', isError: true },
  };
  const meta = payload.type ? typeMap[payload.type] : undefined;
  if (!meta) return;
  const show = meta.isError ? notification.error : notification.info;
  show({
    message: meta.title,
    description: payload.title || '',
    placement: 'bottomRight',
    duration: meta.isError ? 10 : 6,
  });
  if (!meta.isError) {
    getApproveCount();
  }
};

onMounted(() => {
  webSocketStore.createConnection(handleMessage);
});

onUnmounted(() => {
  window.clearInterval(todoCountTimer);
  // 组件卸载时不要关闭 WebSocket，让它保持连接
});

const goNoticeList = () => {
  router.push({ name: 'noticelist' });
};

const goTodo = () => {
  router.push('/businessprocess/todo');
};

const goMyTodo = () => {
  // 动态路由按菜单注入：角色没勾「待办事项」时 /todo 会落到 catch-all 404，给出明确提示而不是白屏
  const target = router.resolve('/todo');
  if (target.name === '404' || target.matched.length === 0) {
    notification.warning({
      message: '无法打开待办中心',
      description: '当前账号未开通「待办事项」菜单，请在角色管理中勾选后重试',
    });
    return;
  }
  router.push('/todo');
};
</script>

<style scoped>
.bell-wrap {
  display: inline-flex;
  align-items: center;
}

.icon {
  font-size: 20px;
  color: #8c8c8c;
  cursor: pointer;
  transition: color 0.3s;
}

.bell-wrap:hover .icon {
  color: var(--xc-primary);
}

.notice-menu {
  min-width: 180px;
}

.notice-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 4px;
  border-radius: 6px;
  cursor: pointer;
  transition: background-color 0.2s;
}

.notice-row:hover {
  background-color: rgba(22, 119, 255, 0.06);
}

.row-icon {
  font-size: 15px;
}

.notice-color {
  color: var(--xc-primary);
}

.approve-color {
  color: #fa8c16;
}

.todo-color {
  color: #52c41a;
}

.row-title {
  flex: 1;
  font-size: 13px;
}

.row-count {
  color: var(--xc-text-sub, rgba(0, 0, 0, 0.45));
  font-size: 12px;
  white-space: nowrap;
}

.overdue-text {
  color: #ff4d4f;
  font-weight: 500;
}
</style>
