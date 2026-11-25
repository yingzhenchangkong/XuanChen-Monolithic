<template>
  <a-modal v-model:open="visible" :title="operationTitle" :width="680" @ok="handleOk" :confirm-loading="loading">
    <a-form ref="formRef" :model="formState" :label-col="{ span: 4 }" :wrapper-col="{ span: 19 }">
      <a-form-item label="模板名称" name="templateName" :rules="[{ required: true, message: '请输入模板名称' }]">
        <a-input v-model:value="formState.templateName" placeholder="如：简洁速答 / 严谨审计" :maxlength="100" />
      </a-form-item>
      <a-form-item label="用途说明" name="templateDesc">
        <a-input v-model:value="formState.templateDesc" placeholder="选填，便于识别该模板的适用场景" :maxlength="500" />
      </a-form-item>
      <a-form-item label="角色设定" name="promptContent"
        :rules="[{ required: true, message: '请输入角色设定内容' }]"
        extra="仅覆盖系统提示词的角色设定首段；RAG 引用规则（编号标注、资料来源、防编造）由系统固定拼接，不在此处配置">
        <a-textarea v-model:value="formState.promptContent" placeholder="如：你是萱晨管理系统的智能助手，用简体中文回答…"
          :rows="6" :maxlength="2000" show-count />
      </a-form-item>
    </a-form>
  </a-modal>
</template>

<script lang="ts" setup>
import { reactive, ref } from 'vue';
import { message } from 'ant-design-vue';
import type { FormInstance } from 'ant-design-vue';

import { saveTemplateApi } from '../prompt.api';

const visible = ref(false);
const loading = ref(false);
const operationTitle = ref('新增模板');
const formRef = ref<FormInstance>();

const formState = reactive({
  id: '',
  templateName: '',
  templateDesc: '',
  promptContent: '',
});

const isEdit = ref(false);

const add = () => {
  isEdit.value = false;
  operationTitle.value = '新增模板';
  Object.assign(formState, { id: '', templateName: '', templateDesc: '', promptContent: '' });
  visible.value = true;
};

const edit = (record: Record<string, any>) => {
  isEdit.value = true;
  operationTitle.value = '编辑模板';
  Object.assign(formState, {
    id: record.id,
    templateName: record.templateName,
    templateDesc: record.templateDesc ?? '',
    promptContent: record.promptContent ?? '',
  });
  visible.value = true;
};

const handleOk = async () => {
  await formRef.value?.validate();
  loading.value = true;
  try {
    const res = await saveTemplateApi({
      id: formState.id || undefined,
      templateName: formState.templateName.trim(),
      templateDesc: formState.templateDesc || undefined,
      promptContent: formState.promptContent.trim(),
    });
    if (res.code === 200) {
      message.success(res.msg || '保存成功');
      visible.value = false;
      emit('childOK');
    } else {
      message.error(res.msg || '保存失败');
    }
  } finally {
    loading.value = false;
  }
};

const emit = defineEmits<{ (e: 'childOK'): void }>();

defineExpose({ add, edit });
</script>
