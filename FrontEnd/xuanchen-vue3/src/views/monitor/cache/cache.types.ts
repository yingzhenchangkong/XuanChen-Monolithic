/** Redis 缓存监控-键明细项 */
export interface CacheKeyDetail {
  keyName?: string;
  type?: string;
  ttl?: number;
  size?: number;
  [key: string]: unknown;
}

/** Redis 缓存监控信息 */
export interface CacheInfo {
  // 服务器
  version?: string;
  os?: string;
  archBits?: string | number;
  processId?: string | number;
  // 内存
  usedMemory?: number;
  usedMemoryHuman?: string;
  usedMemoryRss?: number;
  maxMemory?: string | number;
  usedMemoryPeak?: number;
  usedMemoryPeakHuman?: string;
  usedMemoryLua?: number;
  usedMemoryLuaHuman?: string;
  // CPU（累计秒数）
  usedCpuSys?: number;
  usedCpuUser?: number;
  usedCpuSysChildren?: number;
  usedCpuUserChildren?: number;
  // 客户端
  connectedClients?: number;
  maxClients?: number;
  // 统计
  totalConnectionsReceived?: number;
  totalCommandsProcessed?: number;
  instantaneousOpsPerSec?: number;
  keyspaceHits?: number;
  keyspaceMisses?: number;
  // 数据库
  dbSize?: number;
  keyDetails?: CacheKeyDetail[];
  // 信息全集
  mode?: string;
  [key: string]: unknown;
}
