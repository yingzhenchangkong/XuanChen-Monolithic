/** AI 审计统计响应 */
export interface AiAuditStats {
  days: number;
  actionStats?: { action: string; calls: number }[];
  moduleStats?: { module: string; calls: number }[];
  trend?: { date: string; calls: number }[];
  userTop?: { username: string; calls: number }[];
}

import { getAction } from '@/utils/httpAction';
import type { Result } from '@/types/api';

enum AiAuditApiUrl {
  INDEX_LIST = '/monitor/ai/audit/list',
  STATS = '/monitor/ai/audit/stats',
}

/** AI 审计统计（默认近 7 天） */
export const getAiAuditStatsApi = (days = 7): Promise<Result<AiAuditStats>> =>
  getAction<AiAuditStats>(AiAuditApiUrl.STATS, { days });

export { AiAuditApiUrl };
