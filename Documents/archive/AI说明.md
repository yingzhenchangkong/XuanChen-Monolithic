# AI 说明

> 适用项目：xuanchen-monolithic（萱晨单体项目）
> 相关模块：`BackEnd/xuanchen-springboot{3,4}/xuanchen-ai`（LangChain4j + 本地 Ollama + pgvector，双端同构）
> 本文覆盖 AI 模块全貌：对话链路、知识库 RAG、联网搜索、提示词模板、协作权限、配额审计与用量看板。其中「知识库解析格式与检索配置」章节沿用原《知识库说明》全部内容。
> 基础配置以 `xuanchen-ai/src/main/resources/application-ai.yml` 为准（profile 由 boot 的 `spring.profiles.include: ai` 激活）；模型清单、检索参数与联网引擎可在「AI管理 → AI配置」页面覆盖，覆盖值存 `ai_config`，未配置的键仍读 yml。

---

## 一、功能总览

| 能力 | 入口 / 接口 | 说明 |
|---|---|---|
| 智能对话（SSE 流式） | `POST /ai/chat` | 多模型可选、多轮上下文、Query 改写、RAG 检索问答、上下文预算治理、消息复制/重新生成/反馈 |
| 联网搜索 | 助手「联网」开关 → `webSearch` | 自建 SearXNG 轮询多引擎，网络引用与知识库引用合并编号 |
| 知识库管理 | `/ai/kb/**` | 多知识库、文档上传/手动录入/文件中心导入、原文件预览、解析、检索测试 |
| 知识库协作权限 | `/ai/kb/collab/**` | 可见性（公开/私有）+ 协作者（可编辑/只读），三档读/写/管理权限贯穿列表、检索、文档与问答 |
| 提示词模板 | `/aiknowledge/prompt` 页，`/monitor/ai/prompt/**` 管理 | 助手「角色」下拉；模板只覆盖系统提示词首段角色设定 |
| 会话管理 | `/aisession` 页，`/monitor/ai/session/**` | 全用户会话列表（按用户/标题筛选、带消息数）、消息回看、强制删除 |
| 配额管理 | `/monitor/ai/quota/**` | 差异化规则（用户/角色/部门/全局，同维度取最严格，admin 豁免）+ 用量监控 |
| AI 配置 | `/aiconfig` 页，`/monitor/ai/config` | 模型清单 / 检索参数 / 联网引擎页面化，保存即生效（见第九节） |
| AI 日志（含联网审计） | `/ai/audit/**`、`/ai/websearch-audit/**` | 全部 AI 操作落 `log_ai`，联网检索逐次落 `log_ai_web_search`（主表）+ `log_ai_web_search_attempt`（每引擎明细）；两类在「日志管理 ▸ AI日志」（`/log/ai`，component `ai/aiaudit/AiAuditList`）页以 Tab 切换查看，联网审计 Tab 含概况统计与明细弹窗 |
| 用量看板 | `/monitor/aiusage` 页 | 对话用量/反馈质量/Token 与耗时统计卡 + 趋势与 TOP（消费 quota/audit/feedback/metric 四个 stats 接口） |
| 健康检查 | `/aihealth` 页 + `GET /ai/health` | Ollama（对话/向量）、pgvector、联网搜索状态卡片，30 秒自动刷新 |

---

## 二、对话链路

```
提问 → 配额检查 → 会话/历史 → Query 改写 → 检索（知识库 RAG ∪ 联网搜索）→ 上下文预算裁剪
     → 系统提示词（模板）+ 引用 [n] → Ollama 流式生成 → SSE 返回 → 落库（ai_message + log_ai）
```

