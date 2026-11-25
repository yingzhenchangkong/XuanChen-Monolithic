<template>
  <!-- 右上 X / ESC / 遮罩关闭同样要走 handleCancel，否则详情已标记已读但列表不刷新 -->
  <a-modal v-model:open="visible" title="详情" :width="1000" @cancel="handleCancel">
    <template #footer>
      <a-button @click="handleCancel">关闭</a-button>
    </template>
    <a-spin :spinning="loading">
      <a-typography>
        <a-typography-title :level="4" style="text-align: center;">{{ model.title }}</a-typography-title>
        <!-- 列表行未必带发布人（如工作台未读公告），优先用详情接口返回的真实姓名 -->
        <a-typography-paragraph type="success">发布人：{{ rich?.createName || model.createName }} <span style="float: right;">发布时间：{{
          model.createTime
        }}</span></a-typography-paragraph>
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
import { setReadApi, detailApi } from '../notice.api';
import type { NoticeModel, NoticeDetailVO } from '../notice.types';
import XCRichContentView from '@/components/xuanchen/rich/XCRichContentView.vue';

/**
 * autoRead：打开时是否由弹窗自己标记已读。
 * 默认 true 保持「我的通知 / 工作台未读公告」等调用方的原行为；
 * 工作日历需要在点击瞬间就标记 + 立即刷新状态，故传 false 由父组件负责。
 */
const props = withDefaults(defineProps<{ autoRead?: boolean }>(), { autoRead: true });

const emit = defineEmits(['childOK']);
const visible = ref(false);
const loading = ref(false);
const rich = ref<NoticeDetailVO | null>(null);
const model = reactive<NoticeModel>({
  id: '',
  title: '',
  noticeStatusId: '',
})

const detail = async (records: NoticeModel) => {
  visible.value = true;
  model.title = records.title;
  model.createName = records.createName;
  model.createTime = records.createTime;
  rich.value = null;
  loading.value = true;
  try {
    // 列表不再回 HTML 全文，正文改走带归属校验的详情接口
    const res = await detailApi(records.id);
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
  // 标记已读由调用方决定：工作日历在点击瞬间自行标记并即时刷新状态，
  // 这里跳过可避免重复请求；其余页面（我的通知 / 工作台未读公告）保持原行为。
  if (props.autoRead) {
    try {
      await setReadApi(records.noticeStatusId);
    } catch {
      // 已读标记失败不阻断阅读
    }
  }
}

const handleCancel = () => {
  visible.value = false;
  emit('childOK');
};

defineExpose({
  detail
})
</script>
