<template>
  <div class="form-designer">
    <!-- 顶部工具栏 -->
    <div class="fd-toolbar">
      <a-button @click="handleBack">
        <ArrowLeftOutlined /> 返回
      </a-button>
      <span class="fd-title">{{ formName || '表单设计' }}</span>
      <div class="fd-spacer"></div>
      <a-tag v-if="dirty" color="orange">有未保存更改</a-tag>
      <a-button @click="openPreview">
        <EyeOutlined /> 预览
      </a-button>
      <a-button type="primary" :loading="saving" @click="handleSave">
        <SaveOutlined /> 保存
      </a-button>
    </div>

    <div class="fd-body">
      <!-- 左侧控件面板：按现有控件用途分组，减少一屏内的视觉噪声 -->
      <div class="fd-palette">
        <div v-for="group in PALETTE_GROUPS" :key="group.title" class="fd-palette-group">
          <div class="fd-palette-group-title">{{ group.title }}</div>
          <div class="fd-palette-grid">
            <div v-for="item in group.items" :key="item.type" class="fd-palette-item" draggable="true"
              @dragstart="onPaletteDragStart($event, item)">
              <component :is="item.icon" />
              <span>{{ item.label }}</span>
            </div>
          </div>
        </div>
        <div class="fd-palette-tip">拖拽控件到中间画布</div>
      </div>

      <!-- 中间画布 -->
      <div class="fd-canvas" :class="{ 'drop-active': canvasDropActive }"
        @dragover.prevent="canvasDropActive = true" @dragleave="canvasDropActive = false"
        @drop.prevent="onCanvasDrop">
        <div v-if="!fields.length" class="fd-empty">
          <InboxOutlined class="fd-empty-icon" />
          <p>从左侧拖入控件开始设计表单</p>
          <p class="fd-empty-tip">控件默认半行宽（多列并排），选中后可在右侧调整占列；多行输入默认整行</p>
        </div>
        <div v-else class="fd-canvas-inner">
          <div v-for="(field, idx) in fields" :key="field.uid" class="fd-field"
            :class="{ selected: selectedUid === field.uid, 'drag-over': dragOverIndex === idx }"
            :style="{ gridColumn: `span ${spanOf(field)}` }" draggable="true"
            @click="selectedUid = field.uid" @dragstart="onFieldDragStart($event, idx)"
            @dragover.prevent="dragOverIndex = idx" @dragleave="dragOverIndex = -1"
            @drop.stop.prevent="onFieldDrop($event, idx)">
          <div v-if="!isDisplayField(field.type)" class="fd-field-label">
            {{ field.label }}<span v-if="field.required" class="fd-required">*</span>
          </div>
          <!-- 控件示意 -->
          <a-input v-if="field.type === 'input'" disabled placeholder="单行输入" />
          <a-textarea v-else-if="field.type === 'textarea'" disabled placeholder="多行输入" :rows="2" />
          <a-input-number v-else-if="field.type === 'number'" disabled placeholder="数字" style="width: 100%" />
          <a-date-picker v-else-if="field.type === 'date'" disabled placeholder="日期选择" style="width: 100%" />
          <a-time-picker v-else-if="field.type === 'time'" disabled placeholder="时间选择" style="width: 100%" />
          <a-range-picker v-else-if="field.type === 'dateRange'" disabled style="width: 100%" />
          <a-time-range-picker v-else-if="field.type === 'timeRange'" disabled style="width: 100%" />
          <a-select v-else-if="field.type === 'select'" disabled placeholder="下拉选择"
            :options="(field.options ?? []).map((o) => ({ label: o, value: o }))" />
          <a-radio-group v-else-if="field.type === 'radio'" disabled>
            <a-radio v-for="opt in field.options ?? []" :key="opt" :value="opt">{{ opt }}</a-radio>
          </a-radio-group>
          <a-checkbox-group v-else-if="field.type === 'checkbox'" disabled
            :options="(field.options ?? []).map((o) => ({ label: o, value: o }))" />
          <a-switch v-else-if="field.type === 'switch'" disabled />
          <a-cascader v-else-if="field.type === 'cascader'" disabled placeholder="级联选择"
            :options="field.cascadeOptions ?? []" style="width: 100%" />
          <div v-else-if="field.type === 'rate'" class="fd-upload-mock">
            <StarOutlined /> 评分（{{ field.count || 5 }} 星{{ field.allowHalf ? '，可半星' : '' }}）
          </div>
          <div v-else-if="field.type === 'slider'" class="fd-upload-mock">
            <SlidersOutlined /> 滑块（{{ field.min ?? 0 }} ~ {{ field.max ?? 100 }}，步长 {{ field.step ?? 1 }}）
          </div>
          <div v-else-if="field.type === 'treeSelect'" class="fd-upload-mock">
            <ApartmentOutlined /> 树形选择（复用级联选项配置）
          </div>
          <div v-else-if="field.type === 'transfer'" class="fd-upload-mock">
            <DoubleRightOutlined /> 穿梭框（{{ (field.options ?? []).length }} 个候选项）
          </div>
          <div v-else-if="field.type === 'segmented'" class="fd-upload-mock">
            <BarsOutlined /> 分段选择：{{ (field.options ?? []).join(' / ') || '选项1 / 选项2' }}
          </div>
          <div v-else-if="field.type === 'upload'" class="fd-upload-mock">
            <UploadOutlined /> 点击上传文件（最多 {{ field.maxCount || 5 }} 个）
          </div>
          <div v-else-if="field.type === 'image'" class="fd-upload-mock">
            <PictureOutlined /> 点击上传图片（最多 {{ field.maxCount || 5 }} 张）
          </div>
          <div v-else-if="field.type === 'audio'" class="fd-upload-mock">
            <SoundOutlined /> 点击上传音频（最多 {{ field.maxCount || 5 }} 个）
          </div>
          <div v-else-if="field.type === 'video'" class="fd-upload-mock">
            <VideoCameraOutlined /> 点击上传视频（最多 {{ field.maxCount || 5 }} 个）
          </div>
          <div v-else-if="field.type === 'richText'" class="fd-upload-mock fd-rich-mock">
            <FileTextOutlined /> 富文本编辑器（标题/图片/颜色/对齐等）
          </div>
          <div v-else-if="field.type === 'staticText'" class="fd-static-mock">
            {{ field.label || '静态文字内容（在右侧「标签」中填写）' }}
          </div>
          <a-divider v-else-if="field.type === 'divider'" class="fd-divider-mock">
            {{ field.label || '分割线标题（可留空）' }}
          </a-divider>
          <div v-else-if="field.type === 'groupTitle'" class="fd-group-title-mock">
            {{ field.label || '分组标题（在右侧「标题文字」中填写）' }}
          </div>
          <div v-else-if="field.type === 'card'" class="fd-card-mock">
            <div class="fd-card-title">{{ field.label || '卡片标题' }}</div>
            <div class="fd-card-body">{{ field.content || '卡片内容（在右侧「正文内容」中填写）' }}</div>
          </div>
          <div v-else-if="field.type === 'collapse'" class="fd-upload-mock">
            <MenuFoldOutlined /> {{ field.label || '折叠面板标题' }}（点击展开）
          </div>
          <div v-else-if="field.type === 'tabs'" class="fd-upload-mock">
            <ProfileOutlined /> 标签页：{{ (field.options ?? []).join(' / ') || '标签一 / 标签二' }}
          </div>
          <div v-else-if="field.type === 'alert'" class="fd-alert-mock" :class="`fd-alert-${field.alertType || 'info'}`">
            <InfoCircleOutlined /> {{ field.label || '提示说明文字' }}
          </div>
          <div v-else-if="field.type === 'steps'" class="fd-upload-mock">
            <OrderedListOutlined /> 步骤条：{{ (field.options ?? []).join(' → ') || '步骤一 → 步骤二' }}
          </div>
          <div class="fd-field-actions">
            <a title="上移" @click.stop="moveField(idx, -1)">
              <ArrowUpOutlined />
            </a>
            <a title="下移" @click.stop="moveField(idx, 1)">
              <ArrowDownOutlined />
            </a>
            <a class="fd-danger" title="删除" @click.stop="removeField(idx)">
              <DeleteOutlined />
            </a>
          </div>
          </div>
        </div>
      </div>

      <!-- 右侧属性面板 -->
      <div class="fd-props">
        <template v-if="selected">
          <div class="fd-panel-title">控件属性</div>
          <a-form layout="vertical" class="fd-props-form">
            <a-form-item :label="fieldLabelText(selected.type)" :required="!OPTIONAL_LABEL_TYPES.includes(selected.type)">
              <a-input v-model:value="selected.label" :maxlength="selected.type === 'staticText' ? 500 : (selected.type === 'alert' ? 100 : 30)" @change="dirty = true" />
            </a-form-item>
            <a-form-item v-if="!isDisplayField(selected.type)" label="字段名（提交 key）" required>
              <a-input v-model:value="selected.key" :maxlength="50" placeholder="如 amount"
                @change="dirty = true" />
            </a-form-item>
            <a-form-item v-if="!isDisplayField(selected.type)" label="提示文字">
              <a-input v-model:value="selected.placeholder" :maxlength="100" placeholder="选填"
                @change="dirty = true" />
            </a-form-item>
            <a-form-item label="占列宽度">
              <a-select v-model:value="selected.span" @change="dirty = true">
                <a-select-option :value="24">整行</a-select-option>
                <a-select-option :value="18">3/4 行</a-select-option>
                <a-select-option :value="16">2/3 行</a-select-option>
                <a-select-option :value="12">半行（一行两个）</a-select-option>
                <a-select-option :value="8">1/3 行（一行三个）</a-select-option>
                <a-select-option :value="6">1/4 行（一行四个）</a-select-option>
              </a-select>
              <div class="fd-panel-hint">同一行的控件按占列宽度从左往右排列，放不下自动换行。</div>
            </a-form-item>
            <a-form-item v-if="!isDisplayField(selected.type)">
              <a-checkbox v-model:checked="selected.required" @change="dirty = true">必填</a-checkbox>
            </a-form-item>
            <a-form-item v-if="hasOptions(selected.type)" label="选项（每行一个）">
              <a-textarea :value="(selected.options ?? []).join('\n')" :rows="4"
                @change="(e: Event) => onOptionsChange(e, selected!)" />
            </a-form-item>
            <a-form-item v-if="selected.type === 'cascader' || selected.type === 'treeSelect'" label="级联选项（每行一条完整路径）">
              <a-textarea :value="cascadePathsText(selected)" :rows="5"
                placeholder="华东/江苏/南京&#10;华东/浙江/杭州&#10;华南/广东/深圳"
                @change="(e: Event) => onCascadeOptionsChange(e, selected!)" />
              <div class="fd-panel-hint">每行一条路径，用「/」分隔层级；同名父节点自动合并。留空则控件无选项。</div>
            </a-form-item>
            <a-form-item v-if="selected.type === 'rate'" label="满分星数">
              <a-input-number v-model:value="selected.count" :min="3" :max="20" style="width: 100%"
                @change="dirty = true" />
              <a-checkbox v-model:checked="selected.allowHalf" style="margin-top: 8px"
                @change="dirty = true">允许半星</a-checkbox>
            </a-form-item>
            <template v-if="selected.type === 'slider'">
              <a-form-item label="最小值"><a-input-number v-model:value="selected.min" style="width: 100%" @change="dirty = true" /></a-form-item>
              <a-form-item label="最大值"><a-input-number v-model:value="selected.max" style="width: 100%" @change="dirty = true" /></a-form-item>
              <a-form-item label="步长"><a-input-number v-model:value="selected.step" :min="1" style="width: 100%" @change="dirty = true" /></a-form-item>
            </template>
            <template v-if="isFileType(selected.type)">
              <a-form-item label="允许的文件类型">
                <a-input v-model:value="selected.accept" :placeholder="fileAcceptPlaceholder(selected.type)"
                  @change="dirty = true" />
                <div class="fd-panel-hint">填写扩展名或 MIME，多个用英文逗号分隔；仅作浏览器选择过滤，服务端仍按文件中心规则校验。</div>
              </a-form-item>
              <a-form-item :label="selected.type === 'image' ? '最多上传张数' : '最多上传数量'">
                <a-input-number v-model:value="selected.maxCount" :min="1" :max="20" style="width: 100%"
                  @change="dirty = true" />
              </a-form-item>
            </template>
            <a-form-item v-if="selected.type === 'alert'" label="提示类型">
              <a-select v-model:value="selected.alertType" @change="dirty = true">
                <a-select-option value="info">信息</a-select-option>
                <a-select-option value="success">成功</a-select-option>
                <a-select-option value="warning">警告</a-select-option>
                <a-select-option value="error">错误</a-select-option>
              </a-select>
            </a-form-item>
            <a-form-item v-if="CONTENT_TYPES.includes(selected.type)" label="正文内容">
              <a-textarea v-model:value="selected.content" :rows="3" :maxlength="1000"
                placeholder="选填，支持换行" @change="dirty = true" />
            </a-form-item>
            <a-form-item v-if="selected.type === 'richText'" label="编辑器预设">
              <a-select v-model:value="selected.richPreset" @change="dirty = true">
                <a-select-option value="notice">完整（标题/图片/颜色/对齐）</a-select-option>
                <a-select-option value="comment">简洁（纯文字/列表/链接）</a-select-option>
                <a-select-option value="kb">知识库（同完整）</a-select-option>
              </a-select>
              <div class="fd-panel-hint">插入的图片通过文件中心上传，不写入表单 JSON，避免撑爆数据量。</div>
            </a-form-item>
          </a-form>
        </template>
        <div v-else class="fd-panel-empty">
          <p>选中画布中的控件后在此配置属性。</p>
          <p>拖拽画布中的控件可调整顺序。</p>
        </div>
      </div>
    </div>

    <!-- 预览弹窗 -->
    <a-modal v-model:open="previewOpen" title="表单预览" width="720px" :footer="null">
      <XCFormRender :schema="previewSchema" :model-value="previewModel" :readonly-types="FILE_TYPES" />
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { message } from 'ant-design-vue';
import {
  AlignLeftOutlined, ApartmentOutlined, AppstoreOutlined, ArrowDownOutlined, ArrowLeftOutlined,
  ArrowUpOutlined, BarsOutlined, CalendarOutlined, CheckCircleOutlined, CheckSquareOutlined,
  ClockCircleOutlined, DeleteOutlined, DoubleRightOutlined, EditOutlined, EyeOutlined,
  FieldTimeOutlined, FileTextOutlined, ForkOutlined, InboxOutlined, InfoCircleOutlined,
  LineOutlined, LinkOutlined, MenuFoldOutlined, NumberOutlined, OrderedListOutlined,
  PictureOutlined, ProfileOutlined, SaveOutlined, SlidersOutlined, SoundOutlined, StarOutlined,
  SwapOutlined, UnorderedListOutlined, UploadOutlined, VideoCameraOutlined,
} from '@ant-design/icons-vue';

