/** 调用量统计响应 */
export interface ApiStats {
  days: number;
  todayCalls: number;
  todaySuccessRate?: number | null;
  todayAvgCost: number;
  rangeCalls: number;
  rangeFailed: number;
  rangeAvgCost: number;
  trend?: { date: string; calls: number; failed: number; avgCost: number }[];
  slowTop?: { api_code: string; apiName?: string; calls: number; avgCost: number; maxCost: number }[];
  failTop?: { api_code: string; apiName?: string; failed: number }[];
}

import { getAction } from '@/utils/httpAction';
import type { Result } from '@/types/api';

enum LogApiApiUrl {
  INDEX_LIST = '/monitor/log/api/list',
  STATS = '/monitor/log/api/stats',
}

/** 调用量统计（默认近 7 天） */
export const getApiStatsApi = (days = 7): Promise<Result<ApiStats>> =>
  getAction<ApiStats>(LogApiApiUrl.STATS, { days });

export { LogApiApiUrl };
