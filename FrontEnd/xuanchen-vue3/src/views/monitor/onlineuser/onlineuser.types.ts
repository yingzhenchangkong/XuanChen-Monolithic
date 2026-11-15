/** 在线用户列表行 */
export interface OnlineUserRecord {
  token: string;
  username?: string;
  realName?: string;
  loginIp?: string;
  loginLocation?: string;
  browser?: string;
  os?: string;
  loginTime?: string;
  lastAccessTime?: string;
}

/**
 * 在线会话概览统计
 * 口径为「全局在线会话数」，与列表搜索条件无关；total = pc + mobile + unknown
 */
export interface OnlineUserStat {
  /** 当前在线总数（会话数，非去重人数） */
  total: number;
  /** PC 终端会话数 */
  pc: number;
  /** 移动端会话数 */
  mobile: number;
  /** 终端类型未知（历史会话无元数据）的会话数 */
  unknown: number;
}
