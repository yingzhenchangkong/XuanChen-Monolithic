<template>
  <!-- 悬浮球：可拖拽（位移 < 6px 视为点击） -->
  <div v-if="!visible" class="xc-ai-fab" :style="{ left: `${fabPos.x}px`, top: `${fabPos.y}px` }"
    @pointerdown="onFabDown">
    <RobotOutlined />
    <span class="xc-ai-fab-tip">AI 助手</span>
  </div>

  <!-- 对话抽屉 -->
  <a-drawer v-model:open="visible" placement="right" :width="480" class="xc-ai-drawer"
    :body-style="{ padding: 0, display: 'flex', flexDirection: 'column', height: '100%' }"
    @after-open-change="onDrawerOpen">
    <template #title>
      <div class="xc-ai-head">
        <span class="xc-ai-head-title">
          <RobotOutlined /> AI 助手
          <span v-if="health" class="xc-ai-health" :class="health.allUp ? 'up' : 'down'"
            :title="health.allUp ? 'AI 服务正常' : 'AI 服务部分不可用：' + healthSummary"></span>
          <a-tag v-if="quotaMine" class="xc-ai-quota-tag"
            :color="quotaMine.remaining === -1 ? '#8c8c8c' : quotaMine.remaining <= 3 ? 'red' : 'blue'"
            :title="`额度来源：${quotaScopeLabel(quotaMine.scope)}；今日已用 ${quotaMine.used} 次`">
            {{ quotaMine.remaining === -1 ? '今日不限量' : `今日剩余 ${quotaMine.remaining} 次` }}
          </a-tag>
        </span>
        <a-space :size="4">
          <a-button type="link" size="small" @click="newSession">
            <PlusOutlined /> 新会话
          </a-button>
          <a-dropdown :trigger="['click']">
            <a-button type="link" size="small">
              <HistoryOutlined /> 历史
            </a-button>
            <template #overlay>
              <a-menu style="max-height: 320px; overflow: auto; min-width: 220px">
                <a-empty v-if="!sessions.length" description="暂无历史会话" :image-style="{ height: '48px' }" />
                <a-menu-item v-for="s in sessions" :key="s.id" @click="openSession(s.id)">
                  <div class="xc-ai-session-item">
                    <span class="xc-ai-session-title">{{ s.title || '未命名会话' }}</span>
                    <DeleteOutlined class="xc-ai-session-del" @click.stop="delSession(s.id)" />
                  </div>
                </a-menu-item>
              </a-menu>
            </template>
          </a-dropdown>
        </a-space>
      </div>
    </template>

    <!-- 消息列表 -->
    <div ref="listRef" class="xc-ai-list">
      <div v-if="!viewMessages.length" class="xc-ai-empty">
        <RobotOutlined class="xc-ai-empty-icon" />
        <p>你好，我是萱晨 AI 助手</p>
        <p class="xc-ai-empty-sub">基于知识库回答问题，支持 Markdown；发送第一条消息开始对话</p>
      </div>

      <div v-for="msg in viewMessages" :key="msg.id" class="xc-ai-msg" :class="msg.role">
        <div class="xc-ai-bubble" :class="msg.role">
          <!-- 用户消息原样展示；助手消息 Markdown 渲染 -->
          <template v-if="msg.role === 'user'">{{ msg.content }}</template>
          <template v-else>
            <div v-if="msg.streaming && thinking" class="xc-ai-thinking">
              <LoadingOutlined /> 思考中…
            </div>
            <div v-if="msg.content" class="xc-ai-md" v-html="renderMd(msg.content)"></div>
            <div v-else-if="msg.streaming && !thinking" class="xc-ai-cursor">▍</div>
            <div v-if="msg.streaming && msg.content" class="xc-ai-cursor">▍</div>
            <!-- 引用来源 -->
            <div v-if="msg.refs.length && !msg.streaming" class="xc-ai-refs">
              <div class="xc-ai-refs-title">
                <BookOutlined /> 参考来源
              </div>
              <a-tag v-for="(ref, i) in msg.refs" :key="i" class="xc-ai-ref-tag" :title="ref.content">
                <a v-if="ref.source === 'web' && ref.url" :href="ref.url" target="_blank" rel="noopener noreferrer"
                  class="xc-ai-ref-link" @click.stop>
                  [{{ i + 1 }}] 网络·{{ ref.fileName || ref.engine || '网页' }}
                </a>
                <span v-else>[{{ i + 1 }}] {{ ref.fileName || '未知文档' }}</span>
              </a-tag>
            </div>
            <div v-if="msg.error && !msg.streaming" class="xc-ai-error">
              <WarningOutlined /> {{ msg.error }}
            </div>
            <!-- 助手消息操作：复制 / 重新生成 / 点赞 / 点踩 -->
            <div v-if="msg.role === 'assistant' && !msg.streaming" class="xc-ai-actions">
              <span class="xc-ai-act" title="复制" @click="copyText(msg.content)"><CopyOutlined /></span>
              <span class="xc-ai-act" title="重新生成" @click="regenerate(msg.id)"><ReloadOutlined /></span>
              <span class="xc-ai-act" :class="{ active: msg.feedback === 1 }" title="赞"
                @click="toggleFeedback(msg, 1)"><LikeOutlined /></span>
              <span class="xc-ai-act" :class="{ active: msg.feedback === -1 }" title="踩"
                @click="toggleFeedback(msg, -1)"><DislikeOutlined /></span>
            </div>
          </template>
        </div>
      </div>
    </div>

    <!-- 输入区 -->
    <div class="xc-ai-input">
      <!-- 模型 / 知识库选择条 -->
      <div class="xc-ai-selectors">
        <a-select v-model:value="selectedModel" class="xc-ai-model-select" size="small"
          placeholder="默认模型" :options="modelOptions" :disabled="streaming"
          :allow-clear="!!selectedModel" title="选择对话模型" />
        <a-select v-model:value="selectedPromptId" class="xc-ai-prompt-select" size="small"
          placeholder="默认角色" :options="promptOptions" :disabled="streaming"
          :allow-clear="!!selectedPromptId" title="选择提示词模板（角色设定）；留空用默认模板" />
        <a-select v-model:value="selectedKbIds" class="xc-ai-kb-select" size="small" mode="multiple"
          placeholder="知识库：全库检索" :options="kbOptions" :disabled="streaming"
          :max-tag-count="1" title="选择检索的知识库范围，不选 = 全库" />
        <a-tooltip :title="webSearchTip">
          <span class="xc-ai-web-toggle" :class="{ 'xc-ai-web-on': selectedWebSearch }">
            <GlobalOutlined />
            <a-switch v-model:checked="selectedWebSearch" size="small" :disabled="streaming || !webSearchAvailable" />
            <span>联网</span>
          </span>
        </a-tooltip>
      </div>
      <div class="xc-ai-input-row">
        <a-textarea v-model:value="input" placeholder="输入问题，Enter 发送，Shift+Enter 换行"
          :auto-size="{ minRows: 1, maxRows: 4 }" :disabled="streaming" @keydown.enter.exact.prevent="onSend" />
        <a-button v-if="!streaming" type="primary" :disabled="!input.trim()" @click="onSend">
          <SendOutlined />
        </a-button>
        <a-button v-else danger @click="stop">
          <PauseCircleOutlined /> 停止
        </a-button>
      </div>
    </div>
  </a-drawer>
