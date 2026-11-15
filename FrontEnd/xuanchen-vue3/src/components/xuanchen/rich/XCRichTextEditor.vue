<template>
  <div class="xc-rich-editor">
    <EditorToolbar :editor="editor" :preset="preset" />
    <EditorContent :editor="editor" class="xc-rich-content" />
    <div class="xc-rich-footer">
      <span>字数 {{ charCount }} / 200000</span>
      <span class="xc-rich-tip">图片请用「上传图片」图标上传，勿直接粘贴截图</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { EditorContent, useEditor } from '@tiptap/vue-3'
import type { Editor, JSONContent } from '@tiptap/core'
import type { EditorView } from '@tiptap/pm/view'
import { message } from 'ant-design-vue'
import EditorToolbar from './EditorToolbar.vue'
import { buildExtensions } from './presets'
import { insertRichImage, pickImageFiles } from './extensions/XcImage'
import { isEmptyDoc, parseDoc, serializeDoc, type RichPreset } from './richContent'

const props = withDefaults(defineProps<{
  modelValue?: string
  preset?: RichPreset
  placeholder?: string
}>(), {
  modelValue: '',
  preset: 'notice' as RichPreset,
  placeholder: '请输入通知内容...',
})
const emit = defineEmits<{
  'update:modelValue': [value: string]
  ready: [editor: Editor]
}>()

const charCount = ref(0)
const countOf = (ed: Editor): number => {
  const storage = ed.storage as { characterCount?: { characters?: () => number } }
  return storage.characterCount?.characters?.() ?? 0
}

/** 粘贴清洗：截图走文件中心，网页内嵌 base64 图片一律拦下，避免正文被撑爆 */
const handlePaste = (_view: EditorView, event: ClipboardEvent): boolean => {
  const data = event.clipboardData
  if (!data) return false
  const html = data.getData('text/html') || ''
  if (/data:image\//i.test(html)) {
    message.warning('网页内嵌图片请用「上传图片」图标上传后再插入')
    return true
  }
  const files = pickImageFiles(data)
  if (files.length > 0) {
    const ed = editor.value
    if (ed) {
      void (async () => {
        for (const file of files) await insertRichImage(ed, file)
      })()
    }
    return true
  }
  return false
}

const editor = useEditor({
  extensions: buildExtensions(props.preset, props.placeholder),
  content: parseDoc(props.modelValue),
  editorProps: { handlePaste },
  onCreate: ({ editor: ed }) => {
    charCount.value = countOf(ed)
    emit('ready', ed)
  },
  onUpdate: ({ editor: ed }) => {
    charCount.value = countOf(ed)
    emit('update:modelValue', serializeDoc(ed.getJSON()))
  },
})

watch(() => props.modelValue, (value) => {
  const ed = editor.value
  if (!ed) return
  if (serializeDoc(ed.getJSON()) !== value) {
    ed.commands.setContent(parseDoc(value), { emitUpdate: false })
    charCount.value = countOf(ed)
  }
})

defineExpose({
  getJSON: (): JSONContent | undefined => editor.value?.getJSON(),
  isEmpty: (): boolean => isEmptyDoc(editor.value?.getJSON()),
  focus: () => editor.value?.commands.focus(),
})
</script>