- **模型选择**：`xuanchen.ai.chat.models` 清单（默认 gemma4 / minicpm 快速档），前端下拉传 `model` id；`GET /ai/model/list` 提供选项。
- **上下文治理**：`context.*` 预算（引用总字符 2400、单条 600；历史 4000/1200），超大块二次切分；`num-ctx=8192` 显式窗口。本地 CPU 推理对超长上下文敏感，预算防止首 token 拖到分钟级。
- **轻量检索门禁**：`AiLexicalGate` 纯字符串运算——对问题提字符 bigram，与 top1 命中块算覆盖率；低于 `lexical-gate.min-coverage`（默认 0.10）判为域外、清空召回，问答链路现有提示词回「根据现有知识库无法回答，不要编造」；域内则按 `最终分=余弦分×(1-w)+覆盖率×w`（`sort-weight` 默认 0.20）轻量精排。实测 53 块语料：域内 top1 覆盖率 14%~50%、域外 0%，零外部依赖、微秒级；hybrid 模式因 RRF 分不同量纲自动跳过加权。配置项 `AI_GATE_ENABLED/AI_GATE_MIN_COVERAGE/AI_GATE_SORT_WEIGHT/AI_GATE_STOP_CHARS`（可在 AI配置页覆盖 `gate.*`）。
- **联网搜索**：自建 SearXNG（`AI_SEARXNG_URL`，默认 `127.0.0.1:18080`），`engines` 按序轮询（每次请求只打一个引擎），连续失败 2 次熔断 120 秒后自动跳下一个引擎；实测 bing/360search/mojeek/yandex/startpage 稳定，sogou 间歇可用，baidu 反爬排除。后端开关 `web-search.enabled` 默认 true，但用户在助手界面主动打开「联网」才真正联网。网络 refs 前置合并进引用列表，冲突时以知识库为准。
- **联网审计**（2026-11-28 新增）：`AiChatService` 调 `WebSearchProvider.searchWithAudit()`，Provider 逐引擎记录 `success/empty/fail/cooldown_skip/cache` 状态、HTTP 码、耗时、结果数、Top URL，由 `LogAiWebSearchServiceImpl` 落两张表——`log_ai_web_search`（一次检索一行：用户/原话/改写检索词/traceId/IP/成功/条数/引擎数/失败数/耗时）与 `log_ai_web_search_attempt`（每引擎一行）。审计写入 try-catch 包裹，失败仅 WARN 不影响问答；缓存命中记 `cache` 明细（未真打上游）、熔断跳过记 `cooldown_skip`（不计引擎数但留明细）。URL 默认脱敏（去 query/fragment），排障可设 `AI_WEB_SEARCH_AUDIT_MASK_URL_QUERY=false` 看完整 URL；总开关 `AI_WEB_SEARCH_AUDIT_ENABLED`。管理页「日志管理 ▸ AI日志」（`/log/ai`）的「联网审计」Tab 只读：概况卡（今日/区间次数、成功率、平均耗时、引擎失败 TOP、活跃用户、按天趋势）+ 列表（用户/引擎/成功/时间筛选）+ 明细弹窗（每引擎状态与 Top URL）；与「AI 日志」Tab 共用同一菜单入口（2026-11-29 合并）。普通 `search()` 调用路径零审计开销。
- **提示词模板**：`ai_prompt_template` 表 + `/monitor/ai/prompt/**` 管理 + `/ai/prompt/options` 助手选项。回退链：指定模板（启用）→ 默认模板（启用）→ `chat.system-prompt` 配置 → 历史硬编码。🔴 模板只覆盖「角色设定」首段，Markdown 输出规范（模板未写明时自动追加）、RAG 引用规则（`[n]` 编号、网络/知识库来源标注、防编造）在后端固定拼接，模板无法破坏引用一致性与 Markdown 渲染。
- **消息反馈**：`POST /ai/message/feedback`（1 赞 / -1 踩 / 0 取消），更新 `ai_message.feedback` 并落 `log_ai`（action=feedback）。

---

## 三、知识库解析链路（原《知识库说明》核心内容）

文档从进入知识库到可被检索，需依次通过四道关卡：

```
上传/导入 → ① 文件中心安全校验 → ② 落 MinIO + file_info → ③ Tika 抽正文 → ④ 分块向量化 → pgvector
                              (扩展名白名单 + 魔数)        (ApacheTikaDocumentParser)   (bge-m3 / 1024 维)
```

| 关卡 | 代码位置 | 失败表现 |
|---|---|---|
| ① 扩展名白名单 + 魔数校验 | `filemanage/util/FileMagicUtil.java` | 上传直接拒绝，提示「不支持的文件类型」或「文件内容与扩展名不符」 |
| ② 存储与元数据 | `filemanage/service/impl/FileInfoServiceImpl.java` | 超出 50MB 上限 / 配额不足 |
| ③ Tika 正文抽取 | `ai/kb/rag/AiIngestService.java#parse` | 状态置 `failed`，`error_msg` 记录原因 |
| ④ 向量化落库 | `AiIngestService.java` → `EmbeddingModel` | 状态 `failed`，可重试 |

