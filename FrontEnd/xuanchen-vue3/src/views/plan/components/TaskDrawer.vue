<template>
  <a-drawer v-model:open="visible" :title="model.id ? '编辑任务' : '新增任务'" :width="640"
    :destroy-on-close="true" @close="onClose">
    <a-form layout="vertical" :model="model" :rules="rules" ref="formRef">
      <a-row :gutter="12">
        <a-col :span="12">
          <a-form-item name="taskName" label="任务名称">
            <a-input v-model:value="model.taskName" placeholder="请输入任务名称" allowClear />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item name="taskType" label="任务类型">
            <a-select v-model:value="model.taskType" :options="taskTypeOptions" />
          </a-form-item>
        </a-col>
      </a-row>
      <a-row :gutter="12">
        <a-col :span="12">
          <a-form-item name="parentId" label="上级任务">
            <a-select v-model:value="model.parentId" :options="parentOptions" allowClear placeholder="不选则为根任务" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item name="priority" label="优先级">
            <a-select v-model:value="model.priority" :options="priorityOptions" />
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
        <a-col :span="12">
          <a-form-item name="progress" label="进度（%）">
            <a-input-number v-model:value="model.progress" :min="0" :max="100" style="width: 100%" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item name="sortNo" label="排序号">
            <a-input-number v-model:value="model.sortNo" :min="0" style="width: 100%" />
          </a-form-item>
        </a-col>
      </a-row>
      <a-row :gutter="12">
        <a-col :span="24">
          <a-form-item name="assigneeUserName" label="负责人">
            <a-select v-model:value="model.assigneeUserName" :options="assigneeOptions"
              placeholder="请选择负责人" allowClear showSearch option-filter-prop="label" />
          </a-form-item>
        </a-col>
      </a-row>
    </a-form>

    <template #footer>
      <div style="display: flex; justify-content: space-between">
        <a-popconfirm v-if="model.id" title="确定删除该任务吗？" @confirm="handleDelete">
          <a-button danger>删除任务</a-button>
        </a-popconfirm>
        <span v-else></span>
        <a-space>
          <a-button @click="visible = false">取消</a-button>
          <a-button type="primary" :loading="saving" @click="handleSave">保存</a-button>
        </a-space>
      </div>
    </template>
  </a-drawer>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue';
import dayjs from 'dayjs';
import type { Rule } from 'ant-design-vue/es/form';
import { message } from 'ant-design-vue';
import { priorityOptions, taskTypeOptions, accountOptions, loadAccountOptions } from '../plan.data';
import { deleteTask, saveTask } from '../plan.api';
import type { GanttTaskData, TaskFormModel } from '../plan.types';

const props = defineProps<{
  projectId: string;
  tasks: GanttTaskData[];
}>();
const emit = defineEmits<{
  (e: 'saved'): void;
  (e: 'deleted'): void;
}>();

const visible = ref(false);
const saving = ref(false);
const formRef = ref();

const empty = (): TaskFormModel => ({
  id: '', projectId: props.projectId, parentId: '', taskName: '', taskType: 1,
  startDate: dayjs().format('YYYY-MM-DD'), endDate: dayjs().add(2, 'day').format('YYYY-MM-DD'),
  duration: 3, progress: 0, assigneeUserName: undefined, priority: 2, sortNo: 0, status: 1,
});
const model = reactive<TaskFormModel>(empty());

const parentOptions = computed(() => props.tasks
  .filter((t) => t.id !== model.id)
  .map((t) => ({ label: t.taskName, value: t.id })));

const assigneeOptions = computed(() => accountOptions.value);

const rules: Record<string, Rule[]> = {
  taskName: [{ required: true, message: '请输入任务名称', trigger: 'blur' }],
  startDate: [{ required: true, message: '请选择开始日期', trigger: 'change' }],
  endDate: [{ required: true, message: '请选择结束日期', trigger: 'change' }],
};

const reset = (data: Partial<TaskFormModel>) => {
  Object.keys(model).forEach((key) => delete (model as Record<string, unknown>)[key]);
  Object.assign(model, empty(), data);
};

const open = (task?: GanttTaskData) => {
  visible.value = true;
  formRef.value?.resetFields();
  reset(task ? { ...task, parentId: task.parentId ?? '' } : {});
  void loadAccountOptions().catch(() => {});
};

const onClose = () => formRef.value?.resetFields();

const handleSave = async () => {
  await formRef.value.validate();
  const start = dayjs(model.startDate);
  const end = dayjs(model.endDate);
  if (end.isBefore(start)) {
    message.error('结束日期不能早于开始日期');
    return;
  }
  const payload: Partial<GanttTaskData> = {
    ...model,
    projectId: props.projectId,
    parentId: model.parentId || undefined,
    duration: end.diff(start, 'day') + 1,
  };
  saving.value = true;
  try {
    const res = await saveTask(payload);
    if (res.code !== 200) {
      message.error(res.msg);
      return;
    }
    message.success('任务已保存');
    visible.value = false;
    emit('saved');
  } finally {
    saving.value = false;
  }
};

const handleDelete = async () => {
  if (!model.id) return;
  const res = await deleteTask(model.id);
  if (res.code !== 200) {
    message.error(res.msg);
    return;
  }
  message.success(res.msg);
  visible.value = false;
  emit('deleted');
};

defineExpose({ open });
</script>
