/** AI 配额统计响应 */
export interface AiQuotaStats {
  days: number;
  /** 当前生效的全局每日上限（GLOBAL 规则或 yml 默认） */
  limit?: number;
  /** 是否启用限量（limit > 0） */
  limitEnabled?: boolean;
  today?: { users: number; used: number; records: number };
  range?: { users: number; used: number; records: number };
  trend?: { date: string; users: number; used: number }[];
  userTop?: { username: string; used: number; days: number }[];
}

/** AI 配额全局配置响应（兼容旧接口） */
export interface AiQuotaConfig {
  /** 当前生效的全局每日上限（0=不限量） */
  limit: number;
  /** 来源：db=GLOBAL 规则 / yml=配置文件默认 */
  source: 'db' | 'yml';
  /** yml 默认值 */
  ymlDefault: number;
}

/** 差异化配额规则 */
export interface AiQuotaRule {
  id?: string;
  /** 维度：1用户 2角色 3部门 99全局 */
  scopeType: number;
  /** 对象：username / role_code / dept_code；全局固定 GLOBAL */
  scopeValue: string;
  /** 每日上限，0=不限量 */
  dailyLimit: number;
  priority?: number;
  status?: number;
  remark?: string;
  createBy?: string;
  createTime?: string;
  updateTime?: string;
}

/** 当前登录用户配额（助手面板「今日剩余」） */
export interface AiQuotaMine {
  limit: number;
  scope: string;
  scopeValue?: string;
  ruleId?: string;
  used: number;
  /** 剩余次数；-1 = 不限量 */
  remaining: number;
}

import { getAction, postAction, postFormAction } from '@/utils/httpAction';
import type { Result } from '@/types/api';

enum AiQuotaApiUrl {
  INDEX_LIST = '/monitor/ai/quota/list',
  STATS = '/monitor/ai/quota/stats',
  CONFIG = '/monitor/ai/quota/config',
  RULE_LIST = '/monitor/ai/quota/rule/list',
  RULE_SAVE = '/monitor/ai/quota/rule/save',
  RULE_DELETE = '/monitor/ai/quota/rule/delete',
  RULE_TOGGLE = '/monitor/ai/quota/rule/toggle',
  MINE = '/ai/quota/mine',
}

/** AI 配额统计（默认近 7 天） */
export const getAiQuotaStatsApi = (days = 7): Promise<Result<AiQuotaStats>> =>
  getAction<AiQuotaStats>(AiQuotaApiUrl.STATS, { days });

/** 读取全局上限配置 */
export const getAiQuotaConfigApi = (): Promise<Result<AiQuotaConfig>> =>
  getAction<AiQuotaConfig>(AiQuotaApiUrl.CONFIG);

/** 保存全局上限（0=不限量），保存即热生效 */
export const saveAiQuotaConfigApi = (limit: number): Promise<Result<string>> =>
  postAction<string>(AiQuotaApiUrl.CONFIG, { limit });

/** 差异化配额规则列表 */
export const listQuotaRulesApi = (params?: { scopeType?: number; status?: number; keyword?: string }): Promise<Result<AiQuotaRule[]>> =>
  getAction<AiQuotaRule[]>(AiQuotaApiUrl.RULE_LIST, params);

/** 新增/更新配额规则 */
export const saveQuotaRuleApi = (rule: AiQuotaRule): Promise<Result<string>> =>
  postAction<string>(AiQuotaApiUrl.RULE_SAVE, rule);

/** 删除配额规则（后端 @RequestParam，须 FormData） */
export const deleteQuotaRuleApi = (id: string): Promise<Result<string>> => {
  const fd = new FormData();
  fd.append('id', id);
  return postFormAction<string>(AiQuotaApiUrl.RULE_DELETE, fd);
};

/** 启停配额规则（后端 @RequestParam，须 FormData） */
export const toggleQuotaRuleApi = (id: string, status: number): Promise<Result<string>> => {
  const fd = new FormData();
  fd.append('id', id);
  fd.append('status', String(status));
  return postFormAction<string>(AiQuotaApiUrl.RULE_TOGGLE, fd);
};

/** 当前登录用户的配额（AI 助手面板） */
export const getAiQuotaMineApi = (): Promise<Result<AiQuotaMine>> =>
  getAction<AiQuotaMine>(AiQuotaApiUrl.MINE);

export { AiQuotaApiUrl };
