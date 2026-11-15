import type { Editor } from '@tiptap/core'
import { message } from 'ant-design-vue'
import { useAuthStore } from '@/stores'
import { getImageView } from '@/utils/ImageUtil'
import type { Result } from '@/types/api'

/**
 * 图片统一走文件中心（配额 / 白名单 / 魔数 / 秒传），绝不把 base64 塞进正文。
 * 服务端 RichUrlPolicy 会把 /api/filemanage/static/... 规范化成绝对地址，APP 端可直接加载。
 */
export async function uploadRichImage(file: File, customPath = 'notice'): Promise<string | null> {
  if (!file.type.startsWith('image/')) {
    message.warning('仅支持上传图片文件')
    return null
  }
  const formData = new FormData()
  formData.append('file', file, file.name)
  formData.append('customPath', customPath)
  try {
    const token = useAuthStore().getToken()
    const resp = await fetch(import.meta.env.APP_BASE_URL + import.meta.env.APP_FILE_UPLOAD_PATH, {
      method: 'POST',
      headers: token ? { 'XC-ACCESS-TOKEN': token } : undefined,
      body: formData,
    })
    const res = (await resp.json()) as Result<string | null>
    if (res.code === 200) {
      const url = getImageView((res.data ?? res.msg) as string)
      if (url) return url
    }
    message.error(res.msg || '图片上传失败')
  } catch {
    message.error('图片上传失败，请检查网络或重新登录')
  }
  return null
}

/** 上传后以 image 节点插入编辑器 */
export async function insertRichImage(editor: Editor, file: File): Promise<void> {
  const url = await uploadRichImage(file)
  if (url) {
    editor.chain().focus().setImage({ src: url, alt: file.name }).run()
  }
}

export function pickImageFiles(dataTransfer: DataTransfer | null): File[] {
  if (!dataTransfer) return []
  return Array.from(dataTransfer.files ?? []).filter(file => file.type.startsWith('image/'))
}