import XCFormRender from '@/components/xuanchen/XCFormRender.vue';
import {
  getFormDetailApi, saveFormApi,
} from './form.api';
import type { FormCascaderOption, FormFieldSchema, FormFieldType } from '../businessprocess.types';
import { FORM_FILE_TYPES, isDisplayField } from '../businessprocess.types';

const route = useRoute();
const router = useRouter();

const formId = route.params.id as string;
const formName = ref('');
const remark = ref('');
const saving = ref(false);
const dirty = ref(false);

/** 字段设计（带 uid 供拖拽/选中定位，保存时剔除） */
interface DesignerField extends FormFieldSchema {
  uid: string;
}

interface PaletteItem {
  type: FormFieldType;
  label: string;
  icon: unknown;
}

interface PaletteGroup {
  title: string;
  items: PaletteItem[];
}

/** 按用途分组，仅调整左侧面板的展示顺序；控件类型与数据模型不变 */
const PALETTE_GROUPS: PaletteGroup[] = [
  {
    title: '基础字段',
    items: [
      { type: 'input', label: '单行输入', icon: EditOutlined },
      { type: 'textarea', label: '多行输入', icon: AlignLeftOutlined },
      { type: 'number', label: '数字', icon: NumberOutlined },
      { type: 'slider', label: '滑块', icon: SlidersOutlined },
      { type: 'date', label: '日期', icon: CalendarOutlined },
      { type: 'dateRange', label: '日期范围', icon: FieldTimeOutlined },
      { type: 'time', label: '时间', icon: ClockCircleOutlined },
      { type: 'timeRange', label: '时间范围', icon: FieldTimeOutlined },
      { type: 'rate', label: '评分', icon: StarOutlined },
    ],
  },
  {
    title: '选择字段',
    items: [
      { type: 'select', label: '下拉选择', icon: UnorderedListOutlined },
      { type: 'treeSelect', label: '树形选择', icon: ApartmentOutlined },
      { type: 'cascader', label: '级联选择', icon: ForkOutlined },
      { type: 'segmented', label: '分段选择', icon: BarsOutlined },
      { type: 'radio', label: '单选', icon: CheckCircleOutlined },
      { type: 'checkbox', label: '多选', icon: CheckSquareOutlined },
      { type: 'switch', label: '开关', icon: SwapOutlined },
      { type: 'transfer', label: '穿梭框', icon: DoubleRightOutlined },
    ],
  },
  {
    title: '文件与富文本',
    items: [
      { type: 'upload', label: '文件', icon: UploadOutlined },
      { type: 'image', label: '图片', icon: PictureOutlined },
      { type: 'audio', label: '音频', icon: SoundOutlined },
      { type: 'video', label: '视频', icon: VideoCameraOutlined },
      { type: 'richText', label: '富文本', icon: FileTextOutlined },
    ],
  },
  {
    title: '展示与布局',
    items: [
      { type: 'staticText', label: '静态文字', icon: FileTextOutlined },
      { type: 'divider', label: '分割线', icon: LineOutlined },
      { type: 'groupTitle', label: '分组标题', icon: LinkOutlined },
      { type: 'card', label: '卡片', icon: AppstoreOutlined },
      { type: 'collapse', label: '折叠面板', icon: MenuFoldOutlined },
      { type: 'tabs', label: '标签页', icon: ProfileOutlined },
      { type: 'alert', label: '提示说明', icon: InfoCircleOutlined },
      { type: 'steps', label: '步骤条', icon: OrderedListOutlined },
    ],
  },
];

