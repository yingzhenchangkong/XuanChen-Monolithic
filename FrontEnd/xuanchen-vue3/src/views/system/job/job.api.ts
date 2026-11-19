import { getAction, postAction, postFormAction } from '@/utils/httpAction';
import type { Result } from '@/types/api';
import type { SysJob, LogJob } from './job.types';

/** 统一调度管理接口（与后端 SysJobController 对齐） */
export enum JobApiUrl {
  INDEX_LIST = '/system/job/list',
  LOG_LIST = '/system/job/log',
  EDIT = '/system/job/edit',
  RUN = '/system/job/run',
  RESUME = '/system/job/resume',
  TOGGLE = '/system/job/toggle',
  LOG_CLEAN = '/system/job/log/clean',
  REPLAY_DEAD = '/system/job/replayDead',
  LOG_STATS = '/system/job/log/stats',
}

/** 任务列表（GET，分页参数由 XCListPage 自动注入 pageNo/pageSize） */
export const jobListApi = (params: object) =>
  getAction<{ records: SysJob[]; total: number }>(JobApiUrl.INDEX_LIST, params);

/** 执行日志列表 */
export const jobLogListApi = (params: object) =>
  getAction<{ records: LogJob[]; total: number }>(JobApiUrl.LOG_LIST, params);

/**
 * 编辑：@RequestBody → postAction（JSON）。
 * 后端按新 cron/间隔立即重算 next_run_time。
 */
export const editJobApi = (data: SysJob) => postAction<null>(JobApiUrl.EDIT, data);

/** 手动触发：@RequestParam jobCode → 必须 FormData（axios 实例禁设 Content-Type） */
export const runJobApi = (jobCode: string) => {
  const form = new FormData();
  form.append('jobCode', jobCode);
  return postFormAction<null>(JobApiUrl.RUN, form);
};

/** 死信恢复：@RequestParam jobCode → FormData */
export const resumeJobApi = (jobCode: string) => {
  const form = new FormData();
  form.append('jobCode', jobCode);
  return postFormAction<null>(JobApiUrl.RESUME, form);
};

/** 启用/停用：@RequestParam jobCode/enabled → FormData（enabled: 1 启用 / 0 停用） */
export const toggleJobApi = (jobCode: string, enabled: number) => {
  const form = new FormData();
  form.append('jobCode', jobCode);
  form.append('enabled', String(enabled));
  return postFormAction<null>(JobApiUrl.TOGGLE, form);
};

/** 清理日志：@RequestParam jobCode/days（可选） → FormData */
export const cleanJobLogApi = (jobCode?: string, days?: number) => {
  const form = new FormData();
  if (jobCode) form.append('jobCode', jobCode);
  if (days != null) form.append('days', String(days));
  return postFormAction<null>(JobApiUrl.LOG_CLEAN, form);
};

/** 死信批量重放：恢复全部死信任务并立即排一次（无 @RequestParam，JSON 体即可） */
export const replayDeadApi = () => postAction<null>(JobApiUrl.REPLAY_DEAD, {});

/** 执行耗时统计：近 days 天按任务聚合次数/成功/失败/平均与最大耗时 */
export const jobLogStatsApi = (days: number) =>
  getAction<JobLogStat[]>(JobApiUrl.LOG_STATS, { days });

/** 统计行（后端聚合查询返回列） */
export interface JobLogStat {
  job_code: string;
  total: number;
  success: number;
  fail: number;
  avg_ms: number;
  max_ms: number;
}
