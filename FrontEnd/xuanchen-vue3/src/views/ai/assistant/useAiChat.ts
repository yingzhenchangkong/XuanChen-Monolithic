import { ref, computed, watch } from 'vue';
import { message } from 'ant-design-vue';
import {
  AI_CHAT_URL,
  listSessionsApi,
  listMessagesApi,
  deleteSessionApi,
  sendFeedbackApi,
  type AiSessionRecord,
  type AiMessageRecord,
  type AiRefItem,
  type AiChatReq,
} from './assistant.api';
import { useAuthStore } from '@/stores';
import { refreshAccessToken, handleUnauthorized } from '@/utils/httpRequest';

/** 渲染用消息：历史消息 + 正在流式生成的临时消息统一成一种结构 */
export interface ChatViewMessage {
  id: string;
  role: 'user' | 'assistant';
  /** 剥离 think 后的正文（流式时随增量实时更新） */
  content: string;
  refs: AiRefItem[];
  streaming?: boolean;
  /** 生成失败时的错误提示（内联展示在气泡内，非仅 toast） */
  error?: string;
  /** 用户反馈：0 无 / 1 赞 / -1 踩 */
  feedback?: number;
}

/**
 * 剥离思考型模型（gemma4）输出的 think 段：
 * 已闭合的直接删除；未闭合（思考中）则截断到 <think> 之前，正文表现为空。
 */
export function stripThink(text: string): string {
  const closed = text.replace(/<think>[\s\S]*?<\/think>/g, '');
  const openIdx = closed.indexOf('<think>');
  const main = openIdx >= 0 ? closed.slice(0, openIdx) : closed;
  return main.trim();
}

/** 是否处于思考中（有未闭合的 <think>） */
export function isThinking(text: string): boolean {
  const openCount = (text.match(/<think>/g) || []).length;
  const closeCount = (text.match(/<\/think>/g) || []).length;
  return openCount > closeCount;
}

/** 模型/知识库/角色选择的 localStorage 键 */
const MODEL_LS_KEY = 'xc-ai-model';
const KB_LS_KEY = 'xc-ai-kb';
const WEB_SEARCH_LS_KEY = 'xc-ai-web-search';
const PROMPT_LS_KEY = 'xc-ai-prompt';

function readStoredKbIds(): string[] {
  try {
    const raw = localStorage.getItem(KB_LS_KEY);
    const parsed = raw ? JSON.parse(raw) : [];
    return Array.isArray(parsed) ? parsed.filter((v) => typeof v === 'string') : [];
  } catch {
    return [];
  }
}

/**
 * AI 流式问答 hook：fetch + ReadableStream 手动解析 SSE。
 * <p>不能用 EventSource——后端 /ai/chat 是 POST 且需要 XC-ACCESS-TOKEN 头。</p>
 * <p>SSE 协议（与后端 AiChatService 对应）：增量 {"delta":"..."}、
 * 结束 {"done":true,"sessionId":"...","refs":[...]}、失败 {"error":"..."}。</p>
 */
