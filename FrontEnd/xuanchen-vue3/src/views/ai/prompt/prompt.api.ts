import { getAction, postAction, deleteAction } from '@/utils/httpAction';
import type { Result, PageResult } from '@/types/api';

/** 提示词模板（对应后端 ai_prompt_template） */
export interface AiPromptTemplateRecord {
  id: string;
  templateName: string;
  templateDesc?: string;
  promptContent?: string;
  isDefault?: number;
  status: number;
  createBy?: string;
  createTime?: string;
  updateTime?: string;
}

enum AiPromptApiUrl {
  // 管理端（admin，挂 /monitor/ai/prompt）
  INDEX_LIST = '/monitor/ai/prompt/list',
  OPERATION_SAVE = '/monitor/ai/prompt/save',
  OPERATION_DELETE = '/monitor/ai/prompt/delete',
  CHANGE_STATUS = '/monitor/ai/prompt/changeStatus',
  SET_DEFAULT = '/monitor/ai/prompt/setDefault',
  // 助手选项（登录用户，挂 /ai/prompt）
  OPTIONS = '/ai/prompt/options',
}

export { AiPromptApiUrl };

export const changeStatusApi = (id: string, status: number): Promise<Result<null>> =>
  postAction<null>(AiPromptApiUrl.CHANGE_STATUS, { id, status });

export const setDefaultApi = (id: string): Promise<Result<null>> =>
  postAction<null>(AiPromptApiUrl.SET_DEFAULT, { id });

export const deleteTemplateApi = (id: string): Promise<Result<null>> =>
  deleteAction<null>(AiPromptApiUrl.OPERATION_DELETE, { id });

/** 新增/编辑（带 id = 编辑） */
export const saveTemplateApi = (data: {
  id?: string;
  templateName: string;
  templateDesc?: string;
  promptContent: string;
  isDefault?: number;
  status?: number;
}): Promise<Result<null>> => postAction<null>(AiPromptApiUrl.OPERATION_SAVE, data);

/** 助手角色下拉：启用中的模板（登录用户可用） */
export const listPromptOptionsApi = (): Promise<Result<AiPromptTemplateRecord[]>> =>
  getAction<AiPromptTemplateRecord[]>(AiPromptApiUrl.OPTIONS);
