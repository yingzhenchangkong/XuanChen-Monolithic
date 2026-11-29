<template>
  <a-form layout="vertical" class="xc-form-render" :class="{ 'is-disabled': disabled }">
    <a-row :gutter="16">
      <a-col v-for="field in fields" :key="field.key || field.type" :span="spanOf(field)">
        <!-- 无值展示控件：不进 formData，独立渲染 -->
        <template v-if="field.type === 'staticText'">
          <div class="xc-form-static">{{ field.label }}</div>
        </template>
        <template v-else-if="field.type === 'divider'">
          <a-divider class="xc-form-divider">{{ field.label || undefined }}</a-divider>
        </template>
        <template v-else-if="field.type === 'groupTitle'">
          <div class="xc-form-group-title">{{ field.label }}</div>
        </template>
        <template v-else-if="field.type === 'card'">
          <a-card size="small" :title="field.label || undefined" class="xc-form-card">
            <span class="xc-form-display-content">{{ field.content || ' ' }}</span>
          </a-card>
        </template>
        <template v-else-if="field.type === 'collapse'">
          <a-collapse size="small" class="xc-form-collapse">
            <a-collapse-panel :key="field.key" :header="field.label || '详情'">
              <span class="xc-form-display-content">{{ field.content || ' ' }}</span>
            </a-collapse-panel>
          </a-collapse>
        </template>
        <template v-else-if="field.type === 'tabs'">
          <a-tabs size="small" class="xc-form-tabs">
            <a-tab-pane v-for="(tab, ti) in (field.options ?? [])" :key="`${field.key}-${ti}`" :tab="tab">
              <span class="xc-form-display-content">{{ field.content || ' ' }}</span>
            </a-tab-pane>
          </a-tabs>
        </template>
        <template v-else-if="field.type === 'alert'">
          <a-alert :type="field.alertType || 'info'" :message="field.label || ' '" :description="field.content || undefined"
            show-icon class="xc-form-alert" />
        </template>
        <template v-else-if="field.type === 'steps'">
          <a-steps size="small" :items="(field.options ?? []).map((t) => ({ title: t }))" class="xc-form-steps" />
        </template>
        <a-form-item v-else :label="disabled ? field.label : `${field.label}${field.required ? ' *' : ''}`">
          <!-- 只读态（审批人查看 / 设计器预览中的文件）：统一文本展示 -->
          <template v-if="isReadonly(field)">
            <XCRichContentView v-if="field.type === 'richText'" :html="richTextToHtml(String(model[field.key] ?? ''))" class="xc-form-render-text" />
            <span v-else class="xc-form-render-text">{{ displayValue(field) }}</span>
          </template>
          <!-- 编辑态 -->
          <template v-else>
            <a-input v-if="field.type === 'input'" v-model:value="model[field.key]"
              :placeholder="field.placeholder || `请输入${field.label}`" :maxlength="500" allowClear />
            <a-textarea v-else-if="field.type === 'textarea'" v-model:value="model[field.key]"
              :placeholder="field.placeholder || `请输入${field.label}`" :rows="3" :maxlength="2000" />
            <a-input-number v-else-if="field.type === 'number'" v-model:value="model[field.key]"
              :placeholder="field.placeholder || `请输入${field.label}`" style="width: 100%" />
            <a-date-picker v-else-if="field.type === 'date'" v-model:value="model[field.key]"
              value-format="YYYY-MM-DD" style="width: 100%" :placeholder="field.placeholder || '请选择日期'" />
            <a-time-picker v-else-if="field.type === 'time'" v-model:value="model[field.key]"
              value-format="HH:mm:ss" style="width: 100%" :placeholder="field.placeholder || '请选择时间'" />
            <a-range-picker v-else-if="field.type === 'dateRange'" v-model:value="model[field.key]"
              value-format="YYYY-MM-DD" style="width: 100%" />
            <a-time-range-picker v-else-if="field.type === 'timeRange'" v-model:value="model[field.key]"
              value-format="HH:mm:ss" style="width: 100%" />
            <a-select v-else-if="field.type === 'select'" v-model:value="model[field.key]"
              :placeholder="field.placeholder || `请选择${field.label}`" :options="optionItems(field)" allowClear />
            <a-radio-group v-else-if="field.type === 'radio'" v-model:value="model[field.key]">
              <a-radio v-for="opt in optionItems(field)" :key="String(opt.value)" :value="opt.value">{{ opt.label }}</a-radio>
            </a-radio-group>
            <a-checkbox-group v-else-if="field.type === 'checkbox'" v-model:value="model[field.key]"
              :options="optionItems(field)" />
            <a-switch v-else-if="field.type === 'switch'" v-model:checked="model[field.key]" />
            <a-cascader v-else-if="field.type === 'cascader'" v-model:value="model[field.key]"
              :options="field.cascadeOptions ?? []" :placeholder="field.placeholder || '请选择'"
              style="width: 100%" />
            <a-rate v-else-if="field.type === 'rate'" v-model:value="model[field.key]"
              :count="field.count || 5" :allow-half="!!field.allowHalf" />
            <a-slider v-else-if="field.type === 'slider'" v-model:value="model[field.key]"
              :min="field.min ?? 0" :max="field.max ?? 100" :step="field.step ?? 1" />
            <a-tree-select v-else-if="field.type === 'treeSelect'" v-model:value="model[field.key]"
              :tree-data="treeSelectData(field)" tree-default-expand-all
              :placeholder="field.placeholder || '请选择'" style="width: 100%" allow-clear />
            <a-transfer v-else-if="field.type === 'transfer'" :data-source="transferData(field)"
              :target-keys="asStringArray(model[field.key])" :titles="['待选', '已选']"
              :show-search="true" :list-style="{ width: '200px', height: '240px' }"
              @change="(keys: string[]) => (model[field.key] = keys)" />
            <a-segmented v-else-if="field.type === 'segmented'" v-model:value="model[field.key]"
              :options="field.options ?? []" />
            <XCUploadFile v-else-if="field.type === 'upload'" :model-value="asUploadValue(model[field.key])"
              @update:model-value="(files) => (model[field.key] = files)" biz-type="bpm-form"
              :accept="field.accept || ''" :max-count="field.maxCount || 5"
              :button-text="`上传${field.label}`" />
            <XCUploadFile v-else-if="field.type === 'image'" :model-value="asUploadValue(model[field.key])"
              @update:model-value="(files) => (model[field.key] = files)" biz-type="bpm-form"
              :accept="field.accept || 'image/jpeg,image/png'" :max-count="field.maxCount || 5"
              :button-text="`上传${field.label}`" />
            <XCUploadFile v-else-if="field.type === 'audio'" :model-value="asUploadValue(model[field.key])"
              @update:model-value="(files) => (model[field.key] = files)" biz-type="bpm-form"
              :accept="field.accept || 'audio/*'" :max-count="field.maxCount || 5"
              :button-text="`上传${field.label}`" />
            <XCUploadFile v-else-if="field.type === 'video'" :model-value="asUploadValue(model[field.key])"
              @update:model-value="(files) => (model[field.key] = files)" biz-type="bpm-form"
              :accept="field.accept || 'video/*'" :max-count="field.maxCount || 5"
              :button-text="`上传${field.label}`" />
            <XCRichTextEditor v-else-if="field.type === 'richText'" :model-value="String(model[field.key] ?? '')"
              @update:model-value="(html: string) => (model[field.key] = html)"
              :preset="field.richPreset || 'notice'" :placeholder="field.placeholder || `请输入${field.label}...`" />
          </template>
        </a-form-item>
      </a-col>
    </a-row>
  </a-form>
