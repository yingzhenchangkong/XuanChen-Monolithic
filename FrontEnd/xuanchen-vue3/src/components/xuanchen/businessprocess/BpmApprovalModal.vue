<template>
  <XCModal v-model:open="visible" :title="title" :width="1080" @ok="handleOk"
    :ok-text="mode === 'approve' ? '同意' : '关闭'">
    <div class="bpm-approval-body">
      <!-- 左侧：单据信息 + 流程图 -->
      <div class="bpm-approval-left">
        <a-descriptions :column="2" size="small" bordered class="bpm-approval-info">
          <a-descriptions-item label="申请摘要" :span="2">{{ instance?.businessSummary || '-' }}</a-descriptions-item>
          <a-descriptions-item label="流程名称">{{ instance?.definitionName || '-' }}</a-descriptions-item>
          <a-descriptions-item label="发起人">{{ instance?.applyUserName || instance?.applyUser || '-' }}</a-descriptions-item>
          <a-descriptions-item label="发起时间">{{ instance?.createTime || '-' }}</a-descriptions-item>
          <a-descriptions-item label="当前状态">
            <a-tag :color="instanceStatusColor(instance?.status)">{{ instanceStatusText(instance?.status) }}</a-tag>
          </a-descriptions-item>
        </a-descriptions>

        <div v-if="normalEntries.length" class="bpm-approval-form">
          <h4>申请内容</h4>
          <a-descriptions :column="2" size="small">
            <a-descriptions-item v-for="entry in normalEntries" :key="entry[0]" :label="entry[0]">
              {{ entry[1] }}
            </a-descriptions-item>
          </a-descriptions>
        </div>

        <div v-if="richEntries.length" class="bpm-approval-form">
          <div v-for="entry in richEntries" :key="entry[0]" class="bpm-approval-rich">
            <h4>{{ entry[0] }}</h4>
            <XCRichContentView :html="richTextToHtml(String(entry[1]))" class="bpm-approval-rich-body" />
          </div>
        </div>

        <div v-if="fileEntries.length" class="bpm-approval-form">
          <h4>申请文件</h4>
          <div class="bpm-approval-files">
            <a-tag v-for="file in fileEntries" :key="file.id" class="bpm-approval-file">
              <a @click="openFilePreview(file)">{{ file.name }}</a>
            </a-tag>
          </div>
        </div>

        <h4 class="bpm-approval-diagram-title">流程图</h4>
        <div class="bpm-approval-diagram">
          <BpmnPreview :bpmn-xml="bpmnXml" :current-keys="currentKeys" :passed-keys="passedKeys" />
        </div>
      </div>

      <!-- 右侧：审批意见输入 / 时间线 -->
      <div class="bpm-approval-right">
        <template v-if="mode === 'approve'">
          <h4>审批意见</h4>
          <a-textarea v-model:value="opinion" placeholder="请输入审批意见（驳回时必填）" :rows="4" :maxlength="500" />
          <div class="bpm-reject-row">
            <a-select v-model:value="rejectTarget" style="width: 100%; margin-bottom: 8px"
              placeholder="驳回方式：默认办结" allowClear :options="rejectOptions" />
            <a-popconfirm :title="rejectTarget ? '确定驳回至该节点重审吗？' : '确定驳回该申请吗？驳回后流程整体办结。'"
              @confirm="handleReject">
              <a-button danger block :loading="rejecting">驳 回</a-button>
            </a-popconfirm>
            <a-button class="bpm-transfer-btn" @click="openTransfer">
              <SendOutlined /> 转办
            </a-button>
          </div>
        </template>
        <h4>审批记录</h4>
        <a-timeline class="bpm-approval-timeline">
          <a-timeline-item v-for="record in records" :key="record.id"
            :color="recordActionColor(record.action)">
            <div class="bpm-record-line">
              <b>{{ recordActionText(record.action) }}</b>
              <span class="bpm-record-user">{{ record.operatorName || record.operator }}</span>
            </div>
            <div class="bpm-record-sub">
              {{ record.nodeName ? `节点：${record.nodeName}　` : '' }}{{ record.createTime }}
            </div>
            <div v-if="record.opinion" class="bpm-record-opinion">{{ record.opinion }}</div>
          </a-timeline-item>
        </a-timeline>
      </div>
    </div>

    <!-- 转办弹窗 -->
    <a-modal v-model:open="transferOpen" title="转办" ok-text="确认转办" :confirm-loading="transferring"
      :width="420" @ok="handleTransferOk">
      <a-form layout="vertical">
        <a-form-item label="被转办人" required>
          <a-select v-model:value="transferUser" show-search option-filter-prop="label" :options="userOptions"
            placeholder="请选择被转办人" />
        </a-form-item>
        <a-form-item label="转办说明">
          <a-textarea v-model:value="transferOpinion" :rows="3" :maxlength="200"
            placeholder="选填，将随转办记录留痕" />
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 文件预览：走审批业务侧接口（文件 ID 白名单 + 审批身份校验），不要求审批人成为文件协作者 -->
    <XCFilePreviewModal v-model:open="previewOpen" :file-id="previewFile?.id || ''"
      :file-name="previewFile?.name || ''" :fetch-url="fetchPreviewUrl" :fetch-text="fetchPreviewText"
      :fetch-office-config="fetchPreviewOfficeConfig" />
  </XCModal>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { message } from 'ant-design-vue';
