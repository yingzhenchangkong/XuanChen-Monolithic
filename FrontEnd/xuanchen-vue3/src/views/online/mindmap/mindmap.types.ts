/** 思维导图记录（与后端 OnlineMindmap 对应；列表行兼容表单/详情模型） */
export interface OnlineDocRecord {
  id: string;
  docName: string;
  /** 快照 JSON（列表接口不返回，详情接口返回） */
  snapshot?: string;
  createBy?: string;
  /** 创建人中文昵称（后端 DictAspect 由 sys_account.nick_name 批量翻译回填，列表接口才有） */
  createBy_dictText?: string | null;
  createTime?: string;
  updateBy?: string;
  updateTime?: string;
}
