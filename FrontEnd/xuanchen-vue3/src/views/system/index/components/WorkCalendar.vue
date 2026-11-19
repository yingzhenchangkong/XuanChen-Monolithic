<template>
  <a-card title="工作日历" class="cal-card" :body-style="{ padding: '12px 16px 16px' }">
    <div class="cal-layout">
      <!-- 左：mini 月历（格子下方按类型打彩色圆点） -->
      <div class="cal-left">
        <a-calendar
          v-model:value="selectedDate"
          :fullscreen="false"
          @select="handleSelect"
          @panel-change="handlePanelChange"
        >
          <template #dateCellRender="{ current }">
            <div v-if="dayMap.has(current.format('YYYY-MM-DD'))" class="mini-dots">
              <span
                v-for="t in dayTypes(current.format('YYYY-MM-DD'))"
                :key="t"
                class="mini-dot"
                :class="`dot-${t}`"
              />
            </div>
          </template>
        </a-calendar>
      </div>

      <!-- 右：当日明细（我的待办 / 通知公告 / 待我审批） -->
      <div class="cal-right">
        <div class="day-head">
          <span class="day-head-title">{{ selectedDate.format('M月D日') }} 事项</span>
          <a-space>
            <a-button type="link" size="small" @click="reloadAll">
              <ReloadOutlined />
              刷新
            </a-button>
            <!-- 新增待办：截止时间预填当前选中日期 -->
            <a-button type="link" size="small" @click="openAdd">
              <PlusOutlined />
              新增待办
            </a-button>
          </a-space>
        </div>

        <div class="right-scroll">
          <!-- 我的待办：勾选完成 / 恢复 + 编辑 / 删除 -->
          <div class="sec">
            <div class="sec-head">
              <span class="sec-dot dot-todo" />
              <span class="sec-title">我的待办</span>
              <span class="sec-count">{{ todoItems.length }} 项</span>
            </div>
            <div v-if="todoItems.length" class="sec-list">
              <div v-for="item in todoItems" :key="item.id" class="sec-row">
                <a-checkbox :checked="item.status === 1" @change="toggleTodo(item)" />
                <span class="sec-text" :class="{ 'item-done': item.status === 1 }" :title="item.title">{{ item.title }}</span>
                <a-tag :color="priorityColor(item.priority)" class="sec-tag">{{ priorityText(item.priority) }}</a-tag>
                <a-tag v-if="item.todoType" :color="todoTypeColor(item.todoType)" class="sec-tag">{{ todoTypeText(item.todoType) }}</a-tag>
                <span v-if="item.status === 0 && item.overdue === 1" class="sec-overdue">已逾期</span>
                <a-space :size="0" class="sec-ops">
                  <a-tooltip title="编辑">
                    <a-button type="text" size="small" @click="openEdit(item)">
                      <EditOutlined />
                    </a-button>
                  </a-tooltip>
                  <a-popconfirm title="确定删除该待办？" ok-text="删除" cancel-text="取消" @confirm="removeTodo(item)">
                    <a-button type="text" size="small" danger>
                      <DeleteOutlined />
                    </a-button>
                  </a-popconfirm>
                </a-space>
              </div>
            </div>
            <div v-else class="sec-empty">当天暂无待办</div>
          </div>

          <!-- 通知公告：标题点开正文并自动标记已读；未读可点「已读」，已读参考审批已办结样式（灰点 / 删除线 / 已读标签） -->
          <div class="sec">
            <div class="sec-head">
              <span class="sec-dot dot-notice" />
              <span class="sec-title">通知公告</span>
              <span class="sec-count">{{ noticeItems.length }} 条</span>
              <a class="sec-link sec-head-link" @click="goNotice">查看全部</a>
            </div>
            <div v-if="noticeItems.length" class="sec-list">
              <div v-for="item in noticeItems" :key="item.id" class="sec-row">
                <a-badge :status="item.status === 0 ? 'error' : 'default'" />
                <a
                  class="sec-text"
                  :class="{ 'item-done': item.status === 1 }"
                  :title="item.title"
                  @click="openNoticeDetail(item)"
                >{{ item.title }}</a>
                <a-tag v-if="item.status === 1" color="default" class="sec-tag">已读</a-tag>
                <a-popconfirm
                  v-if="item.status === 0"
                  title="标记为已读？"
                  ok-text="标记"
                  cancel-text="取消"
                  @confirm="markRead(item)"
                >
                  <a class="sec-link">已读</a>
                </a-popconfirm>
              </div>
            </div>
            <div v-else class="sec-empty">当天暂无公告</div>
          </div>

          <!-- 待我审批：待处理的可就地审批；已办结的仍留在当天，只读查看申请详情 -->
          <div class="sec">
            <div class="sec-head">
              <span class="sec-dot dot-approve" />
              <span class="sec-title">待我审批</span>
              <span class="sec-count">{{ approveItems.length }} 项</span>
              <a class="sec-link sec-head-link" @click="goApprove">查看全部</a>
            </div>
            <div v-if="approveItems.length" class="sec-list">
              <div v-for="item in approveItems" :key="item.id" class="sec-row">
                <a-badge :status="item.status === 1 ? 'processing' : 'default'" />
                <a
                  class="sec-text"
                  :class="{ 'item-done': item.status !== 1 }"
                  :title="item.title"
                  @click="openApproval(item)"
                >{{ item.title || '（无业务摘要）' }}</a>
                <a-tag v-if="item.nodeName" color="geekblue" class="sec-tag">{{ item.nodeName }}</a-tag>
                <a-tag v-if="item.status !== 1" :color="approveStatusColor(item)" class="sec-tag">
                  {{ approveStatusText(item) }}
                </a-tag>
              </div>
            </div>
            <div v-else class="sec-empty">当天暂无审批事项</div>
          </div>
        </div>
      </div>
    </div>

    <!-- 新增 / 编辑待办弹窗（截止时间预填选中日期） -->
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

    <!-- 公告详情：标记已读由本组件在点击瞬间完成，弹窗只负责展示正文；关闭后再兜底重查 -->
    <Detail ref="refDetail" :auto-read="false" @childOK="reloadAll" />

    <!-- 审批界面：待处理=审批（同意 / 驳回 / 转办），已办结=只读申请详情；处理完立即重查当月数据 -->
    <BpmApprovalModal
      v-if="activeApprove"
      :key="activeApprove.id"
      ref="approvalRef"
      :mode="activeApprove.status === 1 ? 'approve' : 'view'"
      :task-id="activeApprove.id"
      :task-node-name="activeApprove.nodeName"
      @handled="reloadAll"
    />
  </a-card>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref } from 'vue';
