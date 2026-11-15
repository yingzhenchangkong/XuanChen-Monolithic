/** 统一调度任务定义（对应后端 SysJob） */
export interface SysJob {
  id: string;
  jobCode: string;
  jobName: string;
  jobGroup?: string;
  jobType?: number;
  handler?: string;
  params?: string;
  cron?: string;
  fixedDelayMs?: number | null;
  enabled?: number;
  allowConcurrent?: number;
  lockTtlSeconds?: number;
  timeoutSeconds?: number;
  retryMax?: number;
  retryBackoffSeconds?: number;
  misfirePolicy?: number;
  nextRunTime?: string;
  lastRunTime?: string;
  lastStatus?: number;
  lastDurationMs?: number;
  lastError?: string;
  failCount?: number;
  deadFlag?: number;
  deadTime?: string;
  owner?: string;
  remark?: string;
  delFlag?: number;
  createBy?: string;
  createTime?: string;
  updateBy?: string;
  updateTime?: string;
}

/** 统一调度执行日志（对应后端 SysJobLog） */
export interface SysJobLog {
  id: string;
  jobId?: string;
  jobCode: string;
  instanceId?: string;
  triggerType?: number;
  retryTimes?: number;
  startTime?: string;
  endTime?: string;
  durationMs?: number;
  status?: number;
  errorMsg?: string;
  createTime?: string;
}
