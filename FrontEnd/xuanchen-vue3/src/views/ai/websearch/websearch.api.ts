import { getAction } from '@/utils/httpAction';
import type { Result } from '@/types/api';
import type { WebSearchAttemptRecord, WebSearchAuditStats } from './websearch.types';

enum WebSearchAuditApiUrl {
  LIST = '/ai/websearch-audit/list',
  DETAIL = '/ai/websearch-audit/detail',
  STATS = '/ai/websearch-audit/stats',
}

export const getWebSearchDetailApi = (logId: string): Promise<Result<WebSearchAttemptRecord[]>> =>
  getAction<WebSearchAttemptRecord[]>(WebSearchAuditApiUrl.DETAIL, { logId });

export const getWebSearchStatsApi = (days: number): Promise<Result<WebSearchAuditStats>> =>
  getAction<WebSearchAuditStats>(WebSearchAuditApiUrl.STATS, { days });

export { WebSearchAuditApiUrl };