文档状态机：`pending → parsing → ready / failed`（前端轮询，`parsing` 超 10 分钟视为线程异常中断，允许强制重新入队）。

### 3.1 支持解析的格式（可正常入库）

| 扩展名 | MIME 类型 | Tika 解析器 | 抽取内容说明 |
|---|---|---|---|
| `pdf` | application/pdf | PDFBox | 抽取文字层与表格文本；**扫描型 PDF 无文字层则抽不到内容** |
| `doc` | application/msword | POI HWPF（scratchpad） | 正文、表格单元格文本 |
| `docx` | application/vnd.openxmlformats-officedocument.wordprocessingml.document | POI XWPF | 正文、表格、页眉页脚文本 |
| `xls` | application/vnd.ms-excel | POI HSSF | 单元格文本按行列拼接 |
| `xlsx` | application/vnd.openxmlformats-officedocument.spreadsheetml.sheet | POI XSSF | 同上，含多 Sheet |
| `ppt` | application/vnd.ms-powerpoint | POI HSLF | 幻灯片占位符与备注文本 |
| `pptx` | application/vnd.openxmlformats-officedocument.presentationml.presentation | POI XSLF | 同上 |
| `txt` | text/plain | 文本解析器（编码探测） | 原文直接抽取 |
| `md` | text/markdown | 文本解析器 | **按原始 Markdown 文本入库，不做语法渲染或剥离** |
| `csv` | text/csv | 文本解析器 | 逗号分隔原样入库 |
| `json` | application/json | Jackson 文本解析 | 结构化文本入库 |
| `html` `htm` | text/html | JSoup / Tika HTML | 抽取正文文本，剥离标签与脚本 |
| `xml` | application/xml | Tika XML | 抽取元素文本 |
| `eml` | message/rfc822 | Tika 邮件解析 | 主题、正文、纯文本附件 |
| `msg` | application/vnd.ms-outlook | POI HSMF（scratchpad） | Outlook 邮件主题与正文 |
| `epub` | application/epub+zip | Tika EPUB | 电子书正文 |
| `odt` | application/vnd.oasis.opendocument.text | Tika ODF | 开放文档正文 |
| `rtf` | application/rtf | Tika RTF | 富文本正文 |

> 上述 8 类为 2026-11-22 新增放行：双端 `FileMagicUtil`（`GENERAL_ALLOW` + `TEXT_EXT` + 魔数分支）、`AiDocumentController.KB_PARSEABLE_EXTS`、前端 `FilePicker.vue` / `DocList.vue` 五处口径一致。Tika 由 `langchain4j-document-parser-apache-tika` 传递引入 `tika-parsers-standard-package`，无需额外依赖。

**手动录入**：`POST /ai/kb/doc/text` 将正文包装为 `<标题>.txt` 复用文件中心字节存储，走同一套校验与解析链路；单次录入上限 **200,000 字符**（`AiDocumentController.TEXT_MAX_CHARS`），超限需拆分分次录入。

### 3.2 可上传但无法解析的格式

以下扩展名在文件中心白名单 `GENERAL_ALLOW` 内，**能成功上传、但 Tika 抽不出正文**，最终落 `failed`：

| 类别 | 扩展名 | 失败原因 |
|---|---|---|
| 矢量图 | `svg` | 二进制/XML 容器语义，不作为知识来源 |
| 压缩包 | `zip` `rar` `7z` | 容器格式，不作为可用能力 |
| CAD | `dwg` | Tika 无 CAD 解析器 |
| CAD | `dxf` | Tika 无 DXF 解析器（ASCII 但无对应 parser） |

> 图片（`jpg/jpeg/png/gif/webp/bmp`）已于第十节 10.3 纳入 OCR 能力（2026-11-22 起为 RapidOcr PP-OCRv4 进程内引擎），不再属于「无法解析」范畴；典型报错 `未解析出任何文本内容（可能是纯图片扫描件）` 仅在 OCR 关闭或整页无文字时出现。

前端「从文件中心导入」由 `FilePicker.vue` 的 `KB_PARSEABLE_EXTS` **白名单**预先禁选（仅列可解析格式），`dwg/dxf` 已在拦截范围内；后端 `AiDocumentController.importFromCenter` 还有同口径的第二道白名单校验，全部文件被跳过时提示「没有可导入的文件」。

### 3.3 完全不允许上传的格式

