/** 生成器记录列表行 */
export interface GenRecord {
  id: string;
  tableName?: string;
  tableComment?: string;
  generateType?: string;
  success: boolean;
  fileCount?: number;
  createBy?: string;
  createTime?: string;
}
