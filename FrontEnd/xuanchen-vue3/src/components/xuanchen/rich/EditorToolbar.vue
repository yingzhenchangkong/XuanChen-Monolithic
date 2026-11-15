<template>
  <!-- 工具栏布局对齐 DMS 的 TiptapEditor.vue：按「文本样式 → 文字颜色 → 标题 → 块级 → 对齐 → 列表 → 插入 → 历史」分组，
       组间用细分隔线断开；按钮统一 30×30 图标 + hover 中文提示，颜色按钮带底部当前色条。
       标题仍是带回显的 a-select、链接仍用弹窗、图片仍走文件中心；
       颜色改为「推荐颜色 + 自动 + 主题颜色 + 标准色 + 其他颜色」的色板浮层（XCColorPanel），
       「其他颜色」在色板右侧展开自绘取色器，复用原有 set/unset 命令；
       「高亮」复用 textStyle.backgroundColor（荧光黄），不引入新 mark、后端 schema v1 无需变更；
       comment 模式下整组隐藏的按钮连同分隔线一起不渲染。 -->
  <div class="xc-rich-toolbar">
    <!-- 文本样式 -->
    <a-tooltip title="加粗（Ctrl+B）">
      <button type="button" class="xc-tool-btn" :class="{ 'is-active': active('bold') }" @click="toggleBold">
        <BoldOutlined />
      </button>
    </a-tooltip>
    <a-tooltip title="斜体（Ctrl+I）">
      <button type="button" class="xc-tool-btn" :class="{ 'is-active': active('italic') }" @click="toggleItalic">
        <ItalicOutlined />
      </button>
    </a-tooltip>
    <a-tooltip title="下划线（Ctrl+U）">
      <button type="button" class="xc-tool-btn" :class="{ 'is-active': active('underline') }" @click="toggleUnderline">
        <UnderlineOutlined />
      </button>
    </a-tooltip>
    <a-tooltip title="删除线">
      <button type="button" class="xc-tool-btn" :class="{ 'is-active': active('strike') }" @click="toggleStrike">
        <StrikethroughOutlined />
      </button>
    </a-tooltip>

    <!-- 文字颜色 / 文字背景颜色：点击图标弹出色板，图标下方色条显示当前选区实际应用的颜色 -->
    <template v-if="props.preset !== 'comment'">
      <a-tooltip title="文字颜色">
        <a-dropdown v-model:open="textOpen" :trigger="['click']" overlay-class-name="xc-color-dropdown"
          :destroy-popup-on-hide="true">
          <button type="button" class="xc-tool-color" :style="{ '--color-bar': currentTextColor || FALLBACK_COLOR }">
            <FontColorsOutlined />
          </button>
          <template #overlay>
            <XCColorPanel title="字体颜色" :open="textOpen" :current="currentTextColor"
              @select="applyTextColor" />
          </template>
        </a-dropdown>
      </a-tooltip>
      <a-tooltip title="文字背景颜色">
        <a-dropdown v-model:open="bgOpen" :trigger="['click']" overlay-class-name="xc-color-dropdown"
          :destroy-popup-on-hide="true">
          <button type="button" class="xc-tool-color" :style="{ '--color-bar': currentBgColor || FALLBACK_COLOR }">
            <BgColorsOutlined />
          </button>
          <template #overlay>
            <XCColorPanel title="文字背景颜色" auto-none :open="bgOpen" :current="currentBgColor"
              @select="applyBgColor" />
          </template>
        </a-dropdown>
      </a-tooltip>
      <a-tooltip title="高亮">
        <button type="button" class="xc-tool-btn" :class="{ 'is-active': isHighlighted }"
          @click="toggleHighlight">
          <HighlightOutlined />
        </button>
      </a-tooltip>
    </template>

    <!-- 标题 -->
    <template v-if="props.preset !== 'comment'">
      <span class="xc-tool-sep" />
      <a-select :value="currentHeading" size="small" style="width: 96px" :options="headingOptions" @change="setHeading" />
    </template>

    <!-- 块级：引用 / 行内代码 / 代码块 / 分割线 -->
    <span class="xc-tool-sep" />
    <a-tooltip v-if="props.preset !== 'comment'" title="引用">
      <button type="button" class="xc-tool-btn" :class="{ 'is-active': active('blockquote') }"
        @click="toggleBlockquote">
        <FileTextOutlined />
      </button>
    </a-tooltip>
    <a-tooltip title="行内代码">
      <button type="button" class="xc-tool-btn" :class="{ 'is-active': active('code') }" @click="toggleCode">
        <CreditCardOutlined />
      </button>
    </a-tooltip>
    <a-tooltip v-if="props.preset !== 'comment'" title="代码块">
      <button type="button" class="xc-tool-btn" :class="{ 'is-active': active('codeBlock') }" @click="toggleCodeBlock">
        <CodeOutlined />
      </button>
    </a-tooltip>
    <a-tooltip v-if="props.preset !== 'comment'" title="分割线">
      <button type="button" class="xc-tool-btn" @click="setHr"><MinusOutlined /></button>
    </a-tooltip>

    <!-- 对齐 -->
    <template v-if="props.preset !== 'comment'">
      <span class="xc-tool-sep" />
      <a-tooltip title="左对齐">
        <button type="button" class="xc-tool-btn" @click="setAlign('left')"><AlignLeftOutlined /></button>
      </a-tooltip>
      <a-tooltip title="居中对齐">
        <button type="button" class="xc-tool-btn" @click="setAlign('center')"><AlignCenterOutlined /></button>
      </a-tooltip>
      <a-tooltip title="右对齐">
        <button type="button" class="xc-tool-btn" @click="setAlign('right')"><AlignRightOutlined /></button>
      </a-tooltip>
    </template>

    <!-- 列表 -->
    <span class="xc-tool-sep" />
    <a-tooltip title="无序列表">
      <button type="button" class="xc-tool-btn" :class="{ 'is-active': active('bulletList') }" @click="toggleBulletList">
        <UnorderedListOutlined />
      </button>
    </a-tooltip>
    <a-tooltip title="有序列表">
      <button type="button" class="xc-tool-btn" :class="{ 'is-active': active('orderedList') }"
        @click="toggleOrderedList">
        <OrderedListOutlined />
      </button>
    </a-tooltip>

    <!-- 插入：链接 / 图片 -->
    <span class="xc-tool-sep" />
    <a-tooltip title="插入链接">
      <button type="button" class="xc-tool-btn" :class="{ 'is-active': active('link') }" @click="openLink">
        <LinkOutlined />
      </button>
    </a-tooltip>
    <a-tooltip v-if="props.preset !== 'comment'" title="上传图片">
      <button type="button" class="xc-tool-btn" @click="pickImage"><PictureOutlined /></button>
    </a-tooltip>

    <!-- 历史 / 清除 -->
    <span class="xc-tool-sep" />
    <a-tooltip title="撤销（Ctrl+Z）">
      <button type="button" class="xc-tool-btn" :disabled="!canUndo" @click="undo"><UndoOutlined /></button>
    </a-tooltip>
    <a-tooltip title="重做（Ctrl+Y）">
      <button type="button" class="xc-tool-btn" :disabled="!canRedo" @click="redo"><RedoOutlined /></button>
    </a-tooltip>
    <a-tooltip title="清除格式">
      <button type="button" class="xc-tool-btn" :disabled="!canClearFormat" @click="clearFormat">
        <ClearOutlined />
      </button>
    </a-tooltip>
  </div>

  <!-- 只作「上传图片」图标按钮的文件选择器，必须隐藏；内联 hidden + display:none 避免全局 CSS 未加载时露出浏览器原生的「选择文件」 -->
  <input ref="fileInput" class="xc-rich-file" type="file" accept="image/*" multiple hidden
    style="display: none" @change="onPick" />
  <a-modal v-model:open="linkVisible" title="插入链接" ok-text="确定" cancel-text="取消" @ok="applyLink">
    <a-input v-model:value="linkValue" placeholder="https://example.com" allow-clear />
  </a-modal>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import type { Editor } from '@tiptap/core'
