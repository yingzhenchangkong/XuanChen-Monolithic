<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import {
  THEME_COLORS, STANDARD_COLORS, RECOMMEND_COLORS,
  colorKey, hsvToHex, hexToHsv,
} from './colorPalette'

/**
 * 字体颜色 / 文字背景颜色共用的取色面板（Office 风格）。
 * 面板只负责「选了哪个颜色」，具体 Tiptap 命令由 EditorToolbar 决定，不把编辑器耦合进浮层。
 * 「其他颜色」用自绘 HSV 取色器并展开在色板右侧：浏览器原生取色弹窗会锚定到隐藏 input 的
 * 屏幕外坐标，导致首次点击无反应 / 弹到页面左上角，且选到相同色值时 change 不触发，故弃用。
 * 取色器默认收起，仅点击「其他颜色…」才展开；色板重新打开时会自动复位为收起态。
 */
const props = withDefaults(defineProps<{
  /** 无障碍标注，面板本身不渲染标题 */
  title?: string
  /** 当前选区已应用的颜色，空串表示「自动」 */
  current?: string
  /** 「自动」色块：字体颜色用黑色，背景颜色用「无填充」斜线 */
  autoNone?: boolean
  /** 所属下拉是否展开：展开/收起时都复位「其他颜色」，保证每次打开色板默认不展开取色器 */
  open?: boolean
}>(), {
  title: '颜色',
  current: '',
  autoNone: false,
  open: true,
})

const emit = defineEmits<{
  /** null = 自动（清除该颜色） */
  (e: 'select', color: string | null): void
}>()

const isActive = (value: string) => !!props.current && colorKey(value) === colorKey(props.current)

/* ---------------- 其他颜色：自绘 HSV 取色器，展开在色板右侧 ---------------- */
const panelRef = ref<HTMLElement | null>(null)
const customOpen = ref(false)
/** 右侧空间不足时翻到左侧，避免取色器超出视口 */
const flip = ref(false)
/** 色板每次展开/收起都复位：antd Dropdown 会缓存浮层，不复位会让上次点开的取色器在下次打开时残留 */
watch(() => props.open, () => {
  customOpen.value = false
  flip.value = false
})
/** 选「自动」或任意预设色时也收起取色器，只有点「其他颜色…」才会展开 */
const choose = (color: string | null) => {
  customOpen.value = false
  emit('select', color)
}
const hue = ref(0)
const sat = ref(0)
const val = ref(0)
const hexInput = ref('#000000')
const hex = computed(() => hsvToHex(hue.value, sat.value, val.value))
watch(hex, value => { hexInput.value = value })

const openCustom = () => {
  if (!customOpen.value) {
    const hsv = hexToHsv(props.current || '#000000')
    hue.value = hsv.h
    sat.value = hsv.s
    val.value = hsv.v
    hexInput.value = hsvToHex(hsv.h, hsv.s, hsv.v)
  }
  customOpen.value = !customOpen.value
  if (customOpen.value) {
    void nextTick(() => {
      const rect = panelRef.value?.getBoundingClientRect()
      flip.value = !!rect && rect.right + 240 > window.innerWidth
    })
  }
}

const svStyle = computed(() => ({
  background: `linear-gradient(to top, #000, transparent), linear-gradient(to right, #fff, transparent), hsl(${hue.value}, 100%, 50%)`,
}))
const svCursorStyle = computed(() => ({ left: `${sat.value * 100}%`, top: `${(1 - val.value) * 100}%` }))
const hueCursorStyle = computed(() => ({ left: `${hue.value / 360 * 100}%` }))

const svRef = ref<HTMLElement | null>(null)
const hueRef = ref<HTMLElement | null>(null)
const dragging = ref<'' | 'sv' | 'hue'>('')
const clamp01 = (n: number) => Math.min(1, Math.max(0, n))
const updateFromPointer = (kind: 'sv' | 'hue', event: PointerEvent) => {
  const el = kind === 'sv' ? svRef.value : hueRef.value
  if (!el) return
  const rect = el.getBoundingClientRect()
  const x = clamp01((event.clientX - rect.left) / rect.width)
  const y = clamp01((event.clientY - rect.top) / rect.height)
  if (kind === 'sv') {
    sat.value = x
    val.value = 1 - y
  } else {
    hue.value = x * 360
  }
}
const startDrag = (kind: 'sv' | 'hue', event: PointerEvent) => {
  dragging.value = kind
  ;(event.currentTarget as HTMLElement).setPointerCapture?.(event.pointerId)
  updateFromPointer(kind, event)
}
const onDragMove = (event: PointerEvent) => {
  if (dragging.value) updateFromPointer(dragging.value, event)
}
const endDrag = () => { dragging.value = '' }

