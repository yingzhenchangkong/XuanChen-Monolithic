# XuanChen（萱晨）管理系统介绍

## 一、项目概述

XuanChen 是一套**前后端分离的企业级中后台开发平台（脚手架）**，除权限管理、组织架构、数据字典、通知推送、系统监控、代码生成等通用底座能力外，还内置了一批开箱即用的业务模块：**审批流程（自研 BPM 引擎）、文件中心（在线预览）、协同 Office 文档、报表中心、数据可视化大屏、接口服务（API 编排与开放分发）、AI 助手与知识库（RAG）**，可直接作为业务系统的底座进行二次开发。

数据库脚本 `Documents/xuanchen-monolithic.sql` 共包含 75 张表，主数据表统一采用模块化前缀（`sys_` 系统账号/字典/定时任务、`md_` 主数据、`bpm_` 审批流、`gantt_` 项目计划、`file_` 文件、`online_` 在线文档、`rpt_` 报表、`vis_` 大屏、`api_` 接口、`gen_` 代码生成、`log_` 日志）；另提供 `Documents/db/` 八库 DDL（MySQL / MariaDB / PostgreSQL / 达梦 DM8 / SQL Server / Oracle / 人大金仓 KingbaseES / H2，由 `gen_ddl.py` 从主 dump 单一真源生成）。

仓库内**并存两套后端实现**，业务模块划分与接口契约基本一致、共用同一套前端，区别在于基础框架选型：

| | 后端实现 | 基础框架 |
|---|---|---|
| 旧版 | `BackEnd/xuanchen-springboot3` | Spring Boot 3 + Java 17 + Shiro |
| 新版（当前主线） | `BackEnd/xuanchen-springboot4` | Spring Boot 4 + Java 25 + Spring Security |

- **前端工程**：`FrontEnd/xuanchen-vue3`，基于 **Vue 3 + Vite 8 + TypeScript** 的单页应用（SPA），两套后端通用
- **手机端**：`APP/xuanchen-uniapp`，UniApp 工程
- **数据与中间件**：主库支持 MySQL 8.0（默认）/ MariaDB / PostgreSQL / 达梦 DM8 / SQL Server 2012+ / Oracle（11g/12c）/ 人大金仓 KingbaseES（oracle/pg 双模式）/ H2（本地测试）（经 `XC_DB_PROFILE` 切换）、Redis、MinIO 对象存储（文件中心）、PostgreSQL + pgvector（AI 知识库，可选）
- **通信方式**：HTTP/JSON（REST 风格）+ WebSocket（通知 / 审批任务 / 催办 / 抄送实时推送）

整体链路：

```
浏览器 Vue3 SPA ──/api──▶ Vite Dev Proxy / Nginx ──▶ Spring Boot 多模块应用（3 或 4）
                                                      ├── 主库：MySQL 8 / MariaDB / PostgreSQL / 达梦 DM8 / SQL Server / Oracle / KingbaseES / H2（XC_DB_PROFILE 切换）
                                                      ├── Redis（会话/限流/缓存/分片上传）
                                                      ├── MinIO（文件对象存储）
                                                      └── WebSocket /ws（通知与审批实时推送）
```

### 仓库地址

- Gitee：https://gitee.com/lie_ying/xuanchen-monolithic
- GitHub：https://github.com/yingzhenchangkong/XuanChen-Monolithic
- AtomGit：https://gitcode.com/lie_ying/XuanChen-Monolithic.git

### 官网与博客

- 官网：待补充
- 博客：待补充

### 微信

微信号：`XC-XuanChen`（扫码添加好友）

<img src="FrontEnd/xuanchen-vue3/public/images/wechat-qr.png" width="180" alt="微信好友二维码" />

## 二、软件架构

```
* 环境：JDK17+（新版主线为 JDK25）
* 手机端：uniapp
* 后端：
* SpringBoot3版本：SpringBoot3、Mybatis Plus、Shiro、Druid、fesod-sheet、LangChain4j
* SpringBoot4版本：SpringBoot4、Mybatis Plus、Spring Security、Druid、fesod-sheet、LangChain4j
* 前端：Vue3、Ant Design Vue、vue-router、pinia、axios、dayjs、echarts、quill、bpmn-js
* 中间件：MySQL8（默认主库，可切换 MariaDB / PostgreSQL / 达梦 DM8 / SQL Server / Oracle / KingbaseES / H2）、Redis、MinIO、ONLYOFFICE DocumentServer（在线文档协同，可选）、Ollama（AI 推理，可选）
* 即时通讯：WebSocket
```

## 三、软件功能

