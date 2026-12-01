<template>
  <XCListPage :url="url" :columns="columns" :query-form-items="queryFormItems" :query-params="queryParams"
    :buttons="{ export: true }" export-title="操作日志" :table-props="{ scroll: { x: 'max-content' } }"
    @search="handleSearch">
    <!-- 操作状态列 -->
    <template #bodyCell="{ column, record }">
      <template v-if="column.dataIndex === 'status'">
        <a-tag :color="statusMeta(record.status).color">{{ statusMeta(record.status).text }}</a-tag>
      </template>
      <!-- 请求URL列：单行截断，悬浮显示全文 -->
      <template v-else-if="column.dataIndex === 'requestUrl'">
        <a-tooltip v-if="record.requestUrl" :title="record.requestUrl" placement="topLeft" :overlay-style="{ maxWidth: '520px' }">
          <span class="param-cell">{{ record.requestUrl }}</span>
        </a-tooltip>
        <span v-else>—</span>
      </template>
      <!-- 请求参数列：列表单行省略，点击查看格式化全文 -->
      <template v-else-if="column.dataIndex === 'requestParams'">
        <a-tooltip v-if="record.requestParams" :title="record.requestParams" placement="topLeft" :overlay-style="{ maxWidth: '520px' }">
          <span class="param-cell param-click" @click="showParams(record as LogOperationRecord)">{{ record.requestParams }}</span>
        </a-tooltip>
        <span v-else>—</span>
      </template>
    </template>
  </XCListPage>

  <!-- 请求参数详情弹窗 -->
  <XCModal v-model:open="paramsVisible" :title="`请求参数 - ${paramsRecord?.userName_dictText || ''} ${paramsRecord?.operationTime || ''}`"
    :width="820" hide-footer destroy-on-close>
    <pre class="param-detail">{{ paramsFormatted }}</pre>
  </XCModal>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue';

import XCListPage from '@/components/xuanchen/XCListPage.vue';
import XCModal from '@/components/xuanchen/XCModal.vue';

import { queryParams, queryFormItems, columns } from './logoperation.data';
import { LogOperationApiUrl } from './logoperation.api';
import { getUserSelectOptions } from '@/views/system/account/account.api';
import { getDictSelect } from '@/views/system/dict/dict.api';
import type { LogOperationRecord } from './logoperation.types';

/** 列表接口 */
const url = reactive({
  list: LogOperationApiUrl.INDEX_LIST,
  exportExcel: LogOperationApiUrl.INDEX_EXPORT_EXCEL,
  exportExcelAsync: LogOperationApiUrl.INDEX_EXPORT_EXCEL_ASYNC,
});

/** 操作状态显示元信息（1=成功，其余=失败），集中维护避免模板内硬编码字面量 */
const statusMeta = (status: number): { text: string; color: string } =>
  status === 1 ? { text: '操作成功', color: 'green' } : { text: '操作失败', color: 'volcano' };

/** 请求参数详情弹窗 */
const paramsVisible = ref(false);
const paramsRecord = ref<LogOperationRecord | null>(null);
/** JSON 优先格式化展示，非 JSON 原样展示 */
const paramsFormatted = ref('');

const showParams = (record: LogOperationRecord) => {
  paramsRecord.value = record;
  const raw = record.requestParams || '';
  try {
    paramsFormatted.value = JSON.stringify(JSON.parse(raw), null, 2);
  } catch {
    paramsFormatted.value = raw;
  }
  paramsVisible.value = true;
};

/** 时间范围拆解为 beginTime / endTime；timeRange 由 useList 统一从请求参数中剔除 */
const handleSearch = () => {
  if (queryParams.timeRange.length > 0) {
    queryParams.beginTime = queryParams.timeRange[0];
    queryParams.endTime = queryParams.timeRange[1];
  }
}

/** 按字段名定位查询项，避免硬编码数组下标（调整表单顺序不会错位） */
const setFormOptions = (name: string, options: Awaited<ReturnType<typeof getUserSelectOptions>>) => {
  const item = queryFormItems.find((it) => it.name === name);
  if (item) item.options = options;
};
void getUserSelectOptions().then((options) => setFormOptions('userName', options));
void getDictSelect('succ_fail').then((options) => setFormOptions('status', options));
</script>

<style scoped>
/* 参数单元格：强制单行截断（scroll.x=max-content 时 antd ellipsis 不生效，必须用 CSS 限宽） */
.param-cell {
  display: block;
  max-width: 240px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 可点击但不用链接色：跟随正文颜色，悬浮变主题色提示可点 */
.param-click {
  cursor: pointer;
}

.param-click:hover {
  color: var(--ant-primary-color, #1677ff);
}

/* 详情弹窗：等宽字体 + 滚动，避免超长参数撑爆弹窗 */
.param-detail {
  max-height: 60vh;
  overflow: auto;
  margin: 0;
  padding: 12px;
  font-size: 12px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-all;
  background: rgba(127, 127, 127, 0.08);
  border-radius: 6px;
}
</style>
