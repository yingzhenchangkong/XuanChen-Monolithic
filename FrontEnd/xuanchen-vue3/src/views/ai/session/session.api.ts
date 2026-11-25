import { getAction, deleteAction } from '@/utils/httpAction';
import type { Result, PageResult } from '@/types/api';

/** 管理端会话记录（对应 /monitor/ai/session/list 返回行） */
export interface AiSessionRecord {
  id: string;
  userName: string;
  title?: string;
  kbIds?: string;
  messageCount: number;
  createTime?: string;
  updateTime?: string;
}

/** 会话消息（对应 ai_message） */
export interface AiSessionMessage {
  id: string;
  sessionId: string;
  role: 'user' | 'assistant';
  content: string;
  refs?: string;
  feedback?: number;
  inputTokens?: number;
  outputTokens?: number;
  firstTokenMs?: number;
  totalMs?: number;
  modelId?: string;
  createTime?: string;
}

enum AiSessionApiUrl {
  INDEX_LIST = '/monitor/ai/session/list',
  OPERATION_DELETE = '/monitor/ai/session/delete',
  MESSAGES = '/monitor/ai/session/messages',
}

export { AiSessionApiUrl };

/** 管理端会话列表（分页） */
export const listSessionsApi = (params: Record<string, unknown>): Promise<Result<PageResult<AiSessionRecord>>> =>
  getAction<PageResult<AiSessionRecord>>(AiSessionApiUrl.INDEX_LIST, params);

/** 回看会话消息 */
export const listSessionMessagesApi = (id: string): Promise<Result<AiSessionMessage[]>> =>
  getAction<AiSessionMessage[]>(AiSessionApiUrl.MESSAGES, { id });

/** 删除会话（连同消息） */
export const deleteSessionApi = (id: string): Promise<Result<null>> =>
  deleteAction<null>(AiSessionApiUrl.OPERATION_DELETE, { id });
