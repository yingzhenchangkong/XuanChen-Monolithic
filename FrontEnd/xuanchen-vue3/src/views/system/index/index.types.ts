/** 工作台未读通知条目（/dashboard/summary.notices） */
export interface DashboardNotice {
  id: string;
  title: string;
  /** sys_notice_status 行 id，标记已读时使用 */
  noticeStatusId: string;
  /** 发布时间 yyyy-MM-dd HH:mm */
  createTime: string;
}

/** 工作台待办条目（/dashboard/summary.todos） */
export interface DashboardTodo {
  id: string;
  title: string;
  /** 待办类型（字典 todo_type，空=未分类） */
  todoType?: string | null;
  /** 优先级（1高 2中 3低） */
  priority: number;
  /** 截止时间 yyyy-MM-dd HH:mm:ss，可为空 */
  dueDate?: string | null;
  /** 是否已逾期（服务端派生，未完成且截止时间已过） */
  overdue?: boolean;
  /** 创建时间 yyyy-MM-dd HH:mm */
  createTime: string;
}

/** 工作台汇总（/dashboard/summary） */
export interface DashboardSummary {
  /** 未读公告数 */
  unreadNoticeCount: number;
  /** 未完成待办数 */
  pendingTodoCount: number;
  /** 今日成功登录次数（全系统） */
  todayLoginCount: number;
  /** 全部未读公告（不截断，面板内滚动，条数 = unreadNoticeCount） */
  notices: DashboardNotice[];
  /** 全部未完成待办（不截断，面板内滚动，条数 = pendingTodoCount） */
  todos: DashboardTodo[];
}

/** 待办（我的待办列表行，结构兼容 DashboardTodo） */
export type TodoItem = DashboardTodo & {
  /** 状态（0待办 1完成） */
  status: number;
  /** 完成时间 yyyy-MM-dd HH:mm:ss，可为空 */
  finishTime?: string | null;
};

/** 我的待办计数（/system/todo/count） */
export interface TodoCount {
  /** 未完成总数（status=0） */
  pending: number;
  /** 其中已逾期的数量 */
  overdue: number;
}

/** 新增/编辑待办入参 */
export interface TodoSaveParams {
  id?: string;
  title: string;
  priority: number;
  /** 待办类型必填（前端弹窗 + 服务端 add/edit 双重校验） */
  todoType: string;
  dueDate?: string | null;
}

/** 工作台日历事项（/dashboard/calendar） */
export interface DashboardCalendarItem {
  /** 事项类型（todo=个人待办 approve=待我审批 notice=通知公告） */
  type: 'todo' | 'approve' | 'notice';
  /** 业务主键（sys_todo.id / bpm_task.id / sys_notice.id） */
  id: string;
  /** 标题（待办事项 / 业务摘要 / 公告标题） */
  title: string;
  /** 标点日期 yyyy-MM-dd（待办=截止日期，审批=任务生成日期，公告=发布日期） */
  date: string;
  /** 状态（todo: 0待办 1完成；approve: 1待处理 2已处理 3已作废 4已转办；notice: 复用为阅读状态 0未读 1已读） */
  status: number;
  /** 待办类型（字典 todo_type，仅 type=todo，空=未分类） */
  todoType?: string | null;
  /** 待办优先级（1高 2中 3低，仅 todo） */
  priority?: number;
  /** 是否已逾期（仅 todo，服务端派生） */
  overdue?: number;
  /** 审批节点名称（仅 approve） */
  nodeName?: string;
  /** 流程实例 id（仅 approve，日历里就地打开审批弹窗用） */
  instanceId?: string;
  /** 处理结果（仅 approve：1同意 2驳回，未处理为空） */
  result?: number | null;
  /** 公告阅读记录主键 sys_notice_status.id（仅 notice，标记已读用） */
  noticeStatusId?: string;
}
