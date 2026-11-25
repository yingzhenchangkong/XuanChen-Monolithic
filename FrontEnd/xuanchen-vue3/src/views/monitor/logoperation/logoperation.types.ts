/** 操作日志列表行 */
export interface LogOperationRecord {
  id: string;
  userName_dictText?: string;
  module?: string;
  operationTime?: string;
  operationType?: string;
  requestUrl?: string;
  requestParams?: string;
  ipAddress?: string;
  status: number;
  description?: string;
}
