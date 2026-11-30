/**
 * api 模块（开放接口平台）共享类型定义。
 * 请求函数与 URL 常量见 designer.api.ts（对类型做 re-export，外部可继续从 designer.api 导入）。
 */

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
  protocol: 'opcua' | 'modbus' | 's7' | 'modbusrtu' | 'mqtt' | 'iec104';
  endpoint: string;
  unitId?: number;
  port?: number;
  rack?: number;
  slot?: number;
  /** Modbus RTU 串口参数 */
  baudRate?: number;
  dataBits?: number;
  stopBits?: number;
  parity?: 'N' | 'E' | 'O';
  timeoutMs?: number;
  /** MQTT 认证与订阅 */
  clientId?: string;
  username?: string;
  password?: string;
  qos?: number;
  /** IEC 60870-5-104 公共地址 */
  commonAddress?: number;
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

/** 开放平台调用统计 */
export interface ConsumerStats {
  summary: { app_key: string; appName?: string; calls: number; ok: number; failed: number; avgCost: number }[];
  detail: { app_key: string; appName?: string; api_code: string; calls: number; ok: number; failed: number; avgCost: number }[];
}