import { insertRichImage } from './extensions/XcImage'
import XCColorPanel from './XCColorPanel.vue'
import type { RichPreset } from './richContent'

const props = defineProps<{ editor?: Editor; preset: RichPreset }>()
const version = ref(0)
const linkVisible = ref(false)
const linkValue = ref('')
const fileInput = ref<HTMLInputElement | null>(null)
const textOpen = ref(false)
const bgOpen = ref(false)
/** 无颜色（自动）时色条的回退色，文字色/背景色默认都是黑色 */
const FALLBACK_COLOR = '#000000'
/** 当前选区实际应用的颜色：驱动色板选中态与按钮下方色条，空串表示「自动」 */
const currentTextColor = computed(() => {
  void version.value
  return (props.editor?.getAttributes('textStyle').color as string | undefined) ?? ''
})
const currentBgColor = computed(() => {
  void version.value
  return (props.editor?.getAttributes('textStyle').backgroundColor as string | undefined) ?? ''
})
/** 高亮色：荧光黄。高亮复用 textStyle.backgroundColor，不引入新 mark，后端 schema v1 无需变更 */
const HIGHLIGHT_COLOR = '#fff200'

let bound: Editor | undefined
const refresh = () => { version.value++ }
const bind = (ed?: Editor) => {
  if (bound && bound !== ed) bound.off('transaction', refresh)
  bound = ed
  if (ed) ed.on('transaction', refresh)
}
watch(() => props.editor, bind, { immediate: true })
onBeforeUnmount(() => bind(undefined))

