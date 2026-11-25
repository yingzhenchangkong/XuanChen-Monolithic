<template>
  <XCModal v-model:open="visible" :title="props.operationTitle" :width="500" :show-fullscreen-btn="false"
    @ok="handleOk">
    <a-form layout="inline" :model="model" :rules="rules" ref="rulesRef" autocomplete="off" class="modal-form-style">
      <a-form-item name="dictItemValue" label="数据值" :labelCol="labelCol" :wrapperCol="wrapperCol">
        <a-input v-model:value="model.dictItemValue" placeholder="请输入数据值" allowClear
          :disabled="dictItemValueDisabled" />
      </a-form-item>
      <a-form-item name="dictItemText" label="名称" :labelCol="labelCol" :wrapperCol="wrapperCol">
        <a-input v-model:value="model.dictItemText" placeholder="请输入名称" allowClear />
      </a-form-item>
      <a-form-item label="标签色" :labelCol="labelCol" :wrapperCol="wrapperCol">
        <div class="color-picker">
          <div class="color-dots">
            <a-tooltip v-for="item in colorOptions" :key="item.value" :title="item.label">
              <button type="button" class="color-dot"
                :class="{ 'color-dot--active': model.color === item.value }"
                :style="{ backgroundColor: item.hex }" @click="toggleColor(item.value)" />
            </a-tooltip>
          </div>
          <a v-if="model.color" class="color-clear" @click="model.color = undefined">清除</a>
        </div>
      </a-form-item>
      <a-form-item label="状态" :labelCol="labelCol" :wrapperCol="wrapperCol">
        <a-switch v-model:checked="model.status" :checked-value="1" :un-checked-value="0" checked-children="启用" un-checked-children="停用" />
      </a-form-item>
      <a-form-item name="orderNo" label="排序码" :labelCol="labelCol" :wrapperCol="wrapperCol">
        <a-input-number v-model:value="model.orderNo" placeholder="请输入排序码" allowClear style="width: 100%" />
      </a-form-item>
    </a-form>
  </XCModal>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue';
import { message } from 'ant-design-vue';
import XCModal from '@/components/xuanchen/XCModal.vue';
import type { Rule } from 'ant-design-vue/es/form';
import type { DictItemModel } from '../dict.types';
import { colorOptions } from '../dict.data';
import { validateDictItemTextApi, validateDictItemValueApi, saveOrUpdateDictItem } from '../dict.api';

const labelCol = { span: 4 };
const wrapperCol = { span: 18 };

const props = defineProps({
  operationTitle: {
    type: String,
    default: '编辑'
  },
  dictCode: {
    type: String,
    default: ''
  }
})
const emit = defineEmits(['childOK']);

const validateDictItemText = async (_rule: Rule, value: string) => {
  if(!value) return;
  await validateDictItemTextApi(model.id, model.dictCode, value);
}

const validateDictItemValue = async (_rule: Rule, value: string) => {
  if(!value) return;
  await validateDictItemValueApi(model.id, model.dictCode, value);
}

const rulesRef = ref()
const rules: Record<string, Rule[]> = {
  dictItemValue: [
    { required: true, message: '请输入数据值', trigger: 'blur' },
    { required: true, validator: validateDictItemValue, trigger: 'blur' }
  ],
  dictItemText: [
    { required: true, message: '请输入名称', trigger: 'blur' },
    { required: true, validator: validateDictItemText, trigger: 'blur' }
  ]
}

const visible = ref(false);
const dictItemValueDisabled = ref(false);

/** 点击已选中的颜色则取消（恢复默认），未选中则切换过去 */
const toggleColor = (value: string) => {
  model.color = model.color === value ? undefined : value;
};

const model = reactive<DictItemModel>({
  id: '',
  dictCode: '',
  dictItemValue: '',
  dictItemText: '',
  color: undefined,
  status: 1,
  orderNo: undefined,
})

//打开弹窗
const add = () => {
  visible.value = true;
  dictItemValueDisabled.value = false;
  if (rulesRef.value) {
    rulesRef.value.resetFields();
  }
  model.id = '';
  model.dictCode = props.dictCode;
  model.dictItemValue = '';
  model.dictItemText = '';
  model.color = undefined;
  model.status = 1;
  model.orderNo = undefined;
}
const edit = (records: any) => {
  visible.value = true;
  dictItemValueDisabled.value = true;
  if (rulesRef.value) {
    rulesRef.value.resetFields();
  }
  model.id = records.id;
  model.dictCode = records.dictCode;
  model.dictItemValue = records.dictItemValue;
  model.dictItemText = records.dictItemText;
  model.color = records.color;
  model.status = records.status;
  model.orderNo = records.orderNo;
}

const handleOk = async () => {
  await rulesRef.value.validate();
  try {
    const res = await saveOrUpdateDictItem(model);
    if (res.code !== 200) {
      message.error(res.msg);
      return;
    }
    message.success(res.msg);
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

<style scoped>
.color-picker {
  display: flex;
  align-items: center;
  gap: 10px;
}

/* 16 色固定 16 列排成一行；前 8 深 + 后 8 浅同色系顺序相邻 */
.color-dots {
  display: grid;
  grid-template-columns: repeat(16, 15px);
  column-gap: 5px;
}

/* 圆点用固定预设色（代表颜色本身）；内描边保证浅色块在暗色主题下也清晰 */
.color-dot {
  position: relative;
  flex: 0 0 auto;
  width: 15px;
  height: 15px;
  padding: 0;
  border: none;
  border-radius: 50%;
  cursor: pointer;
  box-shadow: inset 0 0 0 1px rgb(0 0 0 / 12%);
  transition: transform 0.12s;
}

.color-dot:hover {
  transform: scale(1.18);
}

.color-dot--active {
  /* 间隔环用主题背景色，外环用主题主色，8 套主题下选中态都清晰 */
  box-shadow: 0 0 0 2px var(--xc-bg-container), 0 0 0 4px var(--xc-primary);
}

.color-dot--active::after {
  content: '';
  position: absolute;
  left: 5px;
  top: 2px;
  width: 4px;
  height: 8px;
  border: solid #fff;
  border-width: 0 2px 2px 0;
  transform: rotate(45deg);
  filter: drop-shadow(0 0 1px rgb(0 0 0 / 45%));
}

.color-clear {
  font-size: 12px;
  white-space: nowrap;
}
</style>