import type { Dayjs } from 'dayjs';
import dayjs from 'dayjs';
import { message } from 'ant-design-vue';
import type { FormInstance, Rule } from 'ant-design-vue/es/form';
import router from '@/router';
import XCModal from '@/components/xuanchen/XCModal.vue';
import Detail from '@/views/system/notice/modal/Detail.vue';
import BpmApprovalModal from '@/components/xuanchen/businessprocess/BpmApprovalModal.vue';
import {
  getCalendarApi, finishTodoApi, reopenTodoApi, setNoticeReadApi,
  addTodoApi, editTodoApi, deleteTodoApi,
} from '../index.api';
import { priorityColor, priorityText, TODO_PRIORITY_OPTIONS } from '../index.data';
import { todoTypeColor, todoTypeText, todoTypeOptions, loadTodoTypeOptions } from '@/views/system/todo/todo.data';
import type { DashboardCalendarItem, TodoSaveParams } from '../index.types';

const emit = defineEmits<{ refresh: [] }>();

/** 公告详情弹窗（标记已读由本组件负责，弹窗只展示正文） */
const refDetail = ref();
/** 正在标记已读的公告状态行 id：避免快速连点时重复提交 */
const readingIds = ref<Set<string>>(new Set());
/** 就地审批弹窗：当前任务用 id 作 key，切换任务时组件状态重置 */
const approvalRef = ref();
const activeApprove = ref<DashboardCalendarItem | null>(null);

/** 当前面板月份的全部事项（操作后整月重查，口径始终与服务端一致） */
const items = ref<DashboardCalendarItem[]>([]);
const selectedDate = ref<Dayjs>(dayjs());

/** 按标点日期分组：待办=截止日期，审批=任务生成日期，公告=发布日期 */
const dayMap = computed(() => {
  const map = new Map<string, DashboardCalendarItem[]>();
  for (const item of items.value) {
    const list = map.get(item.date) ?? [];
    list.push(item);
    map.set(item.date, list);
  }
  return map;
});

/** 某天出现的事项类型（去重，mini 月历格下打彩色圆点） */
const dayTypes = (date: string): string[] => {
  const list = dayMap.value.get(date);
  if (!list) return [];
  const order = ['todo', 'approve', 'notice'];
  return order.filter((t) => list.some((i) => i.type === t));
};