export function useAiChat() {
  const sessions = ref<AiSessionRecord[]>([]);
  const messages = ref<ChatViewMessage[]>([]);
  /** 当前会话id（空 = 新会话，首轮回答结束后由 done 事件回填） */
  const currentSessionId = ref('');
  /** 是否正在流式接收 */
  const streaming = ref(false);
  /** 流式原始累积文本（含 think 段） */
  const rawAnswer = ref('');
  /** 流式结束后返回的引用 */
  const lastRefs = ref<AiRefItem[]>([]);
  /** 会话列表加载中 */
  const loadingSessions = ref(false);
  /** 当前选中的对话模型 id（空 = 默认模型；localStorage 记忆） */
  const selectedModel = ref(localStorage.getItem(MODEL_LS_KEY) || '');
  /** 当前选中的知识库范围（空数组 = 全库检索；localStorage 记忆） */
  const selectedKbIds = ref<string[]>(readStoredKbIds());
  /** 是否联网搜索（默认关闭，localStorage 记忆；后端总开关关闭时此开关不生效） */
  const selectedWebSearch = ref(localStorage.getItem(WEB_SEARCH_LS_KEY) === '1');
  /** 当前选中的提示词模板 id（空 = 默认模板/配置；localStorage 记忆） */
  const selectedPromptId = ref(localStorage.getItem(PROMPT_LS_KEY) || '');

  // 选择变化时持久化，下次打开抽屉沿用
  watch(selectedModel, (v) => {
    if (v) localStorage.setItem(MODEL_LS_KEY, v);
    else localStorage.removeItem(MODEL_LS_KEY);
  });
  watch(selectedKbIds, (v) => {
    localStorage.setItem(KB_LS_KEY, JSON.stringify(v));
  }, { deep: true });
  watch(selectedWebSearch, (v) => {
    if (v) localStorage.setItem(WEB_SEARCH_LS_KEY, '1');
    else localStorage.removeItem(WEB_SEARCH_LS_KEY);
  });
  watch(selectedPromptId, (v) => {
    if (v) localStorage.setItem(PROMPT_LS_KEY, v);
    else localStorage.removeItem(PROMPT_LS_KEY);
  });

  let abortController: AbortController | null = null;

  /** 思考中（供 UI 显示"思考中"徽标） */
  const thinking = computed(() => isThinking(rawAnswer.value));

  /** 流式中的助手消息渲染内容 */
  const streamingContent = computed(() => stripThink(rawAnswer.value));

  /** 加载会话列表 */
  async function loadSessions() {
    loadingSessions.value = true;
    try {
      const res = await listSessionsApi();
      if (res.code === 200) {
        sessions.value = res.data || [];
      }
    } finally {
      loadingSessions.value = false;
    }
  }

  /** 打开历史会话：拉取消息并渲染，同时恢复该会话绑定的知识库范围 */
  async function openSession(sessionId: string) {
    if (streaming.value) return;
    const res = await listMessagesApi(sessionId);
    if (res.code !== 200) {
      message.error(res.msg || '加载会话失败');
      return;
    }
    currentSessionId.value = sessionId;
    lastRefs.value = [];
    messages.value = (res.data || []).map((m: AiMessageRecord) => ({
      id: m.id,
      role: m.role,
      content: m.role === 'assistant' ? stripThink(m.content || '') : m.content || '',
      refs: parseRefs(m.refs),
      feedback: m.feedback,
    }));
    // 恢复会话的知识库绑定（无绑定则保持当前选择）
    const session = sessions.value.find((s) => s.id === sessionId);
    if (session) {
      try {
        const bound = session.kbIds ? JSON.parse(session.kbIds) : [];
        selectedKbIds.value = Array.isArray(bound) ? bound.filter((v) => typeof v === 'string') : [];
      } catch {
        /* 绑定 JSON 非法时保持当前选择 */
      }
    }
  }

  /** 新建会话：清空当前视图（会话在首次提问时由后端创建） */
  function newSession() {
    if (streaming.value) return;
    currentSessionId.value = '';
    messages.value = [];
    lastRefs.value = [];
  }

  /** 删除会话 */
  async function removeSession(sessionId: string) {
    const res = await deleteSessionApi(sessionId);
    if (res.code !== 200) {
      message.error(res.msg || '删除失败');
      return;
    }
    if (sessionId === currentSessionId.value) newSession();
    await loadSessions();
  }

  /**
   * 发送问题（SSE 流式）。检索范围与模型取当前选择（selectedKbIds / selectedModel）。
   * @param opts.reuseUser 为 true 时不重复渲染用户气泡（用于重新生成）
   * @param opts.regenerateAssistantId 重新生成时待替换的助手消息 id
   */
  async function send(
    question: string,
    opts?: { reuseUser?: boolean; regenerateAssistantId?: string },
  ) {
    const q = question.trim();
    if (!q || streaming.value) return;

    // 1、本地先渲染用户消息与空的助手占位
    if (!opts?.reuseUser) {
      messages.value.push({ id: `u-${Date.now()}`, role: 'user', content: q, refs: [] });
    }
    messages.value.push({ id: `a-${Date.now()}`, role: 'assistant', content: '', refs: [], streaming: true });
    streaming.value = true;
    rawAnswer.value = '';
    lastRefs.value = [];

    abortController = new AbortController();
    let assistantMsgId = '';

    const body: AiChatReq = { question: q };
    if (selectedKbIds.value.length) body.kbIds = selectedKbIds.value;
    if (selectedModel.value) body.model = selectedModel.value;
    if (selectedWebSearch.value) body.webSearch = true;
    if (selectedPromptId.value) body.promptId = selectedPromptId.value;
    if (currentSessionId.value) body.sessionId = currentSessionId.value;
    if (opts?.regenerateAssistantId) body.regenerateAssistantId = opts.regenerateAssistantId;

    /** fetch 发起器：401 时刷新 token 后自动重试一次 */
    const doFetch = async (): Promise<Response | null> => {
      const token = useAuthStore().getToken();
      const headers: Record<string, string> = { 'Content-Type': 'application/json' };
      if (token) headers['XC-ACCESS-TOKEN'] = token; // 空值 header 会被浏览器标准删除，必须显式跳过
      const resp = await fetch(`${import.meta.env.APP_BASE_URL}${AI_CHAT_URL}`, {
        method: 'POST',
        credentials: 'include', // 确保 /auth/refresh 的 httpOnly Cookie 能发送
        headers,
        body: JSON.stringify(body),
        signal: abortController?.signal,
      });
      if (resp.status === 401) {
        // 尝试刷新 token（axios 正在刷新则复用同一次请求，避免并发重复刷新）
        const newToken = await refreshAccessToken();
        if (newToken) {
          // 刷新成功：用新 token 重试一次
          const retryResp = await fetch(`${import.meta.env.APP_BASE_URL}${AI_CHAT_URL}`, {
            method: 'POST',
            credentials: 'include',
            headers: { 'Content-Type': 'application/json', 'XC-ACCESS-TOKEN': newToken },
            body: JSON.stringify(body),
            signal: abortController?.signal,
          });
          if (retryResp.status !== 401) {
            return retryResp; // 重试成功或其他错误都返回，交给后续处理
          }
        }
        // 刷新失败或重试仍 401 → 会话已彻底失效，走统一登出（清会话、跳登录页）
        handleUnauthorized();
        return null; // 标记：已触发登出，不再抛出业务错误
      }
      return resp;
    };

    try {
      const resp = await doFetch();
      if (!resp) {
        // doFetch 内部已触发登出，静默退出
        return;
      }
      if (!resp.ok || !resp.body) {
        // 401 等非 200 响应体是 JSON 错误，SSE 不会建立
        let msg = `请求失败（${resp.status}）`;
        try {
          const err = await resp.json();
          msg = err.msg || msg;
        } catch {
          /* 保留默认提示 */
        }
        throw new Error(msg);
      }

      // 2、逐块读取并按 SSE 事件（空行分隔）解析
      const reader = resp.body.getReader();
      const decoder = new TextDecoder('utf-8');
      let buffer = '';
      let done = false;
      while (!done) {
        const { value, done: finished } = await reader.read();
        if (finished) break;
        buffer += decoder.decode(value, { stream: true });
        const events = buffer.split('\n\n');
        buffer = events.pop() || '';
        for (const evt of events) {
          const line = evt.split('\n').find((l) => l.startsWith('data:'));
          if (!line) continue;
          const payload = line.slice(5).trim();
          if (!payload) continue;
          const data = JSON.parse(payload);
          if (data.delta !== undefined) {
            rawAnswer.value += data.delta;
          } else if (data.done) {
            done = true;
            lastRefs.value = data.refs || [];
            assistantMsgId = data.messageId || '';
            if (!currentSessionId.value && data.sessionId) {
              currentSessionId.value = data.sessionId;
              loadSessions();
            }
          } else if (data.error) {
            throw new Error(data.error);
          }
        }
      }
    } catch (e: unknown) {
      const err = e as Error;
      if (err.name === 'AbortError') {
        // 用户主动停止：保留已生成部分
        message.info('已停止生成');
      } else {
        const msg = err.message || 'AI 服务异常';
        message.error(msg);
        // 内联展示错误到气泡，避免空白气泡 + 仅靠 toast 一闪而过
        const ph = messages.value[messages.value.length - 1];
        if (ph && ph.streaming) {
          ph.error = msg;
        }
      }
    } finally {
      // 3、把流式占位转成正式消息
      const placeholder = messages.value[messages.value.length - 1];
      if (placeholder && placeholder.streaming) {
        placeholder.content = stripThink(rawAnswer.value);
        placeholder.refs = lastRefs.value;
        // 用服务端消息 id 标识，供点赞/点踩/重新生成定位
        if (assistantMsgId) placeholder.id = assistantMsgId;
        delete placeholder.streaming;
      }
      streaming.value = false;
      rawAnswer.value = '';
      abortController = null;
    }
  }

  /**
   * 重新生成：以前置用户问题重发，复用同一会话，删除旧答案后重新生成。
   * 仅当存在前置用户消息且当前未在流式生成时可用。
   * 若消息尚未落库（如失败气泡，id 为本地 a- 占位），则作为新问题重发。
   */
  async function regenerate(assistantMsgId: string) {
    if (streaming.value) return;
    const idx = messages.value.findIndex((m) => m.id === assistantMsgId);
    if (idx <= 0) return;
    const prev = messages.value[idx - 1];
    if (prev.role !== 'user') return;
    const question = prev.content;
    // 断流本地视图：删除该助手消息及其后的所有消息
    messages.value = messages.value.slice(0, idx);
    // 本地占位 id（a-/u-）说明服务端无对应消息，直接当新问题重发；否则走服务端重新生成
    const hasServerId = /^\d+$/.test(assistantMsgId);
    if (hasServerId) {
      await send(question, { reuseUser: true, regenerateAssistantId: assistantMsgId });
    } else {
      await send(question);
    }
  }

  /** 消息反馈（点赞/点踩/取消）：乐观更新本地状态并上报，失败回滚 */
  async function sendFeedback(messageId: string, feedback: number) {
    const target = messages.value.find((m) => m.id === messageId);
    const prev = target?.feedback ?? 0;
    if (target) target.feedback = feedback;
    try {
      const res = await sendFeedbackApi({ messageId, feedback });
      if (res.code !== 200) {
        if (target) target.feedback = prev;
        message.error(res.msg || '反馈提交失败');
      }
    } catch {
      if (target) target.feedback = prev;
      message.error('反馈提交失败');
    }
  }

  /** 中断当前生成 */
  function stop() {
    abortController?.abort();
  }

  function parseRefs(refsJson?: string): AiRefItem[] {
    if (!refsJson) return [];
    try {
      return JSON.parse(refsJson);
    } catch {
      return [];
    }
  }

  return {
    sessions,
    messages,
    currentSessionId,
    streaming,
    thinking,
    streamingContent,
    rawAnswer,
    loadingSessions,
    selectedModel,
    selectedKbIds,
    selectedWebSearch,
    selectedPromptId,
    loadSessions,
    openSession,
    newSession,
    removeSession,
    send,
    regenerate,
    sendFeedback,
    stop,
  };
}