const PALETTE_ITEMS = PALETTE_GROUPS.flatMap((group) => group.items);
/** 预览弹窗里文件类控件按只读渲染，避免弹窗内真的上传 */
const FILE_TYPES = FORM_FILE_TYPES;

const fields = ref<DesignerField[]>([]);
const selectedUid = ref('');
const selected = computed(() => fields.value.find((f) => f.uid === selectedUid.value) ?? null);

let uidSeq = 1;
const nextUid = () => `f${Date.now()}_${uidSeq++}`;
const hasOptions = (type: FormFieldType) => [
  'select', 'radio', 'checkbox', 'transfer', 'segmented', 'tabs', 'steps',
].includes(type);
const isFileType = (type: FormFieldType) => FORM_FILE_TYPES.includes(type);
/** 有正文内容的展示控件 */
const CONTENT_TYPES: FormFieldType[] = ['card', 'collapse', 'alert', 'tabs'];
/** 标签可留空的控件（divider/tabs/steps 的内容由选项或留空决定） */
const OPTIONAL_LABEL_TYPES: FormFieldType[] = ['divider', 'tabs', 'steps'];
const fieldLabelText = (type: FormFieldType) => {
  if (type === 'staticText') return '文字内容';
  if (type === 'groupTitle') return '标题文字';
  if (type === 'card' || type === 'collapse') return '标题文字';
  if (type === 'alert') return '提示标题';
  if (type === 'tabs' || type === 'steps' || type === 'divider') return '标题文字（选填）';
  return '标签';
};
const fileAcceptPlaceholder = (type: FormFieldType) => {
  if (type === 'image') return '默认 image/jpeg,image/png';
  if (type === 'audio') return '默认 audio/*';
  if (type === 'video') return '默认 video/*';
  return '如 .pdf,.doc,.docx，留空不限制';
};
/** 整行显示的控件（与 XCFormRender.spanOf 兜底规则一致） */
const FULL_WIDTH_TYPES: FormFieldType[] = [
  'textarea', 'upload', 'image', 'audio', 'video', 'richText', 'staticText', 'divider',
  'cascader', 'groupTitle', 'card', 'collapse', 'tabs', 'alert', 'steps', 'transfer',
];

