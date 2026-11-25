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

/**
 * TipTap JSON → 带结构的纯文本（知识库 RAG 入库用）。
 * 只保留语义内容：标题/列表转 Markdown 前缀，图片取 alt 说明；
 * 加粗/颜色/对齐等纯样式标记全部丢弃，避免 HTML/JSON 语法污染向量检索。
 */
export function richJsonToPlainText(json?: string | null): string {
  const inline = (nodes: JSONContent[] = []): string =>
    nodes.map(node => {
      if (node.type === 'text') return node.text ?? ''
      if (node.type === 'hardBreak') return '\n'
      if (node.type === 'image') {
        const alt = node.attrs?.alt
        return alt ? `[图片：${alt}]` : ''
      }
      return inline(node.content)
    }).join('')

  const block = (node: JSONContent): string => {
    if (node.type === 'paragraph') return inline(node.content)
    if (node.type === 'heading') {
      const level = Math.min(6, Math.max(1, Number(node.attrs?.level) || 1))
      return `${'#'.repeat(level)} ${inline(node.content)}`
    }
    if (node.type === 'bulletList') {
      return (node.content ?? []).map(item => `- ${inline(item.content).trim()}`).join('\n')
    }
    if (node.type === 'orderedList') {
      return (node.content ?? [])
        .map((item, index) => `${index + 1}. ${inline(item.content).trim()}`).join('\n')
    }
    if (node.type === 'codeBlock') return inline(node.content)
    if (node.type === 'blockquote') return inline(node.content).split('\n').map(l => `> ${l}`).join('\n')
    if (node.type === 'horizontalRule') return '---'
    return inline(node.content)
  }

  return (parseDoc(json).content ?? []).map(block).filter(line => line.trim()).join('\n\n').trim()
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

/** 无节点/脚本等环境兜底：直接丢弃整棵子树 */
const DROP_TAGS = new Set(['script', 'style', 'iframe', 'object', 'embed', 'link', 'meta', 'base', 'svg', 'math', 'form'])

/**
 * 兜底净化服务端派生的 html：白名单标签 + 白名单属性 + 危险协议过滤。
 * 正常路径应优先传 nodes 走 nodesToHtml（服务端白名单同源）；
 * 本函数仅用于兼容只有 html 的调用点，杜绝把未净化字符串直接交给 v-html。
 */
export function sanitizeHtml(html?: string | null): string {
  if (!html) return ''
  // 无 DOMParser（SSR/部分测试环境）时宁可不渲染，也不放行原始 HTML
  if (typeof DOMParser === 'undefined') return ''
  const doc = new DOMParser().parseFromString(html, 'text/html')
  const safeAttrs = new Set(ALLOWED_ATTRS)

  const walk = (parent: Element): void => {
    for (const child of Array.from(parent.children)) {
      const tag = child.tagName.toLowerCase()
      if (DROP_TAGS.has(tag)) {
        child.remove()
        continue
      }
      if (!ALLOWED_TAGS.has(tag)) {
        // 未知标签：丢弃标签本身但保留其内部允许的节点，避免正文丢失
        while (child.firstChild) parent.insertBefore(child.firstChild, child)
        child.remove()
        continue
      }
      for (const attr of Array.from(child.attributes)) {
        const name = attr.name.toLowerCase()
        if (!safeAttrs.has(name)) {
          child.removeAttribute(attr.name)
          continue
        }
        const value = attr.value.trim()
        // 去掉空白/控制字符后校验伪协议，阻止 javascript:/vbscript:/data: 及大小写/制表符绕过
        const compact = value.replace(/[\s\u0000-\u001f]/g, '')
        if (/^(javascript|vbscript|data):/i.test(compact)) {
          child.removeAttribute(attr.name)
          continue
        }
        // style 是白名单属性，但只接受受控内联样式；含 url()/expression() 等一律剔除
        if (name === 'style' && /(url\s*\(|expression\s*\(|@import|behavior\s*:)/i.test(value)) {
          child.removeAttribute(attr.name)
        }
      }
      walk(child)
    }
  }
  walk(doc.body)
  return doc.body.innerHTML
}