> 菜单分组与页面名称以实际运行系统为准（见[第八节系统功能截图](#八系统功能截图)）。

```
|--登录 / 注册 / 忘记密码（滑块验证码、邮箱验证码、强制改密）
|--首页工作台（欢迎横幅计数 / 未读公告 / 我的待办 / 待我审批 / 工作日历 / 报表·文件·在线文档卡片 / 快捷菜单）
|--顶部
|  |--主题外观（顶栏色卡切换经典 / 水墨 / 墨夜 / 科技 / 护眼 / 绛紫 / 暖阳 / 暖夜八套主题（下拉按浅色 / 暗色分组），选择随账号保存）
|  |--通知提醒（WebSocket 实时推送、待办与待审批数量角标）
|  |--多页签工作区
|  |--头像
|  |  |--用户中心
|  |  |--帮助中心
|  |  |--修改密码
|  |  |--清除缓存
|  |  |--退出登录
|  |--AI 助手（右下角悬浮对话，可切换对话模型 / 知识库检索范围）
|--基础数据
|  |--人员管理（人员档案、导入导出、部门/岗位分配）
|  |--部门管理（树形、部门负责人）
|  |--岗位管理
|--系统管理
|  |--账号管理（登录凭证、角色分配）
|  |--角色管理（分配菜单 / 用户）
|  |--菜单管理
|  |--字典管理
|  |--参数配置
|  |--数据源配置
|--系统监控
|  |--在线用户（强制下线）
|  |--性能监控（CPU / 内存 / JVM / 磁盘）
|  |--缓存监控（Redis）
|  |--定时任务（启停 / 手动执行 / cron 与策略配置 / 死信重放 / 耗时统计）
|--日志管理
|  |--登录日志 / 操作日志 / 接口日志 / 定时任务日志 / AI日志（按用户/动作/模块筛选、动作分布与活跃用户统计）
|--文件中心
|  |--我的文件（文件夹、上传/秒传/分片续传、在线预览：图片/PDF/文本/Markdown/CAD/Office/视频/音频）
|  |--回收站 / 配额管理 / 文件分享 / 协同编辑
|--流程审批
|  |--在线表单（动态表单设计）
|  |--流程配置（bpmn-js 可视化设计器，服务节点可联动后端处理器）
|  |--发起申请 / 待我审批 / 我的申请 / 我已审批
|--在线文档
|  |--协同文档（在线 Word / Excel / PPT 多人共编）
|  |--思维导图 / 流程图
|  |--甘特图（dhtmlx-gantt：项目列表 / 父子任务 / 里程碑 / 依赖连线 / 进度，全屏编辑器）
|--报表管理（模板设计 / 报表列表 / 报表查看）
|--接口服务（接口管理 / 采集数据 / 接口日志 / 对外分发）
|--数据大屏（2D 组件 / 3D 场景 / 混合大屏：设计 + 展示）
|--待办事项（个人待办：类型 / 优先级 / 截止时间 / 已逾期提醒，独立于审批任务）
|--通知公告（发布通知 / 通知管理 / 通知列表）
|--代码生成器（项目预设 / 代码生成 / 生成记录）
|--AI管理（知识库管理：可见性(公开/私有)、共享协作者(可编辑/只读)、文档上传/录入/导入、原文件预览、解析 / 检索测试；提示词模板：内置 3 套角色设定，可增删改/启停/设为默认，助手「角色」下拉切换；用量看板、配额管理、AI配置、健康检查、会话管理）
|--回收站（各业务模块通用：还原 / 彻底删除）
|--帮助中心
```

## 四、目录结构

```
|--APP 手机端
|  |--xuanchen-uniapp uniapp版本（首页/系统/监控/通知/大屏/用户）
|--BackEnd 后端（两套实现，模块划分一致）
|  |--xuanchen-springboot3 SpringBoot3版本
|  |--xuanchen-springboot4 SpringBoot4版本
|  |  |--xuanchen-boot 启动入口
|  |  |--xuanchen-auth 认证、授权
|  |  |--xuanchen-common 通用模块（返回体/全局异常/AOP/Excel/WebSocket/定时任务调度底座/多数据库适配/工具）
|  |  |--xuanchen-system 系统模块（账号、角色、菜单、字典、参数、通知、待办、定时任务、首页工作台）
|  |  |--xuanchen-masterdata 主数据模块（部门、人员、岗位及人员-部门/岗位关系）
|  |  |--xuanchen-monitor 监控模块（服务器/缓存/在线用户/登录日志/操作日志/接口日志/生成日志）
|  |  |--xuanchen-filemanage 文件中心（文件/文件夹/分享/配额/回收站/在线Office协同）
|  |  |--xuanchen-businessprocess 审批流程（自研BPM引擎 + bpmn-js设计器 + 项目计划甘特图）
|  |  |--xuanchen-online 在线协同文档（在线Word/Excel/PPT、绘图、思维导图）
|  |  |--xuanchen-report 报表中心（数据源/数据集/报表/模板）
|  |  |--xuanchen-visualization 数据可视化大屏（2D 组件 + three.js 3D 场景层）
|  |  |--xuanchen-api 接口服务（API编排/调度/日志/对外分发）
|  |  |--xuanchen-ai AI助手与知识库（LangChain4j + Ollama + pgvector）
|  |  |--xuanchen-generator 代码生成器
|--FrontEnd 前端
|  |--xuanchen-vue3 vue3版本
|  |  |--assets 资源
|  |  |--themes 主题注册表（8 套主题的 token / CSS 变量 / 路由取色规则，单一事实源）
|  |  |--components 组件（XC通用组件 + 审批流组件）
|  |  |--hooks 钩子（useList / useDragSort / useStatusToggle）
|  |  |--layout 布局
|  |  |--router 路由
|  |  |--stores 状态管理（auth/menu/tabs/websocket/collapsed）
|  |  |--utils 工具
|  |  |--views 视图
|  |  |  |--system 系统管理
|  |  |  |--masterdata 主数据管理（部门/人员/岗位）
|  |  |  |--monitor 系统监控
|  |  |  |--generator 开发工具
|  |  |  |--businessprocess 审批流程
|  |  |  |--filemanage 文件中心
|  |  |  |--online 协同文档
|  |  |  |--report 报表中心
|  |  |  |--visualization 可视化大屏
|  |  |  |--api 接口服务
|  |  |  |--ai AI助手
|  |  |  |--plan 项目计划（项目 / dhtmlx-gantt 甘特图）
|  |  |  |--auth 登录注册 / error 错误页
|--Documents 文档
|  |--xuanchen-monolithic.sql 数据库脚本（75 张表全量 dump）
|  |--db/ 多数据库 DDL（schema.json 单一真源 + gen_ddl.py 生成 MySQL/MariaDB/PostgreSQL/达梦/SQL Server/Oracle/Kingbase/H2 八库 V1__init/seed + sql_dialect_lint.py 方言扫描）
|  |--多租户改造方案.md 专题方案文档
|  |--archive/ 归档专题文档（定时任务说明 / 多数据库适配说明 / 数据大屏说明 / 文件中心说明 / 日志说明 / 前端目录结构说明 / AI说明）
|  |--docker-compose.yml 本地中间件编排
|  |--系统截图/ 55 张系统功能截图（见第八节）
```

## 五、后端工程（两套实现的公共描述）

两套后端均为 Maven 多模块工程，父工程 `xuanchen-parent` 按职责拆分为 **14 个模块**，模块划分与接口契约保持一致，同一套 Vue3 前端可直接切换对接：

| 模块 | 职责 |
|---|---|
| **xuanchen-boot** | 启动入口，聚合各业务模块、提供主类与 `application.yml` |
| **xuanchen-common** | 公共基座：统一返回体 `Result`、全局异常 `GlobalExceptionHandler` + `BusinessException`、MyBatis-Plus 配置、AOP 切面（字典翻译/操作日志）、WebSocket 服务端、fesod Excel 导入导出、**统一业务缓存框架**（`common/cache`：13 个缓存域版本号广播 + `CacheInvalidationAspect` 写后失效 + 定时全量对齐）、**定时任务调度底座**（`common/job`：`JobDispatcher` 全局唯一 1s tick + `sys_job` 表 DB CAS 抢占 + `JobRunner` 统一模板（分布式锁/执行日志/超时取消/失败重试/死信登记）+ `@XcJob` 注解注册 + 独立线程池）、**多数据库适配**（`common/db`：`DbVendor`/`DbDialect` SPI，MySQL + MariaDB + PostgreSQL + 达梦 + SQL Server + Oracle + Kingbase + H2 八库内置实现，upsert/分页/方言改写；`SqlServerLimitInterceptor` / `OracleLimitInterceptor` 改写历史 LIMIT，Oracle 11g/12c、Kingbase oracle/pg 由配置切换，H2 以 `MODE=MySQL` 复用 MySQL 分支）、Redis/IP/密码等工具 |
| **xuanchen-auth** | 认证授权：登录登出、注册、滑块验证码、邮箱验证码找回密码、JWT 过滤器（sb3 为 Shiro Realm，sb4 为 Spring Security 过滤链） |
| **xuanchen-system** | 核心业务：账号 `sys_account`、角色、菜单、字典、参数、通知、待办 `sys_todo`（类型由字典驱动）、首页工作台（汇总 `/dashboard/summary` 60s 缓存 + 日历 `/dashboard/calendar` 三类事项聚合）、**定时任务**（`sys_job`/`log_job` 两表 + `SysJobController`：任务列表/编辑启停/手动执行/运行日志/清理/死信批量重放/近 N 天耗时统计，管理页 `/system/job` 仅 admin，专题文档见 [定时任务说明](Documents/archive/定时任务说明.md)）；单向依赖 masterdata 完成账号绑定人员的存在性校验 |
| **xuanchen-masterdata** | 主数据：部门 `md_dept`（部门负责人）、人员 `md_person`（档案/导入导出/回收站）、岗位 `md_post`、人员—部门 `md_person_dept` 与人员—岗位 `md_person_post` 关系；对外 REST 为 `/masterdata/dept`、`/masterdata/person`、`/masterdata/post`、`/masterdata/persondept`、`/masterdata/personpost`（权限标识仍为 `system:*`） |
| **xuanchen-monitor** | 服务器、Redis 缓存、在线用户（强制下线）、登录日志、操作日志、接口日志、代码生成记录 |
| **xuanchen-filemanage** | 文件中心：文件/文件夹、MD5 秒传、分片上传（Redis 管理分块，TTL 24h，流式合并支持大文件）、文件分享、配额、回收站、类型白名单/魔数校验（媒体类单文件上限 1GB，普通文件 50MB，均可配）；在线预览（图片/PDF/文本/Markdown/CAD/Office/视频/音频）；存储抽象 `StorageService`（本地 / MinIO 双实现，本地目录经 `XUANCHEN_UPLOAD_PATH` 配置，默认程序所在磁盘根目录 `xcuploads`）；ONLYOFFICE 在线 Office 协同（JWT 回调鉴权、协作者权限）。专题文档见 [文件中心说明](Documents/archive/文件中心说明.md) |
| **xuanchen-businessprocess** | 审批流程：**自研 BPM 引擎**（非 Flowable）+ 前端 bpmn-js 设计器；BPMN2.0 XML 解析（JDK DOM，零第三方依赖）+ `xc` 扩展命名空间；多 token 推进（并行网关分叉/汇聚、token 状态 JSON 持久化、行锁保证并发正确）、或签/会签、SpEL 条件表达式、审批人规则（用户/角色/自选/部门负责人/直属上级 N 级/表单字段）、转办/驳回/催办/抄送/委托；**服务节点**：`BpmNodeHandler` SPI + 注册表白名单（设计器只可选不可填类名），进入/审批通过/驳回等阶段可同步同事务或提交后异步执行后端处理器，执行记录 `bpm_node_log`；任务经 WebSocket 实时推送（工作台「待我审批」卡片 / 流程待办页 / 小铃铛呈现，`sys_todo` 已与审批任务解耦，不再镜像）；另含**项目计划**：`gantt_project/gantt_task/gantt_link` 三表（项目 / 父子任务与里程碑 / 依赖关系），前端 dhtmlx-gantt 渲染 |
| **xuanchen-online** | 在线协同文档：在线 Word/Excel/PPT（POI 生成空白文档落库文件中心，编辑复用 ONLYOFFICE），协作者表 `file_collaborator`（可编辑/只读）；在线绘图、思维导图 |
| **xuanchen-report** | 报表中心：多数据源（口令 AES 加密入库）、数据集（`SqlGuard` 仅允许单条 SELECT 防注入）、报表模板与报表设计/查看 |
| **xuanchen-visualization** | 数据可视化大屏：大屏 `vis_screen`（含 `screen_type`：0 二维 / 1 三维 / 2 混合）、数据集 `vis_dataset`（SQL 只许单条 SELECT，max-rows=2000）；配置 `ScreenConfig` v2（`mode` + `scene` 与 `widgets[]` 平级，v1 老屏自动回退 2D 零迁移）；前端全屏设计器与展示页——2D 组件走 DOM+ECharts 叠层，3D 场景由 `SceneManager` + `Screen3DLayer`（three.js WebGL）做底层画布，点位标注经相机投影与 2D 层联动。专题文档见 [数据大屏说明](Documents/archive/数据大屏说明.md) |
| **xuanchen-api** | 接口服务：API 定义/编排引擎（步骤定义 `StepDef` + 模板求值 `TemplateEval`）、模拟数据 `api_data`、定时调度（已收编统一调度底座：扫描器任务 + `apiSchedule:<id>`/`apiCollect:<id>` 镜像任务双写，灰度开关切换）、调用日志 `api_log`，对外公开分发入口 `/open/api/{apiCode}`（匿名放行） |
| **xuanchen-ai** | AI 助手与知识库：LangChain4j + Ollama 对话模型（可在配置的多模型清单中自选），pgvector 向量库 + Apache Tika 文档解析实现知识库 RAG 检索问答；多轮 Query 改写、知识库范围自选、RAG 上下文预算治理、知识库文档原文件预览、消息复制·重新生成·反馈；每日配额 / 操作审计（`log_ai`）含后台管理页（明细在「日志管理 ▸ AI日志」、统计与配额在「AI 管理 ▸ 用量看板 / 配额管理」，看板消费 `/ai/{quota,audit,feedback,metric}/stats`，反馈质量来自 `ai_message.feedback` 聚合并 JOIN `ai_session` 取用户）；`/ai/health` 健康检查。轻量检索门禁（`AiLexicalGate` 字符 bigram 覆盖率做域外拒答与精排，零外部依赖，默认开启）；知识库协作权限（可见性公开/私有 + 协作者可编辑/只读，三档读/写/管理权限贯穿列表、检索、文档与问答，`ai_kb_collaborator`）；提示词模板 `ai_prompt_template`（助手角色设定可配置，模板只覆盖系统提示词首段、RAG 引用规则固定，回退链 指定模板→默认模板→`system-prompt` 配置→硬编码）。文件中心上传图片/扫描版 PDF 默认自动 OCR（`file_ocr_text` 存识别全文，可仅存文件中心或同时入知识库，一次识别两处复用）；专题文档见 [AI说明](Documents/archive/AI说明.md) |
| **xuanchen-generator** | 代码生成器：多数据源管理（口令 AES-GCM 加密入库、接口返回掩码）、表/字段 UI 配置、Freemarker 模板一键生成前后端 CRUD 代码（含 `CREATE TABLE IF NOT EXISTS` 建表 DDL） |

### 5.1 核心技术栈（两版共有）

- **MyBatis-Plus**：单表 CRUD、分页插件、逻辑删除（`@TableLogic`）；复杂 SQL 走同名 Mapper XML
- **Druid**：数据源连接池（两版统一）
- **fesod-sheet**：EasyExcel 进入 Apache 孵化后的继任者，支撑各模块 Excel 导入导出（流式读取监听器）
- **多库主数据源 + Redis**：雪花算法字符串主键；主库默认 MySQL 8，可切换 MariaDB / PostgreSQL / 达梦 DM8 / SQL Server / Oracle / Kingbase / H2（方言 SPI + 分页方言 + `SqlGuard` 动态 SQL 方言改写）；Redis 承载会话、登录失败计数、限流（Lua 脚本原子固定窗口）、分片上传块、在线用户等；`RedisUtil.scanKeys` 统一 SCAN，禁用 KEYS
- **统一业务缓存框架**：`common/cache` 以「域 + 版本号」管理业务元数据缓存——数据键 `sys:cache:<domain>:<version>:<业务key>`，写操作提交后递增域版本号使旧键自然失效（无删键回填窗口），定时任务全量对齐；覆盖 config（系统参数）/ auth（账号角色 perms）/ menu（菜单树）/ md（主数据下拉）/ bpm（流程定义）/ notice / todo / collab（协作者四态）/ screen / report / dict（字典）/ datasource（数据源）/ gantt（甘特计划）13 个域；字典与数据源的版本广播已并入该机制
- **WebSocket**：通知公告、审批任务/催办/抄送实时推送（事务提交后再推送）
- **oshi-core**：服务器 CPU、内存、JVM、磁盘指标采集
- **Freemarker**：代码生成器模板引擎
- **java-jwt、Lombok**：无状态令牌与样板代码精简

### 5.2 两套后端的主要差异对照

| 维度 | xuanchen-springboot3 | xuanchen-springboot4 |
|---|---|---|
| 框架 / JDK | Spring Boot 3 / Java 17 | Spring Boot 4 / Java 25 |
| 安全框架 | Apache Shiro（`ShiroFilterFactoryBean` + `JwtFilter`/`ShiroRealm`） | Spring Security（`JwtAuthenticationFilter` + `@PreAuthorize` 方法级鉴权） |
| WebSocket | JSR-356 原生 `@ServerEndpoint` | Spring WebSocket + 握手鉴权 |
| Web starter | `spring-boot-starter-web` | `spring-boot-starter-webmvc` |
| 业务模块与前端 | 与新版一致，共用同一套 Vue3 前端 | 当前开发与修复主线 |

> 认证令牌约定（两版一致）：前端请求头 `XC-ACCESS-TOKEN` 携带 JWT 访问令牌；Redis 存储会话；刷新令牌经 httpOnly Cookie `XC-REFRESH-TOKEN` 下发。踢人/改密等会话失效场景会同步清理刷新令牌、WebSocket 连接与在线会话，关闭码 1000=正常重连、1008=会话终止。

### 5.3 后端工程实践

- 统一返回结构 `Result` 与 `GlobalExceptionHandler` 全局兜底，业务异常用 `BusinessException` 携带业务码（两版均已具备）
- 多表写操作统一 `@Transactional(rollbackFor = Exception.class)`
- 标志位取值（启用/停用、正常/已删除）统一收敛到 `CommonConst` 常量，禁止裸字面量
- JSON 统一 Jackson 3（`tools.jackson.*`），注解兼容 `com.fasterxml.jackson.annotation.*`
- 敏感配置（数据库口令、MinIO、邮件、AI 模型地址等）一律环境变量注入，仓库内不内置真实口令
- 回收站逻辑：列表数据逻辑删除入站，支持还原（自定义 SQL，规避 `@TableLogic` 过滤）与彻底物理删除（级联清理关系表）
- **统一日志体系**（详见 [`Documents/archive/日志说明.md`](Documents/archive/日志说明.md)）：SLF4J 门面 + logback 实现，双端配置同构——文件日志落「程序所在磁盘根目录 `/xclogs`」（`LOG_PATH` 可覆盖），app.log 按天 gzip 滚动保留 30 天（异步写）、error.log 只收 ERROR 保留 60 天（同步写）、控制台彩色输出并压第三方噪音到 WARN；`TraceIdFilter` 为每个请求生成 16 位 traceId 写入 MDC（响应头 `X-Trace-Id` 回写，可串联整条请求链）；数据库业务日志 5 张表（`log_login` 登录 / `log_operation` 操作审计·敏感字段脱敏 / `log_job` 任务台账 / `log_api` 接口调用 / `log_ai` AI 审计）；另有 `gen_record` 代码生成记录、`bpm_node_execution` 审批节点执行记录（兼作幂等依据，两者均非日志表）；预留 Log4j2 切换能力（默认不启用，换依赖即自动加载休眠的 `log4j2-spring.xml`）

## 六、前端工程 xuanchen-vue3（两套后端通用）

> 前端目录结构与工程约定详见 [`Documents/archive/前端目录结构说明.md`](Documents/archive/前端目录结构说明.md)。

### 6.1 技术栈与工程化

- **Vue 3**（3.5+）：全面采用 `<script setup>` 组合式 API
- **Vite 8**：开发服务器以 `/api` 命名空间代理后端、WebSocket 代理改写 Origin；生产构建同理由 Nginx 反代 `/api`
- **TypeScript**（精确锁版本，规避 vue-tsc 与 TS 7 的兼容问题），`vue-tsc` 全量类型检查纳入构建脚本
- **ant-design-vue 4.x**：UI 组件库；通过 **unplugin-vue-components + AntDesignVueResolver 按需自动引入**
- **Pinia**：组合式 store，管理 auth（会话）、menu（菜单）、tabs（页签）、websocket、collapsed（侧边栏折叠）、settings（主题外观）六块状态
- **vue-router**：静态路由（登录/404）+ **按用户菜单权限动态注入的业务路由**，全局前置守卫统一处理鉴权、动态路由注册与 401 清理；另有全屏静态路由（流程设计器 `/businessprocess/designer/:id`、大屏设计器 `/visualization/designer/:id`、大屏展示 `/visualization/viewer/:code`、报表查看 `/report/viewer/:code`、在线文档编辑 `/fileedit/:id`）
- **axios**：统一实例与拦截器——请求自动带 token；响应统一弹错；blob 下载失败时自动反序列化 JSON 以显示后端真实消息；实例不设默认 `Content-Type`（避免 FormData 被错误序列化）
- **路由约定**：`/api` 是 vite dev proxy / Nginx 的后端转发命名空间，**业务页面路由禁止以 `/api` 开头**；接口服务模块的前端页面路由为 `/apiservice/*`（对外分发入口仍为 `/open/api/{apiCode}`），主数据页面为 `/masterdata/*`，在线文档为 `/onlinedoc/*`，文件中心为 `/filecenter/*`，AI 知识库为 `/aiknowledge/*`
- **菜单组件约定**：动态路由用 `import.meta.glob('./views/**/*.vue')` 精确匹配，后台 `sys_menu.component` 必须与 `src/views/` 下**文件名大小写完全一致**（例如 `monitor/onlineuser/OnlineUserList`）。Windows 文件系统不区分大小写，开发时不易暴露，Linux 构建/部署会渲染成"页面组件不存在"占位页；仅修正大小写的文件改名需用 `git mv -f` 才能让 Git 记录该变化
- 其他：ECharts 6（首页工作台与大屏/报表图表，卸载时 dispose 防泄漏）、three 0.186（大屏 3D 场景层，WebGL 渲染与懒加载释放）、Quill（富文本）、dayjs、bpmn-js 18（流程设计器）、dhtmlx-gantt 10（项目计划甘特图）、Sass

### 6.2 页面与功能

- **首页工作台**：欢迎横幅（未读公告 / 待办 / 待审批实时计数）；未读公告、我的待办、待我审批三面板全量定高滚动展示——公告点标题弹窗预览正文并自动标已读、待办列表项就地完成/编辑/删除（类型与优先级标签竖排）、审批点标题就地弹审批弹窗（同意/驳回/转办，与待办列表页同一组件）；**工作日历**按日聚合通知公告 / 我的待办 / 待我审批三类事项，点选日期查看当日事项，支持日历内新增待办、就地审批（已办结转只读展示）、公告点击即标已读；报表 / 文件中心 / 在线文档卡片点击名称就地全屏预览（报表渲染含参数查询/导出，文件走轻量预览器，在线文档内嵌编辑器）；快捷菜单按用户菜单自定义勾选
- **认证页**：登录、注册、忘记密码、滑块验证组件、强制修改密码页
- **用户中心 / 帮助中心**：用户中心展示头像、资料修改与密码修改、帮助中心。
- **系统管理**：账号管理、人员管理（档案 + 部门/岗位分配弹窗）、角色（含分配菜单/用户）、菜单、部门（部门树+部门负责人）、岗位（含分配用户）、字典、参数配置、通知公告
- **系统监控**：服务器监控、缓存监控、在线用户、定时任务（列表/编辑 cron 与重试策略/手动执行/启停/死信批量重放/近 7 天耗时统计，详见 [定时任务说明](Documents/archive/定时任务说明.md)）
- **日志管理**：登录日志、操作日志、接口日志、定时任务日志（原「执行日志」，归入本组）、AI日志（`log_ai` 审计明细）
- **开发工具**：数据源管理、代码生成（表配置、字段 UI 配置）
- **业务中心**：审批流程（定义/设计/申请/待办/已办/我发起的/委托）、文件中心（我的文件/分享/配额/回收站/在线预览）、协同文档（在线 Word/Excel/PPT/绘图/思维导图/甘特图，项目维护与甘特排期统一入口）、报表中心（数据源/数据集/模板/设计/查看）、可视化大屏（2D / 3D / 混合形态设计与展示）、接口服务（接口/数据/日志）、AI 助手（对话可切换模型与知识库检索范围 / 知识库）
- 每个列表页统一遵循"列表 + 查询表单 + 新增编辑弹窗 + 回收站"的结构

### 6.3 前端工程沉淀

- **hooks**：`useList`（分页查询、增删、批量删除、选中行、查询/重置）、`useStatusToggle`（状态切换乐观更新、失败回滚）、`useDragSort`（拖拽排序）
- **通用业务组件**（`components/xuanchen/`）：
  - `XCListPage` / `XCQueryForm` / `XCModal` / `XCRecycleBin`：标准列表页骨架、查询表单、弹窗、回收站
  - `XCSelect`（字典/远程下拉）、`XCTipIcon`（提示图标）
  - `XCUploadImage` / `XCUploadFile`：图片/文件上传（含水印预览 `XCWatermark`）
  - `XCOfficeViewer`（Office 预览）、`XCCadViewer`（CAD/DXF 预览）、`XCVideoPlayer`（视频播放器：自定义控制条——播放/暂停、快进/快退 10 秒、停止、音量调节、全屏、进度拖拽与时长显示，画面等比缩放无滚动条）、`XCFilePreviewModal`（通用文件预览：图片/文本/Markdown/PDF/CAD/Office/视频/音频，取数函数可注入，供文件中心与知识库文档共用）、`XCFormRender`（动态表单渲染）
  - `DashboardContentModal`（工作台全屏内容弹窗）+ `DashboardFilePreview`（工作台轻量文件预览：Office / CAD / 文本 / 图片 / PDF / 报表，带水印）
  - `XCAiAssistant`（AI 助手悬浮对话）
- **审批流组件**：`BpmnPreview`（流程图预览）、`BpmApprovalModal`（审批弹窗）、`BpmDelegateModal`（委托弹窗）、`xcModdle`（bpmn-js xc 扩展描述）
- **WebSocket 客户端**：应用层心跳看门狗、半开连接主动断开、指数退避重连（5s 起、封顶 60s）、单连接守卫防重复创建；服务端关闭码 1000 静默重连、1008 停止重连并跳登录
- **多环境构建**：`.env.dev/.env.test/.env.pro`，浏览器侧统一同源相对地址 `/api`，由 Nginx 反代，杜绝写死主机名导致的部署失败

### 6.4 主题体系

内置 8 套主题（5 浅 3 暗），通过顶栏「主题外观」色卡下拉即时切换；登录用户的选择随账号保存，下次登录自动还原：

![主题体系](Documents/系统截图/55-主题.webp)

| 主题 key | 名称 | 明暗 | 侧栏 / 顶栏基调 |
|---|---|---|---|
| `classic` | 经典 | 亮色 | `#001529` 深蓝侧栏 + 白色顶栏（默认） |
| `ink` | 水墨 | 亮色 | `#2A2E35` 深灰侧栏 + 白色顶栏 |
| `inkDark` | 墨夜 | 暗色 | `#1E2126` 侧栏 + `#141414` 顶栏 |
| `tech` | 科技 | 暗色 | `#0D1E33` 深海军蓝侧栏与顶栏 + 深青 `#0E7490` 主色、亮青 `#22D3EE` 装饰强调 |
| `eyeGreen` | 护眼 | 亮色 | `#2F5D3A` 深绿侧栏 + `#F4F8EF` 豆沙绿容器/顶栏 |
| `purple` | 绛紫 | 亮色 | `#3C3489` 深紫侧栏 + 白色顶栏 + 紫罗兰主色 |
| `warm` | 暖阳 | 亮色 | `#292524` 暖褐侧栏 + `#FFFCF5` 暖白容器 + 琥珀主色 |
| `warmDark` | 暖夜 | 暗色 | `#1E1913` 咖啡侧栏 + `#201A15` 底 + 琥珀 `#B45309` 主色、`#E8A33D` 强调 |

- **单一事实源**：所有主题定义集中在 `src/themes/index.ts`——`THEMES` 注册表（key / 名称 / antd token / CSS 变量）、路由判定 `isRouteDark` / `isAuthRoute`、图表取色 `getChartPalette`；`App.vue` 是全站唯一的 `a-config-provider`，业务页与认证页禁止嵌套不同 `algorithm` 的 Provider（实测局部 Provider 卸载会污染全局主题）。
- **ant-design-vue 4.2.6 兼容**：顶层 `ThemeConfig.token` 只接受 AliasToken，`siderBg` / `darkItem*` 等 React antd 5 组件 token 无效，`theme.cssVar` 亦不可用。因此侧栏、顶栏配色改由注册表输出 `--xc-sider-*` / `--xc-header-*`，配合根节点 `html[data-xc-theme]` 与限定到 `.ant-layout-sider` / `.ant-layout-header` 的非 scoped 样式覆盖（不动 `theme.components.Layout`，避免连带影响其他布局区域）；`--ant-color-*` 中性色由注册表桥接写入 `:root` 以兼容历史样式引用。
- **提示框随主题**：`a-alert type="info"` 的背景/边框/图标由注册表 `infoTokens()` 按主题强调色显式覆盖 `colorInfoBg` / `colorInfoBorder` / `colorInfo`——antd-vue 4.2.6 把 `colorInfo` 当固定种子 `#1677ff`，不覆盖时全部浅色主题都是同一浅蓝底、全部暗色主题都是同一深蓝底（切主题无变化）；成功/警告/危险语义色保持 antd 默认。认证页找回密码弹窗沿用 `AUTH_THEME` 的经典蓝浅底，不受此覆盖影响。
- **路由级覆盖**：大屏设计器 `/visualization/designer` 与展示页 `/visualization/viewer` 强制暗色（主色 `#40a9ff`，不随用户主题变化）；登录 / 注册 / 强制改密固定水墨亮色背景（水墨画 + 半透明白卡片，不随用户主题变化），但强调色为经典蓝 `#0958D9`（`AUTH_ACCENT`，hover `#1677FF` / active `#003EB3`），经 `AUTH_THEME.token` 与 `--xc-auth-accent*` 变量下发，裸 `<a>`（忘记密码 / 立即注册）与滑块按钮均引用该变量。
- **账号维度持久化**：`sys_account.theme`（`varchar(32)`）保存偏好，切换调用 `POST /auth/theme`，登录 / 刷新 / 改密由 `UserInfo.theme` 下发还原；双端白名单统一为 `classic` / `ink` / `inkDark` / `tech` / `eyeGreen` / `purple` / `warm` / `warmDark`（后端 `AuthServiceImpl.ALLOWED_THEMES` 与前端 `THEMES` 注册表保持一致），存量库升级脚本见 `Documents/theme-upgrade-20261119.sql`。
- **编辑器联动**：ONLYOFFICE `/office/config?theme` 接收当前主题，`inkDark` / `tech` 映射为 `theme-dark`，其余映射为 `theme-light`。

## 七、本地开发环境

### 7.1 后端启动

- 环境：JDK 17+（主线 JDK 25）、Maven 3.9+、MySQL 8、Redis
- 初始化：执行 `Documents/xuanchen-monolithic.sql` 全量导入（已含定时任务两表 DDL、8 个内置任务与菜单授权）
- 多数据库：默认 MySQL；设 `XC_DB_PROFILE=mariadb|pg|dm|sqlserver|oracle|kingbase|h2` 切换 MariaDB / PostgreSQL / 达梦 DM8 / SQL Server / Oracle / KingbaseES / H2（boot 自动激活 `application-db-*.yml`），八库建库脚本在 `Documents/db/{mysql,mariadb,postgresql,dm,sqlserver,oracle,kingbase,h2}/`（init 建表 + seed 种子数据，按 init → seed 顺序手工执行）；分页方言按 JDBC URL 自动识别（Oracle/Kingbase 显式指定 DbType），业务 SQL 经 `SqlGuard` 方言适配，SQL Server/Oracle 历史 `LIMIT` 由 `SqlServerLimitInterceptor` / `OracleLimitInterceptor` 改写。Oracle 版本由 `XC_DB_ORACLE_MODE=11g|12c` 切换，Kingbase 兼容模式由 `XC_DB_KINGBASE_MODE=oracle|pg` 切换；H2 连接串必须带 `MODE=MySQL`（`jdbc:h2:mem:xuanchen;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1`），仅用于本地/测试。部署速查与两个配置红线见 [`Documents/archive/多数据库适配说明.md`](Documents/archive/多数据库适配说明.md) 第 2 节（🔴 禁止把 `db-*` 追加到 `SPRING_PROFILES_ACTIVE`，禁止在 dev/prod 配置里回写 `driver-class-name`）。达梦/金仓需先装驱动到私服并以 `-Pdb-dm` / `-Pdb-kingbase` 打包；SQL Server/Oracle/MariaDB/H2 驱动由 Boot BOM 管理（SQL Server 2017+ 支持 STRING_AGG）
- 启动：运行 `xuanchen-boot` 模块主类（默认端口 `SERVER_PORT:8080`，可用环境变量覆盖）
- 日志：自动写入「程序所在磁盘根目录 `/xclogs`」（环境变量 `LOG_PATH` 可覆盖）——`app.log` 全量按天滚动、`error.log` 只收 ERROR，详见 [`Documents/archive/日志说明.md`](Documents/archive/日志说明.md)
- 编译注意：JDK 23+ 默认 `-proc:none`，命令行编译需加 `-Dmaven.compiler.proc=full`（否则 Lombok 失效）

#### 内置账号（本地/演示环境）

执行 `Documents/xuanchen-monolithic.sql` 全量导入后，内置 8 个账号，**密码统一为 `888888`**（BCrypt 哈希存储，已移除历史 SHA-512 盐值列）：

| 账号 | 角色 | 说明 |
|---|---|---|
| `admin` | `admin` | 超级管理员，拥有全部菜单与接口权限 |
| `admin4` | `admin` | 管理员备用账号，用于截图与演示 |
| `test01` ~ `test06` | `common` | 普通用户测试账号；可查看报表列表，新增/编辑/删除等管理写操作仍限 admin |

> **安全提示**：以上为本地开发与演示专用的固定弱口令，任何非本地环境部署前必须逐个改密（登录后到「修改密码」自助修改，或由 admin 在账号管理中重置）。
>
> `Documents/db/` 下的八库种子脚本（`V1__seed.sql`）由 `gen_ddl.py` 从主 dump 生成；若改用它们初始化，请先重新生成以同步上述账号数据与密码。

#### 音视频识别（文件中心 / AI 知识库）

`mp4/mov/webm/ogg/mp3/wav/flac/m4a` 上传后自动转写为文字（文件中心展示逐句时间轴，知识库分块向量化），引擎为 JavaCV 抽轨 + Vosk 离线中文识别，数据不出内网。**模型不随包内置**：首次使用前把 `vosk-model-small-cn-0.22`（约 40MB）放到 `models/vosk/vosk-model-small-cn-0.22`（或设环境变量 `AI_ASR_MODEL_PATH` 指向其目录），重启后生效；模型缺失只影响媒体识别，可稍后放置并在前端点「重新识别」。详见 `Documents/archive/AI说明.md` 第 10.4 节。

> **JDK 24+ 原生库告警**：Vosk 经 JNA 加载本地库，JDK24+ 启动会打 `WARNING: A restricted method ... System::load`（不影响功能，未来版本将默认拦截）。消除方式：`mvn spring-boot:run` 已在 `xuanchen-boot` 的插件配置中内置 `--enable-native-access=ALL-UNNAMED -Djna.encoding=UTF-8`；IDE 启动请在 Run Configuration 的 VM options 加同样参数；`java -jar` 部署用 `java --enable-native-access=ALL-UNNAMED -jar xuanchen-boot.jar`。JDK17（sb3）无此告警。日志中出现 `Info: avformat_open_input rejected some options` 为 JavaCV 已知噪音（容器层不认 sample_rate/channels，重采样在 swr 层完成，识别结果不受影响），可忽略。
>
> **中文乱码**：JNA 把 Vosk 返回的 UTF-8 JSON 转 Java String 时按 `jna.encoding` 解码，Windows 中文平台默认 GBK 会导致识别文字乱码。引擎加载时已通过静态块自动设置 `jna.encoding=UTF-8`（三种启动方式均生效），也可在 VM options 显式加 `-Djna.encoding=UTF-8`；修复前产生的乱码记录需点「重新识别」覆盖。

#### 数据库支持清单

- **已支持（8 种）**：MySQL（默认）/ MariaDB / PostgreSQL / 达梦 DM8 / SQL Server / Oracle 11g·12c / 人大金仓 KingbaseES（oracle·pg 双模式）/ H2（MODE=MySQL，本地测试库）
- **信创适配**：达梦 DM8、人大金仓 KingbaseES（oracle·pg 双模式）已纳入八库支持，通过 `XC_DB_PROFILE=dm|kingbase` 切换；驱动依赖由 `-Pdb-dm` / `-Pdb-kingbase` 提供，DDL 脚本见 `Documents/db/{dm,kingbase}/`

### 7.2 MinIO 对象存储（文件中心）

文件中心默认使用 MinIO 对象存储（`xuanchen.storage.type=minio`），本地用 Docker 运行：

```bash
docker run -d --name minio \
  -p 9000:9000 -p 9001:9001 \
  -e MINIO_ROOT_USER=minioadmin \
  -e MINIO_ROOT_PASSWORD=minioadmin \
  -v D:/data/minio:/data \
  --restart unless-stopped \
  minio/minio:latest server /data --console-address ":9001"
```

- **9000**：S3 API 端口，后端 `xuanchen.storage.minio.endpoint` 默认 `http://127.0.0.1:9000`，无需改配置
- **9001**：Web 控制台，账号 `minioadmin / minioadmin`
- **桶**：`xc-attach` / `xc-public` 由后端 `MinioStorageService.initBuckets()` 启动时自动创建
- 启停：`docker start minio` / `docker stop minio` / `docker logs -f minio`

> 若暂不使用对象存储，可设 `XUANCHEN_STORAGE_TYPE=local` 回落到本地磁盘（不推荐在正式环境使用）；本地存储目录由 `XUANCHEN_UPLOAD_PATH` 配置（默认程序所在磁盘根目录 `xcuploads`）。

### 7.3 可选组件

| 组件 | 用途 | 说明 |
|---|---|---|
| **ONLYOFFICE DocumentServer** | 在线 Office 预览 / 协同编辑 / 在线 Word-Excel-PPT | 配置 `xuanchen.office.ds-url` 与 `xuanchen.office.jwt-secret`（后端与 DS `local.json` 两侧一致） |
| **MariaDB / PostgreSQL / 达梦 / SQL Server / Oracle / Kingbase / H2** | 主库切换（多数据库适配） | `XC_DB_PROFILE=mariadb|pg|dm|sqlserver|oracle|kingbase|h2` 切换；PG 开箱即用，达梦/金仓驱动需装私服（`-Pdb-dm` / `-Pdb-kingbase`），SQL Server/Oracle/MariaDB/H2 以 `-Pdb-sqlserver` / `-Pdb-oracle` / `-Pdb-mariadb` / `-Pdb-h2` 打包（驱动由 Boot BOM 管理）；Oracle 11g/12c 由 `XC_DB_ORACLE_MODE` 切换、Kingbase oracle/pg 由 `XC_DB_KINGBASE_MODE` 切换；H2 连接串须带 `MODE=MySQL`（本地测试库，非生产）；详见 [多数据库适配说明](Documents/archive/多数据库适配说明.md) |
| **Ollama + PostgreSQL(pgvector)** | AI 助手对话 / 知识库 RAG | LangChain4j 对接，模型与向量库地址经 yml/环境变量配置 |

> CAD 预览由前端 WASM 直接解析渲染（DWG 走 LibreDWG、DXF 内置解析器），不依赖任何服务端转换工具；Office 预览走 ONLYOFFICE 原格式（无转 PDF 兜底链路）。

## 八、系统功能截图

> 以下截图均来自**实际运行的系统**（Spring Boot 4 + Vue 3），统一为 WebP 格式，设计器 / 编辑器等页面为 1600×900 视口图，首页工作台为 1600×1652 全页长图（工作日历选中 11 月 15 日展示当日三类事项）。点击图片可查看原图；完整截图共 **55 张**，存放于 [`Documents/系统截图/`](Documents/系统截图/)，下面按功能分组展示其中 **26 张**——设计器、编辑器等核心能力页优先，列表页仅保留代表性页面。

### 8.1 登录与工作台

| | |
|---|---|
| [![登录页](Documents/系统截图/01-登录页.webp)](Documents/系统截图/01-登录页.webp)<br>**登录页**：水墨风账号密码登录、记住我 / 忘记密码 / 注册（登录时触发滑块安全验证） | [![首页工作台](Documents/系统截图/02-首页看板.webp)](Documents/系统截图/02-首页看板.webp)<br>**首页工作台**：欢迎横幅计数，未读公告 / 我的待办 / 待我审批三面板（点标题弹窗预览 / 就地办结 / 就地审批），工作日历选中日聚合三类事项，报表 / 文件中心 / 在线文档、快捷菜单 |

### 8.2 基础数据与系统管理

| | |
|---|---|
| [![人员管理](Documents/系统截图/03-人员管理.webp)](Documents/系统截图/03-人员管理.webp)<br>**人员管理**：列表与人员档案详情弹窗（基本信息 / 联系方式 / 任职信息 / 档案信息） | [![部门管理](Documents/系统截图/04-部门管理.webp)](Documents/系统截图/04-部门管理.webp)<br>**部门管理**：树形组织与部门负责人 |
| [![账号管理](Documents/系统截图/06-账号管理.webp)](Documents/系统截图/06-账号管理.webp)<br>**账号管理**：登录凭证、角色分配、回收站 | [![菜单管理](Documents/系统截图/08-菜单管理.webp)](Documents/系统截图/08-菜单管理.webp)<br>**菜单管理**：菜单树驱动前端动态路由 |

### 8.3 系统监控与日志

| | |
|---|---|
| [![在线用户](Documents/系统截图/12-在线用户.webp)](Documents/系统截图/12-在线用户.webp)<br>**在线用户**：在线/PC/移动端统计卡、终端类型标识、会话查看与强制下线、15 秒自动刷新 | [![性能监控](Documents/系统截图/13-性能监控.webp)](Documents/系统截图/13-性能监控.webp)<br>**性能监控**：CPU / 内存 / JVM / 磁盘仪表盘、实时趋势、磁盘明细与系统信息（图表 / 表格双视图） |
| [![缓存监控](Documents/系统截图/14-缓存监控.webp)](Documents/系统截图/14-缓存监控.webp)<br>**缓存监控**：内存 / 连接 / 命中率 / 碎片率仪表盘、实时趋势与键明细（图表 / 表格双视图） | [![登录日志](Documents/系统截图/15-登录日志.webp)](Documents/系统截图/15-登录日志.webp)<br>**登录日志**：登录账号、时间、IP、终端与结果 |

### 8.4 文件中心与在线文档

| | |
|---|---|
| [![我的文件](Documents/系统截图/19-我的文件.webp)](Documents/系统截图/19-我的文件.webp)<br>**我的文件**：文件夹、上传/秒传、预览、协同编辑、分享 | [![流程图编辑](Documents/系统截图/44-流程图编辑.webp)](Documents/系统截图/44-流程图编辑.webp)<br>**流程图编辑**：双层工具栏、图形库与泳道、连线/属性面板、导出与保存 |
| [![协同文档编辑](Documents/系统截图/46-协同文档编辑.webp)](Documents/系统截图/46-协同文档编辑.webp)<br>**协同文档编辑**：ONLYOFFICE 在线 Word / Excel / PPT 协同编辑 | [![思维导图编辑](Documents/系统截图/45-思维导图编辑.webp)](Documents/系统截图/45-思维导图编辑.webp)<br>**思维导图编辑**：多种布局与主题预设、导出/拖拽/搜索/小地图等增强插件、节点样式设置 |
| [![甘特图编辑](Documents/系统截图/54-甘特图编辑.webp)](Documents/系统截图/54-甘特图编辑.webp)<br>**甘特图编辑**：四阶段任务排期、父子任务/里程碑、依赖连线、进度与属性面板 | [![在线文档](Documents/系统截图/30-协同文档.webp)](Documents/系统截图/30-协同文档.webp)<br>**在线文档**：在线 Word / Excel / PPT 列表、协作者与编辑入口 |

### 8.5 流程审批（自研 BPM 引擎）

| | |
|---|---|
| [![在线表单设计](Documents/系统截图/47-在线表单设计.webp)](Documents/系统截图/47-在线表单设计.webp)<br>**在线表单设计**：控件拖拽、字段属性、预览与保存 | [![流程设计](Documents/系统截图/48-流程设计.webp)](Documents/系统截图/48-流程设计.webp)<br>**流程设计**：bpmn-js 建模，或签/会签审批节点、审批人规则、条件分支网关、服务节点（联动后端处理器）与抄送节点，右侧属性面板配置 |

### 8.6 报表 / 接口服务 / 数据大屏

| | |
|---|---|
| [![报表模板设计](Documents/系统截图/49-报表模板设计.webp)](Documents/系统截图/49-报表模板设计.webp)<br>**报表模板设计**：表格画布 + 数据集 + 单元格字段绑定 | [![接口编辑](Documents/系统截图/50-接口编辑.webp)](Documents/系统截图/50-接口编辑.webp)<br>**接口编辑**：接口编码/密钥、步骤链编排、测试运行与发布 |
| [![数据大屏设计](Documents/系统截图/51-大屏设计.webp)](Documents/系统截图/51-大屏设计.webp)<br>**数据大屏设计**：组件拖拽、图表指标、分辨率与背景设置（支持 2D / 3D / 混合三种形态） | [![数据大屏](Documents/系统截图/35-数据大屏.webp)](Documents/系统截图/35-数据大屏.webp)<br>**数据大屏**：大屏卡片与全屏设计入口 |

### 8.7 代码生成器 / AI 知识库 / 通知待办

| | |
|---|---|
| [![代码生成新增](Documents/系统截图/52-代码生成新增.webp)](Documents/系统截图/52-代码生成新增.webp)<br>**代码生成新增**：项目预设、数据源、表/字段配置、输出目录、一键生成 | [![知识库文档](Documents/系统截图/53-知识库文档.webp)](Documents/系统截图/53-知识库文档.webp)<br>**知识库文档**：文档管理抽屉（上传/录入/导入、解析状态与分块数） |
| [![待办事项](Documents/系统截图/36-待办事项.webp)](Documents/系统截图/36-待办事项.webp)<br>**待办事项**：个人待办（类型 / 优先级 / 截止 / 已逾期提醒，独立于审批任务） | [![发布通知](Documents/系统截图/37-发布通知.webp)](Documents/系统截图/37-发布通知.webp)<br>**发布通知**：通知公告编辑与发布 |

> 其余截图（各功能列表页、回收站、项目预设、检索测试、各类日志、文件配额、通知管理/列表等）同样保存在 `Documents/系统截图/`。

## 九、系统特点小结

1. **双版本可对照演进**：同一业务模型分别在 Shiro/SpringBoot3 与 Spring Security/SpringBoot4 上落地，模块划分与接口契约一致，既是可运行系统，也是两套安全体系迁移升级的对照样本。
2. **业务模块开箱即用**：自研审批流引擎（bpmn-js 可视化建模 + 服务节点后端处理器联动）、文件中心（秒传/分片/分享/配额/回收站）、在线协同 Office 文档、报表中心、可视化大屏（2D/3D/混合形态）、接口服务编排与开放分发、AI 知识库 RAG——覆盖中后台常见业务场景。
3. **权限闭环完整**：菜单级动态路由 + 接口级鉴权 + 角色菜单多对多授权，配登录失败锁定（用户名 + IP 双维度）、滑块验证码、密码复杂度策略形成多层安全防护。
4. **账号与人员解耦**：登录凭证（`sys_account`）与人事档案（`md_person` 主数据）分离建模，1 人员可关联 N 账号，职责边界清晰。
5. **工程规范统一**：前后端均有明确的分层约定与可复用抽象（Result/全局异常、useList/通用组件、常量收敛、类型声明完备），两套后端严格同构，改一处必同步另一处。
6. **运维可观测**：操作/登录/接口/生成/定时任务/AI 操作（`log_ai`）日志、在线用户、服务器与 Redis 监控齐备；AI 助手另带每日配额与 `/ai/health` 健康探针；定时任务统一调度（DB CAS 抢占防重复执行、执行台账、失败重试、死信批量重放、耗时统计），通知与审批任务支持 WebSocket 实时触达。
7. **多数据库可移植**：MySQL / MariaDB / PostgreSQL / 达梦 DM8 / SQL Server / Oracle / KingbaseES / H2 八库适配（方言 SPI + 分页方言 + DDL 单一真源生成 + SQL Server/Oracle LIMIT 改写 + Oracle 11g/12c、Kingbase oracle/pg 配置切换），切换仅需 `XC_DB_PROFILE` 一个环境变量；八方言 SQL 由 lint 守卫纳入 CI（详见 [多数据库适配说明](Documents/archive/多数据库适配说明.md)，真库回归待补）。
8. **可扩展的代码生成**：数据源加密托管 + 模板化生成，新增业务模块可低成本产出标准 CRUD（含建表 DDL）。
9. **技术栈新**：新版采用 Spring Boot 4 + Java 25、Vite 8、Vue 3、ant-design-vue 4，适合作为现代 Java/Vue 技术栈的学习与二开底座；旧版则为 JDK 17 保守环境提供兼容选择。
10. **多主题一致体验**：内置经典 / 水墨 / 墨夜 / 科技 / 护眼 / 绛紫 / 暖阳 / 暖夜 8 套主题，注册表单点定义、全局唯一 Provider，侧栏 / 顶栏 / 图表 / ONLYOFFICE 编辑器统一跟随，偏好按账号持久化；大屏与认证页按路由强制专属主题。
