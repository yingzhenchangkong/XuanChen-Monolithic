/**
 * Office / WPS 风格取色面板的色板数据。
 * 结构：「主题颜色」标题下先是一行推荐色（取每列基色、与 10 列一一对齐），
 *       再是 10 列主题色矩阵（每列从上到下由浅到深共 5 档），最后一行标准色。
 * 所有值均为 #RRGGBB，后端 RichSchema 的 SAFE_COLOR 可直接放行，无需改 schema。
 */

export interface ColorCell {
  value: string
  label: string
}

/** 主题色基色：前两列是白/黑灰阶，其后为 8 个彩色系 */
const THEME_BASE: ColorCell[] = [
  { value: '#FFFFFF', label: '白色' },
  { value: '#000000', label: '黑色' },
  { value: '#E7E6E6', label: '浅灰' },
  { value: '#44546A', label: '蓝灰' },
  { value: '#4472C4', label: '蓝色' },
  { value: '#ED7D31', label: '橙色' },
  { value: '#FFC000', label: '黄色' },
  { value: '#70AD47', label: '绿色' },
  { value: '#41B5A7', label: '青绿' },
  { value: '#ED5B72', label: '玫红' },
]

/** 每列从上到下的 5 个明度档，保证亮度单调递减（由浅到深） */
const SHADE_LABELS = ['浅 80%', '浅 60%', '原色', '深 25%', '深 50%']

/** 白 / 黑两列的灰阶单独给定：均由浅到深，避免与自身混合后整列同色 */
const GRAY_WHITE = ['#FFFFFF', '#F2F2F2', '#E7E6E6', '#D9D9D9', '#BFBFBF']
const GRAY_BLACK = ['#A6A6A6', '#7F7F7F', '#595959', '#404040', '#000000']

const channels = (hex: string): [number, number, number] => {
  const h = hex.replace('#', '')
  const full = h.length === 3 ? h.split('').map(c => c + c).join('') : h
  return [
    parseInt(full.slice(0, 2), 16),
    parseInt(full.slice(2, 4), 16),
    parseInt(full.slice(4, 6), 16),
  ]
}

const mix = (hex: string, target: 'white' | 'black', ratio: number): string => {
  const [r, g, b] = channels(hex)
  const to = target === 'white' ? 255 : 0
  const ch = (v: number) => Math.round(v + (to - v) * ratio).toString(16).padStart(2, '0').toUpperCase()
  return `#${ch(r)}${ch(g)}${ch(b)}`
}

/** 先按「列」生成 5 档由浅到深，再按「行」展开；模板用 10 列 grid 自然换行成 5 行 */
const columns: ColorCell[][] = THEME_BASE.map((base, colIndex) => {
  const values = colIndex === 0
    ? GRAY_WHITE
    : colIndex === 1
      ? GRAY_BLACK
      : [
          mix(base.value, 'white', 0.8),
          mix(base.value, 'white', 0.6),
          base.value,
          mix(base.value, 'black', 0.25),
          mix(base.value, 'black', 0.5),
        ]
  return values.map((value, rowIndex) => ({ value, label: `${base.label} · ${SHADE_LABELS[rowIndex]}` }))
})

export const THEME_COLORS: ColorCell[] = SHADE_LABELS.flatMap((_, rowIndex) => columns.map(col => col[rowIndex]))

/**
 * 推荐颜色：主题颜色 10 列的基色（Office 色板顶部那行纯色），与下方网格 10 列一一对齐。
 * 值来自主题色数据本身（这 10 个基色均出现在 THEME_COLORS 中），不再另设独立色值。
 * 白 / 黑两列用纯白 / 纯黑，避免与灰阶列的「原色」档重复。
 */
export const RECOMMEND_COLORS: ColorCell[] = THEME_BASE.map(base => ({ value: base.value, label: base.label }))

/** 标准色：Office 常用 10 色 */
export const STANDARD_COLORS: ColorCell[] = [
  { value: '#C00000', label: '深红' },
  { value: '#FF0000', label: '红色' },
  { value: '#FFC000', label: '橙色' },
  { value: '#FFFF00', label: '黄色' },
  { value: '#92D050', label: '浅绿' },
  { value: '#00B050', label: '绿色' },
  { value: '#00B0F0', label: '青色' },
  { value: '#0070C0', label: '蓝色' },
  { value: '#002060', label: '深蓝' },
  { value: '#7030A0', label: '紫色' },
]

/**
 * 统一颜色比较键：编辑态可能是 #RGB / #RRGGBB，从网页粘贴的旧内容可能是 rgb()/rgba()。
 * 不统一的话色板的「当前色」选中框会失效。
 */
export const colorKey = (value: string): string => {
  const v = (value || '').trim().toLowerCase()
  if (!v) return ''
  if (v.startsWith('#')) {
    const h = v.slice(1)
    if (/^[0-9a-f]{3}$/.test(h)) return `#${h.split('').map(c => c + c).join('')}`
    if (/^[0-9a-f]{6}$/.test(h)) return `#${h}`
    if (/^[0-9a-f]{8}$/.test(h)) return `#${h.slice(0, 6)}`
    return v
  }
  const m = /^rgba?\(\s*(\d{1,3})\s*,\s*(\d{1,3})\s*,\s*(\d{1,3})/.exec(v)
  if (m) return `#${m.slice(1, 4).map(n => Number(n).toString(16).padStart(2, '0')).join('')}`
  return v
}

/** HSV → #RRGGBB，供「其他颜色」自绘取色器使用 */
export const hsvToHex = (h: number, s: number, v: number): string => {
  const hh = ((h % 360) + 360) % 360
  const c = v * s
  const x = c * (1 - Math.abs(((hh / 60) % 2) - 1))
  const m = v - c
  let r = 0; let g = 0; let b = 0
  if (hh < 60) { r = c; g = x }
  else if (hh < 120) { r = x; g = c }
  else if (hh < 180) { g = c; b = x }
  else if (hh < 240) { g = x; b = c }
  else if (hh < 300) { r = x; b = c }
  else { r = c; b = x }
  const hex = (n: number) => Math.round((n + m) * 255).toString(16).padStart(2, '0').toUpperCase()
  return `#${hex(r)}${hex(g)}${hex(b)}`
}

/** #RRGGBB / rgb() → HSV，用于打开取色器时回显当前选区颜色 */
export const hexToHsv = (value: string): { h: number; s: number; v: number } => {
  const key = colorKey(value)
  const m = /^#([0-9a-f]{6})$/.exec(key)
  if (!m) return { h: 0, s: 0, v: 0 }
  const r = parseInt(m[1].slice(0, 2), 16) / 255
  const g = parseInt(m[1].slice(2, 4), 16) / 255
  const b = parseInt(m[1].slice(4, 6), 16) / 255
  const max = Math.max(r, g, b)
  const min = Math.min(r, g, b)
  const d = max - min
  let h = 0
  if (d > 0) {
    if (max === r) h = 60 * (((g - b) / d) % 6)
    else if (max === g) h = 60 * ((b - r) / d + 2)
    else h = 60 * ((r - g) / d + 4)
  }
  if (h < 0) h += 360
  return { h, s: max === 0 ? 0 : d / max, v: max }
}