import { SendOutlined } from '@ant-design/icons-vue';

import XCModal from '@/components/xuanchen/XCModal.vue';
import XCFilePreviewModal from '@/components/xuanchen/XCFilePreviewModal.vue';
import XCRichContentView from '@/components/xuanchen/rich/XCRichContentView.vue';
import { generateHTML } from '@tiptap/core';
import { parseDoc } from '@/components/xuanchen/rich/richContent';
import { buildExtensions } from '@/components/xuanchen/rich/presets';
import BpmnPreview from '@/components/xuanchen/businessprocess/BpmnPreview.vue';
import {
  approveTaskApi, getDiagramStateApi, getInstanceFileOfficeConfigApi, getInstanceFileTextApi,
  getInstanceFileViewUrlApi, getInstanceRecordsApi, getRejectTargetsApi,
  getUserOptionsApi, rejectTaskApi, rejectTaskToNodeApi, transferTaskApi,
} from '@/views/businessprocess/businessprocess.api';
import type { BpmUserOption, FormFileItem } from '@/views/businessprocess/businessprocess.types';
import { useSettingsStore } from '@/stores';
import {
  instanceStatusColor, instanceStatusText, recordActionColor, recordActionText,
} from '@/views/businessprocess/businessprocess.data';
import type {
  BpmInstanceRecord, BpmRecordItem, BpmRejectTarget,
} from '@/views/businessprocess/businessprocess.types';

const props = defineProps<{
  /** approve=审批（含同意/驳回），view=只读查看 */
  mode: 'approve' | 'view';
  taskId?: string;
  instanceId?: string;
  taskNodeName?: string;
}>();

const emit = defineEmits(['handled']);

const title = computed(() =>
  props.mode === 'approve' ? `审批：${props.taskNodeName || '处理任务'}` : '申请详情');

const visible = ref(false);
const opinion = ref('');
const rejecting = ref(false);
const instance = ref<BpmInstanceRecord | null>(null);
const records = ref<BpmRecordItem[]>([]);
const bpmnXml = ref('');
const currentKeys = ref<string[]>([]);
const passedKeys = ref<string[]>([]);

/** 驳回方式：''=办结；否则为驳回目标节点 key */
const rejectTarget = ref('');
const rejectTargets = ref<BpmRejectTarget[]>([]);
const rejectOptions = computed(() => [
  { label: '办结（终止流程）', value: '' },
  ...rejectTargets.value.map((t) => ({ label: `驳回到节点：${t.nodeName}`, value: t.nodeKey })),
]);

/** 转办 */
const transferOpen = ref(false);
const transferring = ref(false);
const transferUser = ref<string | undefined>(undefined);
const transferOpinion = ref('');
const userOptions = ref<Array<{ label: string; value: string }>>([]);