</template>

<script setup lang="ts">
/**
 * 在线表单渲染器（XC 约定组件）
 * 输入：表单设计 schema（fields 数组）+ 数据对象（v-model:value）。
 * 发起申请页编辑渲染；审批详情传 disabled=true 只读展示。
 */
import { computed } from 'vue';
import XCUploadFile from './XCUploadFile.vue';
import XCRichTextEditor from './rich/XCRichTextEditor.vue';
import XCRichContentView from './rich/XCRichContentView.vue';
import { generateHTML } from '@tiptap/core';
import { isEmptyDoc, parseDoc, richJsonToPlainText } from './rich/richContent';
import { buildExtensions } from './rich/presets';
import type { UploadedFileInfo } from './XCUploadFile.vue';
import type { FormCascaderOption, FormFieldSchema, FormSchema } from '@/views/businessprocess/businessprocess.types';
import { isDisplayField, isFileField } from '@/views/businessprocess/businessprocess.types';
import type { FormFileItem } from '@/views/businessprocess/businessprocess.types';

const props = defineProps<{
  /** 表单设计 JSON 字符串或已解析对象 */
  schema: string | FormSchema | null | undefined;
  /** 数据对象（字段 key -> 值），v-model:value */
  modelValue: Record<string, unknown>;
  /** 只读展示（审批详情） */
  disabled?: boolean;
  /** 仅将指定控件类型按只读渲染（表单设计器预览用：文件不做真实上传） */
  readonlyTypes?: FormFieldSchema['type'][];
}>();

