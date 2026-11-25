<template>
  <a-card>
    <a-form layout="vertical" :model="model" :rules="rules" ref="formRef" autocomplete="off">
      <!-- 标题 / 发布方式 / 定时时间 压在同一行 -->
      <div class="form-row">
        <a-form-item name="title" label="通知标题" class="field-title">
          <a-input v-model:value="model.title" placeholder="请输入通知标题" allow-clear :maxlength="100" />
        </a-form-item>

        <a-form-item name="publishType" label="发布方式" class="field-type">
          <a-radio-group v-model:value="model.publishType" @change="onPublishTypeChange">
            <a-radio-button :value="1">立即发布</a-radio-button>
            <a-radio-button :value="2">定时发布</a-radio-button>
          </a-radio-group>
        </a-form-item>

        <a-form-item v-if="model.publishType === 2" name="publishTime" label="定时发布时间" class="field-time">
          <a-date-picker v-model:value="model.publishTime" style="width: 100%" show-time
            value-format="YYYY-MM-DD HH:mm:ss" format="YYYY-MM-DD HH:mm:ss"
            placeholder="请选择发布时间" :disabled-date="disabledDate" />
        </a-form-item>
      </div>

      <div v-if="model.publishType === 2" class="schedule-hint">
        到点后由系统自动发布并按「当时的部门/角色成员」重新解析接收人；发布前用户侧完全不可见，可在「通知管理」中立即发布或取消。
      </div>

      <!-- 接收范围由提交时手动校验（四类范围没有统一的表单字段，不挂 name） -->
      <a-form-item label="接收范围" class="field-scope">
        <div class="scope-box">
          <div class="scope-head">
            <a-checkbox v-model:checked="model.scopeAll">全部人员（所有启用账号）</a-checkbox>
            <span class="form-hint">四类范围可组合使用，服务端按登录名去重；选择部门时包含其下级部门。</span>
          </div>

          <div class="scope-grid">
            <div class="scope-cell">
              <span class="scope-label">指定部门</span>
              <a-tree-select v-model:value="model.deptCodes" style="width: 100%" multiple allow-clear
                :disabled="model.scopeAll" tree-default-expand-all show-search tree-node-filter-prop="title"
                :tree-data="deptTree" :dropdown-style="{ maxHeight: '320px', overflow: 'auto' }"
                :field-names="{ children: 'children', label: 'title', value: 'key' }"
                placeholder="可多选部门（含下级）" />
            </div>

            <div class="scope-cell">
              <span class="scope-label">指定角色</span>
              <a-select v-model:value="model.roleIds" style="width: 100%" mode="multiple" allow-clear
                :disabled="model.scopeAll" :options="optionsRole" :max-tag-count="2"
                :fieldNames="{ label: 'roleName', value: 'id' }" placeholder="可多选角色" />
            </div>

            <div class="scope-cell">
              <span class="scope-label">指定人员</span>
              <a-select v-model:value="model.listUser" style="width: 100%" mode="multiple" allow-clear
                :disabled="model.scopeAll" :options="optionsUser" :max-tag-count="2" show-search
                :fieldNames="{ label: 'userName', value: 'userName' }" :filter-option="filterUserOption"
                placeholder="可多选人员（登录名）" />
            </div>
          </div>
        </div>
      </a-form-item>

      <a-form-item name="contentJson" label="通知内容" class="field-content">
        <XCRichTextEditor ref="editorRef" v-model="model.contentJson" preset="notice" />
      </a-form-item>

      <div class="form-actions">
        <a-button @click="handlePreview">预览</a-button>
        <a-button type="primary" :loading="submitting" @click="issueSubmit">
          {{ model.publishType === 2 ? '创建定时发布' : '立即发布' }}
        </a-button>
      </div>
    </a-form>

    <a-modal v-model:open="previewVisible" title="发布前预览（不会发送给接收人）" :width="720" :footer="null">
      <a-radio-group v-model:value="previewMode" button-style="solid" style="margin-bottom: 12px">
        <a-radio-button value="pc">PC 效果</a-radio-button>
        <a-radio-button value="mobile">手机效果</a-radio-button>
      </a-radio-group>
      <div :class="previewMode === 'mobile' ? 'preview-mobile' : 'preview-pc'">
        <h3 class="preview-title">{{ model.title || '（未填写标题）' }}</h3>
        <p class="preview-meta">发布人：当前管理员 · {{ nowText }}</p>
        <XCRichContentView :html="previewData?.html" :nodes="previewData?.nodes" />
      </div>
    </a-modal>
  </a-card>