不在 `GENERAL_ALLOW` 白名单内，上传阶段即被拒绝（知识库与文件中心共用同一份白名单，知识库不单独放行）：

```
avi
exe  dll  msi  apk  iso  bin  sh  bat  py  java  php  js
```

（`html/htm/xml/eml/msg/epub/odt/rtf` 已于 2026-11-22 放行，见 3.1；`wav/mp3/mp4/mov/webm/ogg/flac/m4a` 已于 2026-11-23 纳入音视频 ASR，见 10.4，文件中心本就允许上传并内联播放。）

---

## 四、知识库协作权限（2026-11-21 新增）

- **可见性**：`ai_kb.visibility`（1 公开 / 2 私有）。公开库全员可读；私有库仅属主 + 协作者可见，admin 放行。
- **协作者**：`ai_kb_collaborator(kb_id, username, permission)`，permission 1=可编辑 / 2=只读，唯一键防重。管理入口在知识库列表「共享」按钮（`/ai/kb/collab/{list,add,remove}`）。
- **三档权限**：
  - 读（列表 / 检索测试 / 文档预览 / 问答）：公开全员，或属主 / 任一协作者
  - 写（编辑 KB / 文档增删改 / 解析 / 启停）：属主或「可编辑」协作者
  - 管理（删 KB / 回收站 / 协作者管理）：仅属主或 admin
- 可见性过滤贯穿 `listKb` 与聊天检索范围（`resolveAccessibleKbIds`），助手知识库下拉自动收敛到当前用户可见范围；检索测试接口同样收口。
- 协作者无法通过编辑篡改属主字段（`create_by` 以库中原值为准）；存量库升级后 `visibility` 默认 1（公开），行为不变。

---

## 五、配额、审计与用量看板

- **配额**：`ai_quota` 按日记录（`quota_date` varchar），命中来源记 `rule_scope`；决策链 `admin 无条件豁免 → USER → ROLE → DEPT → GLOBAL → yml`，同维度多条命中取最严格（最小正数，0=不限视作无穷）。管理页在「AI管理 → 配额管理」下，含用量监控与配额规则两个 Tab。
- **审计**：全部 AI 操作（chat / doc_upload / doc_parse / doc_preview / feedback / quota_config / ai_config_save 等）落 `log_ai`，管理页支持按用户/动作/模块/时间筛选。
- **反馈质量**：`ai_message.feedback` 聚合（只统计 assistant 消息），按用户统计 JOIN `ai_session` 取 `user_name`；赞踩率 = 赞 /（赞+踩），未评价不计入。SQL 在 `chat/mapper/xml/AiMessageMapper.xml`。
- **Token 与耗时**：`ai_message` 新增 `input_tokens / output_tokens / first_token_ms / total_ms / model_id`，在 `AiChatService` 的流式回调中采集：`onCompleteResponse` 从 LangChain4j `ChatResponse.tokenUsage()` 取 Ollama 的 `prompt_eval_count/eval_count`，首 token 延迟取首个 `onPartialResponse` 时刻。计时从**模型流式调用发出**起算，不含检索与 Query 改写阶段；上游未返回时字段留 null，聚合按 0 计。统计接口 `GET /monitor/ai/metric/stats?days=`，含总量、均值、按天趋势、模型 TOP、用户 TOP。
- **用量看板**（AI管理 → 用量看板）：对话用量卡、反馈质量卡（含赞踩率色阶 ≥80% 绿 / ≥60% 橙）、Token 与耗时卡（总/输入/输出 token、回答数、平均首 token 与总耗时）、按日趋势与用户/模型 TOP 表、审计操作分布；时间范围 7/30/90 天。

---

## 六、检索配置（原《知识库说明》内容）

