import type { JSONContent } from '@tiptap/core'

/** 与后端 RichSchema.SCHEMA_VERSION 对齐；加节点必须双端同步并升版本号 */
export const RICH_SCHEMA_VERSION = 1

export type RichPreset = 'notice' | 'comment' | 'kb'

export interface RichNode {
  name?: string
  type?: string
  text?: string
  attrs?: Record<string, string>
  children?: RichNode[]
}

/** /system/notice/detail 与 /system/notice/preview 的返回结构 */
export interface RichContentVO {
  html: string
  text: string
  nodes: RichNode[]
  format: number
}

export const EMPTY_DOC: JSONContent = { type: 'doc', content: [{ type: 'paragraph' }] }

export function parseDoc(json?: string | null): JSONContent {
  if (!json) return EMPTY_DOC
  try {
    const doc = JSON.parse(json) as JSONContent
    return doc?.type === 'doc' ? doc : EMPTY_DOC
  } catch {
    return EMPTY_DOC
  }
}

export function serializeDoc(doc?: JSONContent | null): string {
  return JSON.stringify(doc ?? EMPTY_DOC)
}

/** 空内容判定：<p></p> / <p><br></p> 不能算有效通知 */
export function isEmptyDoc(doc?: JSONContent | null): boolean {
  if (!doc) return true
  if (doc.type === 'image') return false
  if (doc.type === 'text' && (doc.text ?? '').trim()) return false
  const children = doc.content ?? []
  return children.every(child => isEmptyDoc(child))
}

const ALLOWED_TAGS = new Set([
  'p', 'br', 'strong', 'b', 'em', 'i', 'u', 's', 'strike', 'span', 'div',
  'h1', 'h2', 'h3', 'h4', 'h5', 'h6', 'ul', 'ol', 'li', 'blockquote',
  'pre', 'code', 'hr', 'a', 'img',
])
const ALLOWED_ATTRS = ['style', 'src', 'alt', 'href', 'target', 'rel']
const VOID_TAGS = new Set(['img', 'br', 'hr'])

function escapeHtml(value: string): string {
  return value.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;').replace(/'/g, '&#39;')
}

/** 把服务端派生的 nodes 还原成 HTML：手机预览与 uni-app rich-text 使用同一份数据 */
export function nodesToHtml(nodes?: RichNode[] | null): string {
  if (!nodes?.length) return ''
  return nodes.map(nodeToHtml).join('')
}

function nodeToHtml(node: RichNode): string {
  if (node.type === 'text') return escapeHtml(node.text ?? '')
  const tag = node.name && ALLOWED_TAGS.has(node.name) ? node.name : 'span'
  let attrs = ''
  if (node.attrs) {
    for (const key of ALLOWED_ATTRS) {
      const value = node.attrs[key]
      if (value) attrs += ` ${key}="${escapeHtml(String(value))}"`
    }
  }
  if (VOID_TAGS.has(tag)) return `<${tag}${attrs} />`
  return `<${tag}${attrs}>${nodesToHtml(node.children)}</${tag}>`
}