const makeField = (type: FormFieldType): DesignerField => {
  return {
    uid: nextUid(),
    type,
    label: type === 'staticText' ? '在这里填写静态文字内容'
      : type === 'divider' || type === 'tabs' || type === 'steps' ? ''
      : PALETTE_ITEMS.find((p) => p.type === type)?.label ?? type,
    // 无值控件仍给一个稳定的 key（设计器内部定位用），但不写入 formData、不参与校验
    key: uniqueKey(type),
    placeholder: '',
    required: false,
    span: FULL_WIDTH_TYPES.includes(type) ? 24 : 12,
    options: hasOptions(type) ? ['选项1', '选项2', '选项3'] : undefined,
    content: CONTENT_TYPES.includes(type) ? '' : undefined,
    alertType: type === 'alert' ? 'info' : undefined,
    ...(type === 'cascader' || type === 'treeSelect' ? { cascadeOptions: [] } : {}),
    ...(type === 'rate' ? { count: 5, allowHalf: false } : {}),
    ...(type === 'slider' ? { min: 0, max: 100, step: 1 } : {}),
    ...(type === 'upload' ? { accept: '', maxCount: 5 } : {}),
    ...(type === 'image' ? { accept: 'image/jpeg,image/png', maxCount: 5 } : {}),
    ...(type === 'audio' ? { accept: 'audio/*', maxCount: 5 } : {}),
    ...(type === 'video' ? { accept: 'video/*', maxCount: 5 } : {}),
    ...(type === 'richText' ? { richPreset: 'notice' as const } : {}),
  };
};

