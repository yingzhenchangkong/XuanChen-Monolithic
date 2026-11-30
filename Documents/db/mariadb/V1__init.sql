-- XuanChen 初始化脚本（由 Documents/db/gen_ddl.py 生成，请勿手工修改）
-- 目标数据库：mariadb  |  表数量：75
-- 说明：主键为应用层雪花 ID（varchar(32)），不使用自增/序列；
--       时间由应用层写入；json/长文本统一映射为长文本类型。

CREATE TABLE `ai_config` (
  `config_key` varchar(64) NOT NULL COMMENT '配置键：models / rag.maxResults / rag.minScore / rag.chunkSize / rag.chunkOverlap / webSearch.enabled / webSearch.engines',
  `config_value` longtext NULL COMMENT '配置值：models 为 JSON 数组，其余为标量或逗号分隔字符串',
  `update_by` varchar(64) NULL DEFAULT NULL COMMENT '最后修改人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '最后修改时间',
  PRIMARY KEY (`config_key`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI运行时配置（页面覆盖 application-ai.yml，保存即生效）';

CREATE TABLE `ai_document` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `kb_id` varchar(32) NOT NULL COMMENT '所属知识库id',
  `file_name` varchar(255) NULL DEFAULT NULL COMMENT '文件名',
  `file_id` varchar(64) NULL DEFAULT NULL COMMENT 'MinIO对象id（复用文件中心存储）',
  `file_type` varchar(32) NULL DEFAULT NULL COMMENT '文件类型(pdf/docx/xlsx/txt/md...)',
  `file_size` bigint NULL DEFAULT 0 COMMENT '文件大小(字节)',
  `md5` varchar(32) NULL DEFAULT NULL COMMENT '内容指纹(32位小写MD5,同知识库内容查重用)',
  `status` varchar(16) NULL DEFAULT 'pending' COMMENT '解析状态(pending待解析/parsing解析中/ready就绪/failed失败)',
  `chunk_count` int NULL DEFAULT 0 COMMENT '分块数量',
  `error_msg` varchar(1000) NULL DEFAULT NULL COMMENT '解析失败原因',
  `del_flag` int NULL DEFAULT 0 COMMENT '删除标志(0正常1删除)',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI知识库文档';
CREATE INDEX idx_ai_doc_kb ON `ai_document` (`kb_id`);
CREATE INDEX idx_ai_doc_kb_md5 ON `ai_document` (`kb_id`, `md5`);
CREATE INDEX idx_ai_doc_status ON `ai_document` (`status`);

CREATE TABLE `ai_kb` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `kb_name` varchar(100) NOT NULL COMMENT '知识库名称',
  `kb_desc` varchar(500) NULL DEFAULT NULL COMMENT '知识库描述',
  `embed_model` varchar(64) NULL DEFAULT 'bge-m3' COMMENT '向量化模型（入库时的模型，更换模型需重新向量化）',
  `chunk_size` int NULL DEFAULT 500 COMMENT '分块大小（字符）',
  `chunk_overlap` int NULL DEFAULT 50 COMMENT '分块重叠（字符）',
  `status` int NULL DEFAULT 1 COMMENT '状态(1启用0停用)',
  `visibility` int NULL DEFAULT 1 COMMENT '可见性(1公开-全员可见可用 2私有-仅属主与协作者)',
  `del_flag` int NULL DEFAULT 0 COMMENT '删除标志(0正常1删除)',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI知识库';
CREATE INDEX idx_ai_kb_name ON `ai_kb` (`kb_name`);

CREATE TABLE `ai_kb_collaborator` (
  `id` varchar(32) NOT NULL COMMENT '主键（雪花）',
  `kb_id` varchar(32) NOT NULL COMMENT '知识库id（ai_kb.id）',
  `username` varchar(64) NOT NULL COMMENT '协作者登录名',
  `permission` tinyint(1) NOT NULL DEFAULT 2 COMMENT '协作权限（1=可编辑，2=只读）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建者（知识库属主）',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI知识库协作成员';
CREATE UNIQUE INDEX uk_kb_collab ON `ai_kb_collaborator` (`kb_id`, `username`);
CREATE INDEX idx_kb_collab_user ON `ai_kb_collaborator` (`username`);

CREATE TABLE `ai_kb_snapshot` (
  `id` varchar(32) NOT NULL COMMENT '主键（雪花）',
  `kb_id` varchar(32) NOT NULL COMMENT '所属知识库id（ai_kb.id）',
  `snapshot_name` varchar(100) NULL DEFAULT NULL COMMENT '快照名称',
  `config_json` longtext NULL COMMENT '知识库配置快照(JSON)：名称/描述/向量模型/分块参数/状态/可见性',
  `doc_json` longtext NULL COMMENT '文档清单快照(JSON数组)：fileId/fileName/fileType/md5，不复制文件本体',
  `doc_count` int NULL DEFAULT 0 COMMENT '快照时文档数量',
  `remark` varchar(500) NULL DEFAULT NULL COMMENT '备注',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI知识库快照（配置+文档清单，回滚走重新解析）';
CREATE INDEX idx_ai_kbsnap_kb ON `ai_kb_snapshot` (`kb_id`);

CREATE TABLE `ai_message` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `session_id` varchar(32) NOT NULL COMMENT '所属会话id',
  `role` varchar(16) NOT NULL COMMENT '角色(user用户/assistant助手)',
  `content` longtext NULL COMMENT '消息内容（Markdown）',
  `refs` longtext NULL COMMENT '引用列表（命中的文档名/分块摘要/分块id）',
  `feedback` int NULL DEFAULT 0 COMMENT '用户反馈：0无/1赞/-1踩',
  `input_tokens` int NULL DEFAULT NULL COMMENT '本轮输入token数（Ollama prompt_eval_count）',
  `output_tokens` int NULL DEFAULT NULL COMMENT '本轮输出token数（Ollama eval_count）',
  `first_token_ms` int NULL DEFAULT NULL COMMENT '首token延迟（毫秒，用户消息落库后开始计时）',
  `total_ms` int NULL DEFAULT NULL COMMENT '整轮流式总耗时（毫秒）',
  `model_id` varchar(64) NULL DEFAULT NULL COMMENT '实际使用的对话模型标识',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI问答消息';
CREATE INDEX idx_ai_msg_session ON `ai_message` (`session_id`);

CREATE TABLE `ai_prompt_template` (
  `id` varchar(32) NOT NULL COMMENT '主键（雪花）',
  `template_name` varchar(100) NOT NULL COMMENT '模板名称',
  `template_desc` varchar(500) NULL DEFAULT NULL COMMENT '用途说明',
  `prompt_content` longtext NULL COMMENT '角色设定文本（覆盖系统提示词首段；RAG 引用规则由后端拼接不可覆盖）',
  `is_default` tinyint(1) NULL DEFAULT 0 COMMENT '是否默认(1是0否；全局最多一条，助手未选模板时使用)',
  `status` int NULL DEFAULT 1 COMMENT '状态(1启用0停用)',
  `del_flag` int NULL DEFAULT 0 COMMENT '删除标志(0正常1删除)',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI提示词模板（助手角色设定）';
CREATE INDEX idx_ai_prompt_name ON `ai_prompt_template` (`template_name`);

CREATE TABLE `ai_quota` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `username` varchar(64) NOT NULL COMMENT '用户',
  `quota_date` varchar(10) NOT NULL COMMENT '配额日期（yyyy-MM-dd）',
  `used_count` int NULL DEFAULT 0 COMMENT '当日已用对话次数',
  `limit_count` int NULL DEFAULT 0 COMMENT '当日上限（冗余存储）',
  `rule_scope` varchar(16) NULL DEFAULT NULL COMMENT '额度来源维度：USER/ROLE/DEPT/GLOBAL/ADMIN/YML',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI配额（按用户按日计数）';
CREATE UNIQUE INDEX uk_ai_quota_user_date ON `ai_quota` (`username`, `quota_date`);

CREATE TABLE `ai_quota_rule` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `scope_type` int NOT NULL COMMENT '维度：1=用户 2=角色 3=部门 99=全局',
  `scope_value` varchar(64) NOT NULL COMMENT '对象：username/role_code/dept_code，全局固定GLOBAL',
  `daily_limit` int NULL DEFAULT 0 COMMENT '每日上限，0=不限量',
  `priority` int NULL DEFAULT 0 COMMENT '排序（仅展示，命中取最严格与此无关）',
  `status` tinyint(1) NULL DEFAULT 1 COMMENT '状态（1启用，0停用）',
  `remark` varchar(200) NULL DEFAULT NULL COMMENT '备注',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI差异化配额规则';
CREATE UNIQUE INDEX uk_ai_quota_rule_scope ON `ai_quota_rule` (`scope_type`, `scope_value`);

CREATE TABLE `ai_session` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `user_name` varchar(64) NOT NULL COMMENT '所属用户（关联 sys_user_account.user_name）',
  `title` varchar(100) NULL DEFAULT NULL COMMENT '会话标题（默认取首条提问截断）',
  `kb_ids` longtext NULL COMMENT '会话绑定的知识库id列表',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI问答会话';
CREATE INDEX idx_ai_session_user ON `ai_session` (`user_name`);

-- ----------------------------
-- Table structure for log_ai_web_search
-- ----------------------------
DROP TABLE IF EXISTS `log_ai_web_search`;
CREATE TABLE `log_ai_web_search` (
  `id` varchar(32) NOT NULL COMMENT '主键（雪花ID）',
  `username` varchar(64) NULL COMMENT '操作人',
  `session_id` varchar(32) NULL COMMENT '会话id',
  `question` varchar(500) NULL COMMENT '用户原始问题（截断500字）',
  `search_query` varchar(500) NULL COMMENT 'Query改写后的检索词（截断500字）',
  `trace_id` varchar(64) NULL COMMENT '与app.log对齐的traceId',
  `client_ip` varchar(64) NULL COMMENT '客户端IP',
  `cache_hit` tinyint(1) NULL DEFAULT 0 COMMENT '是否命中内存缓存',
  `success` tinyint(1) NULL DEFAULT 0 COMMENT '本次联网是否拿到结果',
  `result_count` int NULL DEFAULT 0 COMMENT '联网返回的引用条数（裁剪前）',
  `engine_count` int NULL DEFAULT 0 COMMENT '参与的引擎尝试次数',
  `fail_count` int NULL DEFAULT 0 COMMENT '失败的引擎次数',
  `total_ms` int NULL DEFAULT 0 COMMENT '整次检索耗时（毫秒）',
  `error_msg` varchar(500) NULL COMMENT '汇总错误信息（截断500字）',
  `create_time` datetime NULL COMMENT '创建时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI联网搜索审计（主表，一次联网检索一行）';
CREATE INDEX idx_ai_web_search_user_time ON `log_ai_web_search` (`username`, `create_time`);
CREATE INDEX idx_ai_web_search_time ON `log_ai_web_search` (`create_time`);

-- ----------------------------
-- Table structure for log_ai_web_search_attempt
-- ----------------------------
DROP TABLE IF EXISTS `log_ai_web_search_attempt`;
CREATE TABLE `log_ai_web_search_attempt` (
  `id` varchar(32) NOT NULL COMMENT '主键（雪花ID）',
  `log_id` varchar(32) NULL COMMENT '关联主表id',
  `engine` varchar(32) NULL COMMENT '引擎标识（cache命中为-）',
  `status` varchar(20) NULL COMMENT '状态：success/empty/fail/cooldown_skip/cache',
  `http_status` int NULL COMMENT 'HTTP状态码（缓存/熔断跳过为null）',
  `result_count` int NULL DEFAULT 0 COMMENT '该引擎返回条数',
  `cost_ms` int NULL DEFAULT 0 COMMENT '该引擎耗时（毫秒）',
  `error_msg` varchar(500) NULL COMMENT '错误信息（截断500字）',
  `top_urls` longtext NULL COMMENT '脱敏后的Top URL列表（JSON数组字符串）',
  `create_time` datetime NULL COMMENT '创建时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI联网搜索审计明细（每个被引擎尝试一行）';
CREATE INDEX idx_ai_web_search_attempt_log ON `log_ai_web_search_attempt` (`log_id`);
CREATE INDEX idx_ai_web_search_attempt_engine ON `log_ai_web_search_attempt` (`engine`, `create_time`);

CREATE TABLE `api_collect` (
  `id` varchar(32) NOT NULL COMMENT '雪花ID',
  `name` varchar(100) NOT NULL COMMENT '任务名称',
  `api_code` varchar(64) NOT NULL COMMENT '来源接口编码（source_type=api 时须已发布；industrial 时为统计标识标签）',
  `source_type` varchar(16) NOT NULL DEFAULT 'api' COMMENT '采集来源类型（api=接口链路，industrial=工业直采）',
  `protocol_config` varchar(1000) NULL DEFAULT NULL COMMENT '工业协议配置 JSON（industrial 时必填：protocol/endpoint/unitId|rack|slot 等）',
  `cron` varchar(50) NOT NULL COMMENT '采集周期 cron（Spring 6 位格式）',
  `enabled` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否启用（0停用，1启用）',
  `cursor_field` varchar(64) NULL DEFAULT NULL COMMENT '增量游标字段（来源接口按该字段递增取数）',
  `cursor_param` varchar(64) NULL DEFAULT NULL COMMENT '游标入参名（空=同 cursor_field）',
  `cursor_value` varchar(255) NULL DEFAULT NULL COMMENT '游标当前值（成功后按结果最大值推进）',
  `retry_max` int NULL DEFAULT 3 COMMENT '连续失败重试次数（超过后回到正常 cron 节奏）',
  `retry_backoff` int NULL DEFAULT 60 COMMENT '重试退避基数（秒，指数递增，上限1小时）',
  `ttl_days` int NULL DEFAULT 0 COMMENT '采集数据保留天数（0=永久，仅清理 api_data）',
  `last_run_time` datetime NULL DEFAULT NULL COMMENT '上次执行时间',
  `next_run_time` datetime NULL DEFAULT NULL COMMENT '下次执行时间（到点即被调度器扫描执行）',
  `fail_count` int NULL DEFAULT 0 COMMENT '连续失败次数',
  `last_error` varchar(500) NULL DEFAULT NULL COMMENT '最近失败原因',
  `ingest_key` varchar(64) NULL DEFAULT NULL COMMENT '边缘上报密钥（X-Ingest-Key，空=未启用，重置时明文返回一次）',
  `dead_flag` tinyint(1) NULL DEFAULT 0 COMMENT '死信状态（0正常，1死信：连续失败超过重试上限，调度跳过）',
  `dead_time` datetime NULL DEFAULT NULL COMMENT '进入死信时间',
  `remark` varchar(255) NULL DEFAULT NULL COMMENT '备注',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '接口 采集任务';
CREATE INDEX idx_api_collect_next ON `api_collect` (`enabled`, `next_run_time`);
CREATE INDEX idx_api_collect_code ON `api_collect` (`api_code`);

CREATE TABLE `api_consumer` (
  `id` varchar(32) NOT NULL COMMENT '雪花ID',
  `app_key` varchar(64) NOT NULL COMMENT '应用Key（公开标识）',
  `app_secret` varchar(128) NOT NULL COMMENT '应用密钥（用于 HMAC 签名，仅创建/重置时返回一次）',
  `app_name` varchar(100) NOT NULL COMMENT '应用名称',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态（0停用，1启用）',
  `rate_limit` int NULL DEFAULT 60 COMMENT '每分钟最大调用次数（0=不限）',
  `remark` varchar(255) NULL DEFAULT NULL COMMENT '备注',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '接口 开放接入方';
CREATE UNIQUE INDEX uk_consumer_app_key ON `api_consumer` (`app_key`);

CREATE TABLE `api_data` (
  `id` varchar(32) NOT NULL COMMENT '雪花ID',
  `api_code` varchar(64) NOT NULL COMMENT '来源接口编码',
  `data` longtext NULL COMMENT '采集数据JSON',
  `create_time` datetime NULL DEFAULT NULL COMMENT '采集时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '接口 采集数据';
CREATE INDEX idx_open_data_code_time ON `api_data` (`api_code`, `create_time`);

CREATE TABLE `api_grant` (
  `id` varchar(32) NOT NULL COMMENT '雪花ID',
  `app_key` varchar(64) NOT NULL COMMENT '应用Key',
  `api_code` varchar(64) NOT NULL COMMENT '接口编码',
  `expire_time` datetime NULL DEFAULT NULL COMMENT '过期时间（空=永久）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '接口 接入方授权';
CREATE UNIQUE INDEX uk_grant_key_code ON `api_grant` (`app_key`, `api_code`);

CREATE TABLE `api_info` (
  `id` varchar(32) NOT NULL COMMENT '雪花ID',
  `api_code` varchar(64) NOT NULL COMMENT '接口编码（访问路径 /open/api/{api_code}）',
  `api_name` varchar(100) NOT NULL COMMENT '接口名称',
  `api_key` varchar(64) NULL DEFAULT NULL COMMENT '访问密钥（空=免鉴权，非空则请求须带 X-Api-Key 头或 apiKey 参数）',
  `status` tinyint(1) NOT NULL DEFAULT 0 COMMENT '状态（0草稿，1已发布，2已停用）',
  `steps` longtext NULL COMMENT '步骤链配置JSON（数组：sql/http/map/save 四类步骤）',
  `remark` varchar(255) NULL DEFAULT NULL COMMENT '备注',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `cache_ttl` int NULL DEFAULT 0 COMMENT '结果缓存秒数（0=不缓存，仅对外分发路径生效）',
  `alert_users` varchar(500) NULL DEFAULT NULL COMMENT '失败告警用户（登录名，逗号分隔，空=不推送）',
  `response_schema` longtext NULL COMMENT '响应契约（JSON Schema 子集，非空则调用返回硬校验）',
  `mask_fields` varchar(500) NULL DEFAULT NULL COMMENT '敏感字段脱敏路径（逗号分隔，支持点路径与数组穿透）',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '接口 接口定义';
CREATE UNIQUE INDEX uk_api_code ON `api_info` (`api_code`);

CREATE TABLE `api_point` (
  `id` varchar(32) NOT NULL COMMENT '雪花ID',
  `task_id` varchar(32) NOT NULL COMMENT '所属采集任务（api_collect.id）',
  `point_code` varchar(64) NOT NULL COMMENT '位号编码（任务内唯一）',
  `point_name` varchar(100) NULL DEFAULT NULL COMMENT '位号名称',
  `address` varchar(128) NOT NULL COMMENT '协议地址（OPC UA NodeId / Modbus 寄存器 / S7 DB 地址）',
  `field_key` varchar(64) NOT NULL COMMENT '映射到采集行 JSON 的字段名',
  `data_type` varchar(16) NOT NULL DEFAULT 'float' COMMENT '数据类型（bool/int/float/string）',
  `scale` decimal(10,4) NULL DEFAULT 1.0000 COMMENT '线性缩放系数（原始值×scale）',
  `offset` decimal(10,4) NULL DEFAULT 0.0000 COMMENT '线性偏移（结果+offset）',
  `dead_zone` decimal(10,4) NULL DEFAULT NULL COMMENT '死区（与上次值偏差≤dead_zone 跳过上报）',
  `unit` varchar(32) NULL DEFAULT NULL COMMENT '工程单位',
  `enabled` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否启用',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态',
  `create_by` varchar(32) NULL DEFAULT NULL,
  `create_time` datetime NULL DEFAULT NULL,
  `update_by` varchar(32) NULL DEFAULT NULL,
  `update_time` datetime NULL DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '接口 工业采集位号';
CREATE UNIQUE INDEX uk_point_task_code ON `api_point` (`task_id`, `point_code`);
CREATE UNIQUE INDEX uk_point_task_field ON `api_point` (`task_id`, `field_key`);
CREATE INDEX idx_point_task ON `api_point` (`task_id`);

CREATE TABLE `api_schedule` (
  `id` varchar(32) NOT NULL COMMENT '雪花ID',
  `api_code` varchar(64) NOT NULL COMMENT '接口编码',
  `cron` varchar(50) NOT NULL COMMENT 'cron 表达式（Spring 6 位格式）',
  `enabled` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否启用（0停用，1启用）',
  `last_run_time` datetime NULL DEFAULT NULL COMMENT '上次执行时间',
  `next_run_time` datetime NULL DEFAULT NULL COMMENT '下次执行时间（到点即被调度器扫描执行）',
  `remark` varchar(255) NULL DEFAULT NULL COMMENT '备注',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '接口 定时采集配置';
CREATE INDEX idx_open_sched_next ON `api_schedule` (`enabled`, `next_run_time`);
CREATE INDEX idx_open_sched_code ON `api_schedule` (`api_code`);

CREATE TABLE `api_version` (
  `id` varchar(32) NOT NULL COMMENT '雪花ID',
  `api_id` varchar(32) NOT NULL COMMENT '接口ID（api_info.id）',
  `api_code` varchar(64) NOT NULL COMMENT '接口编码',
  `version_no` int NOT NULL COMMENT '版本号（接口内递增）',
  `api_key` varchar(64) NULL DEFAULT NULL COMMENT '快照：访问密钥',
  `steps` longtext NULL COMMENT '快照：步骤链配置',
  `response_schema` longtext NULL COMMENT '快照：响应契约',
  `mask_fields` varchar(500) NULL DEFAULT NULL COMMENT '快照：脱敏字段',
  `change_by` varchar(32) NULL DEFAULT NULL COMMENT '操作人',
  `change_time` datetime NULL DEFAULT NULL COMMENT '操作时间',
  `remark` varchar(255) NULL DEFAULT NULL COMMENT '变更说明（保存前自动快照/回滚前自动快照）',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '接口 配置版本快照';
CREATE INDEX idx_api_version ON `api_version` (`api_id`, `version_no`);

CREATE TABLE `bpm_definition` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `name` varchar(100) NOT NULL COMMENT '流程名称',
  `code` varchar(64) NOT NULL COMMENT '流程编码（唯一）',
  `business_type` varchar(64) NOT NULL COMMENT '业务类型（业务模块接入标识）',
  `version` int NOT NULL DEFAULT 1 COMMENT '当前版本号',
  `status` tinyint(1) NOT NULL DEFAULT 0 COMMENT '状态（0草稿 1启用 2停用）',
  `bpmn_xml` longtext NULL COMMENT 'BPMN 2.0 XML（设计器回显/渲染高亮）',
  `online_form_id` varchar(32) NULL DEFAULT NULL COMMENT '绑定的在线表单ID（可空=不使用在线表单）',
  `remark` varchar(255) NULL DEFAULT NULL COMMENT '备注',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '审批流程定义';
CREATE INDEX idx_bpm_def_code ON `bpm_definition` (`code`);
CREATE INDEX idx_bpm_def_business ON `bpm_definition` (`business_type`);

CREATE TABLE `bpm_delegate` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `user_name` varchar(32) NOT NULL COMMENT '委托人（登录名）',
  `delegate_user_name` varchar(32) NOT NULL COMMENT '被委托人（登录名）',
  `start_time` datetime NULL DEFAULT NULL COMMENT '生效开始时间（空=立即）',
  `end_time` datetime NULL DEFAULT NULL COMMENT '生效结束时间（空=长期）',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态（1启用 0停用）',
  `remark` varchar(255) NULL DEFAULT NULL COMMENT '备注（如请假事由）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '审批委托/代理';
CREATE INDEX idx_bpm_delegate_user ON `bpm_delegate` (`user_name`);

CREATE TABLE `bpm_flow` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `definition_id` varchar(32) NOT NULL COMMENT '流程定义ID',
  `flow_key` varchar(64) NOT NULL COMMENT '连线标识（BPMN id）',
  `from_node_key` varchar(64) NOT NULL COMMENT '源节点标识',
  `to_node_key` varchar(64) NOT NULL COMMENT '目标节点标识',
  `flow_name` varchar(100) NULL DEFAULT NULL COMMENT '连线名称',
  `condition_expr` varchar(500) NULL DEFAULT NULL COMMENT '条件表达式（如 amount > 5000）',
  `is_default` tinyint(1) NULL DEFAULT 0 COMMENT '是否默认流（网关兜底，1是 0否）',
  `sort_no` int NULL DEFAULT NULL COMMENT '排序码',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '审批流程连线';
CREATE INDEX idx_bpm_flow_def ON `bpm_flow` (`definition_id`);

CREATE TABLE `bpm_instance` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `definition_id` varchar(32) NOT NULL COMMENT '流程定义ID',
  `definition_code` varchar(64) NULL DEFAULT NULL COMMENT '流程编码',
  `definition_name` varchar(100) NULL DEFAULT NULL COMMENT '流程名称',
  `version` int NOT NULL DEFAULT 1 COMMENT '发起时的定义版本（展示用）',
  `business_type` varchar(64) NULL DEFAULT NULL COMMENT '业务类型',
  `business_id` varchar(64) NULL DEFAULT NULL COMMENT '业务单据ID',
  `business_summary` varchar(255) NULL DEFAULT NULL COMMENT '业务摘要（列表展示/待办标题）',
  `apply_user` varchar(32) NOT NULL COMMENT '发起人（sys_account.user_name）',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态（1审批中 2通过 3驳回 4撤回）',
  `current_node_key` varchar(64) NULL DEFAULT NULL COMMENT '当前节点标识（多个待处理时为最近推进节点）',
  `form_data` longtext NULL COMMENT '业务表单快照 JSON（条件表达式上下文）',
  `graph_snapshot` longtext NULL COMMENT '图模型快照 JSON（nodes/flows/rules，发起时冻结，在途实例不受定义修改影响）',
  `token_state` varchar(2000) NULL DEFAULT NULL COMMENT '并行网关token状态JSON（active存活数+arrivals汇聚计数，办结后清空）',
  `finish_time` datetime NULL DEFAULT NULL COMMENT '办结时间',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间（=发起时间）',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '审批流程实例';
CREATE INDEX idx_bpm_inst_business ON `bpm_instance` (`business_type`, `business_id`);
CREATE INDEX idx_bpm_inst_apply ON `bpm_instance` (`apply_user`);
CREATE INDEX idx_bpm_inst_status ON `bpm_instance` (`status`);

CREATE TABLE `bpm_node` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `definition_id` varchar(32) NOT NULL COMMENT '流程定义ID',
  `node_key` varchar(64) NOT NULL COMMENT '节点标识（BPMN id）',
  `node_name` varchar(100) NULL DEFAULT NULL COMMENT '节点名称',
  `node_type` tinyint(1) NOT NULL COMMENT '节点类型（1用户任务 2开始 3结束 4排他网关 5抄送 6并行网关 7服务节点）',
  `approval_mode` tinyint(1) NULL DEFAULT NULL COMMENT '审批方式（1或签 2会签，仅用户任务）',
  `sort_no` int NULL DEFAULT NULL COMMENT '排序码',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '审批流程节点';
CREATE INDEX idx_bpm_node_def ON `bpm_node` (`definition_id`);

CREATE TABLE `bpm_node_execution` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `instance_id` varchar(32) NOT NULL COMMENT '流程实例ID',
  `node_key` varchar(64) NOT NULL COMMENT '节点标识（BPMN id）',
  `node_name` varchar(100) NULL DEFAULT NULL COMMENT '节点名称',
  `handler_code` varchar(64) NOT NULL COMMENT '处理器标识（BpmNodeHandler.code）',
  `phase` varchar(16) NOT NULL COMMENT '执行阶段（SERVICE/ON_ENTER/ON_APPROVE/ON_REJECT）',
  `enter_round` int NOT NULL DEFAULT 1 COMMENT '节点轮次（同一节点第几次进入，驳回重入递增）',
  `status` tinyint(1) NOT NULL DEFAULT 0 COMMENT '状态（0待执行 1成功 2失败 3跳过）',
  `params` longtext NULL COMMENT '入参（JSON，已替换变量）',
  `result` longtext NULL COMMENT '出参（JSON）',
  `error` varchar(1000) NULL DEFAULT NULL COMMENT '错误信息',
  `cost_ms` int NULL DEFAULT NULL COMMENT '耗时（毫秒）',
  `retry_count` int NULL DEFAULT 0 COMMENT '重试次数',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建者（操作人）',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '审批流程节点处理器执行记录';
CREATE UNIQUE INDEX uk_bpm_node_execution ON `bpm_node_execution` (`instance_id`, `node_key`, `handler_code`, `phase`, `enter_round`);
CREATE INDEX idx_bpm_node_execution_status ON `bpm_node_execution` (`status`);

CREATE TABLE `bpm_node_rule` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `definition_id` varchar(32) NOT NULL COMMENT '流程定义ID',
  `node_key` varchar(64) NOT NULL COMMENT '节点标识',
  `rule_type` tinyint(1) NOT NULL COMMENT '规则类型（1指定用户 2指定角色 3发起人自选）',
  `rule_value` varchar(500) NULL DEFAULT NULL COMMENT '规则值（用户名逗号分隔/角色编码）',
  `sort_no` int NULL DEFAULT NULL COMMENT '排序码',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '审批节点审批人规则';
CREATE INDEX idx_bpm_rule_def ON `bpm_node_rule` (`definition_id`);

CREATE TABLE `bpm_record` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `instance_id` varchar(32) NOT NULL COMMENT '流程实例ID',
  `node_key` varchar(64) NULL DEFAULT NULL COMMENT '节点标识',
  `node_name` varchar(100) NULL DEFAULT NULL COMMENT '节点名称',
  `operator` varchar(32) NULL DEFAULT NULL COMMENT '操作人（sys_account.user_name）',
  `action` tinyint(1) NOT NULL COMMENT '动作（1提交 2同意 3驳回 4撤回）',
  `opinion` varchar(500) NULL DEFAULT NULL COMMENT '意见',
  `create_time` datetime NULL DEFAULT NULL COMMENT '操作时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '审批记录';
CREATE INDEX idx_bpm_record_inst ON `bpm_record` (`instance_id`);

CREATE TABLE `bpm_task` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `instance_id` varchar(32) NOT NULL COMMENT '流程实例ID',
  `node_key` varchar(64) NOT NULL COMMENT '节点标识',
  `node_name` varchar(100) NULL DEFAULT NULL COMMENT '节点名称',
  `assignee` varchar(32) NOT NULL COMMENT '审批人（sys_account.user_name）',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态（1待处理 2已处理 3已作废）',
  `result` tinyint(1) NULL DEFAULT NULL COMMENT '处理结果（1同意 2驳回）',
  `opinion` varchar(500) NULL DEFAULT NULL COMMENT '审批意见',
  `handle_time` datetime NULL DEFAULT NULL COMMENT '处理时间',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间（=任务生成时间）',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '审批任务';
CREATE INDEX idx_bpm_task_inst ON `bpm_task` (`instance_id`);
CREATE INDEX idx_bpm_task_assignee ON `bpm_task` (`assignee`, `status`);

CREATE TABLE `file_collaborator` (
  `id` varchar(32) NOT NULL COMMENT '主键（雪花）',
  `file_id` varchar(32) NOT NULL COMMENT '文件id（file_info.id）',
  `username` varchar(64) NOT NULL COMMENT '协作者登录名',
  `permission` tinyint(1) NOT NULL DEFAULT 1 COMMENT '协作权限（1=可编辑，2=只读）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建者（文件属主）',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '文件协作成员';
CREATE UNIQUE INDEX uk_file_collab ON `file_collaborator` (`file_id`, `username`);
CREATE INDEX idx_file_collab_user ON `file_collaborator` (`username`);

CREATE TABLE `file_folder` (
  `id` varchar(32) NOT NULL COMMENT '主键（雪花）',
  `folder_name` varchar(128) NOT NULL COMMENT '文件夹名',
  `parent_id` varchar(32) NOT NULL DEFAULT '0' COMMENT '父文件夹id（0=根目录）',
  `username` varchar(64) NOT NULL COMMENT '归属人登录名',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '文件中心文件夹';
CREATE INDEX idx_file_folder_user ON `file_folder` (`username`, `parent_id`);

CREATE TABLE `file_info` (
  `id` varchar(32) NOT NULL COMMENT '主键（雪花）',
  `bucket` varchar(64) NOT NULL COMMENT '存储桶名',
  `object_key` varchar(512) NOT NULL COMMENT '存储键（bizType/yyyyMM/雪花_原名.ext）',
  `original_name` varchar(255) NOT NULL COMMENT '原始文件名',
  `ext` varchar(16) NOT NULL COMMENT '扩展名（小写，jpeg 归一为 jpg）',
  `content_type` varchar(128) NULL DEFAULT NULL COMMENT 'MIME 类型',
  `file_size` bigint NULL DEFAULT NULL COMMENT '文件大小（字节）',
  `storage_type` tinyint(1) NULL DEFAULT 1 COMMENT '存储类型（0本地 1MinIO）',
  `biz_type` varchar(32) NOT NULL DEFAULT 'common' COMMENT '业务类型（avatar/photo/common/convert...）',
  `username` varchar(64) NULL DEFAULT NULL COMMENT '上传人登录名',
  `md5` char(32) NULL DEFAULT NULL COMMENT '内容MD5（二期秒传去重用）',
  `folder_id` varchar(32) NULL DEFAULT NULL COMMENT '文件夹id（file_folder.id，空=根目录）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除=回收站）',
  `delete_time` datetime NULL DEFAULT NULL COMMENT '删除时间（进回收站时记录，超期由定时任务彻底清理）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '文件元数据';
CREATE INDEX idx_file_info_user ON `file_info` (`username`, `create_time`);
CREATE INDEX idx_file_info_biz ON `file_info` (`biz_type`);
CREATE INDEX idx_file_info_md5 ON `file_info` (`md5`);
CREATE INDEX idx_file_info_recycle ON `file_info` (`username`, `delete_time`);
CREATE INDEX idx_file_info_folder ON `file_info` (`username`, `folder_id`);

CREATE TABLE `file_media_transcript` (
  `id` varchar(64) NOT NULL COMMENT '主键（fileId + - + seq）',
  `file_id` varchar(32) NOT NULL COMMENT '文件ID（= file_info.id）',
  `seq` int NOT NULL DEFAULT 0 COMMENT '第几句（从1开始）',
  `start_ms` bigint NOT NULL DEFAULT 0 COMMENT '开始时间（毫秒）',
  `end_ms` bigint NOT NULL DEFAULT 0 COMMENT '结束时间（毫秒）',
  `content` longtext NULL COMMENT '该句转写文本',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '文件音视频转写时间轴';
CREATE INDEX idx_fmt_file ON `file_media_transcript` (`file_id`, `seq`);

CREATE TABLE `file_ocr_text` (
  `id` varchar(32) NOT NULL COMMENT '主键（= file_info.id）',
  `file_name` varchar(255) NULL DEFAULT NULL COMMENT '文件名冗余（列表展示）',
  `username` varchar(64) NULL DEFAULT NULL COMMENT '上传人登录名（权限校验用）',
  `status` varchar(16) NOT NULL DEFAULT 'processing' COMMENT '识别状态：processing/done/failed',
  `ocr_text` longtext NULL COMMENT '识别出的完整文本（done 时有值）',
  `error_msg` varchar(2000) NULL DEFAULT NULL COMMENT '失败原因（截断 2000 字符）',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '文件 OCR 识别文本';
CREATE INDEX idx_file_ocr_user ON `file_ocr_text` (`username`, `create_time`);
CREATE INDEX idx_file_ocr_status ON `file_ocr_text` (`status`);

CREATE TABLE `file_quota` (
  `id` varchar(32) NOT NULL COMMENT '主键（雪花）',
  `username` varchar(64) NOT NULL COMMENT '登录名',
  `quota_bytes` bigint NOT NULL COMMENT '配额上限（字节，0=不限制）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '文件中心用户配额';
CREATE UNIQUE INDEX uk_file_quota_username ON `file_quota` (`username`);

CREATE TABLE `file_share` (
  `id` varchar(32) NOT NULL COMMENT '主键（雪花）',
  `share_no` varchar(32) NOT NULL COMMENT '分享编号（公开链接使用，随机UUID）',
  `file_id` varchar(32) NOT NULL COMMENT '文件id（file_info.id）',
  `username` varchar(64) NOT NULL COMMENT '分享人登录名',
  `share_code` varchar(8) NULL DEFAULT NULL COMMENT '提取码（空=无需提取码）',
  `expire_time` datetime NOT NULL COMMENT '失效时间',
  `visit_count` int NULL DEFAULT 0 COMMENT '下载次数',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '撤销状态（0有效，1已撤销）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '文件共享';
CREATE UNIQUE INDEX uk_file_share_no ON `file_share` (`share_no`);
CREATE INDEX idx_file_share_user ON `file_share` (`username`, `create_time`);
CREATE INDEX idx_file_share_file ON `file_share` (`file_id`);

CREATE TABLE `gantt_link` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `project_id` varchar(32) NOT NULL COMMENT '所属项目（gantt_project.id）',
  `source_task_id` varchar(32) NOT NULL COMMENT '前置任务ID',
  `target_task_id` varchar(32) NOT NULL COMMENT '后置任务ID',
  `link_type` tinyint(1) NOT NULL DEFAULT 0 COMMENT '依赖类型（0完成-开始 1开始-开始 2完成-完成 3开始-完成）',
  `lag` int NOT NULL DEFAULT 0 COMMENT '延迟天数',
  `del_flag` tinyint(1) NOT NULL DEFAULT 0 COMMENT '删除状态（0正常 1已删除）',
  `create_by` varchar(64) NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '甘特任务依赖';
CREATE INDEX idx_gantt_link_project ON `gantt_link` (`project_id`, `del_flag`);
CREATE INDEX idx_gantt_link_pair ON `gantt_link` (`source_task_id`, `target_task_id`);

CREATE TABLE `gantt_project` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `project_code` varchar(64) NOT NULL COMMENT '项目编号',
  `project_name` varchar(200) NOT NULL COMMENT '项目名称',
  `owner_user_name` varchar(64) NOT NULL COMMENT '负责人（sys_account.user_name）',
  `start_date` date NULL DEFAULT NULL COMMENT '计划开始日（yyyy-MM-dd）',
  `end_date` date NULL DEFAULT NULL COMMENT '计划结束日（yyyy-MM-dd）',
  `description` varchar(500) NULL DEFAULT NULL COMMENT '项目说明',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态（1进行中 2已完成 3已归档）',
  `del_flag` tinyint(1) NOT NULL DEFAULT 0 COMMENT '删除状态（0正常 1已删除）',
  `create_by` varchar(64) NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '甘特项目';
CREATE UNIQUE INDEX uk_gantt_project_code ON `gantt_project` (`project_code`);
CREATE INDEX idx_gantt_project_owner ON `gantt_project` (`owner_user_name`);

CREATE TABLE `gantt_task` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `project_id` varchar(32) NOT NULL COMMENT '所属项目（gantt_project.id）',
  `parent_id` varchar(32) NULL DEFAULT NULL COMMENT '父任务ID（树形结构，根为空）',
  `task_name` varchar(200) NOT NULL COMMENT '任务名称',
  `task_type` tinyint(1) NOT NULL DEFAULT 1 COMMENT '类型（1任务 2里程碑 3汇总任务）',
  `start_date` date NOT NULL COMMENT '开始日（yyyy-MM-dd）',
  `end_date` date NOT NULL COMMENT '结束日（yyyy-MM-dd）',
  `duration` int NOT NULL DEFAULT 1 COMMENT '工期（天）',
  `progress` tinyint(1) NOT NULL DEFAULT 0 COMMENT '进度百分比（0-100）',
  `assignee_user_name` varchar(64) NULL DEFAULT NULL COMMENT '负责人（sys_account.user_name）',
  `priority` tinyint(1) NOT NULL DEFAULT 2 COMMENT '优先级（1高 2中 3低）',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '排序号',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态（1正常 2已暂停）',
  `del_flag` tinyint(1) NOT NULL DEFAULT 0 COMMENT '删除状态（0正常 1已删除）',
  `create_by` varchar(64) NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '甘特任务';
CREATE INDEX idx_gantt_task_project ON `gantt_task` (`project_id`, `del_flag`);
CREATE INDEX idx_gantt_task_parent ON `gantt_task` (`parent_id`);
CREATE INDEX idx_gantt_task_assignee ON `gantt_task` (`assignee_user_name`);

CREATE TABLE `gen_project_profile` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `profile_name` varchar(64) NOT NULL COMMENT '预设名称',
  `database_id` varchar(32) NULL DEFAULT NULL COMMENT '默认统一数据源ID（sys_datasource.id）',
  `output_dir` varchar(500) NULL DEFAULT NULL COMMENT '输出目录',
  `backend_rel_path` varchar(200) NULL DEFAULT NULL COMMENT '后端相对路径',
  `frontend_rel_path` varchar(200) NULL DEFAULT NULL COMMENT '前端相对路径',
  `package_name` varchar(100) NULL DEFAULT NULL COMMENT '包名',
  `module_name` varchar(100) NULL DEFAULT NULL COMMENT '模块名',
  `parent_menu_id` varchar(32) NULL DEFAULT '0' COMMENT '上级菜单ID',
  `template` varchar(50) NULL DEFAULT 'crud' COMMENT '生成模板（crud/backend）',
  `order_no` int NULL DEFAULT 0 COMMENT '排序码',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '代码生成 项目预设';

CREATE TABLE `gen_record` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `table_id` varchar(32) NULL DEFAULT NULL COMMENT '表配置ID',
  `table_name` varchar(200) NULL DEFAULT NULL COMMENT '物理表名',
  `table_comment` varchar(500) NULL DEFAULT NULL COMMENT '表注释',
  `module_name` varchar(100) NULL DEFAULT NULL COMMENT '模块名',
  `package_name` varchar(100) NULL DEFAULT NULL COMMENT '包名',
  `generate_type` varchar(20) NULL DEFAULT NULL COMMENT '生成方式（DISK落盘/ZIP下载/PREVIEW预览）',
  `template` varchar(50) NULL DEFAULT NULL COMMENT '使用的模板',
  `file_count` int NULL DEFAULT 0 COMMENT '文件数',
  `file_list` longtext NULL COMMENT '文件清单（换行分隔）',
  `success` tinyint(1) NULL DEFAULT 1 COMMENT '是否成功（1成功，0失败）',
  `message` varchar(1000) NULL DEFAULT NULL COMMENT '结果说明/失败原因',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '操作人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '生成时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '代码生成记录';
CREATE INDEX idx_gen_record_table_id ON `gen_record` (`table_id`);

CREATE TABLE `gen_table` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `database_id` varchar(32) NULL DEFAULT NULL COMMENT '统一数据源ID（sys_datasource.id）',
  `table_name` varchar(200) NULL DEFAULT NULL COMMENT '表名称',
  `if_create_table` tinyint(1) NULL DEFAULT 0 COMMENT '是否创建表（1是：目标库无此表，生成前按字段配置建表；0否）',
  `table_comment` varchar(500) NULL DEFAULT NULL COMMENT '表注释',
  `sub_table_name` varchar(32) NULL DEFAULT NULL COMMENT '关联子表的表名',
  `parent_menu_id` varchar(32) NULL DEFAULT '0' COMMENT '上级菜单ID（menu.sql 挂载位置，0为根）',
  `sub_table_fk_name` varchar(32) NULL DEFAULT NULL COMMENT '子表关联的外键名',
  `template` varchar(200) NULL DEFAULT 'crud' COMMENT '使用的模板（crud 完整 / backend 仅后端）',
  `output_dir` varchar(200) NULL DEFAULT '/' COMMENT '输出目录',
  `backend_rel_path` varchar(300) NULL DEFAULT NULL COMMENT '后端输出相对路径（相对输出目录，空=直接输出到根）',
  `frontend_rel_path` varchar(300) NULL DEFAULT NULL COMMENT '前端输出相对路径（相对输出目录，空=根/vue）',
  `package_name` varchar(100) NULL DEFAULT NULL COMMENT '包名',
  `module_name` varchar(30) NULL DEFAULT NULL COMMENT '模块名',
  `order_no` int NULL DEFAULT NULL COMMENT '排序码',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '状态（1启用，0停用）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT '' COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT '' COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '代码生成 表';

CREATE TABLE `gen_table_column` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `table_id` varchar(32) NULL DEFAULT NULL COMMENT '表ID',
  `column_scope` varchar(10) NOT NULL DEFAULT 'main' COMMENT '字段归属：main主表/sub子表',
  `sub_id` varchar(32) NULL DEFAULT NULL COMMENT '所属子表配置ID（NULL=主表字段）',
  `column_name` varchar(200) NULL DEFAULT NULL COMMENT '字段 名称',
  `column_comment` varchar(500) NULL DEFAULT NULL COMMENT '字段 注释',
  `column_type` varchar(50) NULL DEFAULT NULL COMMENT '字段 类型',
  `column_length` int NULL DEFAULT NULL COMMENT '字段 长度',
  `column_scale` int NULL DEFAULT NULL COMMENT '字段 小数点',
  `column_default` varchar(100) NULL DEFAULT NULL COMMENT '字段 默认值',
  `column_is_pk` tinyint(1) NULL DEFAULT NULL COMMENT '字段 是否主键',
  `column_is_nullable` tinyint(1) NULL DEFAULT NULL COMMENT '字段 是否允许为NULL',
  `ui_is_query` tinyint(1) NULL DEFAULT NULL COMMENT '界面 是否查询字段',
  `ui_query_type` varchar(20) NULL DEFAULT NULL COMMENT '界面 查询方式',
  `ui_is_edit` tinyint(1) NULL DEFAULT NULL COMMENT '界面 是否编辑字段',
  `ui_is_required` tinyint(1) NULL DEFAULT NULL COMMENT '界面 是否必填字段',
  `ui_edit_type` varchar(20) NULL DEFAULT NULL COMMENT '界面 编辑方式',
  `ui_dict_code` varchar(100) NULL DEFAULT NULL COMMENT '界面 字典编码（选择类控件）',
  `ui_is_list` tinyint(1) NULL DEFAULT NULL COMMENT '界面 是否列表字段',
  `order_no` int NULL DEFAULT NULL COMMENT '排序码',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '状态（1启用，0停用）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT '' COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT '' COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '代码生成 列';

CREATE TABLE `gen_table_sub` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `table_id` varchar(32) NOT NULL COMMENT '主表配置ID（gen_table.id）',
  `sub_table_name` varchar(64) NOT NULL COMMENT '子表物理表名',
  `sub_fk_name` varchar(64) NOT NULL COMMENT '子表关联主表的外键列',
  `sub_comment` varchar(255) NULL DEFAULT NULL COMMENT '子表标题（留空取物理表注释）',
  `order_no` int NULL DEFAULT 0 COMMENT '排序码（决定页面里子表的展示顺序）',
  `status` tinyint(1) NULL DEFAULT 1 COMMENT '状态（1启用，0停用）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT '' COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT '' COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '代码生成 子表配置';
CREATE INDEX idx_table_id ON `gen_table_sub` (`table_id`);

CREATE TABLE `log_ai` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `username` varchar(64) NULL DEFAULT NULL COMMENT '操作人',
  `action` varchar(32) NULL DEFAULT NULL COMMENT '动作：chat/doc_upload/doc_text/doc_import/doc_parse/doc_reparse/doc_delete/feedback',
  `module` varchar(32) NULL DEFAULT NULL COMMENT '模块：ai-chat/ai-kb',
  `biz_id` varchar(32) NULL DEFAULT NULL COMMENT '业务id：sessionId/docId',
  `detail` varchar(500) NULL DEFAULT NULL COMMENT '详情（问题/文件名等，已截断）',
  `ip` varchar(64) NULL DEFAULT NULL COMMENT '客户端IP',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '日志 AI';
CREATE INDEX idx_log_ai_user ON `log_ai` (`username`);
CREATE INDEX idx_log_ai_action ON `log_ai` (`action`);

CREATE TABLE `log_api` (
  `id` varchar(32) NOT NULL COMMENT '雪花ID',
  `api_code` varchar(64) NOT NULL COMMENT '接口编码',
  `app_key` varchar(64) NULL DEFAULT NULL COMMENT '调用方应用Key（开放平台接入方，空=站内调用）',
  `trigger_type` tinyint(1) NOT NULL DEFAULT 1 COMMENT '触发方式（1手动调用，2定时采集，3测试运行）',
  `success` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否成功（0失败，1成功）',
  `cost_ms` int NULL DEFAULT NULL COMMENT '耗时（毫秒）',
  `error_msg` varchar(500) NULL DEFAULT NULL COMMENT '失败原因',
  `create_time` datetime NULL DEFAULT NULL COMMENT '调用时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '日志 接口';
CREATE INDEX idx_open_log_code_time ON `log_api` (`api_code`, `create_time`);
CREATE INDEX idx_log_api_time ON `log_api` (`create_time`);

CREATE TABLE `log_job` (
  `id` varchar(32) NOT NULL,
  `job_id` varchar(32) NOT NULL,
  `job_code` varchar(64) NOT NULL,
  `instance_id` varchar(64) NOT NULL COMMENT '执行实例标识（IP:port:uuid）',
  `trigger_type` tinyint(1) NOT NULL COMMENT '1定时 2手动 3重试',
  `retry_times` int NOT NULL DEFAULT 0,
  `start_time` datetime NOT NULL,
  `end_time` datetime NULL DEFAULT NULL,
  `duration_ms` bigint NULL DEFAULT NULL,
  `status` tinyint(1) NOT NULL COMMENT '0运行中 1成功 2失败 3超时 4跳过(未抢到锁)',
  `error_msg` longtext NULL COMMENT '错误摘要 + 堆栈（截断 2000 字）',
  `create_time` datetime NULL DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '日志 统一任务调度';
CREATE INDEX idx_log_job_time ON `log_job` (`job_code`, `start_time`);
CREATE INDEX idx_log_job_status ON `log_job` (`status`, `start_time`);

CREATE TABLE `log_login` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `user_name` varchar(32) NOT NULL COMMENT '用户名',
  `login_time` datetime NULL DEFAULT NULL COMMENT '登录时间',
  `ip_address` varchar(50) NULL DEFAULT NULL COMMENT '登录IP地址',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '登录状态(0失败1成功)',
  `description` longtext NULL COMMENT '描述信息',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '日志 登录';
CREATE INDEX idx_log_login_user_time ON `log_login` (`user_name`, `login_time`);
CREATE INDEX idx_log_login_status_time ON `log_login` (`status`, `login_time`);

CREATE TABLE `log_operation` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `user_name` varchar(32) NOT NULL COMMENT '操作用户',
  `module` varchar(20) NULL DEFAULT NULL COMMENT '模块',
  `ip_address` varchar(50) NULL DEFAULT NULL COMMENT 'IP地址',
  `operation_time` datetime NULL DEFAULT NULL COMMENT '操作时间',
  `operation_type` varchar(20) NULL DEFAULT NULL COMMENT '操作类型（如：新增、修改、删除等）',
  `request_url` varchar(255) NULL DEFAULT NULL COMMENT '请求URL',
  `request_params` longtext NULL COMMENT '请求参数',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '操作状态(0失败1成功)',
  `description` longtext NULL COMMENT '操作描述',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '日志 操作';
CREATE INDEX idx_log_operation_user_time ON `log_operation` (`user_name`, `operation_time`);
CREATE INDEX idx_log_operation_time ON `log_operation` (`operation_time`);

CREATE TABLE `md_dept` (
  `id` varchar(32) NOT NULL COMMENT '部门ID',
  `dept_code` varchar(255) NULL DEFAULT NULL COMMENT '部门编码',
  `parent_dept_code` varchar(32) NULL DEFAULT NULL COMMENT '父部门编码',
  `dept_name` varchar(50) NULL DEFAULT NULL COMMENT '部门名称',
  `is_leaf` tinyint(1) NULL DEFAULT NULL COMMENT '是否叶子节点（1是，0不是）',
  `order_no` int NULL DEFAULT NULL COMMENT '排序码',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '状态（1启用，0停用）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `leader_user` varchar(64) NULL DEFAULT NULL COMMENT '部门负责人（sys_account.user_name 登录名，可空）',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '主数据 部门';

CREATE TABLE `md_person` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `real_name` varchar(50) NULL DEFAULT NULL COMMENT '真实姓名',
  `id_card` char(18) NULL DEFAULT NULL COMMENT '身份证号',
  `birthday` date NULL DEFAULT NULL COMMENT '出生日期',
  `nation` varchar(20) NULL DEFAULT NULL COMMENT '民族',
  `address` varchar(255) NULL DEFAULT NULL COMMENT '户籍 / 常住地址',
  `native_place` varchar(100) NULL DEFAULT NULL COMMENT '籍贯',
  `gender` tinyint(1) NULL DEFAULT NULL COMMENT '性别：1男2女',
  `marital_status` tinyint(1) NULL DEFAULT NULL COMMENT '婚姻状况：1未婚2已婚3离异4丧偶',
  `education` tinyint(1) NULL DEFAULT NULL COMMENT '学历:1小学2初中3高中4大专5本科6研究生',
  `person_code` varchar(30) NULL DEFAULT NULL COMMENT '人员编码',
  `photo` varchar(255) NULL DEFAULT NULL COMMENT '人员照片',
  `mobile` varchar(11) NULL DEFAULT NULL COMMENT '手机号（档案联系方式）',
  `emergency_contact` varchar(20) NULL DEFAULT NULL COMMENT '紧急联系人',
  `emergency_phone` varchar(11) NULL DEFAULT NULL COMMENT '紧急联系电话',
  `email` varchar(50) NULL DEFAULT NULL COMMENT '邮箱（档案联系方式）',
  `entry_date` date NULL DEFAULT NULL COMMENT '入职日期',
  `leave_date` date NULL DEFAULT NULL COMMENT '离职日期',
  `person_type` tinyint(1) NULL DEFAULT NULL COMMENT '人员类型：1正式员工2外协3临时人员',
  `order_no` int NULL DEFAULT NULL COMMENT '排序码',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '状态（1在职2试用3离职4退休）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '主数据 人员';

CREATE TABLE `md_person_dept` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `person_id` varchar(32) NULL DEFAULT NULL COMMENT '人员ID',
  `dept_id` varchar(32) NULL DEFAULT NULL COMMENT '部门ID',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '主数据 人员 部门 关系表';

CREATE TABLE `md_person_post` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `person_id` varchar(32) NULL DEFAULT NULL COMMENT '人员ID',
  `post_id` varchar(32) NULL DEFAULT NULL COMMENT '岗位ID',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '主数据 人员 岗位 关系表';

CREATE TABLE `md_post` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `post_code` varchar(50) NOT NULL COMMENT '岗位编码',
  `post_name` varchar(50) NOT NULL COMMENT '岗位名称',
  `post_description` varchar(100) NULL DEFAULT NULL COMMENT '岗位描述',
  `order_no` int NULL DEFAULT NULL COMMENT '排序码',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '状态（1启用，0停用）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '主数据 岗位';

CREATE TABLE `online_diagram` (
  `id` varchar(32) NOT NULL COMMENT '雪花ID',
  `doc_name` varchar(100) NOT NULL COMMENT '文档名称',
  `snapshot` longtext NULL COMMENT '流程图快照JSON（AntV X6 graph.toJSON）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '在线文档-流程图架构图';
CREATE INDEX idx_online_dg_user ON `online_diagram` (`create_by`, `update_time`);

CREATE TABLE `online_form` (
  `id` varchar(32) NOT NULL COMMENT '雪花ID',
  `form_name` varchar(100) NOT NULL COMMENT '表单名称',
  `remark` varchar(255) NULL DEFAULT NULL COMMENT '备注',
  `schema_json` longtext NULL COMMENT '表单设计JSON（字段列表：type/label/key/placeholder/required/options）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '在线表单（流程审批，可被流程定义绑定）';
CREATE INDEX idx_online_form_user ON `online_form` (`create_by`, `update_time`);

CREATE TABLE `online_mindmap` (
  `id` varchar(32) NOT NULL COMMENT '雪花ID',
  `doc_name` varchar(100) NOT NULL COMMENT '文档名称',
  `snapshot` longtext NULL COMMENT '思维导图快照JSON（simple-mind-map getData）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '在线文档-思维导图';
CREATE INDEX idx_online_mm_user ON `online_mindmap` (`create_by`, `update_time`);

CREATE TABLE `rpt_dataset` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `template_id` varchar(32) NOT NULL COMMENT '所属模板ID（设计整体在「模板设计」，数据集随模板复用）',
  `ds_id` varchar(32) NULL DEFAULT NULL COMMENT '引用数据源ID（为空=使用系统主库）',
  `dataset_code` varchar(64) NOT NULL COMMENT '数据集编码（模板内唯一）',
  `dataset_name` varchar(100) NOT NULL COMMENT '数据集名称',
  `sql_text` longtext NOT NULL COMMENT '查询 SQL（仅 SELECT，执行前经 SqlGuard 校验）',
  `params_json` longtext NULL COMMENT '参数定义 JSON 数组',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '报表数据集';
CREATE INDEX idx_rpt_dataset_template ON `rpt_dataset` (`template_id`);

CREATE TABLE `rpt_report` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `report_code` varchar(64) NOT NULL COMMENT '报表编码（查看页路由用，全库唯一）',
  `report_name` varchar(100) NOT NULL COMMENT '报表名称',
  `report_type` char(1) NULL DEFAULT '1' COMMENT '报表类型（1明细表 2汇总表 3自由格式）',
  `template_id` varchar(32) NULL DEFAULT NULL COMMENT '来源模板ID（新增时选择，创建时复制模板快照，之后解耦）',
  `config_json` longtext NULL COMMENT '报表配置 JSON（Univer snapshot + 参数定义 + 单元格绑定）',
  `status` tinyint(1) NULL DEFAULT 0 COMMENT '状态（0草稿 1已发布 2停用）',
  `publish_time` datetime NULL DEFAULT NULL COMMENT '发布时间',
  `remark` varchar(255) NULL DEFAULT NULL COMMENT '备注',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '报表主表';
CREATE INDEX idx_rpt_report_code ON `rpt_report` (`report_code`);
CREATE INDEX idx_rpt_report_template ON `rpt_report` (`template_id`);

CREATE TABLE `rpt_template` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `template_code` varchar(64) NOT NULL COMMENT '模板编码（全库唯一）',
  `template_name` varchar(100) NOT NULL COMMENT '模板名称',
  `template_type` char(1) NULL DEFAULT '1' COMMENT '模板类型（1明细表 2汇总表 3自由格式）',
  `config_json` longtext NULL COMMENT '模板配置 JSON（Univer snapshot + 参数定义 + 单元格绑定）',
  `status` tinyint(1) NULL DEFAULT 1 COMMENT '状态（1启用 0停用）',
  `remark` varchar(255) NULL DEFAULT NULL COMMENT '备注',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '报表模板';
CREATE UNIQUE INDEX uk_rpt_template_code ON `rpt_template` (`template_code`);

CREATE TABLE `sys_account` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `person_id` varchar(32) NULL DEFAULT NULL COMMENT '人员ID',
  `user_name` varchar(32) NOT NULL COMMENT '用户名（登录名）',
  `nick_name` varchar(50) NULL DEFAULT NULL COMMENT '昵称（系统内展示名）',
  `avatar` varchar(255) NULL DEFAULT NULL COMMENT '头像',
  `mobile` varchar(11) NULL DEFAULT NULL COMMENT '手机号（登录凭证/短信验证）',
  `email` varchar(50) NULL DEFAULT NULL COMMENT '邮箱（找回密码/通知）',
  `password` varchar(128) NOT NULL COMMENT '密码',
  `pwd_reset_required` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否要求下次登录修改密码（1是0否）',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '账号状态（1正常2冻结）',
  `order_no` int NULL DEFAULT NULL COMMENT '排序码',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `theme` varchar(32) NULL DEFAULT NULL COMMENT '界面主题偏好（classic/ink/inkDark/tech，空值按 classic 处理）',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户账号表';

CREATE TABLE `sys_account_role` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `account_id` varchar(32) NULL DEFAULT NULL COMMENT '账号ID',
  `role_id` varchar(32) NULL DEFAULT NULL COMMENT '角色ID',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '账号角色关系表';

CREATE TABLE `sys_config` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `config_name` varchar(50) NOT NULL COMMENT '参数名称',
  `config_description` varchar(100) NULL DEFAULT NULL COMMENT '参数描述',
  `config_key` varchar(100) NULL DEFAULT NULL COMMENT '参数键名',
  `config_value` varchar(100) NULL DEFAULT NULL COMMENT '参数键值',
  `config_type` tinyint(1) NULL DEFAULT NULL COMMENT '参数类型(1系统2业务)',
  `order_no` int NULL DEFAULT NULL COMMENT '排序码',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '状态（1启用，0停用）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '参数配置表';

CREATE TABLE `sys_datasource` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `ds_name` varchar(100) NOT NULL COMMENT '数据源名称',
  `ds_type` varchar(20) NOT NULL COMMENT '数据源类型（mysql/mariadb/postgresql/oracle/sqlserver/dm/kingbase/h2）',
  `jdbc_url` varchar(500) NOT NULL COMMENT 'JDBC 连接串（支持 mysql/mariadb/postgresql/oracle/sqlserver/dm/kingbase/h2 协议）',
  `username` varchar(100) NULL DEFAULT NULL COMMENT '用户名',
  `password` varchar(500) NULL DEFAULT NULL COMMENT '密码（AES/GCM 加密存储，密钥 xuanchen.sys.encrypt-key）',
  `status` tinyint(1) NULL DEFAULT 1 COMMENT '状态（1启用 0停用）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '统一数据源（报表/API/大屏/代码生成共用）';

CREATE TABLE `sys_dict` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `dict_code` varchar(100) NOT NULL COMMENT '字典编码',
  `dict_name` varchar(100) NOT NULL COMMENT '字典名称',
  `order_no` int NULL DEFAULT NULL COMMENT '排序码',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '状态（1启用，0停用）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '字典表';

CREATE TABLE `sys_dict_item` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `dict_code` varchar(32) NOT NULL COMMENT '字典编码',
  `dict_item_text` varchar(100) NOT NULL COMMENT '字典文本',
  `dict_item_value` varchar(100) NOT NULL COMMENT '字典值',
  `order_no` int NULL DEFAULT NULL COMMENT '排序码',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '状态（1启用，0停用）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `color` varchar(32) NULL DEFAULT NULL COMMENT '标签颜色（ant-design-vue 预设色名，如 green/blue/volcano/default）',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '字典明细表';

CREATE TABLE `sys_job` (
  `id` varchar(32) NOT NULL COMMENT '雪花ID',
  `job_code` varchar(64) NOT NULL COMMENT '任务编码（唯一，如 fileClean / noticePublish）',
  `job_name` varchar(100) NOT NULL COMMENT '任务名称',
  `job_group` varchar(32) NOT NULL DEFAULT 'system' COMMENT '分组：system/business/file/api/cache',
  `job_type` tinyint(1) NOT NULL DEFAULT 1 COMMENT '1系统运维任务 2业务配置任务',
  `handler` varchar(128) NOT NULL COMMENT 'JobHandler SPI code，或 Spring bean 名',
  `params` varchar(1000) NULL DEFAULT NULL COMMENT '任务参数 JSON（如 {\"taskId\":\"...\"}）',
  `cron` varchar(50) NULL DEFAULT NULL COMMENT 'Spring 6 位 cron；与 fixed_delay_ms 二选一',
  `fixed_delay_ms` bigint NULL DEFAULT NULL COMMENT '固定间隔（毫秒）；cron 为空时生效',
  `enabled` tinyint(1) NOT NULL DEFAULT 1 COMMENT '0停用 1启用',
  `allow_concurrent` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否允许同任务并发（默认否）',
  `lock_ttl_seconds` int NOT NULL DEFAULT 300 COMMENT '分布式锁 TTL',
  `timeout_seconds` int NOT NULL DEFAULT 300 COMMENT '单次执行超时',
  `retry_max` int NOT NULL DEFAULT 3 COMMENT '连续失败重试上限',
  `retry_backoff_seconds` int NOT NULL DEFAULT 60 COMMENT '退避基数（指数，上限 1h）',
  `misfire_policy` tinyint(1) NOT NULL DEFAULT 1 COMMENT '1立即补跑 2跳过本次 3按最后时间顺延',
  `next_run_time` datetime NULL DEFAULT NULL COMMENT '下次执行时间（NULL=尽快）',
  `last_run_time` datetime NULL DEFAULT NULL,
  `last_status` tinyint(1) NULL DEFAULT NULL COMMENT '1成功 2失败 3超时 4跳过',
  `last_duration_ms` bigint NULL DEFAULT NULL,
  `last_error` varchar(500) NULL DEFAULT NULL,
  `fail_count` int NOT NULL DEFAULT 0,
  `dead_flag` tinyint(1) NOT NULL DEFAULT 0 COMMENT '1死信（调度跳过，需手动恢复）',
  `dead_time` datetime NULL DEFAULT NULL,
  `owner` varchar(64) NULL DEFAULT NULL COMMENT '负责人（告警接收人）',
  `remark` varchar(255) NULL DEFAULT NULL,
  `del_flag` tinyint(1) NULL DEFAULT 0,
  `create_by` varchar(32) NULL DEFAULT NULL,
  `create_time` datetime NULL DEFAULT NULL,
  `update_by` varchar(32) NULL DEFAULT NULL,
  `update_time` datetime NULL DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '统一任务调度';
CREATE UNIQUE INDEX uk_sys_job_code ON `sys_job` (`job_code`);
CREATE INDEX idx_sys_job_next ON `sys_job` (`enabled`, `dead_flag`, `next_run_time`);

CREATE TABLE `sys_menu` (
  `id` varchar(32) NOT NULL COMMENT '菜单ID',
  `parent_id` varchar(32) NULL DEFAULT NULL COMMENT '父菜单ID',
  `path` varchar(255) NULL DEFAULT NULL COMMENT '路由地址',
  `name` varchar(50) NULL DEFAULT NULL COMMENT '路由名称',
  `component` varchar(255) NULL DEFAULT NULL COMMENT '组件路径',
  `perms` varchar(100) NULL DEFAULT NULL COMMENT '权限标识',
  `title` varchar(50) NULL DEFAULT NULL COMMENT '标题',
  `icon` varchar(100) NULL DEFAULT NULL COMMENT '菜单图标',
  `menu_type` char(1) NULL DEFAULT NULL COMMENT '菜单类型（M目录 C菜单 F按钮）',
  `is_leaf` tinyint(1) NULL DEFAULT NULL COMMENT '是否叶子节点（1是，0不是）',
  `order_no` int NULL DEFAULT NULL COMMENT '排序码',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '状态（1启用，0停用）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '菜单权限表';

CREATE TABLE `sys_notice` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `title` varchar(100) NULL DEFAULT NULL COMMENT '通知标题',
  `content` longtext NULL COMMENT '兼容列：服务端派生的净化 HTML',
  `content_json` longtext NULL COMMENT '权威副本：schema v1 的 Tiptap JSON',
  `content_text` varchar(500) NULL DEFAULT NULL COMMENT '纯文本摘要：列表/检索，服务端派生',
  `content_format` tinyint(1) NOT NULL DEFAULT 1 COMMENT '1=存量 Quill HTML 2=Tiptap JSON',
  `publish_type` tinyint(1) NOT NULL DEFAULT 1 COMMENT '发布方式(1立即发布 2定时发布)',
  `publish_time` datetime NULL DEFAULT NULL COMMENT '定时发布时间（publish_type=2 时必填）',
  `status` int NULL DEFAULT 1 COMMENT '状态(0待发布 1已发布 2已撤销 3已取消定时)',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '通知表';
CREATE INDEX idx_notice_schedule ON `sys_notice` (`status`, `publish_time`);

CREATE TABLE `sys_notice_status` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `notice_id` varchar(32) NULL DEFAULT NULL COMMENT '通知编码',
  `user_id` varchar(32) NULL DEFAULT NULL COMMENT '用户',
  `read_status` tinyint(1) NULL DEFAULT 0 COMMENT '是否已读(0未读1已读)',
  `read_time` datetime NULL DEFAULT NULL COMMENT '阅读时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '通知 阅读状态表';
CREATE INDEX idx_notice_status_notice ON `sys_notice_status` (`notice_id`);
CREATE INDEX idx_notice_status_user ON `sys_notice_status` (`user_id`, `read_status`);

CREATE TABLE `sys_notice_target` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `notice_id` varchar(32) NOT NULL COMMENT '通知ID',
  `target_type` tinyint(1) NOT NULL COMMENT '范围类型(1全部人员 2部门 3角色 4人员)',
  `target_id` varchar(64) NULL DEFAULT NULL COMMENT '部门编码 / 角色ID / 登录名；全部人员为 NULL',
  `target_name` varchar(200) NULL DEFAULT NULL COMMENT '范围显示名（发布时快照）',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '通知 接收范围表';
CREATE INDEX idx_notice_target_notice ON `sys_notice_target` (`notice_id`);

CREATE TABLE `sys_role` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `role_code` varchar(50) NOT NULL COMMENT '角色编码',
  `role_name` varchar(50) NOT NULL COMMENT '角色名称',
  `role_description` varchar(100) NULL DEFAULT NULL COMMENT '角色描述',
  `order_no` int NULL DEFAULT NULL COMMENT '排序码',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '状态（1启用，0停用）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '角色表';

CREATE TABLE `sys_role_menu` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `role_id` varchar(32) NULL DEFAULT NULL COMMENT '角色ID',
  `menu_id` varchar(32) NULL DEFAULT NULL COMMENT '权限ID',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '角色权限关系表';

CREATE TABLE `sys_todo` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `user_name` varchar(64) NOT NULL COMMENT '所属用户（sys_account.user_name）',
  `title` varchar(200) NOT NULL COMMENT '待办事项',
  `todo_type` varchar(32) NULL DEFAULT NULL COMMENT '待办类型（字典 todo_type，接口层必填，历史数据可为空）',
  `priority` tinyint(1) NOT NULL DEFAULT 2 COMMENT '优先级（1高 2中 3低）',
  `due_date` datetime NULL DEFAULT NULL COMMENT '截止时间',
  `status` tinyint(1) NOT NULL DEFAULT 0 COMMENT '状态（0待办 1完成）',
  `finish_time` datetime NULL DEFAULT NULL COMMENT '完成时间',
  `create_by` varchar(64) NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '系统待办';
CREATE INDEX idx_sys_todo_user_status ON `sys_todo` (`user_name`, `status`);
CREATE INDEX idx_sys_todo_user_type ON `sys_todo` (`user_name`, `todo_type`);
CREATE INDEX idx_sys_todo_due_date ON `sys_todo` (`due_date`);

CREATE TABLE `sys_user_shortcut` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `user_name` varchar(64) NOT NULL COMMENT '所属用户（sys_account.user_name）',
  `menu_id` varchar(32) NOT NULL COMMENT '菜单 id（sys_menu.id）',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '排序号（展示顺序）',
  `create_by` varchar(64) NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户自定义快捷菜单';
CREATE UNIQUE INDEX uk_sys_user_shortcut_user_menu ON `sys_user_shortcut` (`user_name`, `menu_id`);
CREATE INDEX idx_sys_user_shortcut_user_sort ON `sys_user_shortcut` (`user_name`, `sort_no`);

CREATE TABLE `vis_dataset` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `screen_id` varchar(32) NOT NULL COMMENT '所属大屏ID',
  `dataset_key` varchar(64) NOT NULL COMMENT '数据集编码（同一大屏内唯一，组件按它引用）',
  `dataset_name` varchar(100) NOT NULL COMMENT '数据集名称',
  `sql_text` longtext NOT NULL COMMENT '查询 SQL（只允许单条 SELECT，服务端做安全校验）',
  `ds_id` varchar(32) NULL DEFAULT NULL COMMENT '外部数据源ID（为空=系统主库；其他值=sys_datasource.id）',
  `remark` varchar(255) NULL DEFAULT NULL COMMENT '备注',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '大屏数据集';
CREATE INDEX idx_vis_dataset_screen ON `vis_dataset` (`screen_id`);
CREATE INDEX idx_vis_dataset_key ON `vis_dataset` (`screen_id`, `dataset_key`);

CREATE TABLE `vis_screen` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `screen_code` varchar(64) NOT NULL COMMENT '大屏编码（展示页路由用，全库唯一）',
  `screen_name` varchar(100) NOT NULL COMMENT '大屏名称',
  `config_json` longtext NULL COMMENT '大屏配置 JSON（画布 + 组件布局/样式/数据映射）',
  `thumbnail` varchar(255) NULL DEFAULT NULL COMMENT '缩略图（相对路径，列表/画廊展示用）',
  `status` tinyint(1) NULL DEFAULT 0 COMMENT '状态（0草稿 1已发布 2停用）',
  `is_home` tinyint(1) NOT NULL DEFAULT 0 COMMENT '大屏首页标记（0否 1是，全局仅一张）',
  `publish_time` datetime NULL DEFAULT NULL COMMENT '发布时间',
  `remark` varchar(255) NULL DEFAULT NULL COMMENT '备注',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `screen_type` tinyint(1) NOT NULL DEFAULT 0 COMMENT '大屏类型（0二维 1三维 2混合；由 config_json 的 mode 派生）',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '数据大屏';
CREATE INDEX idx_vis_screen_code ON `vis_screen` (`screen_code`);
CREATE INDEX idx_vis_screen_status ON `vis_screen` (`status`);