| 配置项 | 默认值 | 位置 | 说明 |
|---|---|---|---|
| Embedding 模型 | `bge-m3` | `application-ai.yml`（`AI_EMBED_MODEL` 可覆盖） | 中文/中英混合召回优；更换模型需全量重新向量化 |
| 向量维度 | `1024` | `application-ai.yml` `vector.dimension` | 与 bge-m3 绑定，改维度需重建 `ai_chunk` 列与索引 |
| 分块大小 / 重叠 | `500` / `50` | `rag.chunk-size` / `chunk-overlap`（可在 AI配置页覆盖） | `DocumentSplitters.recursive`，段落+句子边界，中文友好；可在知识库级覆写（`ai_kb` 表列） |
| 召回数量 | `5` | `rag.max-results`（可在 AI配置页覆盖） | 单次检索返回分块数 |
| 相似度阈值 | `0.6` | `rag.min-score`（可在 AI配置页覆盖） | 换模型需重新标定 |
| 门禁开关 / 域外阈值 / 精排权重 | `true` / `0.10` / `0.20` | `lexical-gate.*`（AI配置页 `gate.*` 覆盖） | bigram 覆盖率拒答域外问题 + 轻量加权精排 |
| 联网引擎 | bing,sogou,360search,mojeek,yandex,startpage | `web-search.engines`（可在 AI配置页覆盖） | 按序轮询，失败熔断后切下一个 |
| 向量库 | 独立 PostgreSQL + pgvector | 库 `xuanchen-kb`，表 `ai_chunk` | 首次启动自动建表，前提是已 `CREATE EXTENSION vector` |
| 元数据过滤 | `kb_id` / `doc_id` / `file_name` | `AiIngestService#parse` | 分块自动继承，用于检索过滤与引用溯源 |

说明：链路为**纯稠密向量检索**（cosine），bge-m3 原生的 sparse / ColBERT 混合召回能力当前未启用。

---

## 七、约束与注意

- **全本地推理**：对话与向量化数据不出内网，Ollama 地址由 `AI_OLLAMA_URL` 注入；本地 CPU 推理较慢，流式问答超时 120 秒（`chat.timeout-seconds`）。⚠️ 例外：助手「联网」开关打开时，**检索关键词会发往自建 SearXNG 并经其访问公网搜索引擎**（仅查询词与引擎交互，知识库内容不出内网）。联网访问的过程数据（谁/何时/原话/检索词/引擎/URL/耗时/成败）会落审计表 `log_ai_web_search*` 与应用日志 `D:\xclogs\app.log`（traceId 互通），可追溯但只含检索词与结果链接、不含网页正文（正文摘要另存 `ai_message.refs` 且经上下文预算截断）。
- **重复解析**：`POST /ai/kb/doc/parse` 会先按 `doc_id` 清掉旧向量再重新入库，可用于失败重试与调参后重建。
- **内容查重**：同一知识库内按 MD5 拦截重复上传/导入；`failed` 文档放行（视为未入柜，允许重传修复）；跨知识库不去重。
- **删除语义**：删除文档时逻辑删除记录并清理其全部向量，MinIO 原始文件保留在文件中心。
- **版本对齐**：Tika 3.x 依赖 commons-io 2.16+，根 pom 已全局钉版，避免 `xuanchen-online` 的 2.15.0 就近顶掉导致 `NoClassDefFoundError`。
- **双端同构**：sb3（Shiro）/ sb4（Spring Security）双端代码同构，管理类接口鉴权注解两端对齐（`@RequiresRoles("admin")` ↔ `@PreAuthorize("hasRole('admin')")`）；改 AI 接口必须双端同步。

---

## 八、运行时配置页面化（2026-11-22 新增）

- **入口**：「AI管理 → AI配置」（`ai/config/ConfigList`），接口 `GET/POST /monitor/ai/config`、`POST /monitor/ai/config/reset`。
- **存储**：`ai_config(config_key, config_value, update_by, update_time)`，只保存被页面改动过的键；未保存的键继续读 yml，因此直接改 yml 仍生效（页面会显示每项来源：页面配置 / 配置文件）。
- **可配范围**：模型清单（`models`，JSON 数组：标识 / 展示名 / Ollama 模型名 / 温度）、检索参数（`rag.maxResults / minScore / chunkSize / chunkOverlap`）、联网搜索（`webSearch.enabled / engines`）、检索门禁（`gate.enabled / minCoverage / sortWeight`）。
- **热生效**：服务启动时 `AiConfigServiceImpl.applyOnStartup()` 把库中覆盖应用到共享的 `AiProperties` 并重建 `AiChatModelRegistry`；保存/恢复默认时同样立即 apply。消费点（AiSearchService / AiIngestService / SearXngWebSearchProvider / AiKbController）本来就持有 `AiProperties` 引用，无需改动；注册表 reload 用 synchronized 串行化，避免请求取到半更新状态。
- **边界**：分块参数只影响之后新建/重新解析的文档，已入库分块不变；正在进行的流式对话用已取到的模型实例，不受 reload 影响；恢复默认会删除全部覆盖行并把 yml 快照写回运行时。
- **审计**：保存/恢复均落 `log_ai`（action=`ai_config_save` / `ai_config_reset`）。