/** 设计器画布占列（与 XCFormRender.spanOf 兜底规则一致） */
const spanOf = (field: DesignerField) => {
  const raw = Number(field.span ?? (FULL_WIDTH_TYPES.includes(field.type) ? 24 : 12));
  return Math.min(24, Math.max(1, Number.isFinite(raw) ? Math.round(raw) : 24));
};

/** 生成不重复的字段名：类型前缀 + 序号 */
const uniqueKey = (type: FormFieldType) => {
  const used = new Set(fields.value.map((f) => f.key));
  let seq = fields.value.length + 1;
  let key = `${type}${seq}`;
  while (used.has(key)) {
    seq += 1;
    key = `${type}${seq}`;
  }
  return key;
};

// ---------- 拖拽：新增 ----------
const canvasDropActive = ref(false);
const dragOverIndex = ref(-1);
/** 当前拖拽来源：palette=新增控件，move=画布内调整顺序 */
let dragSource: { kind: 'palette'; type: FormFieldType } | { kind: 'move'; from: number } | null = null;

const onPaletteDragStart = (e: DragEvent, item: { type: FormFieldType }) => {
  dragSource = { kind: 'palette', type: item.type };
  e.dataTransfer?.setData('text/plain', item.type);
};

const onFieldDragStart = (e: DragEvent, idx: number) => {
  dragSource = { kind: 'move', from: idx };
  e.dataTransfer?.setData('text/plain', String(idx));
};