</template>

<script lang="ts" setup>
import { ref, shallowRef, computed, nextTick, watch } from 'vue';
import { message } from 'ant-design-vue';
import MarkdownIt from 'markdown-it';
import { getMarkdownRenderer } from '@/utils/markdown';
import { useAiChat } from '@/views/ai/assistant/useAiChat';
import {
  healthApi,
  listModelsApi,
  listKbOptionsApi,
  type AiHealthStatus,
  type AiModelInfo,
  type AiKbOptionItem,
} from '@/views/ai/assistant/assistant.api';
import { listPromptOptionsApi } from '@/views/ai/prompt/prompt.api';
import { getAiQuotaMineApi, type AiQuotaMine } from '@/views/ai/aiquota/aiquota.api';

/** 渲染结果缓存：流式每帧都会重渲染历史消息，按原文缓存避免重复解析 */
const mdHtmlCache = new Map<string, string>();
/** 同步降级渲染器：共享渲染器就绪前先用它，避免流式首帧露出 Markdown 源码 */
const fallbackMd = new MarkdownIt({ html: false, linkify: true, breaks: true });
/** 与文件预览共用的渲染器（highlight.js 代码高亮 + 外链 target/rel 安全属性） */
const sharedRender = shallowRef<((src: string) => string) | null>(null);
getMarkdownRenderer()
  .then((r) => {
    sharedRender.value = r;
    mdHtmlCache.clear(); // 渲染器切换后旧缓存（无高亮）失效
  })
  .catch(() => { /* 加载失败时保持同步降级，不影响对话 */ });