const byType = (type: string) =>
  (dayMap.value.get(selectedDate.value.format('YYYY-MM-DD')) ?? []).filter((i) => i.type === type);

const todoItems = computed(() => byType('todo'));
const noticeItems = computed(() => byType('notice'));
/** 审批事项含已办结：流程结束后仍留在任务生成当天（bpm_task.status 1待处理 2已处理 3已作废 4已转办） */
const approveItems = computed(() => byType('approve'));

const approveStatusText = (item: DashboardCalendarItem) => {
  if (item.status === 3) return '已作废';
  if (item.status === 4) return '已转办';
  if (item.status === 2) {
    if (item.result === 1) return '已同意';
    if (item.result === 2) return '已驳回';
    return '已处理';
  }
  return '';
};

const approveStatusColor = (item: DashboardCalendarItem) => {
  if (item.status === 3) return 'default';
  if (item.status === 4) return 'orange';
  if (item.result === 1) return 'green';
  if (item.result === 2) return 'red';
  return 'blue';
};

const loadData = async (month: string) => {
  items.value = await getCalendarApi(month);
};

const handleSelect = (date: Dayjs) => {
  // 点选日期可能跨月（mini 月历点年月也会触发），面板月份跟随并重查
  selectedDate.value = date;
  loadData(date.format('YYYY-MM'));
};

const handlePanelChange = (date: Dayjs) => {
  loadData(date.format('YYYY-MM'));
};

/** 操作后统一收口：整月重查 + 联动工作台汇总（公告未读数/待办数） */
const reloadAll = async () => {
  await loadData(selectedDate.value.format('YYYY-MM'));
  emit('refresh');
};

/** 待办勾选：未完成 -> 完成；已完成 -> 恢复 */
const toggleTodo = async (item: DashboardCalendarItem) => {
  const ok = item.status === 0 ? await finishTodoApi(item.id) : await reopenTodoApi(item.id);
  if (ok) {
    message.success(item.status === 0 ? '已完成！' : '已恢复！');
    await reloadAll();
  } else {
    message.error(item.status === 0 ? '完成失败' : '恢复失败');
  }
};

/** 公告标记已读（复用 sys_notice_status 主键） */
const markRead = async (item: DashboardCalendarItem) => {
  if (!item.noticeStatusId) return;
  const ok = await setNoticeReadApi(item.noticeStatusId);
  if (ok) {
    message.success('已标记为已读');
    await reloadAll();
  } else {
    message.error('操作失败，请重试');
  }
};

/**
 * 公告标题：点击瞬间就标记已读并即时刷新状态，弹窗只负责展示正文。
 * 原先依赖 Detail.vue 内部异步标已读 + 关闭弹窗才 @childOK 刷新，
 * 会出现「弹窗都显示了，红点/未读数还是未读」且失败被静默吞掉。
 */
const openNoticeDetail = async (item: DashboardCalendarItem) => {
  // 先展示正文，不等待网络请求
  refDetail.value?.detail({
    id: item.id,
    title: item.title,
    noticeStatusId: item.noticeStatusId ?? '',
    createTime: item.date,
  });
  const statusId = item.noticeStatusId;
  if (item.status === 1 || !statusId || readingIds.value.has(statusId)) return;
  readingIds.value.add(statusId);
  let ok = false;
  try {
    ok = await setNoticeReadApi(statusId);
  } catch {
    // 响应拦截器已统一提示
  } finally {
    readingIds.value.delete(statusId);
  }
  if (!ok) {
    message.error('标记已读失败，请重试');
    return;
  }
  // 本地即时反馈：红点变灰、隐藏「已读」快捷入口，无需等关闭弹窗
  item.status = 1;
  // 与服务端对齐并重查整月，同时联动工作台汇总（未读公告数 / 列表同步减一）
  await reloadAll();
};

/** 审批标题：待处理就地审批，已办结只读查看；instanceId 由日历接口返回（需后端重启生效） */
const openApproval = async (item: DashboardCalendarItem) => {
  if (!item.instanceId) {
    message.warning('未取到该任务的流程实例信息，请点「查看全部」到待办列表查看');
    return;
  }
  activeApprove.value = item;
  await nextTick();
  approvalRef.value?.open(undefined, item.instanceId);
};

const goApprove = () => {
  router.push('/businessprocess/todo');
};

const goNotice = () => {
  router.push('/notice/list');
};

/* ---------- 待办新增 / 编辑 / 删除（截止时间预填选中日期） ---------- */

const modalOpen = ref(false);
const submitting = ref(false);
const editingId = ref<string | null>(null);
const formRef = ref<FormInstance | null>(null);