---

## 九、会话管理、健康检查与格式扩展（2026-11-22 新增）

- **会话管理**（`/aisession` 页，`/monitor/ai/session/**`）：管理端可查看全部用户会话（分页、按登录名/标题模糊、附带消息条数）、回看任意会话的完整问答（含 token/耗时）、强制删除会话及消息；删除落 `log_ai`（action=`session_delete_admin`）。与用户侧 `/ai/session/**`（仅本人会话）分开，双端同构：`@PreAuthorize("hasRole('admin')")` ↔ `@RequiresRoles("admin")`。Service 新增 `deleteWithMessagesAsAdmin`（跳过归属校验）。
- **健康检查页**（`/aihealth` 页）：消费免登录的 `GET /ai/health`，卡片展示 Ollama 对话/向量模型与 pgvector 可达性（核心三项决定 `allUp`），以及联网搜索的启用与可用状态；支持手动刷新与 30 秒自动轮询。
- **格式扩展**：放行 `html/htm/xml/eml/msg/epub/odt/rtf` 八类 Tika 可解析格式（见 3.1），涉及文件中心白名单、KB 解析白名单、前端上传与导入四处口径同步。
- **剩余三项已于 2026-11-22 全部落地**，见第十节（混合召回 / OCR / 知识库快照）。

---

## 十、混合召回 / OCR / 知识库快照（2026-11-22 新增）

### 10.1 混合召回（向量 + 全文 RRF）

- **配置**：`vector.search-mode`（`vector` 默认 / `hybrid`）、`vector.use-index`、`vector.text-search-config`，需重启生效（store 启动时构建），不放配置页。
- **实现**：`PgVectorEmbeddingStore` 内置 HYBRID 模式（向量 cosine + `to_tsvector` 全文，RRF 融合，`createTable` 时自动建 GIN 索引）。`AiSearchService` 在 hybrid 下把传给 store 的 `minScore` 置 0——RRF 分数上限约 0.033，与向量模式的 0~1 余弦分不同量纲，传 0.6 会零结果；靠 topK 截断。
- **中文前提**：simple 配置对中文几乎不分词。启用 hybrid 做中文检索须在 PG 装 `zhparser`、建中文文本搜索配置并设 `text-search-config`；老库切换需手工补 GIN 索引（yml 注释与本节给出 SQL）。
- **未做**：bge-m3 原生 sparse / ColBERT 向量仍丢弃（OllamaEmbeddingModel 只返回 dense），真稀疏召回需自定义 store，属架构级改造。

### 10.2 OCR（图片/扫描件）

> 🔴 **2026-11-22 重构**：识别引擎由「Tika 内置 TesseractOCRParser + 外部 Tesseract 进程/Docker 兜底」整体替换为**纯 Java 进程内引擎 RapidOcr-Java**（PaddleOCR PP-OCRv4 模型 ONNX 化 + onnxruntime JNI）。无需系统安装 Tesseract、无需 Docker 包装脚本（`Documents/tesseract-docker.cmd` 已删除），中文识别质量显著优于 Tesseract。以下为现行实现：