const onCanvasDrop = () => {
  canvasDropActive.value = false;
  if (dragSource?.kind === 'palette') {
    fields.value.push(makeField(dragSource.type));
    selectedUid.value = fields.value[fields.value.length - 1].uid;
    dirty.value = true;
  } else if (dragSource?.kind === 'move') {
    // 落到画布空白处 = 移到末尾
    moveFieldTo(dragSource.from, fields.value.length - 1);
    dirty.value = true;
  }
  dragSource = null;
  dragOverIndex.value = -1;
};

const onFieldDrop = (_e: DragEvent, idx: number) => {
  if (dragSource?.kind === 'palette') {
    fields.value.splice(idx, 0, makeField(dragSource.type));
    selectedUid.value = fields.value[idx].uid;
    dirty.value = true;
  } else if (dragSource?.kind === 'move') {
    moveFieldTo(dragSource.from, idx);
    dirty.value = true;
  }
  dragSource = null;
  dragOverIndex.value = -1;
};

const moveFieldTo = (from: number, to: number) => {
  if (from === to || from < 0 || from >= fields.value.length) return;
  const [item] = fields.value.splice(from, 1);
  fields.value.splice(to, 0, item);
};

const moveField = (idx: number, delta: number) => {
  const to = idx + delta;
  if (to < 0 || to >= fields.value.length) return;
  moveFieldTo(idx, to);
  dirty.value = true;
};

const removeField = (idx: number) => {
  if (fields.value[idx].uid === selectedUid.value) {
    selectedUid.value = '';
  }
  fields.value.splice(idx, 1);
  dirty.value = true;
};

const onOptionsChange = (e: Event, field: DesignerField) => {
  const text = (e.target as HTMLTextAreaElement).value;
  field.options = text.split('\n').map((s) => s.trim()).filter(Boolean);
  dirty.value = true;
};

/** 树形选项 → 「父/子/孙」文本，供属性面板编辑 */
const cascadePathsText = (field: DesignerField): string => {
  const lines: string[] = [];
  const walk = (nodes: FormCascaderOption[], prefix: string[]) => {
    for (const node of nodes) {
      const path = [...prefix, node.label];
      if (node.children?.length) walk(node.children, path);
      else lines.push(path.join('/'));
    }
  };
  walk(field.cascadeOptions ?? [], []);
  return lines.join('\n');
};

/** 「父/子/孙」文本 → 树形选项；同名兄弟节点自动合并 */
const onCascadeOptionsChange = (e: Event, field: DesignerField) => {
  const roots: FormCascaderOption[] = [];
  const text = (e.target as HTMLTextAreaElement).value;
  for (const raw of text.split('\n')) {
    const parts = raw.split('/').map((s) => s.trim()).filter(Boolean);
    if (!parts.length) continue;
    let siblings = roots;
    for (const part of parts) {
      let node = siblings.find((n) => n.value === part);
      if (!node) {
        node = { label: part, value: part };
        siblings.push(node);
      }
      siblings = node.children ?? (node.children = []);
    }
  }
  field.cascadeOptions = roots;
  dirty.value = true;
};