const formEntries = computed<Array<[string, unknown]>>(() => {
  try {
    const raw = (instance.value as any)?.formData;
    if (!raw) return [];
    const obj = typeof raw === 'string' ? JSON.parse(raw) : raw;
    return Object.entries(obj ?? {});
  } catch {
    return [];
  }
});

/** formData 里的文件字段值形如 {id,name}（数组或单值），与后端文件白名单提取规则一致 */
interface ApprovalFile extends FormFileItem {
  field: string;
}

const isFileItem = (value: unknown): value is FormFileItem => {
  if (!value || typeof value !== 'object') return false;
  const obj = value as Record<string, unknown>;
  return obj.id != null && obj.name != null;
};

const fileEntries = computed<ApprovalFile[]>(() => {
  const result: ApprovalFile[] = [];
  for (const [key, value] of formEntries.value) {
    for (const item of Array.isArray(value) ? value : [value]) {
      if (isFileItem(item)) {
        result.push({ id: String(item.id), name: String(item.name), field: key });
      }
    }
  }
  return result;
});
const fileKeys = computed(() => new Set(fileEntries.value.map((f) => f.field)));

/** 富文本值是 TipTap JSON 字符串（type=doc），与普通文本区分渲染 */
const isRichTextValue = (value: unknown): boolean => {
  if (typeof value !== 'string' || !value.trim().startsWith('{')) return false;
  try {
    return JSON.parse(value)?.type === 'doc';
  } catch {
    return false;
  }
};

const richEntries = computed(() => formEntries.value.filter(([, value]) => isRichTextValue(value)));
const richKeys = computed(() => new Set(richEntries.value.map(([key]) => key)));
const normalEntries = computed(() => formEntries.value.filter(([key]) =>
  !fileKeys.value.has(key) && !richKeys.value.has(key)));

/** TipTap JSON → 净化后的只读 HTML */
const richTextToHtml = (json: string): string => {
  try {
    return generateHTML(parseDoc(json), buildExtensions('notice'));
  } catch {
    return '';
  }
};

/** 文件预览：取数全部走业务侧接口，注入到共享预览组件 */
const settingsStore = useSettingsStore();
const previewOpen = ref(false);
const previewFile = ref<ApprovalFile | null>(null);
const openFilePreview = (file: ApprovalFile) => {
  previewFile.value = file;
  previewOpen.value = true;
};
const fetchPreviewUrl = (fileId: string, inline: boolean) =>
  getInstanceFileViewUrlApi(instance.value?.id || '', fileId, inline);
const fetchPreviewText = (fileId: string, charset?: string) =>
  getInstanceFileTextApi(instance.value?.id || '', fileId, charset);
const fetchPreviewOfficeConfig = (fileId: string) =>
  getInstanceFileOfficeConfigApi(instance.value?.id || '', fileId, settingsStore.themeKey);

const open = async (instanceRow?: BpmInstanceRecord, instanceIdOverride?: string) => {
  visible.value = true;
  previewOpen.value = false;
  previewFile.value = null;
  opinion.value = '';
  records.value = [];
  bpmnXml.value = '';
  currentKeys.value = [];
  passedKeys.value = [];
  rejectTarget.value = '';
  const targetId = instanceIdOverride || instanceRow?.id;
  if (!targetId) return;
  try {
    const detail = await getInstanceRecordsApi(targetId);
    instance.value = detail.instance;
    records.value = detail.records ?? [];
  } catch (e: any) {
    message.error(e?.message || '加载审批详情失败');
  }
  try {
    const state = await getDiagramStateApi(targetId);
    bpmnXml.value = state.bpmnXml ?? '';
    currentKeys.value = state.currentNodeKey ? [state.currentNodeKey] : (state.pendingNodeKeys ?? []);
    passedKeys.value = state.passedNodeKeys ?? [];
  } catch (e: any) {
    message.error(e?.message || '加载流程图状态失败');
  }
  if (props.mode === 'approve' && props.taskId) {
    try {
      rejectTargets.value = await getRejectTargetsApi(props.taskId);
    } catch {
      rejectTargets.value = []; // 拉取失败不阻塞弹窗，仅无法选节点驳回
    }
  }
};

