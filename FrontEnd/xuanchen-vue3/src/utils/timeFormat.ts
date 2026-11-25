/**
 * 统一时长格式化：播放器进度、字幕时间轴、OCR 片段时间共用同一口径。
 * 边界一致：空值/NaN/负数/无穷大一律归零；秒数向下取整（避免 59.9s 显示成 01:00）。
 */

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
