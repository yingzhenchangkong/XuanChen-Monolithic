<template>
  <a-modal v-model:open="visible" title="录入知识" :width="800" @ok="handleOk" :confirm-loading="saving"
    ok-text="保存并解析" destroy-on-close class="kb-text-modal">
    <a-form layout="vertical" style="margin-top: 12px">
      <a-form-item label="知识标题" required>
        <a-input v-model:value="form.title" placeholder="如：产品退货流程说明（留空则按时间自动命名）" :maxlength="100" show-count
          allow-clear />
      </a-form-item>
      <a-form-item label="知识正文" required>
        <XCRichTextEditor v-model="form.contentJson" preset="kb" placeholder="输入知识内容，支持标题、列表、加粗、代码块、图片等富文本格式" />
      </a-form-item>
      <a-alert type="info" show-icon
        message="保存时自动提取纯文本（保留标题/列表结构与图片说明，丢弃样式）入库并解析；图片文件仍可在文件中心查看。" />
    </a-form>
  </a-modal>
</template>

<script lang="ts" setup>
import { reactive, ref, watch } from 'vue';
import { message } from 'ant-design-vue';

import XCRichTextEditor from '@/components/xuanchen/rich/XCRichTextEditor.vue';
import { richJsonToPlainText } from '@/components/xuanchen/rich/richContent';
import { addDocTextApi } from '../knowledge.api';
import type { AiKbRecord } from '../knowledge.types';

const props = defineProps<{ kb: AiKbRecord | null }>();
const open = defineModel<boolean>('open', { default: false });
const emit = defineEmits<{ (e: 'saved'): void }>();

const visible = open;
const saving = ref(false);
const form = reactive({ title: '', contentJson: '' });

watch(visible, (val) => {
  if (val) {
    form.title = '';
    form.contentJson = '';
  }
});

const handleOk = async () => {
  if (!props.kb?.id) return;
  const plain = richJsonToPlainText(form.contentJson);
  if (!plain.trim()) {
    message.warning('请填写正文内容');
    return;
  }
  saving.value = true;
  try {
    const res = await addDocTextApi(props.kb.id, form.title.trim(), plain);
    if (res.code === 200) {
      message.success('录入成功，解析中');
      visible.value = false;
      emit('saved');
    } else {
      message.error(res.msg || '录入失败');
    }
  } finally {
    saving.value = false;
  }
};
</script>

<style scoped>
/* 弹窗内编辑器不需要通知页那么高，避免弹窗整体过长 */
:deep(.xc-rich-editor .tiptap) {
  min-height: 260px;
}
</style>
