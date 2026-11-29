<template>
  <a-card :bordered="false">
    <template #title>
      <div class="panel-head">
        <span class="panel-icon" style="color: var(--xc-primary); background-color: var(--xc-primary-bg);">
          <BellOutlined />
        </span>
        <span class="panel-name">未读公告</span>
        <span class="panel-count" style="color: var(--xc-primary);">{{ count ?? 0 }}</span>
      </div>
    </template>
    <template #extra>
      <a-space>
        <a-button type="link" size="small" @click="goToList">
          查看全部
          <ArrowRightOutlined />
        </a-button>
        <a-button type="link" size="small" @click="emit('refresh')">
          <ReloadOutlined />
          刷新
        </a-button>
      </a-space>
    </template>
    <a-empty v-if="!visibleNotices.length" description="暂无未读公告" :image-style="{ height: '48px' }" />
    <div v-else class="notice-list">
      <div v-for="notice in visibleNotices" :key="notice.noticeStatusId" class="notice-item">
        <div class="notice-main">
          <a class="notice-title notice-title-link" :title="notice.title" @click="handleOpenDetail(notice)">{{ notice.title }}</a>
          <div class="notice-time">{{ notice.createTime }}</div>
        </div>
        <a-popconfirm title="标记为已读？" ok-text="标记" cancel-text="取消" @confirm="handleSetRead(notice)">
          <a-button type="link" size="small">已读</a-button>
        </a-popconfirm>
      </div>
    </div>

    <!-- 公告详情：标记已读由本组件在点击瞬间完成，弹窗只展示正文；关闭后再兜底刷新 -->
    <Detail ref="refDetail" :auto-read="false" @childOK="handleDetailClosed" />
  </a-card>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { useRouter } from 'vue-router';
import { message } from 'ant-design-vue';
import Detail from '@/views/system/notice/modal/Detail.vue';
import { setNoticeReadApi } from '../index.api';
import type { DashboardNotice } from '../index.types';

const props = defineProps<{
  notices?: DashboardNotice[];
  /** 未读总数（合并自指标卡） */
  count?: number;
}>();

/** 工作台面板只展示前 4 条，数量仍显示接口返回的总数 */
const visibleNotices = computed(() => (props.notices ?? []).slice(0, 4));

const emit = defineEmits<{
  (e: 'refresh'): void;
}>();

const router = useRouter();

const goToList = () => {
  router.push('/notice/list');
};

/** 复用「我的通知」详情弹窗：只负责正文渲染，标记已读由本组件负责 */
const refDetail = ref();
/** 标记已读请求进行中：避免快速连点 / 与「已读」按钮重复提交 */
const marking = ref(false);

/**
 * 点标题看正文：先弹窗，再立即标记已读并刷新汇总。
 * 原先依赖 Detail.vue 内部异步标已读 + 关闭弹窗才 @childOK 刷新，
 * 标记失败会被静默吞掉，且弹窗显示期间列表状态一直不变。
 */
const handleOpenDetail = async (notice: DashboardNotice) => {
  refDetail.value?.detail({
    id: notice.id,
    title: notice.title,
    noticeStatusId: notice.noticeStatusId,
    createTime: notice.createTime,
  });
  if (marking.value || !notice.noticeStatusId) return;
  marking.value = true;
  try {
    const ok = await setNoticeReadApi(notice.noticeStatusId);
    if (ok) {
      emit('refresh');
    } else {
      message.error('标记已读失败，请重试');
    }
  } catch {
    message.error('标记已读失败，请重试');
  } finally {
    marking.value = false;
  }
};

/** 关闭详情时刷新汇总：refresh=true 会绕过 60s 缓存，数量与列表同步减一 */
const handleDetailClosed = () => {
  emit('refresh');
};

const handleSetRead = async (notice: DashboardNotice) => {
  if (marking.value) return;
  marking.value = true;
  try {
    const ok = await setNoticeReadApi(notice.noticeStatusId);
    if (ok) {
      message.success('已标记为已读');
      emit('refresh');
    } else {
      message.error('操作失败，请重试');
    }
  } finally {
    marking.value = false;
  }
};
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

.notice-list {
  display: flex;
  flex-direction: column;
}

.notice-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  /* 与待办 / 审批 / 报表等面板的列表项保持同一节奏，避免行内条目错位 */
  padding: 7px 0;
  border-bottom: 1px solid var(--xc-border);

  &:last-child {
    border-bottom: none;
  }
}

.notice-main {
  flex: 1;
  min-width: 0;
}

.notice-title {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
}

/* 标题即详情入口：平时保持正文色，hover 才提示可点 */
.notice-title-link {
  color: inherit;
  cursor: pointer;
  transition: color 0.2s;

  &:hover {
    color: var(--xc-primary);
  }
}

.notice-time {
  margin-top: 2px;
  color: var(--xc-text-sub);
  font-size: 12px;
}
</style>
