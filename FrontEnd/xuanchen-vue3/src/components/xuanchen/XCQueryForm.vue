<template>
  <div class="query-style">
    <a-form layout="inline" :model="modelValue" @keyup.enter="doSearch">
      <a-form-item v-for="item in formItems" :key="item.name" :label="item.label">
        <!-- input -->
        <a-input v-if="item.type === 'input'" v-model:value="modelValue[item.name]" :placeholder="item.placeholder"
          allowClear @press-enter="doSearch" />
        <!-- select -->
        <a-select v-else-if="item.type === 'select'" v-model:value="modelValue[item.name]"
          :style="{ width: item.width || '150px' }" :options="item.options" :fieldNames="item.fieldNames"
          :show-search="!!item.showSearch" :option-filter-prop="item.optionFilterProp || 'value'"
          :filter-option="item.filterOption" :placeholder="item.placeholder || '请选择'" allowClear />
        <!-- datePicker 后端实体类需加 @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")-->
        <a-date-picker v-else-if="item.type === 'datePicker'" :show-time="item.showTime || false"
          v-model:value="modelValue[item.name]" :value-format="item.valueFormat || 'YYYY-MM-DD HH:mm:ss'"
          :format="item.displayFormat || 'YYYY-MM-DD HH:mm:ss'" :placeholder="item.placeholder || '请选择'"
          style="width: 100%;" allowClear />
        <!-- rangePicker -->
        <a-range-picker v-else-if="item.type === 'rangePicker'" :show-time="item.showTime || false"
          v-model:value="modelValue[item.name]" :value-format="item.valueFormat || 'YYYY-MM-DD HH:mm:ss'"
          :format="item.displayFormat || 'YYYY-MM-DD HH:mm:ss'" :placeholder="item.placeholder || ['开始时间', '结束时间']"
          style="width: 100%;" allowClear />
      </a-form-item>
      <!-- 自定义表单字段插槽：用于注入内置类型（input / select / datePicker / rangePicker）之外的控件 -->
      <slot></slot>
      <a-form-item>
        <a-button type="primary" @click="doSearch">
          <template #icon>
            <SearchOutlined />
          </template>查询
        </a-button>
        <a-button @click="handleReset" style="margin-left: 10px;">
          <template #icon>
            <ReloadOutlined />
          </template>重置
        </a-button>
      </a-form-item>
    </a-form>
  </div>
</template>

<script setup lang="ts">
export interface FormItem {
  name: string;
  label: string;
  type: 'input' | 'select' | 'datePicker' | 'rangePicker';
  placeholder?: string | string[];
  width?: string;
  options?: any[];
  fieldNames?: { label: string; value: string };
  /** 是否可搜索（选项较多时开启） */
  showSearch?: boolean;
  /** 搜索匹配的字段，默认 value；显示中文而值为登录名时应设为 'label' */
  optionFilterProp?: string;
  /** 自定义搜索匹配函数，优先于 optionFilterProp */
  filterOption?: (input: string, option: any) => boolean;
  showTime?: boolean;
  valueFormat?: string;
  displayFormat?: string;
}

const props = defineProps<{
  modelValue: Record<string, any>;
  formItems: FormItem[];
}>();

const emit = defineEmits<{
  (e: 'search'): void;
  (e: 'reset'): void;
}>();

/**
 * 输入框的 pressEnter 与表单的 keyup.enter 会同时命中同一次回车，
 * 这里做毫秒级去重，避免一次回车发两次列表请求。
 */
let lastSearchAt = 0;
const doSearch = () => {
  const now = Date.now();
  if (now - lastSearchAt < 100) return;
  lastSearchAt = now;
  emit('search');
};

const handleReset = () => {
  Object.keys(props.modelValue).forEach(key => {
    props.modelValue[key] = undefined;
  });
  emit('reset');
};
</script>