</template>

<script setup lang="ts">
import { reactive, ref, watch } from 'vue';
import type { Rule } from 'ant-design-vue/es/form';
import { message } from 'ant-design-vue';
import dayjs from 'dayjs';
import type { Dayjs } from 'dayjs';
import { getUserSelect } from '../account/account.api';
import { getRoleSelect } from '../role/role.api';
import { getDeptTreeApi } from '@/views/masterdata/dept/dept.api';
import type { DeptRecord } from '@/views/masterdata/dept/dept.types';
import { issueApi, previewApi } from './notice.api';
import type { RichContentVO } from '@/components/xuanchen/rich/richContent';
import XCRichTextEditor from '@/components/xuanchen/rich/XCRichTextEditor.vue';
import XCRichContentView from '@/components/xuanchen/rich/XCRichContentView.vue';
import type { SelectOption } from '@/types/api';

const formRef = ref();
const editorRef = ref();
const submitting = ref(false);
const previewVisible = ref(false);
const previewMode = ref<'pc' | 'mobile'>('pc');
const previewData = ref<RichContentVO | null>(null);
const nowText = new Date().toLocaleString('zh-CN', { hour12: false });

const model = reactive({
  title: '',
  contentJson: '',
  /** 1立即发布 2定时发布 */
  publishType: 1,
  publishTime: undefined as string | undefined,
  scopeAll: false,
  deptCodes: [] as string[],
  roleIds: [] as string[],
  listUser: [] as string[],
});

/** 接收范围四类至少选一项；scope 是虚拟字段，校验直接读 model */
const validateScope = async (): Promise<void> => {
  if (model.scopeAll || model.deptCodes.length || model.roleIds.length || model.listUser.length) {
    return;
  }
  throw new Error('请至少选择一种接收范围（全部人员 / 部门 / 角色 / 人员）');
};

const validatePublishTime = async (): Promise<void> => {
  if (model.publishType === 1) {
    return;
  }
  if (!model.publishTime) {
    throw new Error('请选择定时发布时间');
  }
  if (dayjs(model.publishTime).isBefore(dayjs())) {
    throw new Error('定时发布时间必须晚于当前时间');
  }
};

const rules: Record<string, Rule[]> = {
  title: [{ required: true, message: '请输入通知标题', trigger: 'blur' }],
  publishTime: [{ validator: validatePublishTime, trigger: 'change' }],
};

const disabledDate = (current: Dayjs) => current.isBefore(dayjs().startOf('day'));

const optionsUser = ref<SelectOption[]>([]);
const optionsRole = ref<SelectOption[]>([]);
const deptTree = ref<DeptRecord[]>([]);
const loadOptions = async () => {
  optionsUser.value = await getUserSelect();
  try {
    optionsRole.value = (await getRoleSelect()) ?? [];
  } catch {
    optionsRole.value = [];
  }
  try {
    // getDeptTree 是历史裸接口，响应不带 Result 外壳；失败时给空树，不阻塞表单
    deptTree.value = (await getDeptTreeApi()) ?? [];
  } catch {
    deptTree.value = [];
  }
};
loadOptions();

const filterUserOption = (input: string, option: SelectOption) => {
  const text = String(option.userName ?? option.nickName ?? option.label ?? '');
  return text.toLowerCase().includes(input.toLowerCase());
};

/** 勾选「全部人员」时清空并禁用其它范围，避免用户误以为还要再选 */
watch(() => model.scopeAll, (all) => {
  if (all) {
    model.deptCodes = [];
    model.roleIds = [];
    model.listUser = [];
  }
});

const onPublishTypeChange = () => {
  if (model.publishType === 1) {
    model.publishTime = undefined;
  }
  formRef.value?.clearValidate('publishTime');
};

