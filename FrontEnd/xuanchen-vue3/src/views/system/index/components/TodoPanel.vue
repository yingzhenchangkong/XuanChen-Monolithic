<template>
  <a-card :bordered="false">
    <template #title>
      <div class="panel-head">
        <span class="panel-icon" style="color: #0f6e56; background-color: #e1f5ee;">
          <CarryOutOutlined />
        </span>
        <span class="panel-name">我的待办</span>
        <span class="panel-count" style="color: #0f6e56;">{{ count ?? 0 }}</span>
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
        <a-button type="primary" size="small" @click="openAdd">
          <PlusOutlined />
          新增
        </a-button>
      </a-space>
    </template>
    <a-empty v-if="!visibleTodos.length" description="暂无待办，点右上角新增" :image-style="{ height: '48px' }" />
    <div v-else class="todo-list">
      <div v-for="todo in visibleTodos" :key="todo.id" class="todo-item">
        <!-- 左侧标签竖排：待办类型在上、优先级在下（历史数据无类型时显示占位符，保持两行对齐） -->
        <div class="todo-tags">
          <a-tag :color="todoTypeColor(todo.todoType)" class="type-tag">{{ todoTypeText(todo.todoType) }}</a-tag>
          <a-tag :color="priorityColor(todo.priority)" class="priority-tag">{{ priorityText(todo.priority) }}</a-tag>
        </div>
        <div class="todo-main">
          <div class="todo-title" :title="todo.title">{{ todo.title }}</div>
          <div class="todo-meta">
            <template v-if="todo.dueDate">
              <span :class="{ 'overdue-text': todo.overdue }">截止：{{ todo.dueDate }}</span>
              <a-tag v-if="todo.overdue" color="red" class="overdue-tag">已逾期</a-tag>
            </template>
            <span v-else>创建：{{ todo.createTime }}</span>
          </div>
        </div>
        <!-- 右侧操作竖排：完成 / 编辑 / 删除 -->
        <div class="todo-actions">
          <a-tooltip title="完成">
            <a-button type="text" size="small" style="color: #52c41a;" @click="handleFinish(todo)">
              <CheckCircleOutlined />
            </a-button>
          </a-tooltip>
          <a-tooltip title="编辑">
            <a-button type="text" size="small" @click="openEdit(todo)">
              <EditOutlined />
            </a-button>
          </a-tooltip>
          <a-popconfirm title="确定删除该待办？" ok-text="删除" cancel-text="取消" @confirm="handleDelete(todo)">
            <a-button type="text" size="small" danger>
              <DeleteOutlined />
            </a-button>
          </a-popconfirm>
        </div>
      </div>
    </div>

    <XCModal v-model:open="modalOpen" :title="editingId ? '编辑待办' : '新增待办'" :width="480" ok-text="保存" cancel-text="取消" @ok="handleSave">
      <a-form ref="formRef" :model="form" :rules="rules" :label-col="{ span: 5 }" :wrapper-col="{ span: 17 }">
        <a-form-item label="待办类型" name="todoType">
          <a-select v-model:value="form.todoType" :options="todoTypeOptions" placeholder="请选择待办类型" />
        </a-form-item>
        <a-form-item label="待办事项" name="title">
          <a-textarea v-model:value="form.title" placeholder="请输入待办事项" :rows="2" :maxlength="200" allow-clear />
        </a-form-item>
        <a-form-item label="优先级" name="priority">
          <a-radio-group v-model:value="form.priority">
            <a-radio v-for="opt in TODO_PRIORITY_OPTIONS" :key="opt.value" :value="opt.value">{{ opt.label }}</a-radio>
          </a-radio-group>
        </a-form-item>
        <a-form-item label="截止时间" name="dueDate">
          <a-date-picker
            v-model:value="form.dueDate"
            show-time
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="请选择截止时间（选填）"
            style="width: 100%;"
          />
        </a-form-item>
      </a-form>
    </XCModal>
  </a-card>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { message } from 'ant-design-vue';
import type { FormInstance, Rule } from 'ant-design-vue/es/form';
import XCModal from '@/components/xuanchen/XCModal.vue';
import { addTodoApi, deleteTodoApi, editTodoApi, finishTodoApi } from '../index.api';
import { priorityColor, priorityText, TODO_PRIORITY_OPTIONS } from '../index.data';
import { todoTypeColor, todoTypeText, todoTypeOptions, loadTodoTypeOptions } from '@/views/system/todo/todo.data';
import type { DashboardTodo, TodoSaveParams } from '../index.types';

