<template>
  <XCModal v-model:open="visible" :title="operationTitle" :width="640" :show-fullscreen-btn="false" @ok="handleOk">
    <a-form layout="vertical" :model="model" :rules="rules" ref="formRef" autoComplete="off" class="modal-form-style">
      <a-row :gutter="12">
        <a-col :span="12">
          <a-form-item name="projectCode" label="项目编号">
            <a-input v-model:value="model.projectCode" placeholder="如 PRJ-001" allowClear :disabled="codeDisabled" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item name="projectName" label="项目名称">
            <a-input v-model:value="model.projectName" placeholder="请输入项目名称" allowClear />
          </a-form-item>
        </a-col>
      </a-row>
      <a-row :gutter="12">
        <a-col :span="12">
          <a-form-item name="ownerUserName" label="负责人">
            <a-select v-model:value="model.ownerUserName" :options="ownerOptions"
              placeholder="请选择负责人" allowClear showSearch option-filter-prop="label" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item name="status" label="状态">
            <a-select v-model:value="model.status" :options="statusOptions" />
          </a-form-item>
        </a-col>
      </a-row>
      <a-row :gutter="12">
        <a-col :span="12">
          <a-form-item name="startDate" label="开始日期">
            <a-date-picker v-model:value="model.startDate" value-format="YYYY-MM-DD" style="width: 100%" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item name="endDate" label="结束日期">
            <a-date-picker v-model:value="model.endDate" value-format="YYYY-MM-DD" style="width: 100%" />
          </a-form-item>
        </a-col>
      </a-row>
      <a-row :gutter="12">
        <a-col :span="24">
          <a-form-item name="description" label="项目说明">
            <a-textarea v-model:value="model.description" :rows="3" placeholder="选填" allowClear />
          </a-form-item>
        </a-col>
      </a-row>
    </a-form>
  </XCModal>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue';
import type { Rule } from 'ant-design-vue/es/form';
import { message } from 'ant-design-vue';
import XCModal from '@/components/xuanchen/XCModal.vue';
import { saveProject } from '../plan.api';
import { accountOptions, loadAccountOptions } from '../plan.data';
import type { GanttProject } from '../plan.types';

defineProps({
  operationTitle: { type: String, default: '编辑' },
});

const emit = defineEmits(['childOK']);
const visible = ref(false);
const codeDisabled = ref(false);
const formRef = ref();
const statusOptions = [
  { label: '进行中', value: 1 },
  { label: '已完成', value: 2 },
  { label: '已归档', value: 3 },
];

const ownerOptions = computed(() => accountOptions.value);

const empty = (): GanttProject => ({
  id: '', projectCode: '', projectName: '', ownerUserName: undefined,
  startDate: '', endDate: '', description: '', status: 1,
});
const model = reactive<GanttProject>(empty());

const rules: Record<string, Rule[]> = {
  projectCode: [{ required: true, message: '请输入项目编号', trigger: 'blur' }],
  projectName: [{ required: true, message: '请输入项目名称', trigger: 'blur' }],
};

const reset = (data: GanttProject) => {
  Object.keys(model).forEach((key) => delete (model as Record<string, unknown>)[key]);
  Object.assign(model, empty(), data);
};

const add = () => {
  visible.value = true;
  codeDisabled.value = false;
  formRef.value?.resetFields();
  reset(empty());
  void loadAccountOptions().catch(() => {});
};

const edit = (record: GanttProject) => {
  visible.value = true;
  codeDisabled.value = true;
  formRef.value?.resetFields();
  reset(record);
  void loadAccountOptions().catch(() => {});
};

const handleOk = async () => {
  await formRef.value.validate();
  try {
    const res = await saveProject(model);
    if (res.code !== 200) {
      message.error(res.msg);
      return;
    }
    message.success(res.msg);
    emit('childOK');
    visible.value = false;
  } catch {
    // 校验失败或请求异常，已由表单 / 响应拦截器统一提示
  }
};

defineExpose({ add, edit });
</script>