const defaultForm = (dueDate = '') => ({
  title: '',
  todoType: 'personal',
  priority: 2,
  dueDate,
});
const form = reactive(defaultForm());

const rules: Record<string, Rule[]> = {
  todoType: [{ required: true, whitespace: true, message: '请选择待办类型', trigger: 'change' }],
  title: [{ required: true, whitespace: true, message: '请输入待办事项', trigger: 'blur' }],
};

const openAdd = () => {
  editingId.value = null;
  Object.assign(form, defaultForm(`${selectedDate.value.format('YYYY-MM-DD')} 18:00:00`));
  formRef.value?.resetFields();
  void loadTodoTypeOptions();
  modalOpen.value = true;
};

const openEdit = (item: DashboardCalendarItem) => {
  formRef.value?.resetFields();
  editingId.value = item.id;
  form.title = item.title;
  form.todoType = item.todoType ?? '';
  form.priority = item.priority ?? 2;
  form.dueDate = item.date ? `${item.date} 18:00:00` : '';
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
      await reloadAll();
    } else {
      message.error('保存失败，请重试');
    }
  } finally {
    submitting.value = false;
  }
};

const removeTodo = async (item: DashboardCalendarItem) => {
  const ok = await deleteTodoApi(item.id);
  if (ok) {
    message.success('删除成功');
    await reloadAll();
  } else {
    message.error('删除失败，请重试');
  }
};

/** 供工作台在审批完成后主动重查当月数据（审批段含已办结任务，状态变化后要同步刷新） */
defineExpose({
  reload: () => loadData(selectedDate.value.format('YYYY-MM')),
});

onMounted(() => {
  loadData(selectedDate.value.format('YYYY-MM'));
});
</script>

<style lang="scss" scoped>
.cal-layout {
  display: flex;
  gap: 16px;
  align-items: stretch;
}

.cal-left {
  flex: 1 1 0;
  min-width: 0;
}

.cal-right {
  flex: 2 1 0;
  min-width: 0;
  border-left: 1px solid #f0f0f0;
  padding-left: 16px;
  display: flex;
  flex-direction: column;
}

.day-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.day-head-title {
  font-weight: 600;
  font-size: 14px;
}

.right-scroll {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
  overflow-y: auto;
  max-height: 300px;
}

.sec {
  border: 1px solid #f0f0f0;
  border-radius: 8px;
  padding: 8px 10px;
}

.sec-head {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 4px;
}

.sec-dot {
  flex: none;
  width: 8px;
  height: 8px;
  border-radius: 50%;
}

.dot-todo {
  background-color: #fa8c16;
}

.dot-approve {
  background-color: var(--xc-primary);
}

.dot-notice {
  background-color: #52c41a;
}

.sec-title {
  font-weight: 600;
  font-size: 13px;
}

.sec-count {
  color: var(--xc-text-sub);
  font-size: 12px;
}

.sec-list {
  display: flex;
  flex-direction: column;
}

.sec-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 5px 0;
  border-bottom: 1px solid var(--xc-border);

  &:last-child {
    border-bottom: none;
  }
}

.sec-text {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
}

.item-done {
  text-decoration: line-through;
  color: var(--xc-text-muted);
}

.sec-tag {
  flex: none;
  margin-inline-end: 0;
}

.sec-overdue {
  flex: none;
  color: #ff4d4f;
  font-size: 12px;
}

.sec-ops {
  flex: none;
}

.sec-link {
  flex: none;
  font-size: 13px;
}

/* 分组头部的「查看全部」靠右，与面板头部的入口保持一致 */
.sec-head-link {
  margin-left: auto;
  font-size: 12px;
  color: var(--xc-primary);
}

/* 可点标题（公告 / 审批）：平时保持正文色，hover 提示可点 */
a.sec-text {
  cursor: pointer;
  transition: color 0.2s;

  &:hover {
    color: var(--xc-primary);
  }
}

.sec-empty {
  color: var(--xc-text-muted);
  font-size: 12px;
  padding: 4px 0 6px;
}

/* mini 月历样式微调 */
.cal-left :deep(.ant-picker-calendar) {
  .ant-picker-calendar-header {
    padding-bottom: 8px;
  }

  /* 隐藏 月/年 模式切换，只留年月下拉 */
  .ant-radio-group {
    display: none;
  }
}

.mini-dots {
  display: flex;
  justify-content: center;
  gap: 3px;
  height: 6px;
}

.mini-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
}
</style>