// ---------- 加载 / 保存 ----------
const parseSchema = (schemaJson?: string): DesignerField[] => {
  if (!schemaJson) return [];
  try {
    const obj = JSON.parse(schemaJson);
    if (!Array.isArray(obj?.fields)) return [];
    return obj.fields.map((f: FormFieldSchema) => ({
      ...f,
      uid: nextUid(),
      span: f.span ?? (FULL_WIDTH_TYPES.includes(f.type) ? 24 : 12),
    }));
  } catch {
    return [];
  }
};

const serialize = () =>
  JSON.stringify({
    fields: fields.value.map(({ uid: _uid, ...rest }) => rest),
  });

onMounted(async () => {
  const res = await getFormDetailApi(formId);
  if (res.code !== 200 || !res.data) {
    message.error(res.msg || '加载表单失败');
    return;
  }
  formName.value = res.data.formName ?? '';
  remark.value = res.data.remark ?? '';
  fields.value = parseSchema(res.data.schemaJson);
});

const handleSave = async () => {
  if (!formName.value.trim()) {
    message.warning('请输入表单名称');
    return;
  }
  // 字段名重复校验（无值展示控件不写入 formData，不参与重复校验）
  const keys = fields.value.filter((f) => !isDisplayField(f.type)).map((f) => f.key.trim()).filter(Boolean);
  if (new Set(keys).size !== keys.length) {
    message.warning('存在重复的字段名，请修改后保存');
    return;
  }
  // 展示类控件按 label 是否可选校验；其他控件标签与字段名必填
  if (fields.value.some((f) =>
    (isDisplayField(f.type) && !OPTIONAL_LABEL_TYPES.includes(f.type) && !f.label.trim())
    || (!isDisplayField(f.type) && (!f.key.trim() || !f.label.trim()))
  )) {
    message.warning('控件的标题和字段名不能为空（请检查未填写标题的展示控件）');
    return;
  }
  saving.value = true;
  try {
    const res = await saveFormApi(formId, formName.value.trim(), remark.value.trim(), serialize());
    if (res.code === 200) {
      dirty.value = false;
      message.success('保存成功！');
    } else {
      message.error(res.msg || '保存失败');
    }
  } finally {
    saving.value = false;
  }
};

const handleBack = () => {
  if (dirty.value && !window.confirm('有未保存的更改，确定离开吗？')) return;
  router.push('/businessprocess/form');
};

// ---------- 预览 ----------
const previewOpen = ref(false);
const previewSchema = computed(() => serialize());
const previewModel = ref<Record<string, unknown>>({});

const openPreview = () => {
  previewModel.value = {};
  previewOpen.value = true;
};
</script>

<style scoped>
.form-designer {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: var(--ant-color-bg-layout);
  /* 兜底：未单独声明 color 的纯 HTML 文字（标题/字段标签等）不能靠继承 body 深色，
     否则暗色主题下黑字压深底；统一在这里给正文色，子元素按需再覆盖 */
  color: var(--xc-text-main);
}

.fd-toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 16px;
  background: var(--ant-color-bg-container);
  border-bottom: 1px solid var(--xc-border);
}

.fd-title {
  font-weight: 500;
  color: var(--xc-text-main);
}

.fd-spacer {
  flex: 1;
}

.fd-body {
  display: flex;
  flex: 1;
  overflow: hidden;
}

.fd-panel-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--xc-text-main);
  margin-bottom: 10px;
}

/* 左侧控件面板 */
.fd-palette {
  width: 200px;
  padding: 12px;
  background: var(--ant-color-bg-container);
  border-right: 1px solid var(--xc-border);
  overflow: auto;
}

.fd-palette-group + .fd-palette-group {
  margin-top: 14px;
}

.fd-palette-group-title {
  font-size: 12px;
  font-weight: 600;
  color: var(--xc-text-sub);
  margin-bottom: 6px;
  padding-left: 2px;
}

.fd-palette-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}

.fd-palette-item {
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 6px;
  padding: 6px 8px;
  border: 1px dashed var(--xc-border);
  border-radius: 6px;
  font-size: 12px;
  color: var(--xc-text-sub);
  cursor: grab;
  user-select: none;
  /* 用主题主色浅底而非 --ant-color-fill-quaternary：后者在暗色桥接里是全局固定
     #2a2a2a 中性灰（不随科技/暖夜的主题色走），会与深蓝/咖啡面板割裂成"灰底蓝框" */
  background: var(--xc-primary-bg);
}

/* 图标固定不被压缩；长文字省略，避免双列下挤破布局 */
.fd-palette-item :deep(.anticon) {
  flex-shrink: 0;
}