- **依赖**（`xuanchen-ai/pom.xml`，双端同构）：`io.github.mymonstercat:rapidocr:0.0.7`（API：`InferenceEngine.getInstance(Model.ONNX_PPOCR_V4).runOcr(path)`）+ **双平台捆绑**显式引入 `rapidocr-onnx-windows-x86_64:1.2.2` 与 `rapidocr-onnx-linux-x86_64:1.2.2`（各含 RapidOcr JNI 库，传递共享 `rapidocr-onnx-models:1.2.2` ~27MB 模型包，内含 v3/v4 det+cls+rec 与中文词典）。一次打包任何 x86 服务器可跑；不引 `rapidocr-onnx-platform`（其按构建机 OS 只选一个平台）。Apache 2.0。
- **引擎**：`com.xuanchen.ai.ocr` 包——`XcOcrEngine` 接口 + `RapidOcrEngine` 实现（`@Component`）。JNI 引擎非线程安全，`recognize` 串行化（单页 CPU 约 200~500ms）；`InferenceEngine` 双重检查锁懒加载（首次调用解压 JNI 库与模型，数秒）。模型/字典从 classpath 解压到临时目录，无任何外置配置。
- **接入链路**：`AiIngestService.buildDocumentParser()` 回归默认 `ApacheTikaDocumentParser`（Tika 层不再做 OCR）；Tika 对图片/扫描 PDF 抛 `BlankDocumentException`（抽不到文本）时，图片走 `ocrImage(bytes, fileName)` → 引擎 `recognize`；扫描版 PDF 走 `ocrPdf()` 用 PDFBox `renderImageWithDPI(i, 200)` 逐页渲染 PNG 后逐页调 `ocrImage`，双换行拼接分块（上限 200 页）。原 Tesseract 的「psm 3/6 降级重试」已删——Paddle det 模型按框检测，无 psm 概念，留白页误判问题不复存在。
- **白名单**：KB 解析白名单放行 `jpg/jpeg/png/bmp/gif/webp`；前端 `FilePicker.vue` / `DocList.vue` 同步。扫描 PDF 原就放行，走逐页 OCR 兜底。
- **配置**：仅 `ocr.enabled`（yml 环境变量 `AI_OCR_ENABLED`，默认 true）。关闭后图片/扫描件解析直接报「未抽出文本」。原 `AI_OCR_LANGUAGE / AI_OCR_TESSERACT_PATH / AI_OCR_TESSDATA_PATH` 三项废弃。

#### 10.2.1 文件中心上传的 OCR 落盘（2026-11-23）

图片/扫描版 PDF 从文件中心上传时可选「识别文字」（**默认开**），两种落盘模式：

| 模式 | 参数 `recognizeMode` | 产物 |
|---|---|---|
| 仅文件中心 | `file`（默认） | `file_info` + `file_ocr_text`（识别文本），不建知识库文档、不写向量 |
| 文件中心 + 知识库 | `fileAndKb` + `kbId` | 上述两者 + `ai_document` + `ai_chunk` 分块向量 |

