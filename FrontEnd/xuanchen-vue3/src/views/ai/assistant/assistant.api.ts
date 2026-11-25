import { getAction, postAction, deleteAction } from '@/utils/httpAction';
import type { Result } from '@/types/api';

/** 会话记录（对应后端 ai_session） */
export interface AiSessionRecord {
  id: string;
  userName: string;
  title: string;
  /** 会话绑定的知识库id列表 JSON 字符串 */
  kbIds?: string;
  createTime?: string;
  updateTime?: string;
}

/** 消息记录（对应后端 ai_message） */
export interface AiMessageRecord {
  id: string;
  sessionId: string;
  /** user 用户 / assistant 助手 */
  role: 'user' | 'assistant';
  content: string;
  /** 引用列表 JSON 字符串 */
  refs?: string;
  /** 反馈：0 无 / 1 赞 / -1 踩 */
  feedback?: number;
  createTime?: string;
}

/** 引用块（SSE done 事件与 refs JSON 中的结构） */
export interface AiRefItem {
  content: string;
  score: number;
  kbId?: string;
  docId?: string;
  fileName?: string;
  /** web = 联网搜索来源，缺省/undefined = 知识库来源 */
  source?: 'web' | 'kb';
  /** 联网来源的网页链接 */
  url?: string;
  /** 命中的搜索引擎（bing/360search/...） */
  engine?: string;
}

enum ApiUrl {
  /** SSE 流式问答：不走 axios，由 useAiChat 用 fetch + ReadableStream 消费 */
  CHAT = '/ai/chat',
  SESSION_LIST = '/ai/session/list',
  SESSION_MESSAGES = '/ai/session',
  SESSION_DELETE = '/ai/session',
  /** 可选对话模型清单 */
  MODEL_LIST = '/ai/model/list',
}

/** 流式问答地址（fetch 用，需带 APP_BASE_URL 前缀） */
export const AI_CHAT_URL = ApiUrl.CHAT;

/** 可选对话模型定义（对应后端 AiProperties.ModelDef） */
export interface AiModelInfo {
  /** 模型标识（问答请求体 model 字段） */
  id: string;
  /** 展示名 */
  name: string;
  /** Ollama 模型名 */
  model: string;
  /** 温度（可选） */
  temperature?: number;
}

/** 可选对话模型清单（首个为默认模型） */
export const listModelsApi = (): Promise<Result<AiModelInfo[]>> => getAction(ApiUrl.MODEL_LIST);

/** 助手知识库选择器选项 */
export interface AiKbOptionItem {
  id: string;
  kbName: string;
}

/** 启用中的知识库列表（助手检索范围选择用，复用 /ai/kb/list） */
export const listKbOptionsApi = (): Promise<Result<{ records: AiKbOptionItem[] }>> =>
  getAction('/ai/kb/list', { pageNo: 1, pageSize: 100, status: 1 });

/** 当前用户会话列表（按最近活跃倒序） */
export const listSessionsApi = (): Promise<Result<AiSessionRecord[]>> => getAction(ApiUrl.SESSION_LIST);

/** 会话消息列表（按时间正序） */
export const listMessagesApi = (sessionId: string): Promise<Result<AiMessageRecord[]>> =>
  getAction(`${ApiUrl.SESSION_MESSAGES}/${sessionId}/messages`);

/** 删除会话（连同消息） */
export const deleteSessionApi = (sessionId: string): Promise<Result<null>> =>
  deleteAction(`${ApiUrl.SESSION_DELETE}/${sessionId}`);

/** 发送消息体（后端 AiChatController.ChatReq） */
export interface AiChatReq {
  sessionId?: string;
  question: string;
  kbIds?: string[];
  /** 对话模型标识（空 = 默认模型） */
  model?: string;
  /** 重新生成：待替换的助手消息 id */
  regenerateAssistantId?: string;
  /** 本次是否联网搜索（需后端总开关开启才生效） */
  webSearch?: boolean;
  /** 提示词模板id（角色设定；空/无效回退默认模板或配置） */
  promptId?: string;
}

/** 消息反馈（点赞/点踩）请求体 */
export interface AiFeedbackReq {
  messageId: string;
  /** 1 赞 / -1 踩 / 0 取消 */
  feedback: number;
}

/** 兜底非流式调用（一般不用，调试用） */
export const sendChatApi = (data: AiChatReq): Promise<Result<null>> => postAction(ApiUrl.CHAT, data);

/** 消息反馈（点赞/点踩） */
export const sendFeedbackApi = (data: AiFeedbackReq): Promise<Result<null>> =>
  postAction('/ai/message/feedback', data);

/** AI 健康状态（后端组件可达性：Ollama 对话/向量模型 + 向量库 + 联网搜索） */
export interface AiHealthStatus {
  ollamaChat: 'up' | 'down';
  ollamaEmbed: 'up' | 'down';
  vector: 'up' | 'down';
  /** 联网搜索（自建 SearXNG）状态 */
  webSearch?: { enabled: boolean; available?: boolean; engine?: string; provider?: string };
  allUp: boolean;
  time: string;
}

/** 健康探针 */
export const healthApi = (): Promise<Result<AiHealthStatus>> => getAction('/ai/health');
