/** AI 配额统计响应（/monitor/ai/quota/stats） */
export interface AiQuotaStats {
  days: number;
  today?: { users: number; used: number; records: number };
  range?: { users: number; used: number; records: number };
  trend?: { date: string; users: number; used: number }[];
  userTop?: { username: string; used: number; days: number }[];
}

/** AI 反馈质量统计响应（/monitor/ai/feedback/stats，只统计 assistant 消息） */
export interface AiFeedbackStats {
  days: number;
  total: number;
  likes: number;
  dislikes: number;
  neutral: number;
  /** 赞踩率 = likes / (likes + dislikes)；无赞踩时为 null */
  likeRate: number | null;
  trend?: { date: string; total: number; likes: number; dislikes: number }[];
  userTop?: { username: string; likes: number; dislikes: number; total: number }[];
}

/** AI Token / 耗时指标统计响应（/monitor/ai/metric/stats） */
export interface AiMetricStats {
  days: number;
  /** 统计区间内的 assistant 回答条数 */
  calls: number;
  inputTokens: number;
  outputTokens: number;
  totalTokens: number;
  /** 无样本时为 null（上游未返回 token/耗时） */
  avgFirstTokenMs: number | null;
  avgTotalMs: number | null;
  trend?: { date: string; calls: number; inputTokens: number; outputTokens: number; avgTotalMs: number | null }[];
  modelTop?: { modelId: string; calls: number; inputTokens: number; outputTokens: number; avgTotalMs: number | null }[];
  userTop?: { username: string; calls: number; inputTokens: number; outputTokens: number }[];
}

/** AI 审计统计响应（/monitor/ai/audit/stats） */
export interface AiAuditStats {
  days: number;
  actionStats?: { action: string; calls: number }[];
  moduleStats?: { module: string; calls: number }[];
  trend?: { date: string; calls: number }[];
  userTop?: { username: string; calls: number }[];
}

import { getAction } from '@/utils/httpAction';
import type { Result } from '@/types/api';

/** AI 用量看板统计接口 */
enum AiUsageApiUrl {
  QUOTA_STATS = '/monitor/ai/quota/stats',
  AUDIT_STATS = '/monitor/ai/audit/stats',
  FEEDBACK_STATS = '/monitor/ai/feedback/stats',
  METRIC_STATS = '/monitor/ai/metric/stats',
}

export const getQuotaStatsApi = (days: number): Promise<Result<AiQuotaStats>> =>
  getAction<AiQuotaStats>(AiUsageApiUrl.QUOTA_STATS, { days });

export const getAuditStatsApi = (days: number): Promise<Result<AiAuditStats>> =>
  getAction<AiAuditStats>(AiUsageApiUrl.AUDIT_STATS, { days });

export const getFeedbackStatsApi = (days: number): Promise<Result<AiFeedbackStats>> =>
  getAction<AiFeedbackStats>(AiUsageApiUrl.FEEDBACK_STATS, { days });

export const getMetricStatsApi = (days: number): Promise<Result<AiMetricStats>> =>
  getAction<AiMetricStats>(AiUsageApiUrl.METRIC_STATS, { days });

export { AiUsageApiUrl };
