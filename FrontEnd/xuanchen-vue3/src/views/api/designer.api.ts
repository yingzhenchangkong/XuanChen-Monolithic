import { getAction, deleteAction, postFormAction } from '@/utils/httpAction';
import type { Result, PageResult } from '@/types/api';

/** 接口定义记录（与后端 Api 对应） */
export interface ApiRecord {
  id: string;
  apiCode: string;
  apiName: string;
  apiKey?: string;
  /** 0草稿 1已发布 2已停用 */
  status: number;
  /** 步骤链配置 JSON 字符串 */
  steps?: string;
  remark?: string;
  /** 结果缓存秒数（0=不缓存，仅对外分发生效） */
  cacheTtl?: number;
  /** 失败告警用户（登录名，逗号分隔，空=不推送） */
  alertUsers?: string;
  /** 响应契约（JSON Schema 子集，非空则调用返回硬校验） */
  responseSchema?: string;
  /** 敏感字段脱敏路径（逗号分隔，支持点路径与数组穿透） */
  maskFields?: string;
  createBy?: string;
  createTime?: string;
  updateBy?: string;
  updateTime?: string;
}

/** 步骤定义（前端编辑态） */
export interface StepDefItem {
  type: 'sql' | 'http' | 'map' | 'save' | 'collect' | 'switch' | 'invoke';
  name: string;
  config: Record<string, unknown>;
}

/** 开放接入方记录（与后端 ApiConsumer 对应） */
export interface ApiConsumerRecord {
  id: string;
  appKey: string;
  /** 仅新建/重置时明文返回，其余场景为 null */
  appSecret?: string | null;
  appName: string;
  /** 0停用 1启用 */
  status: number;
  rateLimit?: number;
  remark?: string;
  updateBy?: string;
  updateTime?: string;
}

/** 接入方授权记录 */
export interface ApiGrantRecord {
  id: string;
  appKey: string;
  apiCode: string;
  expireTime?: string | null;
  createBy?: string;
  createTime?: string;
}

/** 采集任务记录（与后端 ApiCollect 对应） */
export interface ApiCollectRecord {
  id: string;
  name: string;
  apiCode: string;
  sourceType?: 'api' | 'industrial';
  protocolConfig?: string | null;
  cron: string;
  enabled: number;
  cursorField?: string | null;
  cursorParam?: string | null;
  cursorValue?: string | null;
  retryMax?: number;
  retryBackoff?: number;
  ttlDays?: number;
  lastRunTime?: string;
  nextRunTime?: string;
  failCount?: number;
  lastError?: string | null;
  deadFlag?: number;
  deadTime?: string;
  remark?: string;
  updateBy?: string;
  updateTime?: string;
}

/** 工业采集位号记录（与后端 ApiPoint 对应） */
export interface ApiPointRecord {
  id: string;
  taskId: string;
  pointCode: string;
  pointName?: string | null;
  address: string;
  fieldKey: string;
  dataType: string;
  scale?: number | string | null;
  offset?: number | string | null;
  deadZone?: number | string | null;
  unit?: string | null;
  enabled: number;
}

/** 工业协议配置（protocolConfig JSON 结构） */
export interface IndustrialProtocolConfig {
  protocol: 'opcua' | 'modbus' | 's7';
  endpoint: string;
  unitId?: number;
  port?: number;
  rack?: number;
  slot?: number;
}

/** 采集统计（任务概览 + 执行趋势/慢接口/失败TOP） */
export interface ApiCollectStats {
  taskSummary: { total: number; enabledCnt: number; failing: number; dead: number };
  trend: { date: string; calls: number; failed: number; avgCost: number }[];
  slowTop: { api_code: string; calls: number; avgCost: number; maxCost: number }[];
  failTop: { api_code: string; failed: number }[];
}

/** 接口文档记录（已发布接口） */
export interface OpenDocRecord {
  id: string;
  apiCode: string;
  apiName: string;
  apiKey?: string | null;
  responseSchema?: string | null;
  maskFields?: string | null;
  remark?: string;
  status: number;
}

/** 采集数据记录 */
export interface ApiDataRecord {
  id: string;
  apiCode: string;
  data?: string;
  createTime?: string;
}

