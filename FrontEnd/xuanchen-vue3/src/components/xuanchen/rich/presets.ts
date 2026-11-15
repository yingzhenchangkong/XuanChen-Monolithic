import type { Extensions } from '@tiptap/core'
import StarterKit from '@tiptap/starter-kit'
import { Image } from '@tiptap/extension-image'
import { TextAlign } from '@tiptap/extension-text-align'
import { TextStyle } from '@tiptap/extension-text-style'
import { Color } from '@tiptap/extension-color'
import { BackgroundColor } from '@tiptap/extension-text-style/background-color'
import { Placeholder } from '@tiptap/extension-placeholder'
import { CharacterCount } from '@tiptap/extension-character-count'
import type { RichPreset } from './richContent'

/**
 * preset 是第二个业务接入时唯一需要新增的配置：
 * 内核（校验 / 渲染 / 上传 / 清洗）全部共用，业务只挑扩展组合。
 * 节点集合必须与后端 RichSchema v1 保持一致。
 */
interface PresetFlags {
  heading: boolean
  image: boolean
  align: boolean
  color: boolean
  codeBlock: boolean
}

const PRESETS: Record<RichPreset, PresetFlags> = {
  notice: { heading: true, image: true, align: true, color: true, codeBlock: true },
  comment: { heading: false, image: false, align: false, color: false, codeBlock: false },
  kb: { heading: true, image: true, align: true, color: true, codeBlock: true },
}

export function buildExtensions(preset: RichPreset = 'notice', placeholder = '请输入内容...'): Extensions {
  const flags = PRESETS[preset] ?? PRESETS.notice
  const extensions: Extensions = [
    StarterKit.configure({
      // 1~6 与后端 RichContentRenderer 的 heading level 上限一致
      heading: flags.heading ? { levels: [1, 2, 3, 4, 5, 6] } : false,
      codeBlock: flags.codeBlock ? {} : false,
      link: {
        openOnClick: false,
        autolink: true,
        HTMLAttributes: { target: '_blank', rel: 'noopener noreferrer' },
      },
    }),
    Placeholder.configure({ placeholder }),
    CharacterCount.configure({ limit: 200000 }),
  ]
  if (flags.color) {
    // BackgroundColor 复用 textStyle mark（只加 backgroundColor 属性，不新增 mark 类型），
    // 与后端 RichSchema v1 的 MARKS 白名单天然兼容；setBackgroundColor 命令由该扩展提供
    extensions.push(TextStyle, Color, BackgroundColor)
  }
  if (flags.align) {
    extensions.push(TextAlign.configure({ types: ['heading', 'paragraph'] }))
  }
  if (flags.image) {
    // allowBase64:false —— 图片必须走文件中心，否则一张截图就会撑爆 TEXT 列
    extensions.push(Image.configure({
      inline: false,
      allowBase64: false,
      HTMLAttributes: { style: 'max-width:100%;height:auto' },
    }))
  }
  return extensions
}
