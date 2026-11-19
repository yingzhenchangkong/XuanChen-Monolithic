<template>
  <XCListPage :url="url" :columns="columnsIndex" :query-form-items="queryFormItems" :query-params="queryParams"
    :buttons="{}">
    <!-- 工具栏：死信批量重放（P2 重放中心） -->
    <template #toolbar-prepend="{ loadData }">
      <a-popconfirm title="确定恢复全部死信任务并立即排一次？" @confirm="onReplayDead(loadData)">
        <a-button danger>
          <template #icon>
            <ThunderboltOutlined />
          </template>重放全部死信
        </a-button>
      </a-popconfirm>
    </template>

    <!-- 自定义渲染列（未命中的列由 a-table 回退默认文本渲染） -->
    <template #bodyCell="{ column, record, text }">
      <template v-if="column.dataIndex === 'enabled'">
        <a-tag :color="record.enabled === 1 ? 'green' : '#8c8c8c'">
          {{ record.enabled === 1 ? '启用' : '停用' }}
        </a-tag>
      </template>
      <template v-else-if="column.dataIndex === 'scheduleDesc'">
        {{ formatSchedule(record) }}
      </template>
      <template v-else-if="column.dataIndex === 'nextRunTime' || column.dataIndex === 'lastRunTime'">
        {{ formatTime(text) || '—' }}
      </template>
      <template v-else-if="column.dataIndex === 'lastStatus'">
        <a-tag :color="lastStatusColor(record.lastStatus)">{{ lastStatusText(record.lastStatus) }}</a-tag>
      </template>
      <template v-else-if="column.dataIndex === 'deadFlag'">
        <a-tag v-if="record.deadFlag === 1" color="red">死信</a-tag>
        <span v-else>—</span>
      </template>
    </template>

    <!-- 操作列：编辑 / 立即执行 / 启用停用 / 死信恢复（无新增删除：任务由 @XcJob 注册） -->
    <template #operation="{ record, handleEdit, loadData }">
      <a @click="handleEdit(record)">
        <EditOutlined /> 编辑
      </a>
      <a-divider type="vertical" />
      <a-popconfirm title="确定立即执行一次？（不打乱既定节奏）" placement="left" @confirm="onRun(record, loadData)">
        <a>
          <PlayCircleOutlined /> 立即执行
        </a>
      </a-popconfirm>
      <a-divider type="vertical" />
      <a-popconfirm
        :title="record.enabled === 1
          ? '确定停用该任务？停用后调度器不再触发（已在执行的不中断）'
          : (record.deadFlag === 1
            ? '该任务处于死信状态，启用后还需点击「恢复」才会执行。确定启用？'
            : '确定启用该任务？将按 cron 重新计算下次执行时间')"
        placement="left" @confirm="onToggle(record, loadData)">
        <a :style="{ color: record.enabled === 1 ? '#8c8c8c' : '#52c41a' }">
          <PoweroffOutlined v-if="record.enabled === 1" />
          <CheckCircleOutlined v-else />
          {{ record.enabled === 1 ? '停用' : '启用' }}
        </a>
      </a-popconfirm>
      <template v-if="record.deadFlag === 1">
        <a-divider type="vertical" />
        <a-popconfirm title="确定恢复该死信任务？（清空失败计数并立即排一次）" placement="left"
          @confirm="onResume(record, loadData)">
          <a style="color: red;">
            <RedoOutlined /> 恢复
          </a>
        </a-popconfirm>
      </template>
    </template>

    <!-- 弹窗区域 -->
    <template #modals="{ operationTitle, setOperationRef, loadData }">
      <EditModal :operation-title="operationTitle" :ref="setOperationRef" @childOK="loadData" />
    </template>
  </XCListPage>
</template>

<script setup lang="ts">
import { reactive } from 'vue';
import { message } from 'ant-design-vue';
import { EditOutlined, PlayCircleOutlined, RedoOutlined, ThunderboltOutlined, PoweroffOutlined, CheckCircleOutlined } from '@ant-design/icons-vue';

import XCListPage from '@/components/xuanchen/XCListPage.vue';
import EditModal from './modal/EditModal.vue';

import { JobApiUrl, runJobApi, resumeJobApi, replayDeadApi, toggleJobApi } from './job.api';
import {
  queryParams, queryFormItems, columnsIndex,
  formatTime, formatSchedule, lastStatusText, lastStatusColor,
} from './job.data';

/** 列表接口（任务由代码注册，仅列表 + 编辑/触发/恢复） */
const url = reactive({
  list: JobApiUrl.INDEX_LIST,
});

/** 手动触发 */
const onRun = async (record: any, loadData: () => void) => {
  try {
    const res = await runJobApi(record.jobCode);
    if (res.code === 200) {
      message.success(res.msg || '已触发执行');
      loadData();
    } else {
      message.error(res.msg || '触发失败');
    }
  } catch {
    // 已由响应拦截器统一提示
  }
};

/** 启用 / 停用（enabled=1 启用，0 停用；启用时后端按 cron 重算 next_run_time） */
const onToggle = async (record: any, loadData: () => void) => {
  const next = record.enabled === 1 ? 0 : 1;
  try {
    const res = await toggleJobApi(record.jobCode, next);
    if (res.code === 200) {
      message.success(res.msg || (next === 1 ? '已启用' : '已停用'));
      loadData();
    } else {
      message.error(res.msg || '操作失败');
    }
  } catch {
    // 已由响应拦截器统一提示
  }
};

/** 死信恢复 */
const onResume = async (record: any, loadData: () => void) => {
  try {
    const res = await resumeJobApi(record.jobCode);
    if (res.code === 200) {
      message.success(res.msg || '已恢复');
      loadData();
    } else {
      message.error(res.msg || '恢复失败');
    }
  } catch {
    // 已由响应拦截器统一提示
  }
};

/** 死信批量重放（P2 重放中心） */
const onReplayDead = async (loadData: () => void) => {
  try {
    const res = await replayDeadApi();
    if (res.code === 200) {
      message.success(res.msg || '已恢复');
      loadData();
    } else {
      message.error(res.msg || '重放失败');
    }
  } catch {
    // 已由响应拦截器统一提示
  }
};
</script>