/** 定时采集配置记录 */
export interface ApiScheduleRecord {
  id: string;
  apiCode: string;
  cron: string;
  enabled: number;
  lastRunTime?: string;
  nextRunTime?: string;
  remark?: string;
}

/** 外部数据源记录（供 sql 步骤下拉选择） */
export interface ApiDatasourceRecord {
  id: string;
  dsName: string;
  dsType?: string;
  status?: number;
}

enum ApiUrl {
  LIST = '/api/list',
  DETAIL = '/api/detail',
  SAVE = '/api/save',
  DELETE = '/api/delete',
  PUBLISH = '/api/publish',
  STOP = '/api/stop',
  TEST = '/api/test',
  /** 统一数据源下拉（system 模块提供，四模块共用） */
  DATASOURCE_LIST = '/system/datasource/select',
  SCHEDULE_LIST = '/api/schedule/list',
  SCHEDULE_SAVE = '/api/schedule/save',
  SCHEDULE_DELETE = '/api/schedule/delete',
  DATA_LIST = '/api/data/list',
  DATA_DELETE = '/api/data/delete',
  SCHEDULE_RUN = '/api/schedule/run',
  SCHEDULE_NEXT = '/api/schedule/next',
  /** 开放平台：接入方 */
  CONSUMER_LIST = '/api/consumer/list',
  CONSUMER_SAVE = '/api/consumer/save',
  CONSUMER_DELETE = '/api/consumer/delete',
  CONSUMER_RESET = '/api/consumer/reset',
  CONSUMER_STATUS = '/api/consumer/status',
  CONSUMER_GRANT_LIST = '/api/consumer/grant/list',
  CONSUMER_GRANT_SAVE = '/api/consumer/grant/save',
  CONSUMER_GRANT_DELETE = '/api/consumer/grant/delete',
  /** 接口文档（已发布接口清单） */
  DOCS = '/api/consumer/docs',
  /** 采集任务 */
  COLLECT_LIST = '/api/collect/list',
  COLLECT_SAVE = '/api/collect/save',
  COLLECT_DELETE = '/api/collect/delete',
  COLLECT_RUN = '/api/collect/run',
  COLLECT_STATS = '/api/collect/stats',
  COLLECT_DEAD_LIST = '/api/collect/dead/list',
  COLLECT_REPLAY = '/api/collect/replay',
  COLLECT_REVIVE = '/api/collect/revive',
  COLLECT_INGEST_KEY = '/api/collect/ingestKey',
  /** 工业采集位号 */
  POINT_LIST = '/api/collect/point/list',
  POINT_SAVE = '/api/collect/point/save',
  POINT_DELETE = '/api/collect/point/delete',
  VERSION_LIST = '/api/version/list',
  VERSION_ROLLBACK = '/api/version/rollback',
  CONSUMER_STATS = '/api/consumer/stats',
}

/** 接口分页列表 */
export const getApiListUrl = ApiUrl.LIST;

/** 接口详情 */
export const getApiDetailApi = (id: string): Promise<Result<ApiRecord>> =>
  getAction<ApiRecord>(ApiUrl.DETAIL, { id });

/** 保存接口（FormData：id 可空、apiCode、apiName、apiKey、steps JSON、remark） */
export const saveApiApi = (
  id: string | undefined,
  apiCode: string,
  apiName: string,
  apiKey: string,
  steps: string,
  remark: string,
  cacheTtl: number = 0,
  alertUsers: string = '',
  responseSchema: string = '',
  maskFields: string = '',
): Promise<Result<ApiRecord>> => {
  const formData = new FormData();
  if (id) formData.append('id', id);
  formData.append('apiCode', apiCode);
  formData.append('apiName', apiName);
  formData.append('apiKey', apiKey);
  formData.append('steps', steps);
  formData.append('remark', remark);
  formData.append('cacheTtl', String(cacheTtl ?? 0));
  formData.append('alertUsers', alertUsers ?? '');
  formData.append('responseSchema', responseSchema ?? '');
  formData.append('maskFields', maskFields ?? '');
  return postFormAction<ApiRecord>(ApiUrl.SAVE, formData);
};

/** 删除接口 */
export const deleteApiApi = (id: string): Promise<Result<null>> =>
  deleteAction<null>(ApiUrl.DELETE, { id });