/** 空内容由编辑器自己判定，避免 <p></p> 被表单的 required 当成有效内容 */
const checkContent = (): boolean => {
  if (editorRef.value?.isEmpty()) {
    message.warning('请输入通知内容');
    editorRef.value?.focus();
    return false;
  }
  return true;
};

const handlePreview = async () => {
  if (!checkContent()) return;
  try {
    const res = await previewApi(model.contentJson);
    if (res.code !== 200 || !res.data) {
      message.error(res.msg || '预览失败');
      return;
    }
    previewData.value = res.data;
    previewVisible.value = true;
  } catch {
    // 响应拦截器已统一提示
  }
};

const resetModel = () => {
  model.title = '';
  model.contentJson = '';
  model.publishType = 1;
  model.publishTime = undefined;
  model.scopeAll = false;
  model.deptCodes = [];
  model.roleIds = [];
  model.listUser = [];
  formRef.value?.clearValidate();
};

const issueSubmit = async () => {
  try {
    await formRef.value?.validate();
  } catch {
    return;
  }
  // 接收范围四类分散在多个控件上，提交时统一校验，避免 FormItem 给容器 div 注入 value
  try {
    await validateScope();
  } catch (e) {
    message.warning((e as Error).message);
    return;
  }
  if (!checkContent()) return;
  submitting.value = true;
  try {
    const res = await issueApi({
      title: model.title,
      contentJson: model.contentJson,
      publishType: model.publishType,
      publishTime: model.publishType === 2 ? model.publishTime : undefined,
      scopeAll: model.scopeAll,
      deptCodes: model.deptCodes,
      roleIds: model.roleIds,
      listUser: model.listUser,
    });
    if (res.code !== 200) {
      message.error(res.msg);
      return;
    }
    message.success(res.msg);
    resetModel();
  } catch {
    // 网络/HTTP 错误已由响应拦截器统一提示
  } finally {
    submitting.value = false;
  }
};
</script>

<style scoped>
.form-hint {
  color: rgba(128, 128, 128, 0.85);
  font-size: 12px;
  line-height: 1.6;
}
/* 顶部一行：标题自适应，发布方式与时间用固定宽度，避免各占一行 */
.form-row {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-start;
  gap: 0 16px;
}
.form-row > :deep(.ant-form-item) {
  margin-bottom: 12px;
}
.field-title {
  flex: 1 1 320px;
  min-width: 240px;
}
.field-type {
  flex: 0 0 200px;
}
.field-time {
  flex: 0 0 240px;
}
.schedule-hint {
  margin: -2px 0 12px;
  color: rgba(128, 128, 128, 0.85);
  font-size: 12px;
  line-height: 1.6;
}
.field-scope,
.field-content {
  margin-bottom: 12px;
}
.scope-box {
  width: 100%;
  padding: 10px 16px 12px;
  border: 1px solid rgba(128, 128, 128, 0.25);
  border-radius: 6px;
}
.scope-head {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px 16px;
}
/* 部门 / 角色 / 人员三列并排，标签在上、控件在下 */
.scope-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px 16px;
  margin-top: 10px;
}
.scope-cell {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}
.scope-label {
  color: rgba(128, 128, 128, 0.95);
  font-size: 12px;
}
.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
@media (max-width: 1200px) {
  .scope-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
@media (max-width: 760px) {
  .form-row { flex-direction: column; }
  .field-type, .field-time { flex: 1 1 100%; width: 100%; }
  .scope-grid { grid-template-columns: 1fr; }
}
.preview-pc {
  padding: 12px 16px;
  border: 1px solid rgba(128, 128, 128, 0.2);
  border-radius: 6px;
  min-height: 240px;
}
.preview-mobile {
  width: 375px;
  max-width: 100%;
  margin: 0 auto;
  padding: 16px;
  border: 8px solid var(--ant-color-border-secondary, #e5e5e5);
  border-radius: 20px;
  /* 阅读态文案已随主题变色，手机预览框必须同底色，避免暗色主题下浅字压白底 */
  background: var(--ant-color-bg-container, #fff);
  min-height: 420px;
}
.preview-title {
  text-align: center;
  font-size: 18px;
  margin-bottom: 8px;
}
.preview-meta {
  color: var(--ant-color-text-tertiary, #999);
  font-size: 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid rgba(128, 128, 128, 0.2);
}
</style>
