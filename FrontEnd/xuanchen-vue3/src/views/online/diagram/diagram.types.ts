/** 流程图/架构图记录（与后端 OnlineMindmap 对应，图数据以快照 JSON 存储） */
export interface OnlineDocRecord {
  id: string;
  docName: string;
  /** 快照 JSON（列表接口不返回，详情接口返回） */
  snapshot?: string;
  createBy?: string;
  /** 创建人中文昵称（后端字典翻译回填） */
  createBy_dictText?: string | null;
  createTime?: string;
  updateBy?: string;
  updateTime?: string;
}