/** 发布接口 */
export const publishApiApi = (id: string): Promise<Result<null>> =>
  postFormAction<null>(`${ApiUrl.PUBLISH}?id=${encodeURIComponent(id)}`, new FormData());

/** 停用接口 */
export const stopApiApi = (id: string): Promise<Result<null>> =>
  postFormAction<null>(`${ApiUrl.STOP}?id=${encodeURIComponent(id)}`, new FormData());

/** 测试运行（paramsJson 为入参 JSON 字符串） */
export const testApiApi = (id: string, paramsJson: string): Promise<Result<{ data: unknown; costMs: number }>> => {
  const formData = new FormData();
  formData.append('id', id);
  formData.append('params', paramsJson);
  return postFormAction<{ data: unknown; costMs: number }>(ApiUrl.TEST, formData);
};

/** 定时配置列表 */
export const getScheduleListApi = (apiCode: string): Promise<Result<PageResult<ApiScheduleRecord>>> =>
  getAction<PageResult<ApiScheduleRecord>>(ApiUrl.SCHEDULE_LIST, { apiCode, pageNo: 1, pageSize: 50 });

/** 保存定时配置 */
export const saveScheduleApi = (
  apiCode: string,
  cron: string,
  enabled: boolean,
  remark: string,
): Promise<Result<ApiScheduleRecord>> => {
  const formData = new FormData();
  formData.append('apiCode', apiCode);
  formData.append('cron', cron);
  formData.append('enabled', enabled ? '1' : '0');
  formData.append('remark', remark);
  return postFormAction<ApiScheduleRecord>(ApiUrl.SCHEDULE_SAVE, formData);
};

/** 删除定时配置 */
export const deleteScheduleApi = (id: string): Promise<Result<null>> =>
  deleteAction<null>(ApiUrl.SCHEDULE_DELETE, { id });

/** 采集数据分页列表（供 XCListPage 使用） */
export const getDataListUrl = ApiUrl.DATA_LIST;

/** 删除采集数据 */
export const deleteDataApi = (id: string): Promise<Result<null>> =>
  deleteAction<null>(ApiUrl.DATA_DELETE, { id });

/** 手动触发一次定时采集 */
export const runScheduleApi = (id: string): Promise<Result<{ data: unknown; costMs: number } | null>> =>
  postFormAction<{ data: unknown; costMs: number } | null>(
    `${ApiUrl.SCHEDULE_RUN}?id=${encodeURIComponent(id)}`,
    new FormData(),
  );

/** 预览 cron 下次执行时间 */
export const getScheduleNextApi = (cron: string): Promise<Result<string>> =>
  getAction<string>(ApiUrl.SCHEDULE_NEXT, { cron });

/** 外部数据源列表（sql 步骤下拉） */
export const getDatasourceListApi = (): Promise<Result<ApiDatasourceRecord[]>> =>
  getAction<ApiDatasourceRecord[]>(ApiUrl.DATASOURCE_LIST);

// ---------------- 开放平台：接入方 ----------------

/** 接入方分页列表（供 XCListPage 使用） */
export const getConsumerListUrl = ApiUrl.CONSUMER_LIST;

/** 新建/编辑接入方（新建响应携带 appKey/appSecret，secret 仅此一次返回） */
export const saveConsumerApi = (
  id: string | undefined,
  appName: string,
  rateLimit: number,
  remark: string,
): Promise<Result<ApiConsumerRecord>> => {
  const formData = new FormData();
  if (id) formData.append('id', id);
  formData.append('appName', appName);
  formData.append('rateLimit', String(rateLimit ?? 60));
  formData.append('remark', remark);
  return postFormAction<ApiConsumerRecord>(ApiUrl.CONSUMER_SAVE, formData);
};

/** 删除接入方（级联清理授权） */
export const deleteConsumerApi = (id: string): Promise<Result<null>> =>
  deleteAction<null>(ApiUrl.CONSUMER_DELETE, { id });

/** 重置应用密钥（响应携带新 secret） */
export const resetConsumerSecretApi = (id: string): Promise<Result<string>> =>
  postFormAction<string>(`${ApiUrl.CONSUMER_RESET}?id=${encodeURIComponent(id)}`, new FormData());

