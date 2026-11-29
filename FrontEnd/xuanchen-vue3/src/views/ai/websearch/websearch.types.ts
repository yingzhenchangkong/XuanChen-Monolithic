/** 联网搜索审计主表记录（log_ai_web_search） */
export interface WebSearchAuditRecord {
  id: string;
  username?: string;
  sessionId?: string;
  question?: string;
  searchQuery?: string;
  traceId?: string;
  clientIp?: string;
  cacheHit?: boolean;
  success?: boolean;
  resultCount?: number;
  engineCount?: number;
  failCount?: number;
  totalMs?: number;
  errorMsg?: string;
  createTime?: string;
}

/** 引擎尝试明细（log_ai_web_search_attempt） */
export interface WebSearchAttemptRecord {
  id: string;
  logId?: string;
  engine?: string;
  status?: string;
  httpStatus?: number;
  resultCount?: number;
  costMs?: number;
  errorMsg?: string;
  /** 脱敏后的 Top URL 列表（JSON 字符串） */
  topUrls?: string;
  createTime?: string;
}

/** 统计响应（/ai/websearch-audit/stats） */
export interface WebSearchAuditStats {
  days: number;
  today?: number;
  range?: number;
  trend?: { date: string; calls: number; successes: number; avgMs: number | null }[];
  userTop?: { username: string; calls: number }[];
  engineStats?: { engine: string; calls: number; fails: number; avgMs: number | null }[];
}
