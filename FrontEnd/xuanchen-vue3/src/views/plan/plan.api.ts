import { deleteAction, getAction, httpAction, postAction } from '@/utils/httpAction';
import type { Result } from '@/types/api';
import type {
  GanttLinkData,
  GanttPlanVO,
  GanttProject,
  GanttTaskData,
  TaskMovePayload,
} from './plan.types';

/** 甘特图模块接口地址 */
enum PlanApiUrl {
  INDEX_LIST = '/gantt/project/list',
  INDEX_DELETE = '/gantt/project/delete',
  INDEX_DELETE_BATCH = '/gantt/project/deleteBatch',
  INDEX_EXPORT_EXCEL = '/gantt/project/exportExcel',
  OPERATION_ADD = '/gantt/project/add',
  OPERATION_EDIT = '/gantt/project/edit',
  SELECT_PROJECT = '/gantt/project/select',

  PLAN_DETAIL = '/gantt/plan',
  TASK_SAVE = '/gantt/plan/task/save',
  TASK_MOVE = '/gantt/plan/task/move',
  TASK_DELETE = '/gantt/plan/task/delete',
  LINK_SAVE = '/gantt/plan/link/save',
  LINK_DELETE = '/gantt/plan/link/delete',
}
export { PlanApiUrl };

/** 项目下拉（甘特视图用） */
export const getProjectSelect = (): Promise<Result<GanttProject[]>> =>
  getAction<GanttProject[]>(PlanApiUrl.SELECT_PROJECT, {});

/** 计划详情：project + tasks + links */
export const getPlan = (projectId: string): Promise<Result<GanttPlanVO>> =>
  getAction<GanttPlanVO>(`${PlanApiUrl.PLAN_DETAIL}/${projectId}`, {});

/** 项目新增 / 编辑 */
export const saveProject = (data: GanttProject): Promise<Result<GanttProject>> =>
  data.id
    ? httpAction<GanttProject>(PlanApiUrl.OPERATION_EDIT, data, 'put')
    : postAction<GanttProject>(PlanApiUrl.OPERATION_ADD, data);

/** 任务新增 / 编辑（抽屉保存） */
export const saveTask = (data: Partial<GanttTaskData>): Promise<Result<GanttTaskData>> =>
  postAction<GanttTaskData>(PlanApiUrl.TASK_SAVE, data);

/** 拖拽改期 */
export const moveTask = (data: TaskMovePayload): Promise<Result<GanttTaskData>> =>
  postAction<GanttTaskData>(PlanApiUrl.TASK_MOVE, data);

export const deleteTask = (id: string): Promise<Result<string>> =>
  deleteAction<string>(PlanApiUrl.TASK_DELETE, { id });

/** 依赖新增 */
export const saveLink = (data: {
  projectId: string;
  sourceTaskId: string;
  targetTaskId: string;
  linkType: number;
  lag?: number;
}): Promise<Result<GanttLinkData>> => postAction<GanttLinkData>(PlanApiUrl.LINK_SAVE, data);

export const deleteLink = (id: string): Promise<Result<string>> =>
  deleteAction<string>(PlanApiUrl.LINK_DELETE, { id });

/** 删除甘特图（连同其任务与依赖） */
export const deleteProject = (id: string): Promise<Result<string>> =>
  deleteAction<string>(PlanApiUrl.INDEX_DELETE, { id });