/** 启用/停用接入方 */
export const consumerStatusApi = (id: string, status: number): Promise<Result<null>> => {
  const formData = new FormData();
  formData.append('id', id);
  formData.append('status', String(status));
  return postFormAction<null>(ApiUrl.CONSUMER_STATUS, formData);
};

/** 授权分页（按 appKey） */
export const getGrantListApi = (appKey: string): Promise<Result<PageResult<ApiGrantRecord>>> =>
  getAction<PageResult<ApiGrantRecord>>(ApiUrl.CONSUMER_GRANT_LIST, { appKey, pageNo: 1, pageSize: 100 });

/** 保存授权（expireTime 可空=永久） */
export const saveGrantApi = (
  appKey: string,
  apiCode: string,
  expireTime: string,
): Promise<Result<ApiGrantRecord>> => {
  const formData = new FormData();
  formData.append('appKey', appKey);
  formData.append('apiCode', apiCode);
  formData.append('expireTime', expireTime ?? '');
  return postFormAction<ApiGrantRecord>(ApiUrl.CONSUMER_GRANT_SAVE, formData);
};

/** 删除授权 */
export const deleteGrantApi = (id: string): Promise<Result<null>> =>
  deleteAction<null>(ApiUrl.CONSUMER_GRANT_DELETE, { id });

/** 已发布接口清单（接口文档页 / 授权下拉） */
export const getDocsApi = (): Promise<Result<OpenDocRecord[]>> =>
  getAction<OpenDocRecord[]>(ApiUrl.DOCS);

// ---------------- 采集任务 ----------------

/** 采集任务分页列表（供 XCListPage 使用） */
export const getCollectListUrl = ApiUrl.COLLECT_LIST;

/** 新建/编辑采集任务（sourceType=industrial 时 apiCode 可空、须传 protocolConfig JSON） */
export const saveCollectApi = (
  id: string | undefined,
  name: string,
  apiCode: string,
  cron: string,
  enabled: boolean,
  cursorField: string,
  cursorParam: string,
  cursorValue: string,
  retryMax: number,
  retryBackoff: number,
  ttlDays: number,
  remark: string,
  sourceType: 'api' | 'industrial' = 'api',
  protocolConfig = '',
): Promise<Result<ApiCollectRecord>> => {
  const formData = new FormData();
  if (id) formData.append('id', id);
  formData.append('name', name);
  formData.append('apiCode', apiCode);
  formData.append('sourceType', sourceType);
  if (sourceType === 'industrial') formData.append('protocolConfig', protocolConfig ?? '');
  formData.append('cron', cron);
  formData.append('enabled', enabled ? '1' : '0');
  formData.append('cursorField', cursorField ?? '');
  formData.append('cursorParam', cursorParam ?? '');
  formData.append('cursorValue', cursorValue ?? '');
  formData.append('retryMax', String(retryMax ?? 3));
  formData.append('retryBackoff', String(retryBackoff ?? 60));
  formData.append('ttlDays', String(ttlDays ?? 0));
  formData.append('remark', remark ?? '');
  return postFormAction<ApiCollectRecord>(ApiUrl.COLLECT_SAVE, formData);
};

/** 删除采集任务 */
export const deleteCollectApi = (id: string): Promise<Result<null>> =>
  deleteAction<null>(ApiUrl.COLLECT_DELETE, { id });

/** 手动执行一次采集任务 */
export const runCollectApi = (id: string): Promise<Result<{ data: unknown; costMs: number } | null>> =>
  postFormAction<{ data: unknown; costMs: number } | null>(
    `${ApiUrl.COLLECT_RUN}?id=${encodeURIComponent(id)}`,
    new FormData(),
  );

/** 采集统计 */
export const getCollectStatsApi = (days = 7): Promise<Result<ApiCollectStats>> =>
  getAction<ApiCollectStats>(`${ApiUrl.COLLECT_STATS}?days=${days}`);

/** 死信任务分页 */
export const getCollectDeadListApi = (
  pageNo: number,
  pageSize: number,
  keyword?: string,
): Promise<Result<PageResult<ApiCollectRecord>>> =>
  getAction<PageResult<ApiCollectRecord>>(
    `${ApiUrl.COLLECT_DEAD_LIST}?pageNo=${pageNo}&pageSize=${pageSize}&keyword=${encodeURIComponent(keyword ?? '')}`,
  );