const emit = defineEmits<{ (e: 'update:modelValue', value: Record<string, unknown>): void }>();

const parsed = computed<FormSchema>(() => {
  if (!props.schema) return { fields: [] };
  if (typeof props.schema === 'string') {
    try {
      const obj = JSON.parse(props.schema);
      return Array.isArray(obj?.fields) ? obj : { fields: [] };
    } catch {
      return { fields: [] };
    }
  }
  return props.schema;
});

const fields = computed(() => parsed.value.fields.filter((f) =>
  isDisplayField(f.type) || (f.key && f.label)));

const isReadonly = (field: FormFieldSchema) =>
  props.disabled || (props.readonlyTypes ?? []).includes(field.type);

/** 富文本 JSON → 只读 HTML（XCRichContentView 再做白名单净化） */
const richTextToHtml = (json: string): string => {
  if (!json) return '';
  try {
    return generateHTML(parseDoc(json), buildExtensions('notice'));
  } catch {
    return '';
  }
};

/** 编辑态文件值：model[key] 是 unknown，需显式收窄为文件数组（快照里的旧项可能没有 previewUrl） */
const asUploadValue = (value: unknown): UploadedFileInfo[] =>
  (Array.isArray(value) ? value : []) as UploadedFileInfo[];

/** 就地修改传入对象（与 XCQueryForm 同约定，不派发 update:modelValue 也可用） */
const model = props.modelValue;

/** 占列：优先用设计的 span（钳制 1~24），旧数据按类型兜底 */
const FULL_WIDTH_TYPES: FormFieldSchema['type'][] = [
  'textarea', 'upload', 'image', 'audio', 'video', 'richText', 'staticText', 'divider',
  'cascader', 'groupTitle', 'card', 'collapse', 'tabs', 'alert', 'steps', 'transfer',
];
const spanOf = (field: FormFieldSchema) => {
  const raw = Number(field.span ?? (FULL_WIDTH_TYPES.includes(field.type) ? 24 : 12));
  return Math.min(24, Math.max(1, Number.isFinite(raw) ? Math.round(raw) : 24));
};

const optionItems = (field: FormFieldSchema) =>
  (field.options ?? []).map((opt) => ({ label: opt, value: opt }));

/** 树形选择：复用设计器的级联选项，补 key/title 满足 antd TreeSelect 节点契约 */
const treeSelectData = (field: FormFieldSchema) => {
  const toNode = (node: FormCascaderOption): Record<string, unknown> => ({
    key: node.value,
    value: node.value,
    label: node.label,
    title: node.label,
    ...(node.children?.length ? { children: node.children.map(toNode) } : {}),
  });
  return (field.cascadeOptions ?? []).map(toNode);
};

/** 穿梭框数据源：选项文本即 key/title */
const transferData = (field: FormFieldSchema) =>
  (field.options ?? []).map((opt) => ({ key: opt, title: opt }));