/** HEX 输入（支持 #RRGGBB / RRGGBB），非法值回退到当前预览色 */
const commitHex = () => {
  const m = /^#?([0-9a-fA-F]{6})$/.exec(hexInput.value.trim())
  if (!m) {
    hexInput.value = hex.value
    return
  }
  const hsv = hexToHsv(`#${m[1]}`)
  hue.value = hsv.h
  sat.value = hsv.s
  val.value = hsv.v
}
const confirmCustom = () => {
  commitHex()
  emit('select', hex.value)
  customOpen.value = false
}
</script>

<template>
  <!-- 阻止 mousedown 冒泡与默认焦点转移：antd Dropdown 不会提前收起，编辑器选区也不会丢。
       HEX 输入框单独 @mousedown.stop（不 prevent），否则拿不到焦点。 -->
  <div ref="panelRef" class="xc-color-panel" :aria-label="title" @mousedown.stop.prevent>
    <button type="button" class="xc-color-auto" :class="{ 'is-active': !current }" @click="choose(null)">
      <span class="xc-color-auto-swatch" :class="{ 'is-none': autoNone }" />
      <span>自动</span>
    </button>

    <!-- 主题颜色：标题下方先给一行推荐色（取每列基色，10 个色块与下方 10 列一一对齐），
         再空出一点距离后是 5 档由浅到深的主题色网格。无独立标题，避免多占一行文字。 -->
    <div class="xc-color-label">主题颜色</div>
    <div class="xc-color-grid xc-color-grid-recommend">
      <button v-for="(c, i) in RECOMMEND_COLORS" :key="`r${i}`" type="button" class="xc-color-swatch"
        :class="{ 'is-active': isActive(c.value) }" :style="{ background: c.value }" :title="c.label"
        :aria-label="c.label" @click="choose(c.value)" />
    </div>
    <div class="xc-color-grid">
      <button v-for="(c, i) in THEME_COLORS" :key="`t${i}`" type="button" class="xc-color-swatch"
        :class="{ 'is-active': isActive(c.value) }" :style="{ background: c.value }" :title="c.label"
        :aria-label="c.label" @click="choose(c.value)" />
    </div>

    <div class="xc-color-label">标准色</div>
    <div class="xc-color-grid">
      <button v-for="(c, i) in STANDARD_COLORS" :key="`s${i}`" type="button" class="xc-color-swatch"
        :class="{ 'is-active': isActive(c.value) }" :style="{ background: c.value }" :title="c.label"
        :aria-label="c.label" @click="choose(c.value)" />
    </div>

    <button type="button" class="xc-color-custom" :class="{ 'is-active': customOpen }" @click="openCustom">
      其他颜色…
    </button>

    <!-- 展开在色板右侧；不再使用浏览器原生取色弹窗 -->
    <div v-if="customOpen" class="xc-color-picker" :class="{ 'is-flip': flip }"
      @mousedown.stop.prevent @pointerdown.stop
      @pointermove="onDragMove" @pointerup="endDrag" @pointercancel="endDrag">
      <div class="xc-color-picker-title">其他颜色</div>
      <div ref="svRef" class="xc-color-sv" :style="svStyle" @pointerdown="startDrag('sv', $event)">
        <span class="xc-color-sv-cursor" :style="svCursorStyle" />
      </div>
      <div ref="hueRef" class="xc-color-hue" @pointerdown="startDrag('hue', $event)">
        <span class="xc-color-hue-cursor" :style="hueCursorStyle" />
      </div>
      <div class="xc-color-picker-row">
        <span class="xc-color-picker-preview" :style="{ background: hex }" />
        <input v-model="hexInput" class="xc-color-picker-hex" maxlength="7" spellcheck="false"
          @mousedown.stop @keydown.enter="commitHex" @blur="commitHex" />
      </div>
      <div class="xc-color-picker-actions">
        <button type="button" @click="customOpen = false">取消</button>
        <button type="button" class="is-primary" @click="confirmCustom">确定</button>
      </div>
    </div>
  </div>
</template>
