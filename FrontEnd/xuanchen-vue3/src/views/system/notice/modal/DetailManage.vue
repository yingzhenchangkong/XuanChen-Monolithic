<template>
  <a-modal v-model:open="visible" title="详情" :width="1000">
    <template #footer>
      <a-button @click="handleCancel">关闭</a-button>
    </template>
    <a-spin :spinning="loading">
      <a-typography>
        <a-typography-title :level="4" style="text-align: center;">{{ model.title }}</a-typography-title>
        <a-typography-paragraph type="success">发布人：{{ model.createName }} <span style="float: right;">创建时间：{{
          model.createTime
        }}</span></a-typography-paragraph>
      </a-typography>
      <a-descriptions :column="2" size="small" bordered style="margin-bottom: 12px">
        <a-descriptions-item label="状态">{{ rich?.statusName || '—' }}</a-descriptions-item>
        <a-descriptions-item label="发布方式">{{ rich?.publishType === 2 ? '定时发布' : '立即发布' }}</a-descriptions-item>
        <a-descriptions-item label="定时发布时间">{{ rich?.publishTime || '—' }}</a-descriptions-item>
        <a-descriptions-item label="接收范围">{{ rich?.targetSummary || '—' }}</a-descriptions-item>
      </a-descriptions>
      <a-typography>
        <a-typography-paragraph>
          <XCRichContentView :html="rich?.html" :nodes="rich?.nodes" />
        </a-typography-paragraph>
      </a-typography>
    </a-spin>
  </a-modal>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue';
import { message } from 'ant-design-vue';
import { detailManageApi } from '../notice.api';
import type { NoticeManageRecord, NoticeDetailVO } from '../notice.types';
import XCRichContentView from '@/components/xuanchen/rich/XCRichContentView.vue';

const visible = ref(false);
const loading = ref(false);
const rich = ref<NoticeDetailVO | null>(null);
const model = reactive({
  title: '',
  createName: '' as string | undefined,
  createTime: '' as string | undefined,
})

const detail = async (records: NoticeManageRecord) => {
  visible.value = true;
  model.title = records.title;
  model.createName = records.createName;
  model.createTime = records.createTime;
  rich.value = null;
  loading.value = true;
  try {
    const res = await detailManageApi(records.id);
    if (res.code === 200 && res.data) {
      rich.value = res.data;
    } else {
      message.error(res.msg || '通知内容加载失败');
    }
  } catch {
    // 响应拦截器已统一提示
  } finally {
    loading.value = false;
  }
}

const handleCancel = () => {
  visible.value = false;
};

defineExpose({
  detail
})
</script>