const asStringArray = (value: unknown): string[] =>
  (Array.isArray(value) ? value : []).map(String);

/** 只读态的展示文本 */
const displayValue = (field: FormFieldSchema): string => {
  const value = model[field.key];
  if (value === undefined || value === null || value === '') return '-';
  if (isFileField(field.type)) {
    const files = (Array.isArray(value) ? value : []) as FormFileItem[];
    return files.length ? files.map((f) => f.name || f.id).join('、') : '-';
  }
  if (field.type === 'richText') {
    const text = richJsonToPlainText(String(value));
    return text || '-';
  }
  if (field.type === 'cascader' || field.type === 'transfer') {
    return Array.isArray(value) ? value.join('、') : String(value);
  }
  if (field.type === 'treeSelect') {
    // 树形选择存叶子 value；按路径数组展示时取末级
    return Array.isArray(value) ? value[value.length - 1] ?? '-' : String(value);
  }
  if (field.type === 'rate') return `${value} 星`;
  if (field.type === 'switch') return value ? '是' : '否';
  if (field.type === 'checkbox' && Array.isArray(value)) return value.length ? value.join('、') : '-';
  if (Array.isArray(value)) return value.join('、');
  return String(value);
};

/** 提交前收集有效值：过滤空串/空数组，返回 formData */
const collect = (): Record<string, unknown> => {
  const data: Record<string, unknown> = {};
  for (const field of fields.value) {
    if (isDisplayField(field.type)) continue; // 纯展示控件不写入 formData
    const value = model[field.key];
    if (value === undefined || value === null || value === '') continue;
    if (Array.isArray(value) && value.length === 0) continue;
    if (isFileField(field.type)) {
      // 只持久化 {id,name}：previewUrl 是短时效预签名地址，写进 formData 会过期且越权
      const files = (value as FormFileItem[])
        .map((f) => ({ id: f?.id, name: f?.name }))
        .filter((f) => !!f.id);
      if (files.length) data[field.key] = files;
      continue;
    }
    if (field.type === 'richText') {
      // 空富文本（<p></p>）不写入；纯图片富文本 isEmptyDoc 会返回 false，正常保留
      if (isEmptyDoc(parseDoc(String(value)))) continue;
    }
    data[field.key] = value;
  }
  return data;
};

/** 必填校验，返回第一个缺失字段标签；全部通过返回 null */
const validate = (): string | null => {
  for (const field of fields.value) {
    if (isDisplayField(field.type) || !field.required) continue;
    const value = model[field.key];
    if (value === undefined || value === null || value === '') return field.label;
    if (Array.isArray(value) && value.length === 0) return field.label;
    if (field.type === 'richText' && isEmptyDoc(parseDoc(String(value)))) return field.label;
  }
  return null;
};

/** 清空所有字段值 */
const reset = () => {
  for (const field of fields.value) {
    delete model[field.key];
  }
  emit('update:modelValue', { ...model });
};

defineExpose({ collect, validate, reset });
</script>

<style scoped>
.xc-form-render-text {
  color: var(--xc-text-main);
  word-break: break-all;
}

.xc-form-static {
  color: var(--xc-text-main);
  font-size: 14px;
  line-height: 1.7;
  white-space: pre-wrap;
  padding: 2px 0;
}

.xc-form-divider {
  margin: 8px 0;
}

.xc-form-group-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--xc-text-main);
  border-left: 3px solid var(--xc-primary);
  padding-left: 8px;
  line-height: 1.5;
  margin: 4px 0;
}

.xc-form-card,
.xc-form-collapse,
.xc-form-tabs,
.xc-form-alert,
.xc-form-steps {
  margin: 4px 0;
}

.xc-form-display-content {
  color: var(--xc-text-sub);
  font-size: 13px;
  line-height: 1.7;
  white-space: pre-wrap;
}

.xc-form-render-text :deep(img) {
  max-width: 100%;
  height: auto;
}

.xc-form-render.is-disabled :deep(.ant-form-item) {
  margin-bottom: 8px;
}
</style>
