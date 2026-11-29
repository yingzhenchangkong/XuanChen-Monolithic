<template>
  <div class="online-user">
    <!-- 在线概览：总数 / PC 终端 / 移动端（口径为全局在线会话数，不随下方搜索变化） -->
    <a-row :gutter="[16, 16]">
      <a-col :xs="24" :sm="8">
        <div class="stat-card">
          <span class="stat-card__icon" style="color: var(--xc-primary)">
            <UserOutlined />
          </span>
          <div class="stat-card__meta">
            <div class="stat-card__value">{{ stat.total }}</div>
            <div class="stat-card__label">当前在线总数</div>
          </div>
        </div>
      </a-col>
      <a-col :xs="24" :sm="8">
        <div class="stat-card">
          <span class="stat-card__icon" style="color: #52c41a">
            <DesktopOutlined />
          </span>
          <div class="stat-card__meta">
            <div class="stat-card__value">{{ stat.pc }}</div>
            <div class="stat-card__label">PC 终端</div>
          </div>
        </div>
      </a-col>
      <a-col :xs="24" :sm="8">
        <div class="stat-card">
          <span class="stat-card__icon" style="color: #fa8c16">
            <MobileOutlined />
          </span>
          <div class="stat-card__meta">
            <div class="stat-card__value">{{ stat.mobile }}</div>
            <div class="stat-card__label">移动端</div>
          </div>
        </div>
      </a-col>
    </a-row>

    <a-card class="table-card">
      <!-- 查询区域：左侧搜索，右侧自动刷新开关 + 手动刷新 -->
      <div class="query-bar">
        <div class="query-bar__form">
          <XCQueryForm :model-value="queryParams" :form-items="queryFormItems" @search="handleSearch"
            @reset="handleReset" />
        </div>
        <div class="query-bar__extra">
          <a-tooltip title="每 15 秒自动刷新一次（标签页切到后台时暂停）">
            <a-switch v-model:checked="autoRefresh" checked-children="自动刷新" un-checked-children="自动刷新" />
          </a-tooltip>
          <a-button :loading="refreshing" @click="handleRefresh">
            <template #icon>
              <ReloadOutlined />
            </template>刷新
          </a-button>
        </div>
      </div>

      <!-- 表格区域 -->
      <a-table :dataSource="dataSource" :columns="columns" :pagination="ipagination" :loading="loading" bordered
        rowKey="token" size="small">
        <template #bodyCell="{ column, record }">
          <template v-if="column.dataIndex === 'userName'">
            <span>{{ record.userName }}</span>
            <!-- 仅当前登录账号本人的会话显示标记 -->
            <a-tag v-if="record.userName && record.userName === currentUserName" color="green" class="self-tag">当前账号</a-tag>
          </template>
          <template v-else-if="column.dataIndex === 'deviceType'">
            <a-tag v-if="record.deviceType === 'PC'" color="blue">PC 终端</a-tag>
            <a-tag v-else-if="record.deviceType === '移动端'" color="orange">移动端</a-tag>
            <a-tag v-else>未知</a-tag>
          </template>
          <template v-else-if="column.dataIndex === 'operation'">
            <a-popconfirm title="确定强制退出吗？" placement="left" @confirm="() => handleForceLogout(record.token)">
              <a>
                <LogoutOutlined /> 强制退出
              </a>
            </a-popconfirm>
          </template>
        </template>
      </a-table>
    </a-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue';
import { message } from 'ant-design-vue';
import { DesktopOutlined, MobileOutlined, ReloadOutlined, UserOutlined } from '@ant-design/icons-vue';

import XCQueryForm from '@/components/xuanchen/XCQueryForm.vue';
import { useList } from '@/hooks/useList';
import { useAuthStore } from '@/stores';

import { columns, queryFormItems, queryParams } from './onlineuser.data';
import { OnlineUserApiUrl, forceLogout, getOnlineUserStat } from './onlineuser.api';
import type { OnlineUserStat } from './onlineuser.types';