/** Markdown 安全渲染（html:false 防 XSS；共享渲染器就绪后自动切换） */
function renderMd(content: string): string {
  if (!content) return '';
  const hit = mdHtmlCache.get(content);
  if (hit !== undefined) return hit;
  const html = sharedRender.value ? sharedRender.value(content) : fallbackMd.render(content);
  if (mdHtmlCache.size > 200) mdHtmlCache.clear();
  mdHtmlCache.set(content, html);
  return html;
}

const {
  sessions,
  messages,
  streaming,
  thinking,
  streamingContent,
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
} = useAiChat();

/** 模型 / 知识库 / 角色下拉选项 */
const modelOptions = ref<{ label: string; value: string }[]>([]);
const kbOptions = ref<{ label: string; value: string }[]>([]);
const promptOptions = ref<{ label: string; value: string }[]>([]);

/** 当前用户配额（今日剩余） */
const quotaMine = ref<AiQuotaMine | null>(null);
const quotaScopeLabel = (scope?: string) => {
  const map: Record<string, string> = {
    USER: '用户专属规则', ROLE: '角色规则', DEPT: '部门规则',
    GLOBAL: '全局规则', ADMIN: '管理员豁免', YML: 'yml 默认',
  };
  return map[scope || ''] || scope || '未知';
};
function loadQuotaMine() {
  getAiQuotaMineApi().then((res) => {
    if (res.code === 200) quotaMine.value = res.data || null;
  }).catch(() => {
    // 配额读取失败不阻塞对话
  });
}

/** 拉取可选模型与启用中的知识库（打开抽屉时） */
async function loadSelectors() {
  listModelsApi().then((res) => {
    const list: AiModelInfo[] = res.code === 200 ? res.data || [] : [];
    modelOptions.value = list.map((m) => ({ label: m.name || m.model, value: m.id }));
  }).catch(() => {
    /* 拉取失败不阻塞对话，模型留空走后端默认 */
  });
  listKbOptionsApi().then((res) => {
    const list: AiKbOptionItem[] = res.code === 200 ? res.data?.records || [] : [];
    kbOptions.value = list.map((k) => ({ label: k.kbName, value: k.id }));
  }).catch(() => {
    /* 拉取失败不阻塞对话 */
  });
  listPromptOptionsApi().then((res) => {
    const list = res.code === 200 ? res.data || [] : [];
    promptOptions.value = list.map((t) => ({
      label: t.templateName + (t.isDefault === 1 ? '（默认）' : ''),
      value: t.id,
    }));
    // 若本地记忆的模板已被停用/删除，清空选择回退默认，避免发送无效 id
    if (selectedPromptId.value && !promptOptions.value.some((o) => o.value === selectedPromptId.value)) {
      selectedPromptId.value = '';
    }
  }).catch(() => {
    /* 拉取失败不阻塞对话 */
  });
}

const visible = ref(false);
const input = ref('');
const listRef = ref<HTMLDivElement>();

/** AI 健康状态（打开抽屉时探测） */
const health = ref<AiHealthStatus>();
const healthSummary = computed(() => {
  if (!health.value) return '';
  const parts: string[] = [];
  if (health.value.ollamaChat !== 'up') parts.push('对话模型');
  if (health.value.ollamaEmbed !== 'up') parts.push('向量模型');
  if (health.value.vector !== 'up') parts.push('向量库');
  return parts.join('、') + '不可达';
});

