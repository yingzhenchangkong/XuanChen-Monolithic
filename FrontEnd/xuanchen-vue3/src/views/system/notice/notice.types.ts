import type { RichContentVO, RichNode } from '@/components/xuanchen/rich/richContent';

export type { RichContentVO, RichNode };

export interface NoticeModel {
  id: string;// 主键
  title: string;
  /** 列表只回纯文本摘要，正文改由详情接口返回 */
  contentText?: string;
  noticeStatusId: string;
  status?: number;//状态(1发布2撤销)
  createBy?: string;//创建人
  createName?: string;//创建人姓名
  createTime?: Date | undefined;//创建时间
  updateBy?: string;//更新人
  updateTime?: Date;//更新时间
}

export interface NoticeStatusModel {
  id: string;// 主键
  noticeId: string;
  userId: string;
  readStatus: number;//是否已读(0未读1已读)
  readTime: Date;
}

/** 详情 / 预览接口返回的正文结构（服务端派生，前端不自行解析 HTML） */
export interface NoticeDetailVO extends RichContentVO {
  id: string;
  title: string;
  createBy?: string;
  createName?: string;
  createTime?: string;
  /** 状态：0待发布 1已发布 2已撤销 3已取消定时 */
  status?: number;
  statusName?: string;
  /** 发布方式：1立即发布 2定时发布 */
  publishType?: number;
  publishTime?: string;
  /** 接收范围显示名汇总 */
  targetSummary?: string;
}

/**
 * 通知发布入参。
 * contentJson 是唯一可提交的正文，HTML / 摘要 / APP 节点全部由服务端派生。
 * 接收范围四类可任意组合，服务端按登录名去重后生成接收人状态行。
 */
export interface NoticeSaveParams {
  id?: string;
  title?: string;
  contentJson?: string;
  /** 发布方式：1立即发布 2定时发布 */
  publishType?: number;
  /** 定时发布时间，格式 YYYY-MM-DD HH:mm:ss */
  publishTime?: string;
  /** 发送给全部启用账号 */
  scopeAll?: boolean;
  /** 指定部门编码（md_dept.dept_code，含下级部门） */
  deptCodes?: string[];
  /** 指定角色ID（sys_role.id） */
  roleIds?: string[];
  /** 指定人员登录名（兼容旧字段 listUser） */
  listUser?: string[];
  status?: number;
  noticeStatusId?: string;
  [key: string]: unknown;
}

/** 通知管理列表行（含定时发布与接收范围字段） */
export interface NoticeManageRecord {
  id: string;
  title: string;
  contentText?: string;
  status?: number;
  statusName?: string;
  publishType?: number;
  publishTypeName?: string;
  publishTime?: string;
  targetSummary?: string;
  createName?: string;
  createTime?: string;
}
