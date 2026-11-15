<template>
  <XCModal v-model:open="visible" :title="operationTitle" :width="640" :show-fullscreen-btn="false" @ok="handleOk">
    <a-form layout="vertical" :model="model" :rules="rules" ref="rulesRef" autoComplete="off" class="modal-form-style">
      <a-row :gutter="16">
        <a-col :span="12">
          <a-form-item label="任务编码" name="jobCode">
            <a-input v-model:value="model.jobCode" disabled />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="任务名称" name="jobName">
            <a-input v-model:value="model.jobName" placeholder="请输入任务名称" allowClear />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="分组" name="jobGroup">
            <a-select v-model:value="model.jobGroup" placeholder="请选择分组" allowClear>
              <a-select-option value="system">system</a-select-option>
              <a-select-option value="business">business</a-select-option>
              <a-select-option value="file">file</a-select-option>
              <a-select-option value="api">api</a-select-option>
              <a-select-option value="cache">cache</a-select-option>
            </a-select>
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="状态" name="enabled">
            <a-switch v-model:checked="model.enabled" :checked-value="1" :un-checked-value="0"
              checked-children="启用" un-checked-children="停用" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="Cron 表达式（6 位）" name="cron">
            <a-input v-model:value="model.cron" placeholder="如 0 0 3 * * ?" allowClear />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="固定间隔（毫秒，可选）" name="fixedDelayMs">
            <a-input-number v-model:value="model.fixedDelayMs" :min="0" style="width: 100%"
              placeholder="无 cron 时生效" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="允许同任务并发" name="allowConcurrent">
            <a-switch v-model:checked="model.allowConcurrent" :checked-value="1" :un-checked-value="0" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="分布式锁 TTL（秒）" name="lockTtlSeconds">
            <a-input-number v-model:value="model.lockTtlSeconds" :min="1" style="width: 100%" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="单次执行超时（秒）" name="timeoutSeconds">
            <a-input-number v-model:value="model.timeoutSeconds" :min="1" style="width: 100%" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="连续失败重试上限" name="retryMax">
            <a-input-number v-model:value="model.retryMax" :min="0" style="width: 100%" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="重试退避基数（秒）" name="retryBackoffSeconds">
            <a-input-number v-model:value="model.retryBackoffSeconds" :min="1" style="width: 100%" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="错过策略" name="misfirePolicy">
            <a-select v-model:value="model.misfirePolicy" placeholder="请选择" allowClear>
              <a-select-option :value="1">立即补跑</a-select-option>
              <a-select-option :value="2">跳过本次</a-select-option>
              <a-select-option :value="3">按最后时间顺延</a-select-option>
            </a-select>
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="负责人（告警接收人）" name="owner">
            <a-input v-model:value="model.owner" placeholder="登录名" allowClear />
          </a-form-item>
        </a-col>
        <a-col :span="24">
          <a-form-item label="参数（JSON）" name="params">
            <a-textarea v-model:value="model.params" placeholder="可选，任务参数 JSON" :rows="2" allowClear />
          </a-form-item>
        </a-col>
        <a-col :span="24">
          <a-form-item label="备注" name="remark">
            <a-textarea v-model:value="model.remark" placeholder="可选" :rows="2" allowClear />
          </a-form-item>
        </a-col>
      </a-row>
    </a-form>
  </XCModal>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue';
import type { Rule } from 'ant-design-vue/es/form';
import { message } from 'ant-design-vue';
import XCModal from '@/components/xuanchen/XCModal.vue';
import type { SysJob } from '../job.types';
import { editJobApi } from '../job.api';

defineProps({
  operationTitle: {
    type: String,
    default: '编辑'
  }
})

const emit = defineEmits(['childOK']);

const visible = ref(false);
const rulesRef = ref();

const model = reactive<SysJob>({
  id: '',
  jobCode: '',
  jobName: '',
  jobGroup: undefined,
  cron: '',
  fixedDelayMs: undefined,
  enabled: 1,
  allowConcurrent: 0,
  lockTtlSeconds: undefined,
  timeoutSeconds: undefined,
  retryMax: undefined,
  retryBackoffSeconds: undefined,
  misfirePolicy: undefined,
  owner: '',
  params: '',
  remark: '',
})

const rules: Record<string, Rule[]> = {
  jobName: [
    { required: true, message: '请输入任务名称', trigger: 'blur' },
    { whitespace: true, message: '任务名称不能为空格', trigger: 'blur' }
  ],
  jobGroup: [
    { required: true, message: '请选择分组', trigger: 'change' }
  ],
}

//打开弹窗（任务由 @XcJob 注册，不提供新增）
const add = () => {
  visible.value = true;
  rulesRef.value?.resetFields();
}
const edit = (records: any) => {
  visible.value = true;
  rulesRef.value?.resetFields();
  model.id = records.id;
  model.jobCode = records.jobCode;
  model.jobName = records.jobName;
  model.jobGroup = records.jobGroup;
  model.cron = records.cron ?? '';
  model.fixedDelayMs = records.fixedDelayMs ?? undefined;
  model.enabled = records.enabled;
  model.allowConcurrent = records.allowConcurrent;
  model.lockTtlSeconds = records.lockTtlSeconds;
  model.timeoutSeconds = records.timeoutSeconds;
  model.retryMax = records.retryMax;
  model.retryBackoffSeconds = records.retryBackoffSeconds;
  model.misfirePolicy = records.misfirePolicy;
  model.owner = records.owner;
  model.params = records.params ?? '';
  model.remark = records.remark ?? '';
}

const handleOk = async () => {
  await rulesRef.value.validate();
  try {
    const res = await editJobApi(model);
    if (res.code !== 200) {
      message.error(res.msg || '操作失败');
      return;
    }
    message.success(res.msg || '操作成功');
    emit('childOK');
    visible.value = false;
  } catch {
    // 网络/HTTP 错误已由响应拦截器统一提示，此处仅保持弹窗打开
  }
};

//子组件方法默认为私有
defineExpose({
  add,
  edit
})
</script>
