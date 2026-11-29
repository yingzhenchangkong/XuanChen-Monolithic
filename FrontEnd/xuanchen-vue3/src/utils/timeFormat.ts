/**
 * 统一时间格式化：
 * 1. 播放器进度、字幕时间轴、OCR 片段时长的秒/毫秒格式化；
 * 2. 后端 LocalDateTime 序列化出的 ISO 字符串，统一在响应入口转成可读格式，
 *    避免各页面直接渲染时多出中间的 T（如 2026-11-29T05:41:28）。
 */

/** 完整的 ISO 日期时间串才处理，普通文本、URL、JSON 片段不受影响 */
const API_DATE_TIME_PATTERN = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d+)?(?:Z|[+-]\d{2}:?\d{2})?$/;

/** ISO 日期时间 → yyyy-MM-dd HH:mm:ss（去掉 T、毫秒与时区后缀） */
export function formatApiDateTime(value: string): string {
  return value
    .replace('T', ' ')
    .replace(/\.\d+/, '')
    .replace(/Z$/, '')
    .replace(/[+-]\d{2}:?\d{2}$/, '');
}

/**
 * 递归规范化接口响应中的 ISO 日期时间字符串。
 * 只改完整的 ISO 日期时间值，原对象就地返回，避免深拷贝破坏响应式引用。
 */
export function normalizeApiDateTimes<T>(value: T): T {
  if (typeof value === 'string') {
    return (API_DATE_TIME_PATTERN.test(value) ? formatApiDateTime(value) : value) as T;
  }
  if (Array.isArray(value)) {
    for (let i = 0; i < value.length; i++) {
      value[i] = normalizeApiDateTimes(value[i]);
    }
    return value;
  }
  if (
    value && typeof value === 'object' &&
    !(value instanceof Date) && !(value instanceof Blob) && !(value instanceof ArrayBuffer)
  ) {
    const record = value as Record<string, unknown>;
    for (const key of Object.keys(record)) {
      record[key] = normalizeApiDateTimes(record[key]);
    }
  }
  return value;
}


/** 秒 → mm:ss（不足 1 小时）或 h:mm:ss（超过 1 小时） */
export function formatDurationSec(sec: number | null | undefined): string {
  if (typeof sec !== 'number' || !Number.isFinite(sec) || sec <= 0) return '00:00';
  const total = Math.floor(sec);
  const hours = Math.floor(total / 3600);
  const minutes = Math.floor((total % 3600) / 60);
  const seconds = total % 60;
  const mm = String(minutes).padStart(2, '0');
  const ss = String(seconds).padStart(2, '0');
  return hours > 0 ? `${hours}:${mm}:${ss}` : `${mm}:${ss}`;
}

/** 毫秒 → mm:ss / h:mm:ss */
export function formatDurationMs(ms: number | null | undefined): string {
  if (typeof ms !== 'number' || !Number.isFinite(ms) || ms <= 0) return '00:00';
  return formatDurationSec(Math.floor(ms / 1000));
}
