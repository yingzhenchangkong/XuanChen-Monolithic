/** 服务器监控-磁盘信息项 */
export interface ServerDiskInfo {
  /** disk=物理磁盘汇总，partition=分区明细 */
  scope?: string;
  name?: string;
  path?: string;
  type?: string;
  total?: string | number;
  free?: string | number;
  used?: string | number;
  usage?: string | number;
  [key: string]: unknown;
}

/** 服务器监控信息 */
export interface ServerInfo {
  // CPU
  cpuNum?: number;
  cpuUsed?: string | number;
  cpuSys?: string | number;
  cpuFree?: string | number;
  // 内存
  totalMem?: string | number;
  usedMem?: string | number;
  freeMem?: string | number;
  memUsage?: string | number;
  // 磁盘
  diskInfos?: ServerDiskInfo[];
  // JVM
  jvmName?: string;
  jvmVersion?: string;
  jvmTotal?: string | number;
  jvmMax?: string | number;
  jvmFree?: string | number;
  jvmUsed?: string | number;
  jvmUsage?: string | number;
  [key: string]: unknown;
}
