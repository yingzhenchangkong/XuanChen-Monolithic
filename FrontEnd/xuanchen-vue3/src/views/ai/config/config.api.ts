/** AI 运行时配置（页面覆盖 application-ai.yml） */
export interface AiModelDef {
  /** 前端传值 / 模型标识 */
  id: string;
  /** 展示名 */
  name: string;
  /** Ollama 模型名 */
  model: string;
  /** 温度；留空取 chat.temperature */
  temperature?: number | null;
}

export interface AiConfigVO {
  models: AiModelDef[];
  rag: {
    maxResults: number;
    minScore: number;
    chunkSize: number;
    chunkOverlap: number;
  };
  webSearch: {
    enabled: boolean;
    engines: string[];
  };
  /** 轻量检索门禁 */
  gate: {
    enabled: boolean;
    minCoverage: number;
    sortWeight: number;
  };
  /** 各键当前来源：db=页面配置覆盖 / yml=配置文件 */
  sources: Record<string, string>;
}

import { getAction, postAction } from '@/utils/httpAction';
import type { Result } from '@/types/api';

enum AiConfigApiUrl {
  GET = '/monitor/ai/config',
  SAVE = '/monitor/ai/config',
  RESET = '/monitor/ai/config/reset',
}

export const getAiConfigApi = (): Promise<Result<AiConfigVO>> =>
  getAction<AiConfigVO>(AiConfigApiUrl.GET);

export const saveAiConfigApi = (data: Omit<AiConfigVO, 'sources'>): Promise<Result<null>> =>
  postAction<null>(AiConfigApiUrl.SAVE, data);

export const resetAiConfigApi = (): Promise<Result<null>> =>
  postAction<null>(AiConfigApiUrl.RESET, {});

export { AiConfigApiUrl };