/** 死信重放：重置并立即执行一次 */
export const replayCollectApi = (id: string): Promise<Result<{ data: unknown; costMs: number } | null>> =>
  postFormAction<{ data: unknown; costMs: number } | null>(
    `${ApiUrl.COLLECT_REPLAY}?id=${encodeURIComponent(id)}`,
    new FormData(),
  );

/** 恢复调度：仅重置死信状态 */
export const reviveCollectApi = (id: string): Promise<Result<null>> =>
  postFormAction<null>(`${ApiUrl.COLLECT_REVIVE}?id=${encodeURIComponent(id)}`, new FormData());

/** 重置边缘上报密钥（明文仅此一次返回） */
export const resetIngestKeyApi = (id: string): Promise<Result<string>> =>
  postFormAction<string>(`${ApiUrl.COLLECT_INGEST_KEY}?id=${encodeURIComponent(id)}`, new FormData());

/** 位号分页（按任务） */
export const getPointListApi = (
  taskId: string,
  pageNo = 1,
  pageSize = 100,
): Promise<Result<PageResult<ApiPointRecord>>> =>
  getAction<PageResult<ApiPointRecord>>(
    `${ApiUrl.POINT_LIST}?taskId=${encodeURIComponent(taskId)}&pageNo=${pageNo}&pageSize=${pageSize}`,
  );

/** 新建/编辑位号（scale/offset/deadZone 传字符串，后端按数字解析） */
export const savePointApi = (
  id: string | undefined,
  taskId: string,
  pointCode: string,
  pointName: string,
  address: string,
  fieldKey: string,
  dataType: string,
  scale: string,
  offset: string,
  deadZone: string,
  unit: string,
  enabled: boolean,
): Promise<Result<ApiPointRecord>> => {
  const formData = new FormData();
  if (id) formData.append('id', id);
  formData.append('taskId', taskId);
  formData.append('pointCode', pointCode);
  formData.append('pointName', pointName ?? '');
  formData.append('address', address);
  formData.append('fieldKey', fieldKey);
  formData.append('dataType', dataType);
  formData.append('scale', scale ?? '');
  formData.append('offset', offset ?? '');
  formData.append('deadZone', deadZone ?? '');
  formData.append('unit', unit ?? '');
  formData.append('enabled', enabled ? '1' : '0');
  return postFormAction<ApiPointRecord>(ApiUrl.POINT_SAVE, formData);
};

/** 删除位号 */
export const deletePointApi = (id: string): Promise<Result<null>> =>
  deleteAction<null>(ApiUrl.POINT_DELETE, { id });

/** 接口配置版本快照 */
export interface ApiVersionRecord {
  id: string;
  apiId: string;
  apiCode: string;
  versionNo: number;
  apiKey?: string | null;
  steps?: string | null;
  responseSchema?: string | null;
  maskFields?: string | null;
  changeBy?: string;
  changeTime?: string;
  remark?: string;
}

/** 版本快照列表（最多 50 条） */
export const getVersionListApi = (apiId: string): Promise<Result<ApiVersionRecord[]>> =>
  getAction<ApiVersionRecord[]>(`${ApiUrl.VERSION_LIST}?apiId=${encodeURIComponent(apiId)}`);

/** 回滚到指定版本（回滚前自动为当前配置留快照） */
export const rollbackVersionApi = (id: string): Promise<Result<null>> =>
  postFormAction<null>(`${ApiUrl.VERSION_ROLLBACK}?id=${encodeURIComponent(id)}`, new FormData());

/** 开放平台调用统计 */
export interface ConsumerStats {
  summary: { app_key: string; appName?: string; calls: number; ok: number; failed: number; avgCost: number }[];
  detail: { app_key: string; appName?: string; api_code: string; calls: number; ok: number; failed: number; avgCost: number }[];
}

export const getConsumerStatsApi = (days = 7): Promise<Result<ConsumerStats>> =>
  getAction<ConsumerStats>(`${ApiUrl.CONSUMER_STATS}?days=${days}`);
