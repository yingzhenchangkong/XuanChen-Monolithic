/** 甘特项目 */
export interface GanttProject {
  id?: string;
  projectCode?: string;
  projectName?: string;
  ownerUserName?: string;
  startDate?: string;
  endDate?: string;
  description?: string;
  status?: number;
  createTime?: string;
  [key: string]: unknown;
}

/** 甘特任务（与后端 GanttTaskVO 字段一致） */
export interface GanttTaskData {
  id: string;
  projectId: string;
  parentId?: string | null;
  taskName: string;
  /** 1任务 2里程碑 3汇总任务 */
  taskType: number;
  startDate: string;
  endDate: string;
  duration: number;
  /** 0-100 */
  progress: number;
  assigneeUserName?: string;
  assigneeName?: string;
  /** 1高 2中 3低 */
  priority: number;
  sortNo: number;
  status: number;
}

/** 甘特依赖（与后端 GanttLinkVO 字段一致） */
export interface GanttLinkData {
  id: string;
  projectId: string;
  sourceTaskId: string;
  targetTaskId: string;
  /** 0 FS / 1 SS / 2 FF / 3 SF */
  linkType: number;
  lag: number;
}

/** 计划详情聚合：一次请求返回项目 + 任务 + 依赖 */
export interface GanttPlanVO {
  project: GanttProject;
  tasks: GanttTaskData[];
  links: GanttLinkData[];
}

/** 任务抽屉表单模型 */
export interface TaskFormModel {
  id?: string;
  projectId: string;
  parentId?: string;
  taskName: string;
  taskType: number;
  startDate: string;
  endDate: string;
  duration: number;
  progress: number;
  assigneeUserName?: string;
  priority: number;
  sortNo: number;
  status: number;
}

/** 拖拽改期请求 */
export interface TaskMovePayload {
  id: string;
  startDate: string;
  endDate: string;
  duration: number;
}