const props = defineProps<{
  todos?: DashboardTodo[];
  /** 未完成总数（合并自指标卡） */
  count?: number;
}>();

/** 工作台面板只展示前 4 条，数量仍显示接口返回的总数 */
const visibleTodos = computed(() => (props.todos ?? []).slice(0, 4));

const emit = defineEmits<{
  (e: 'refresh'): void;
}>();

const router = useRouter();

const goToList = () => {
  router.push('/todo');
};

const modalOpen = ref(false);
const submitting = ref(false);
const editingId = ref<string | null>(null);
const formRef = ref<FormInstance | null>(null);

const defaultForm = () => ({
  title: '',
  todoType: 'personal',
  priority: 2,
  dueDate: '',
});
const form = reactive(defaultForm());

const rules: Record<string, Rule[]> = {
  todoType: [{ required: true, whitespace: true, message: '请选择待办类型', trigger: 'change' }],
  title: [{ required: true, whitespace: true, message: '请输入待办事项', trigger: 'blur' }],
};

const openAdd = () => {
  editingId.value = null;
  Object.assign(form, defaultForm());
  formRef.value?.resetFields();
  void loadTodoTypeOptions();
  modalOpen.value = true;
};

const openEdit = (todo: DashboardTodo) => {
  formRef.value?.resetFields();
  editingId.value = todo.id;
  form.title = todo.title;
  form.todoType = todo.todoType ?? '';
  form.priority = todo.priority ?? 2;
  form.dueDate = todo.dueDate ?? '';
  modalOpen.value = true;
};

const handleSave = async () => {
  if (submitting.value) return;
  try {
    await formRef.value?.validate();
  } catch {
    return;
  }
  submitting.value = true;
  try {
    const params: TodoSaveParams = {
      title: form.title.trim(),
      todoType: form.todoType,
      priority: form.priority,
      dueDate: form.dueDate || null,
    };
    const ok = editingId.value
      ? await editTodoApi({ ...params, id: editingId.value })
      : await addTodoApi(params);
    if (ok) {
      message.success(editingId.value ? '修改成功' : '添加成功');
      modalOpen.value = false;
      emit('refresh');
    } else {
      message.error('保存失败，请重试');
    }
  } finally {
    submitting.value = false;
  }
};

const handleFinish = async (todo: DashboardTodo) => {
  const ok = await finishTodoApi(todo.id);
  if (ok) {
    message.success('已完成');
    emit('refresh');
  } else {
    message.error('操作失败，请重试');
  }
};

const handleDelete = async (todo: DashboardTodo) => {
  const ok = await deleteTodoApi(todo.id);
  if (ok) {
    message.success('删除成功');
    emit('refresh');
  } else {
    message.error('删除失败，请重试');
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

.todo-list {
  display: flex;
  flex-direction: column;
}

.todo-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 7px 0;
  border-bottom: 1px solid var(--xc-border);

  &:last-child {
    border-bottom: none;
  }
}

/* 待办类型在上、优先级在下：竖排两行，腾出横向空间给标题 */
.todo-tags {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  justify-content: center;
  flex-shrink: 0;
  gap: 2px;
}

.priority-tag,
.type-tag {
  flex-shrink: 0;
  margin: 0;
  padding: 0 4px;
  font-size: 11px;
  line-height: 18px;
}

/* 完成 / 编辑 / 删除竖排，按钮压成紧凑图标条，避免行高被撑得过高 */
.todo-actions {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;

  :deep(.ant-btn) {
    width: 22px;
    height: 20px;
    min-width: 22px;
    padding: 0;
    font-size: 13px;
    line-height: 1;
  }
}

.todo-main {
  flex: 1;
  min-width: 0;
}

.todo-title {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
}

.todo-meta {
  margin-top: 2px;
  color: var(--xc-text-sub);
  font-size: 12px;

  .overdue-text {
    color: #ff4d4f;
  }

  .overdue-tag {
    margin-inline-end: 0;
    margin-left: 6px;
    padding: 0 4px;
    font-size: 11px;
    line-height: 16px;
  }
}
</style>
