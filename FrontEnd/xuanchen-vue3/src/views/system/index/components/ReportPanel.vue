<template>
  <a-card :bordered="false" title="报表管理">
    <template #extra>
      <a-button type="link" size="small" @click="goList">
        查看全部
        <ArrowRightOutlined />
      </a-button>
    </template>
    <a-spin :spinning="loading">
      <a-empty v-if="!reports.length" description="暂无报表" :image-style="{ height: '48px' }" />
      <div v-else class="report-list">
        <div v-for="report in reports" :key="report.id" class="report-item" @click="openReport(report)">
          <FileTextOutlined class="report-icon" />
          <div class="report-main">
            <a class="report-name" :title="report.reportName" @click.stop="openReport(report)">{{ report.reportName }}</a>
            <div class="report-desc" :title="report.remark || report.reportCode">
              {{ report.remark || report.reportCode }}
            </div>
          </div>
          <a-tag :color="statusColor(report.status)">{{ statusText(report.status) }}</a-tag>
        </div>
      </div>
    </a-spin>

    <!-- 点名称就地全屏查看报表内容，不跳列表页 -->
    <DashboardContentModal ref="contentRef">
      <ReportRender
        v-if="activeReport?.reportCode"
        :key="activeReport.reportCode"
        :report-code="activeReport.reportCode"
      />
      <a-empty v-else class="report-view-empty" description="该报表缺少编码，无法查看内容" />
    </DashboardContentModal>
  </a-card>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { getAction } from '@/utils/httpAction';
import { ReportApiUrl } from '@/views/report/report.api';
import type { ReportRecord } from '@/views/report/report.types';
import type { PageResult } from '@/types/api';
import ReportRender from '@/views/report/viewer/ReportRender.vue';
import DashboardContentModal from './DashboardContentModal.vue';
import { useMenuGate } from '../menuGate';

const { hasMenuPath } = useMenuGate();
const router = useRouter();

const loading = ref(false);
const reports = ref<ReportRecord[]>([]);
const contentRef = ref();
const activeReport = ref<ReportRecord | null>(null);

const visible = computed(() => hasMenuPath('/report'));

const statusText = (status: number | string | undefined) =>
  ({ 0: '草稿', 1: '已发布', 2: '停用' })[Number(status)] ?? '未知';

const statusColor = (status: number | string | undefined) =>
  ({ 0: 'default', 1: 'green', 2: 'red' })[Number(status)] ?? 'default';

const loadReports = async () => {
  loading.value = true;
  try {
    const res = await getAction<PageResult<ReportRecord>>(ReportApiUrl.INDEX_LIST, { pageNo: 1, pageSize: 5 });
    if (res.code === 200) {
      reports.value = res.data?.records ?? [];
    }
  } finally {
    loading.value = false;
  }
};

/** 点名称：全屏弹窗里直接渲染报表内容（含参数查询 / 导出 / 打印），不跳列表页 */
const openReport = (report: ReportRecord) => {
  activeReport.value = report;
  contentRef.value?.open(report.reportName || '报表查看');
};

const goList = () => {
  router.push('/report/list');
};

onMounted(() => {
  if (visible.value) {
    loadReports();
  }
});
</script>

<style lang="scss" scoped>
.report-list {
  display: flex;
  flex-direction: column;
}

.report-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 7px 0;
  border-bottom: 1px solid var(--xc-border);
  cursor: pointer;

  &:hover .report-name {
    color: var(--xc-primary);
  }

  &:last-child {
    border-bottom: none;
  }
}

.report-icon {
  flex-shrink: 0;
  font-size: 16px;
  color: var(--xc-primary);
}

.report-main {
  flex: 1;
  min-width: 0;
}

.report-name {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
  color: inherit;
  transition: color 0.2s;
}

.report-view-empty {
  margin: auto;
}

.report-desc {
  margin-top: 2px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--xc-text-sub);
  font-size: 12px;
}
</style>