const run = (fn: (ed: Editor) => void) => { if (props.editor) fn(props.editor) }
const active = (name: string, attrs?: Record<string, unknown>): boolean => {
  void version.value
  return props.editor?.isActive(name, attrs) ?? false
}
/** 撤销/重做：查 history 栈；version 随每次 transaction 变化，保证状态实时刷新 */
const canUndo = computed(() => { void version.value; return props.editor?.can().undo() ?? false })
const canRedo = computed(() => { void version.value; return props.editor?.can().redo() ?? false })
/** 有格式才允许「清除格式」：marks、或标题/引用/列表/代码块等非默认块 */
const CLEARABLE_BLOCKS = new Set(['heading', 'blockquote', 'codeBlock', 'bulletList', 'orderedList', 'listItem'])
const canClearFormat = computed(() => {
  void version.value
  const ed = props.editor
  if (!ed) return false
  const { state } = ed
  const { from, to, $from } = state.selection
  if ((state.storedMarks ?? $from.marks()).length > 0) return true
  for (let depth = $from.depth; depth > 0; depth--) {
    if (CLEARABLE_BLOCKS.has($from.node(depth).type.name)) return true
  }
  let found = false
  state.doc.nodesBetween(from, to, node => {
    if (found) return false
    if (node.marks.length > 0 || (node.isBlock && CLEARABLE_BLOCKS.has(node.type.name))) found = true
    return !found
  })
  return found
})
const currentHeading = computed(() => {
  void version.value
  for (const level of [1, 2, 3, 4, 5, 6]) {
    if (props.editor?.isActive('heading', { level })) return level
  }
  return 0
})
const headingOptions = [
  { label: '正文', value: 0 },
  { label: '标题 1', value: 1 },
  { label: '标题 2', value: 2 },
  { label: '标题 3', value: 3 },
  { label: '标题 4', value: 4 },
  { label: '标题 5', value: 5 },
  { label: '标题 6', value: 6 },
]

const setHeading = (value: number | string) => {
  const level = Number(value)
  run(ed => {
    if (level === 0) ed.chain().focus().setParagraph().run()
    else ed.chain().focus().toggleHeading({ level: level as 1 | 2 | 3 | 4 | 5 | 6 }).run()
  })
}
const undo = () => run(ed => ed.chain().focus().undo().run())
const redo = () => run(ed => ed.chain().focus().redo().run())
const toggleBold = () => run(ed => ed.chain().focus().toggleBold().run())
const toggleItalic = () => run(ed => ed.chain().focus().toggleItalic().run())
const toggleUnderline = () => run(ed => ed.chain().focus().toggleUnderline().run())
const toggleStrike = () => run(ed => ed.chain().focus().toggleStrike().run())
const toggleCode = () => run(ed => ed.chain().focus().toggleCode().run())
const toggleBulletList = () => run(ed => ed.chain().focus().toggleBulletList().run())
const toggleOrderedList = () => run(ed => ed.chain().focus().toggleOrderedList().run())
const toggleBlockquote = () => run(ed => ed.chain().focus().toggleBlockquote().run())
const toggleCodeBlock = () => run(ed => ed.chain().focus().toggleCodeBlock().run())
const setHr = () => run(ed => ed.chain().focus().setHorizontalRule().run())
const clearFormat = () => run(ed => ed.chain().focus().unsetAllMarks().clearNodes().run())
const setAlign = (value: 'left' | 'center' | 'right') =>
  run(ed => ed.chain().focus().setTextAlign(value).run())
const openLink = () => {
  linkValue.value = props.editor?.getAttributes('link').href ?? ''
  linkVisible.value = true
}
const applyLink = () => {
  const href = linkValue.value.trim()
  run(ed => {
    if (!href) ed.chain().focus().unsetLink().run()
    else ed.chain().focus().setLink({ href }).run()
  })
  linkVisible.value = false
}
/** 字体颜色：预设色 / 其他颜色 / 自动（null 走 unsetColor 清除） */
const applyTextColor = (color: string | null) => {
  textOpen.value = false
  run(ed => {
    if (color) ed.chain().focus().setColor(color).run()
    else ed.chain().focus().unsetColor().run()
  })
}
/** 文字背景色：官方 BackgroundColor 扩展挂在 textStyle mark 上，与文字颜色可叠加、可单独清除 */
const applyBgColor = (color: string | null) => {
  bgOpen.value = false
  run(ed => {
    if (color) ed.chain().focus().setBackgroundColor(color).run()
    else ed.chain().focus().unsetBackgroundColor().run()
  })
}
/** 高亮态：当前选区背景色是否为荧光黄（与「文字背景颜色」共用同一属性，故两者互斥而非叠加） */
const isHighlighted = computed(() => active('textStyle', { backgroundColor: HIGHLIGHT_COLOR }))
/** 一键高亮 / 取消高亮，复用官方 BackgroundColor 扩展的 set/unset 命令 */
const toggleHighlight = () => run(ed => {
  if (isHighlighted.value) ed.chain().focus().unsetBackgroundColor().run()
  else ed.chain().focus().setBackgroundColor(HIGHLIGHT_COLOR).run()
})
const pickImage = () => fileInput.value?.click()
const onPick = async (event: Event) => {
  const input = event.target as HTMLInputElement
  const files = Array.from(input.files ?? [])
  for (const file of files) {
    if (props.editor) await insertRichImage(props.editor, file)
  }
  input.value = ''
}
</script>