/** 自动刷新间隔（秒） */
const AUTO_REFRESH_SECONDS = 15;

/** url */
const url = reactive({
  list: OnlineUserApiUrl.INDEX_LIST,
});

const {
  loadData,
  dataSource, loading, ipagination
} = useList({ url, queryParams });

/** 概览统计 */
const stat = reactive<OnlineUserStat>({ total: 0, pc: 0, mobile: 0, unknown: 0 });

/** 当前登录账号的用户名：用于给本人会话行加「当前账号」标记 */
const authStore = useAuthStore();
const currentUserName = computed(() => authStore.userInfo?.userName ?? '');

const loadStat = async () => {
  const res = await getOnlineUserStat();
  if (res.code === 200 && res.data) {
    Object.assign(stat, res.data);
  }
};

/** 列表 + 统计一起刷新（手动刷新、自动刷新、强制退出后共用） */
const refreshAll = async () => {
  await Promise.all([loadData(), loadStat()]);
};

/** 手动刷新按钮的 loading（与表格自身的 loading 分开，避免按钮一直转） */
const refreshing = ref(false);
const handleRefresh = async () => {
  if (refreshing.value) return;
  refreshing.value = true;
  try {
    await refreshAll();
  } finally {
    refreshing.value = false;
  }
};

/** 查询：回到第一页再请求（统计口径与搜索无关，无需重取） */
const handleSearch = () => {
  queryParams.pageNo = 1;
  ipagination.current = 1;
  loadData();
};

/** 重置：XCQueryForm 会把所有字段置为 undefined（含 pageNo/pageSize），这里恢复分页参数 */
const handleReset = () => {
  queryParams.userName = undefined;
  queryParams.pageNo = 1;
  queryParams.pageSize = ipagination.pageSize;
  ipagination.current = 1;
  loadData();
};

/** 自动刷新：进入页面默认开启，按固定间隔刷新；标签页不可见时跳过，避免后台空跑 */
const autoRefresh = ref(true);
let timer: ReturnType<typeof setInterval> | null = null;

const stopAutoRefresh = () => {
  if (timer !== null) {
    clearInterval(timer);
    timer = null;
  }
};

watch(autoRefresh, (enabled) => {
  stopAutoRefresh();
  if (!enabled) return;
  timer = setInterval(() => {
    if (document.visibilityState === 'hidden') return;
    refreshAll();
  }, AUTO_REFRESH_SECONDS * 1000);
}, { immediate: true }); // 默认开启，必须在初始化时就挂上定时器

onMounted(() => {
  refreshAll();
});

onBeforeUnmount(stopAutoRefresh);

/** 强制退出：会话被删除后总数会变，列表与统计一起刷新 */
const handleForceLogout = async (token: string) => {
  const res = await forceLogout(token);
  if (res.code === 200) {
    message.success(res.msg);
    refreshAll();
  } else {
    message.error(res.msg);
  }
};
</script>

<style scoped>
.stat-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 20px 24px;
  background: var(--xc-bg-container);
  border: 1px solid var(--xc-border);
  border-radius: 8px;
  transition: box-shadow 0.2s;
}

.stat-card:hover {
  box-shadow: 0 2px 8px rgb(0 0 0 / 6%);
}

.stat-card__icon {
  display: inline-flex;
  font-size: 30px;
  line-height: 1;
}

.stat-card__value {
  font-size: 26px;
  font-weight: 600;
  line-height: 1.2;
  color: var(--xc-text-main);
}

.stat-card__label {
  margin-top: 2px;
  font-size: 13px;
  color: var(--xc-text-sub);
}

.table-card {
  margin-top: 16px;
}

.self-tag {
  margin-right: 0;
  margin-left: 8px;
}

.query-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.query-bar__form {
  flex: 1 1 auto;
  min-width: 0;
}

.query-bar__extra {
  display: flex;
  align-items: center;
  gap: 12px;
  flex: 0 0 auto;
}
</style>