/** 联网搜索是否可用（后端总开关开启且未被熔断） */
const webSearchAvailable = computed(() => !!health.value?.webSearch?.enabled && !!health.value.webSearch.available);
/** 联网开关提示文案 */
const webSearchTip = computed(() => {
  const ws = health.value?.webSearch;
  if (!ws?.enabled) return '联网搜索未启用（需管理员开启后端开关）';
  if (!ws.available) return '联网搜索暂不可用（引擎熔断冷却中）';
  return '联网搜索已就绪；开启后每次提问会联网检索并轮换引擎';
});

/** 悬浮球位置（右下角默认） */
const fabPos = ref({ x: window.innerWidth - 88, y: window.innerHeight - 120 });
let dragging = false;
let moved = false;
let startX = 0;
let startY = 0;

function onFabDown(e: PointerEvent) {
  dragging = true;
  moved = false;
  startX = e.clientX - fabPos.value.x;
  startY = e.clientY - fabPos.value.y;
  window.addEventListener('pointermove', onFabMove);
  window.addEventListener('pointerup', onFabUp, { once: true });
}

function onFabMove(e: PointerEvent) {
  if (!dragging) return;
  const x = e.clientX - startX;
  const y = e.clientY - startY;
  if (Math.abs(x - fabPos.value.x) > 6 || Math.abs(y - fabPos.value.y) > 6) moved = true;
  fabPos.value = {
    x: Math.min(Math.max(8, x), window.innerWidth - 72),
    y: Math.min(Math.max(8, y), window.innerHeight - 72),
  };
}

function onFabUp() {
  dragging = false;
  window.removeEventListener('pointermove', onFabMove);
  if (!moved) openDrawer();
}

function openDrawer() {
  visible.value = true;
}

/** 首次打开时加载会话列表、健康状态与模型/知识库选项 */
function onDrawerOpen(open: boolean) {
  if (open) {
    loadSessions();
    loadSelectors();
    loadQuotaMine();
    healthApi().then((res) => {
      if (res.code === 200) health.value = res.data || undefined;
    }).catch(() => {
      health.value = { ollamaChat: 'down', ollamaEmbed: 'down', vector: 'down', allUp: false, time: '' };
    });
    scrollBottom();
  }
}

/** 视图消息：历史消息 + 流式中的临时消息（占位最后一条） */
const viewMessages = computed(() => {
  if (!streaming.value) return messages.value;
  const list = messages.value.slice(0, -1);
  const placeholder = messages.value[messages.value.length - 1];
  return [
    ...list,
    { ...placeholder, content: streamingContent.value, refs: [] },
  ];
});

function onSend() {
  const q = input.value.trim();
  if (!q || streaming.value) return;
  input.value = '';
  send(q);
  // 扣额后刷新「今日剩余」（异步，不动流式交互）
  loadQuotaMine();
  scrollBottom();
}

function delSession(id: string) {
  removeSession(id);
}

/** 复制助手消息的 Markdown 原文 */
function copyText(text: string) {
  if (!text) return;
  navigator.clipboard?.writeText(text).then(
    () => message.success('已复制到剪贴板'),
    () => message.error('复制失败，请手动选择'),
  );
}

/** 点赞/点踩：再次点击同值则取消 */
function toggleFeedback(msg: { id: string; feedback?: number }, value: number) {
  const next = msg.feedback === value ? 0 : value;
  sendFeedback(msg.id, next);
}

// 流式增量 / 消息变化时跟随滚动到底部
watch(
  () => streamingContent.value.length + messages.value.length,
  () => scrollBottom(),
);

async function scrollBottom() {
  await nextTick();
  const el = listRef.value;
  if (el) el.scrollTop = el.scrollHeight;
}
</script>