const handleOk = async () => {
  if (props.mode !== 'approve' || !props.taskId) {
    visible.value = false;
    return;
  }
  const res = await approveTaskApi(props.taskId, opinion.value.trim());
  if (res.code !== 200) {
    message.error(res.msg || '审批失败');
    return Promise.reject();
  }
  message.success(res.msg || '审批通过！');
  visible.value = false;
  emit('handled');
};

const handleReject = async () => {
  if (props.mode !== 'approve' || !props.taskId) return;
  if (!opinion.value.trim()) {
    message.warning('驳回必须填写审批意见');
    return;
  }
  rejecting.value = true;
  try {
    const res = rejectTarget.value
      ? await rejectTaskToNodeApi(props.taskId, rejectTarget.value, opinion.value.trim())
      : await rejectTaskApi(props.taskId, opinion.value.trim());
    if (res.code !== 200) {
      message.error(res.msg || '驳回失败');
      return;
    }
    message.success(rejectTarget.value ? '已驳回至指定节点' : '已驳回');
    visible.value = false;
    emit('handled');
  } finally {
    rejecting.value = false;
  }
};

const openTransfer = async () => {
  transferUser.value = undefined;
  transferOpinion.value = '';
  transferOpen.value = true;
  if (!userOptions.value.length) {
    try {
      const users = await getUserOptionsApi();
      userOptions.value = users.map((u) => ({ label: `${u.nickName}（${u.userName}）`, value: u.userName }));
    } catch (e: any) {
      message.error(e?.message || '加载用户列表失败');
    }
  }
};

const handleTransferOk = async () => {
  if (!props.taskId) return;
  if (!transferUser.value) {
    message.warning('请选择被转办人');
    return Promise.reject();
  }
  transferring.value = true;
  try {
    const res = await transferTaskApi(props.taskId, transferUser.value, transferOpinion.value.trim());
    if (res.code !== 200) {
      message.error(res.msg || '转办失败');
      return;
    }
    message.success('转办成功');
    transferOpen.value = false;
    visible.value = false;
    emit('handled');
  } finally {
    transferring.value = false;
  }
};

defineExpose({ open });
</script>

<style scoped>
.bpm-approval-body {
  display: flex;
  gap: 16px;
  min-height: 380px;
}

.bpm-approval-left {
  flex: 1.6;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.bpm-approval-right {
  flex: 1;
  min-width: 260px;
  border-left: 1px solid var(--xc-border);
  padding-left: 16px;
  overflow-y: auto;
}

.bpm-approval-info {
  margin-bottom: 12px;
}

.bpm-approval-form h4,
.bpm-approval-right h4 {
  font-size: 13px;
  margin: 8px 0 8px;
}

.bpm-approval-rich+.bpm-approval-rich {
  margin-top: 12px;
}

.bpm-approval-rich-body {
  border: 1px solid var(--xc-border);
  border-radius: 6px;
  padding: 10px 12px;
  max-height: 240px;
  overflow: auto;
  font-size: 13px;
  line-height: 1.7;
  color: var(--xc-text-main);
}

.bpm-approval-rich-body :deep(img) {
  max-width: 100%;
  height: auto;
}

.bpm-approval-files {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.bpm-approval-file {
  margin: 0;
  cursor: pointer;
}

.bpm-approval-file a {
  color: inherit;
}

.bpm-approval-diagram-title {
  font-size: 13px;
  margin: 8px 0 8px;
}

.bpm-approval-diagram {
  flex: 1;
  min-height: 240px;
}

.bpm-approval-timeline {
  margin-top: 8px;
}

.bpm-reject-row {
  margin-top: 10px;
}

.bpm-transfer-btn {
  width: 100%;
  margin-top: 8px;
}

.bpm-record-line {
  display: flex;
  align-items: center;
  gap: 8px;
}

.bpm-record-user {
  color: var(--xc-text-sub);
  font-size: 12px;
}

.bpm-record-sub {
  color: var(--xc-text-muted);
  font-size: 12px;
  margin-top: 2px;
}

.bpm-record-opinion {
  background: var(--ant-color-fill-quaternary, #f5f5f5);
  border-radius: 4px;
  padding: 4px 8px;
  font-size: 12px;
  margin-top: 4px;
}
</style>