.fd-palette-item > span {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.fd-palette-item:hover {
  border-color: var(--xc-primary);
  color: var(--xc-primary);
}

.fd-palette-tip {
  margin-top: 12px;
  font-size: 12px;
  color: var(--xc-text-muted);
  text-align: center;
}

/* 中间画布 */
.fd-canvas {
  flex: 1;
  overflow: auto;
  padding: 20px;
}

.fd-canvas.drop-active {
  outline: 2px dashed var(--xc-primary);
  outline-offset: -6px;
}

.fd-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  margin-top: 120px;
  color: var(--xc-text-muted);
}

.fd-empty-icon {
  font-size: 40px;
  color: var(--xc-text-muted);
}

.fd-empty-tip {
  font-size: 12px;
  color: var(--xc-text-muted);
}

/* 画布内 24 列网格：控件按 span 占列，天然支持多列并排 */
.fd-canvas-inner {
  display: grid;
  grid-template-columns: repeat(24, minmax(0, 1fr));
  gap: 12px;
  max-width: 960px;
  margin: 0 auto;
}

.fd-field {
  position: relative;
  padding: 12px 40px 12px 16px;
  background: var(--ant-color-bg-container);
  border: 1px solid var(--xc-border);
  border-radius: 6px;
  cursor: grab;
}

.fd-field.selected {
  border-color: var(--xc-primary);
  box-shadow: 0 0 0 2px var(--xc-primary-bg);
}

.fd-field.drag-over {
  border-top: 2px solid var(--xc-primary);
}

.fd-field-label {
  font-size: 13px;
  margin-bottom: 6px;
}

.fd-required {
  color: #f53f3f;
  margin-left: 2px;
}

/* 设计器里的文件控件只作示意，不能真的上传（预览弹窗由 XCFormRender 以编辑态渲染） */
.fd-upload-mock {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  min-height: 32px;
  border: 1px dashed var(--xc-border);
  border-radius: 6px;
  color: var(--xc-text-muted);
  font-size: 12px;
  background: var(--ant-color-bg-container);
}

.fd-static-mock {
  min-height: 32px;
  display: flex;
  align-items: center;
  color: var(--xc-text-sub);
  font-size: 13px;
  line-height: 1.6;
  white-space: pre-wrap;
}

.fd-divider-mock {
  margin: 8px 0;
}

.fd-group-title-mock {
  font-size: 15px;
  font-weight: 600;
  color: var(--xc-text-main);
  border-left: 3px solid var(--xc-primary);
  padding-left: 8px;
  line-height: 1.5;
}

.fd-card-mock {
  border: 1px solid var(--xc-border);
  border-radius: 6px;
  background: var(--ant-color-bg-container);
  overflow: hidden;
}

.fd-card-title {
  padding: 8px 12px;
  font-weight: 600;
  color: var(--xc-text-main);
  border-bottom: 1px solid var(--xc-border);
}

.fd-card-body {
  padding: 10px 12px;
  min-height: 36px;
  color: var(--xc-text-sub);
  font-size: 13px;
  white-space: pre-wrap;
}

.fd-alert-mock {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 12px;
  border-radius: 6px;
  font-size: 13px;
  color: var(--xc-text-main);
  background: var(--xc-primary-bg);
  border: 1px solid var(--xc-border);
}

.fd-alert-success { color: #52c41a; }
.fd-alert-warning { color: #faad14; }
.fd-alert-error { color: #ff4d4f; }

.fd-rich-mock {
  min-height: 90px;
  align-items: flex-start;
  padding-top: 12px;
}

.fd-field-actions {
  position: absolute;
  right: 8px;
  top: 8px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  color: var(--xc-text-muted);
}

.fd-field-actions a {
  color: inherit;
}

.fd-field-actions a:hover {
  color: var(--xc-primary);
}

.fd-field-actions .fd-danger:hover {
  color: #f53f3f;
}

/* 右侧属性面板 */
.fd-props {
  width: 280px;
  padding: 12px;
  background: var(--ant-color-bg-container);
  border-left: 1px solid var(--xc-border);
  overflow: auto;
}

.fd-props-form :deep(.ant-form-item) {
  margin-bottom: 14px;
}

.fd-panel-empty {
  color: var(--xc-text-muted);
  font-size: 13px;
  padding-top: 24px;
}

.fd-panel-hint {
  font-size: 12px;
  color: var(--xc-text-muted);
  margin-top: 4px;
  line-height: 1.6;
}

.fd-props :deep(.ant-select) {
  width: 100%;
}
</style>