- **表**：`file_ocr_text(id=file_info.id, file_name, username, status, ocr_text, error_msg, create_time, update_time)`，独立成表（不动 `file_info` 的位置式 INSERT）；主 dump 已建表，无历史数据。
- **事件解耦**：filemanage 上传成功后发 `FileRecognizeEvent`（common 包，含 fileId/mode/kbId/username/**admin 标志**——异步线程无安全上下文，admin 在 HTTP 线程算好随事件传）；ai 模块 `FileRecognizeListener` 监听后丢 `aiIngestExecutor` 异步识别。ai 未启用时事件无人消费，文件照常上传。
- **一次识别两处复用**：`AiIngestService.parse()` 的 OCR 分支优先读 `file_ocr_text.textOf(fileId)`，命中直接用，不再跑第二遍 OCR；`recognizeFile(fileId)` 是监听器与 parse 共用的识别入口。
- **状态机**：`processing → done/failed`；`start()` 幂等（failed 允许重试），`success/fail` 带 `status=processing` 乐观条件防并发旧结果覆盖。
- **分片上传**：识别参数在 `chunk/init` 时写入 Redis meta（`saveRecognizeOptions`），`chunk/complete` 内部会清 meta，故调用方必须**先读后 complete**（`getRecognizeOptions`）；秒传在 init 即返回，直接在 init 发事件。
- **接口**：`GET /fileinfo/ocrText?fileId=` 查状态/文本（属主或 admin）；`POST /fileinfo/ocrText/retry?fileId=&kbId=` 失败重试。
- **前端**：`views/filemanage/my/MyFileList.vue` 上传区加识别开关+目标（默认仅文件中心，选「同时保存到知识库」时选库）；列表「识别」列显示状态，「识别文字」查看入口与失败重试；知识库上传页不变（走原有 `parse()`，识别文本自动回写 `file_ocr_text`）。
- 🔴 `fileAndKb` 模式的知识库写权限校验在异步监听器里用事件携带的 admin 标志 + `kbService.requireWritable`，失败只记日志不影响文件中心的 OCR 文本。

### 10.3 知识库快照（配置 + 文档清单）

- **表**：`ai_kb_snapshot(id, kb_id, snapshot_name, config_json, doc_json, doc_count, remark, create_by, create_time)`，主 dump + 八库 seed 同步。
- **内容**：`config_json` = 名称/描述/向量模型/分块参数/状态/可见性；`doc_json` = 文档清单（fileId/fileName/fileType/md5），**只存 file_id 引用不复制 MinIO 文件、不复制向量**。
- **接口**：`/ai/kb/snapshot/{list,create,rollback,delete}`，鉴权沿用 `requireWritable`（属主/可编辑协作者/admin），操作落 `log_ai`（`kb_snapshot_*`）。
- **回滚语义**：恢复 KB 配置 → 清该库全部现有向量 + 逻辑删文档行 → 按快照清单重建文档行并异步 `submitParse` 重新解析（新建向量）。是「配置回退 + 全量重建」，非瞬时切向量版本。
- **前端**：知识库列表操作列「快照」入口 → `modal/SnapshotModal.vue`（创建/回滚/删除）。
- **已知边界**：`AiIngestService.parse()` 分块实际用全局 `rag.chunk-size`，`ai_kb` 表虽存每库分块参数但解析未读取——故快照恢复的分块参数暂不参与重新解析（沿用全局值）；如需 KB 级分块生效需单独改造解析服务。

### 10.4 音视频转写 ASR（2026-11-23 新增，sb3/sb4 双版同构）

- **范围**：文件中心与 AI 知识库共用同一份转写产物。`mp4/mov/webm/ogg/mp3/wav/flac/m4a` 上传即触发识别；文件中心展示文字/时间轴，知识库把同一文本分块向量化，不跑第二遍。
- **引擎**：`com.xuanchen.ai.asr`——`XcMediaTranscribeEngine` 接口 + `VoskMediaTranscribeEngine` 默认实现，仿 `XcOcrEngine` 留出 whisper.cpp 替换插槽。JavaCV(FFmpeg) 统一抽轨为 16kHz 单声道 S16 PCM，Vosk 进程内离线识别（数据不出内网）；逐词时间戳按标点/长停顿聚合成逐句时间轴。
- **依赖与模型**：`com.alphacephei:vosk:0.3.45` + `org.bytedeco:javacv:1.5.12` + `ffmpeg/javacpp` 的 Linux/Windows x86_64 native（两版 `xuanchen-ai/pom.xml` 同构钉版）。**中文模型不随 jar 内置**：部署时把 `vosk-model-small-cn-0.22`（约 40MB）放到 `xuanchen.ai.asr.model-path` 指向目录（默认 `models/vosk/vosk-model-small-cn-0.22`，环境变量 `AI_ASR_MODEL_PATH`）。模型缺失仅让媒体识别失败并回写 `failed`，上传和文档解析不受影响，可前端重试。
- **线程池隔离**：`mediaTranscribeExecutor`（core 1 / max 2 / queue 20）与 `aiIngestExecutor` 完全分开。1GB 媒体转写是十分钟级任务，绝不能堵住普通文档解析队列；`FileRecognizeListener` 按文件名分流。
- **流式改造**：`AiIngestService.recognizeFile()` 对媒体先分流，走 `MediaTranscribeService` 的「MinIO 流 → 临时文件 → 引擎」，不再 `readAllBytes()`；OCR 分支也改成先落临时文件。
- **表与元数据**：新增 `file_media_transcript(id, file_id, seq, start_ms, end_ms, content, create_time)`（主 dump + 八库 `V1__init.sql` + migration 同步），重跑识别整组替换；chunk metadata 追加 `source_type=media`。
- **时间轴增强（P1）**：入库文本按 `[mm:ss] ` 逐句加前缀，RAG 回答自带时间点；`GET /fileinfo/mediaTranscript?fileId=` 查逐句时间轴（属主/admin），前端点句调用播放器暴露的 `seek(ms)` 跳转；识别状态沿用 `file_ocr_text.processing/done/failed`，预览弹窗 3 秒轮询 + 失败/完成重识别按钮，复用 `POST /fileinfo/ocrText/retry`。
- **白名单口径（改格式必须五处同步）**：`FileMagicUtil.MEDIA_EXTS/GENERAL_ALLOW/detectExtSet()`（上传校验）、`FileInfoController.OCR_EXTS`（事件触发）、`AiDocumentController.KB_PARSEABLE_EXTS/isOcrExt`（知识库放行）、前端 `DocList.vue` / `FilePicker.vue` / `filemanage.data.ts`（选择白名单）。
- **边界**：`avi` 仍不在魔数白名单；无音轨视频转写会报「未抽出音频轨道」；模型/native 必须在交付包内预置，离线环境不能运行时下载。
