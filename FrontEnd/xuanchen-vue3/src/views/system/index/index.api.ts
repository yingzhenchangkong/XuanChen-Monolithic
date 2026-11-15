import { getAction, postAction } from '@/utils/httpAction';
import type { DashboardCalendarItem, DashboardSummary, TodoCount, TodoItem, TodoSaveParams } from './index.types';

/** 接口地址（工作台 / 待办） */
export enum IndexApiUrl {
  /** 工作台汇总（未读公告数、待办数、今日登录数、全部未读公告、全部未完成待办） */
  DASHBOARD_SUMMARY = '/dashboard/summary',
  /** 我的待办分页 */
  TODO_LIST = '/system/todo/list',
  /** 我的待办计数（未完成 / 其中逾期） */
  TODO_COUNT = '/system/todo/count',
  /** 新增待办 */
  TODO_ADD = '/system/todo/add',
  /** 编辑待办 */
  TODO_EDIT = '/system/todo/edit',
  /** 完成待办 */
  TODO_FINISH = '/system/todo/finish',
  /** 恢复待办（已完成 -> 未完成） */
  TODO_REOPEN = '/system/todo/reopen',
  /** 删除待办 */
  TODO_DELETE = '/system/todo/delete',
  /** 工作台日历事项（指定月份） */
  DASHBOARD_CALENDAR = '/dashboard/calendar',
  /** 标记通知已读（复用通知模块接口） */
  NOTICE_SET_READ = '/system/notice/setRead',
  /** 我的自定义快捷菜单（返回菜单 id 列表，无自定义时为空数组） */
  SHORTCUT_LIST = '/system/shortcut/list',
  /** 保存我的快捷菜单（整集覆盖；空列表 = 恢复默认） */
  SHORTCUT_SAVE = '/system/shortcut/save',
}

/**
 * 工作台汇总
 * @param forceRefresh 标记已读 / 待办变更后的主动刷新传 true：后端跳过 60s 缓存并重建，
 *                     否则列表会在缓存周期内停留在旧数据
 */
export const getDashboardSummaryApi = async (forceRefresh = false): Promise<DashboardSummary | null> => {
  const res = await getAction<DashboardSummary>(IndexApiUrl.DASHBOARD_SUMMARY, forceRefresh ? { refresh: 'true' } : undefined);
  return res.code === 200 ? res.data : null;
};

/** 我的待办计数（未完成 / 其中逾期，顶栏铃铛用） */
export const getTodoCountApi = async (): Promise<TodoCount | null> => {
  const res = await getAction<TodoCount>(IndexApiUrl.TODO_COUNT);
  return res.code === 200 ? res.data : null;
};

/** 新增待办 */
export const addTodoApi = async (params: TodoSaveParams): Promise<boolean> => {
  const res = await postAction<string>(IndexApiUrl.TODO_ADD, params);
  return res.code === 200;
};

/** 编辑待办 */
export const editTodoApi = async (params: TodoSaveParams): Promise<boolean> => {
  const res = await postAction<string>(IndexApiUrl.TODO_EDIT, params);
  return res.code === 200;
};

/** 完成待办 */
export const finishTodoApi = async (id: string): Promise<boolean> => {
  const res = await postAction<string>(IndexApiUrl.TODO_FINISH, { id });
  return res.code === 200;
};

/** 恢复待办（已完成 -> 未完成，供日历误操作回退） */
export const reopenTodoApi = async (id: string): Promise<boolean> => {
  const res = await postAction<string>(IndexApiUrl.TODO_REOPEN, { id });
  return res.code === 200;
};

/** 工作台日历事项（month 为 yyyy-MM，缺省当月） */
export const getCalendarApi = async (month: string): Promise<DashboardCalendarItem[]> => {
  const res = await getAction<DashboardCalendarItem[]>(IndexApiUrl.DASHBOARD_CALENDAR, { month });
  return res.code === 200 ? (res.data ?? []) : [];
};

/** 删除待办 */
export const deleteTodoApi = async (id: string): Promise<boolean> => {
  const res = await postAction<string>(IndexApiUrl.TODO_DELETE, { id });
  return res.code === 200;
};

/** 我的自定义快捷菜单 */
export const getUserShortcutsApi = async (): Promise<string[]> => {
  const res = await getAction<string[]>(IndexApiUrl.SHORTCUT_LIST);
  return res.code === 200 ? (res.data ?? []) : [];
};

/** 保存我的快捷菜单（整集覆盖；空数组 = 恢复默认自动生成） */
export const saveUserShortcutsApi = async (menuIds: string[]): Promise<boolean> => {
  const res = await postAction<string>(IndexApiUrl.SHORTCUT_SAVE, { menuIds });
  return res.code === 200;
};

/** 标记通知已读（noticeStatusId 为 sys_notice_status 行 id） */
export const setNoticeReadApi = async (noticeStatusId: string): Promise<boolean> => {
  const res = await postAction<string>(IndexApiUrl.NOTICE_SET_READ, { noticeStatusId });
  return res.code === 200;
};

export type { TodoItem };