<style scoped>
.xc-ai-fab {
  position: fixed;
  z-index: 999;
  width: 52px;
  height: 52px;
  border-radius: 50%;
  background: var(--xc-primary, #4f7cff);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  cursor: pointer;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.3);
  transition: transform 0.2s;
  user-select: none;
  touch-action: none;
}

.xc-ai-fab:hover {
  transform: scale(1.08);
}

.xc-ai-fab-tip {
  position: absolute;
  bottom: -18px;
  font-size: 12px;
  color: var(--xc-text-sub, #6b7280);
  white-space: nowrap;
}

.xc-ai-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.xc-ai-head-title {
  font-size: 15px;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 6px;
}

/* AI 健康状态指示点 */
.xc-ai-health {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  display: inline-block;
}

.xc-ai-health.up {
  background: #52c41a;
  box-shadow: 0 0 4px rgba(82, 196, 26, 0.6);
}

.xc-ai-health.down {
  background: #ff4d4f;
  box-shadow: 0 0 4px rgba(255, 77, 79, 0.6);
}

.xc-ai-quota-tag {
  margin-left: 2px;
  font-size: 11px;
  font-weight: 400;
}

.xc-ai-session-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.xc-ai-session-title {
  max-width: 200px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.xc-ai-session-del {
  color: var(--xc-text-muted, #999);
}

.xc-ai-session-del:hover {
  color: #ff4d4f;
}

.xc-ai-list {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  background: var(--ant-color-bg-layout, #f5f7fa);
  /* 裸文本（助手消息正文/Markdown）默认继承 body 黑字，暗色主题下不可读，显式取主题色 */
  color: var(--xc-text-main, rgba(0, 0, 0, 0.88));
}

.xc-ai-empty {
  text-align: center;
  color: var(--xc-text-sub, #8c8c8c);
  padding-top: 80px;
}

.xc-ai-empty-icon {
  font-size: 42px;
  color: var(--xc-primary, #4f7cff);
  margin-bottom: 12px;
}

.xc-ai-empty-sub {
  font-size: 12px;
}

.xc-ai-msg {
  display: flex;
  margin-bottom: 14px;
}

.xc-ai-msg.user {
  justify-content: flex-end;
}

.xc-ai-bubble {
  max-width: 86%;
  padding: 10px 14px;
  border-radius: 10px;
  font-size: 14px;
  line-height: 1.65;
  word-break: break-word;
}

.xc-ai-bubble.user {
  background: var(--xc-primary, #4f7cff);
  color: #fff;
}

.xc-ai-bubble.assistant {
  background: var(--xc-bg-container, #fff);
  border: 1px solid var(--xc-border, #e8eaee);
}

.xc-ai-thinking {
  color: var(--xc-primary, #4f7cff);
  font-size: 13px;
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 6px;
}

.xc-ai-cursor {
  display: inline;
  color: var(--xc-primary, #4f7cff);
  animation: xc-ai-blink 1s step-start infinite;
}

@keyframes xc-ai-blink {
  50% {
    opacity: 0;
  }
}

.xc-ai-refs {
  margin-top: 10px;
  padding-top: 8px;
  border-top: 1px dashed var(--xc-border, #e8eaee);
}

.xc-ai-refs-title {
  font-size: 12px;
  color: var(--xc-text-sub, #8c8c8c);
  margin-bottom: 6px;
}

.xc-ai-ref-tag {
  cursor: default;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
}

.xc-ai-ref-link {
  color: inherit;
  text-decoration: none;
}

.xc-ai-ref-link:hover {
  text-decoration: underline;
}

.xc-ai-error {
  margin-top: 10px;
  padding: 8px 10px;
  border-radius: 6px;
  background: #fff2f0;
  border: 1px solid #ffccc7;
  color: #cf1322;
  font-size: 13px;
  display: flex;
  align-items: center;
  gap: 6px;
}

/* 暗色主题下错误提示块：antd 语义色不随主题桥接，这里按 data-xc-theme 单独适配 */
html[data-xc-theme='inkDark'] .xc-ai-error,
html[data-xc-theme='tech'] .xc-ai-error,
html[data-xc-theme='warmDark'] .xc-ai-error,
html[data-xc-theme='route-dark'] .xc-ai-error {
  background: rgba(255, 77, 79, 0.12);
  border-color: rgba(255, 77, 79, 0.35);
  color: #ff7875;
}

.xc-ai-actions {
  margin-top: 8px;
  display: flex;
  gap: 4px;
  opacity: 0;
  transition: opacity 0.15s;
}

.xc-ai-msg.assistant:hover .xc-ai-actions {
  opacity: 1;
}

.xc-ai-act {
  cursor: pointer;
  color: var(--xc-text-sub, #8c8c8c);
  font-size: 14px;
  padding: 2px 6px;
  border-radius: 4px;
  transition: color 0.15s, background 0.15s;
}

.xc-ai-act:hover {
  color: var(--xc-primary, #4f7cff);
  background: var(--xc-primary-bg, #f0f3ff);
}

.xc-ai-act.active {
  color: var(--xc-primary, #4f7cff);
}

.xc-ai-input {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 12px;
  border-top: 1px solid var(--xc-border, #e8eaee);
  background: var(--xc-bg-container, #fff);
}

/* 模型 / 知识库选择条 */
.xc-ai-selectors {
  display: flex;
  gap: 8px;
  align-items: center;
}

.xc-ai-model-select {
  width: 120px;
  flex-shrink: 0;
}

.xc-ai-prompt-select {
  width: 110px;
  flex-shrink: 0;
}

.xc-ai-kb-select {
  flex: 1;
  min-width: 0;
}

.xc-ai-web-toggle {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
  font-size: 12px;
  color: var(--xc-text-secondary, #8c8c8c);
  cursor: pointer;
  white-space: nowrap;
}

.xc-ai-web-toggle.xc-ai-web-on {
  color: var(--xc-primary, #1677ff);
}

.xc-ai-input-row {
  display: flex;
  align-items: flex-end;
  gap: 8px;
}

/* Markdown 内容基础样式（scoped 下用 :deep 穿透 v-html） */
.xc-ai-md :deep(p) {
  margin: 0 0 8px;
}

.xc-ai-md :deep(p:last-child) {
  margin-bottom: 0;
}

.xc-ai-md :deep(pre) {
  background: var(--ant-color-fill-quaternary, #f0f2f5);
  padding: 10px;
  border-radius: 6px;
  overflow-x: auto;
  font-size: 13px;
}

.xc-ai-md :deep(code) {
  background: var(--ant-color-fill-quaternary, #f0f2f5);
  padding: 1px 5px;
  border-radius: 4px;
  font-size: 13px;
}

.xc-ai-md :deep(pre code) {
  background: none;
  padding: 0;
}

/* highlight.js 语法配色固定为亮色，代码块统一用浅色底，避免暗色主题下代码文字不可读 */
.xc-ai-md :deep(pre.hljs) {
  background: #f6f8fa;
  color: #24292e;
}

.xc-ai-md :deep(pre.hljs code) {
  background: none;
  color: inherit;
}

.xc-ai-md :deep(table) {
  border-collapse: collapse;
  margin: 8px 0;
}

.xc-ai-md :deep(th),
.xc-ai-md :deep(td) {
  border: 1px solid var(--xc-border, #e0e2e8);
  padding: 4px 10px;
  font-size: 13px;
}

.xc-ai-md :deep(ul),
.xc-ai-md :deep(ol) {
  padding-left: 20px;
  margin: 6px 0;
}

.xc-ai-md :deep(h1),
.xc-ai-md :deep(h2),
.xc-ai-md :deep(h3),
.xc-ai-md :deep(h4) {
  margin: 10px 0 6px;
  line-height: 1.4;
}

.xc-ai-md :deep(h1) { font-size: 18px; }
.xc-ai-md :deep(h2) { font-size: 16px; }
.xc-ai-md :deep(h3) { font-size: 15px; }
.xc-ai-md :deep(h4) { font-size: 14px; }

.xc-ai-md :deep(blockquote) {
  margin: 6px 0;
  padding-left: 10px;
  border-left: 3px solid var(--ant-color-primary, #1677ff);
  color: var(--ant-color-text-secondary, #666);
}

.xc-ai-md :deep(a) {
  color: var(--ant-color-primary, #1677ff);
}

.xc-ai-md :deep(hr) {
  border: none;
  border-top: 1px solid var(--xc-border, #e0e2e8);
  margin: 10px 0;
}
</style>
