-- XuanChen 初始化脚本（由 Documents/db/gen_ddl.py 生成，请勿手工修改）
-- 目标数据库：postgresql  |  表数量：75
-- 说明：主键为应用层雪花 ID（varchar(32)），不使用自增/序列；
--       时间由应用层写入；json/长文本统一映射为长文本类型。

CREATE TABLE ai_config (
  config_key varchar(64) NOT NULL,
  config_value text NULL,
  update_by varchar(64) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (config_key)
);
COMMENT ON TABLE ai_config IS 'AI运行时配置（页面覆盖 application-ai.yml，保存即生效）';
COMMENT ON COLUMN ai_config.config_key IS '配置键：models / rag.maxResults / rag.minScore / rag.chunkSize / rag.chunkOverlap / webSearch.enabled / webSearch.engines';
COMMENT ON COLUMN ai_config.config_value IS '配置值：models 为 JSON 数组，其余为标量或逗号分隔字符串';
COMMENT ON COLUMN ai_config.update_by IS '最后修改人';
COMMENT ON COLUMN ai_config.update_time IS '最后修改时间';

CREATE TABLE ai_document (
  id varchar(32) NOT NULL,
  kb_id varchar(32) NOT NULL,
  file_name varchar(255) NULL DEFAULT NULL,
  file_id varchar(64) NULL DEFAULT NULL,
  file_type varchar(32) NULL DEFAULT NULL,
  file_size bigint NULL DEFAULT 0,
  md5 varchar(32) NULL DEFAULT NULL,
  status varchar(16) NULL DEFAULT 'pending',
  chunk_count integer NULL DEFAULT 0,
  error_msg varchar(1000) NULL DEFAULT NULL,
  del_flag integer NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE ai_document IS 'AI知识库文档';
COMMENT ON COLUMN ai_document.id IS '主键';
COMMENT ON COLUMN ai_document.kb_id IS '所属知识库id';
COMMENT ON COLUMN ai_document.file_name IS '文件名';
COMMENT ON COLUMN ai_document.file_id IS 'MinIO对象id（复用文件中心存储）';
COMMENT ON COLUMN ai_document.file_type IS '文件类型(pdf/docx/xlsx/txt/md...)';
COMMENT ON COLUMN ai_document.file_size IS '文件大小(字节)';
COMMENT ON COLUMN ai_document.md5 IS '内容指纹(32位小写MD5,同知识库内容查重用)';
COMMENT ON COLUMN ai_document.status IS '解析状态(pending待解析/parsing解析中/ready就绪/failed失败)';
COMMENT ON COLUMN ai_document.chunk_count IS '分块数量';
COMMENT ON COLUMN ai_document.error_msg IS '解析失败原因';
COMMENT ON COLUMN ai_document.del_flag IS '删除标志(0正常1删除)';
COMMENT ON COLUMN ai_document.create_by IS '创建人';
COMMENT ON COLUMN ai_document.create_time IS '创建时间';
COMMENT ON COLUMN ai_document.update_by IS '更新人';
COMMENT ON COLUMN ai_document.update_time IS '更新时间';
CREATE INDEX idx_ai_document_idx_ai_doc_kb ON ai_document (kb_id);
CREATE INDEX idx_ai_document_idx_ai_doc_kb_md5 ON ai_document (kb_id, md5);
CREATE INDEX idx_ai_document_idx_ai_doc_status ON ai_document (status);

CREATE TABLE ai_kb (
  id varchar(32) NOT NULL,
  kb_name varchar(100) NOT NULL,
  kb_desc varchar(500) NULL DEFAULT NULL,
  embed_model varchar(64) NULL DEFAULT 'bge-m3',
  chunk_size integer NULL DEFAULT 500,
  chunk_overlap integer NULL DEFAULT 50,
  status integer NULL DEFAULT 1,
  visibility integer NULL DEFAULT 1,
  del_flag integer NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE ai_kb IS 'AI知识库';
COMMENT ON COLUMN ai_kb.id IS '主键';
COMMENT ON COLUMN ai_kb.kb_name IS '知识库名称';
COMMENT ON COLUMN ai_kb.kb_desc IS '知识库描述';
COMMENT ON COLUMN ai_kb.embed_model IS '向量化模型（入库时的模型，更换模型需重新向量化）';
COMMENT ON COLUMN ai_kb.chunk_size IS '分块大小（字符）';
COMMENT ON COLUMN ai_kb.chunk_overlap IS '分块重叠（字符）';
COMMENT ON COLUMN ai_kb.status IS '状态(1启用0停用)';
COMMENT ON COLUMN ai_kb.visibility IS '可见性(1公开-全员可见可用 2私有-仅属主与协作者)';
COMMENT ON COLUMN ai_kb.del_flag IS '删除标志(0正常1删除)';
COMMENT ON COLUMN ai_kb.create_by IS '创建人';
COMMENT ON COLUMN ai_kb.create_time IS '创建时间';
COMMENT ON COLUMN ai_kb.update_by IS '更新人';
COMMENT ON COLUMN ai_kb.update_time IS '更新时间';
CREATE INDEX idx_ai_kb_idx_ai_kb_name ON ai_kb (kb_name);

CREATE TABLE ai_kb_collaborator (
  id varchar(32) NOT NULL,
  kb_id varchar(32) NOT NULL,
  username varchar(64) NOT NULL,
  permission smallint NOT NULL DEFAULT 2,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE ai_kb_collaborator IS 'AI知识库协作成员';
COMMENT ON COLUMN ai_kb_collaborator.id IS '主键（雪花）';
COMMENT ON COLUMN ai_kb_collaborator.kb_id IS '知识库id（ai_kb.id）';
COMMENT ON COLUMN ai_kb_collaborator.username IS '协作者登录名';
COMMENT ON COLUMN ai_kb_collaborator.permission IS '协作权限（1=可编辑，2=只读）';
COMMENT ON COLUMN ai_kb_collaborator.create_by IS '创建者（知识库属主）';
COMMENT ON COLUMN ai_kb_collaborator.create_time IS '创建时间';
CREATE UNIQUE INDEX idx_ai_kb_collaborator_uk_kb_collab ON ai_kb_collaborator (kb_id, username);
CREATE INDEX idx_ai_kb_collaborator_idx_kb_collab_user ON ai_kb_collaborator (username);

CREATE TABLE ai_kb_snapshot (
  id varchar(32) NOT NULL,
  kb_id varchar(32) NOT NULL,
  snapshot_name varchar(100) NULL DEFAULT NULL,
  config_json text NULL,
  doc_json text NULL,
  doc_count integer NULL DEFAULT 0,
  remark varchar(500) NULL DEFAULT NULL,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE ai_kb_snapshot IS 'AI知识库快照（配置+文档清单，回滚走重新解析）';
COMMENT ON COLUMN ai_kb_snapshot.id IS '主键（雪花）';
COMMENT ON COLUMN ai_kb_snapshot.kb_id IS '所属知识库id（ai_kb.id）';
COMMENT ON COLUMN ai_kb_snapshot.snapshot_name IS '快照名称';
COMMENT ON COLUMN ai_kb_snapshot.config_json IS '知识库配置快照(JSON)：名称/描述/向量模型/分块参数/状态/可见性';
COMMENT ON COLUMN ai_kb_snapshot.doc_json IS '文档清单快照(JSON数组)：fileId/fileName/fileType/md5，不复制文件本体';
COMMENT ON COLUMN ai_kb_snapshot.doc_count IS '快照时文档数量';
COMMENT ON COLUMN ai_kb_snapshot.remark IS '备注';
COMMENT ON COLUMN ai_kb_snapshot.create_by IS '创建人';
COMMENT ON COLUMN ai_kb_snapshot.create_time IS '创建时间';
CREATE INDEX idx_ai_kb_snapshot_idx_ai_kbsnap_kb ON ai_kb_snapshot (kb_id);

CREATE TABLE ai_message (
  id varchar(32) NOT NULL,
  session_id varchar(32) NOT NULL,
  role varchar(16) NOT NULL,
  content text NULL,
  refs text NULL,
  feedback integer NULL DEFAULT 0,
  input_tokens integer NULL DEFAULT NULL,
  output_tokens integer NULL DEFAULT NULL,
  first_token_ms integer NULL DEFAULT NULL,
  total_ms integer NULL DEFAULT NULL,
  model_id varchar(64) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE ai_message IS 'AI问答消息';
COMMENT ON COLUMN ai_message.id IS '主键';
COMMENT ON COLUMN ai_message.session_id IS '所属会话id';
COMMENT ON COLUMN ai_message.role IS '角色(user用户/assistant助手)';
COMMENT ON COLUMN ai_message.content IS '消息内容（Markdown）';
COMMENT ON COLUMN ai_message.refs IS '引用列表（命中的文档名/分块摘要/分块id）';
COMMENT ON COLUMN ai_message.feedback IS '用户反馈：0无/1赞/-1踩';
COMMENT ON COLUMN ai_message.input_tokens IS '本轮输入token数（Ollama prompt_eval_count）';
COMMENT ON COLUMN ai_message.output_tokens IS '本轮输出token数（Ollama eval_count）';
COMMENT ON COLUMN ai_message.first_token_ms IS '首token延迟（毫秒，用户消息落库后开始计时）';
COMMENT ON COLUMN ai_message.total_ms IS '整轮流式总耗时（毫秒）';
COMMENT ON COLUMN ai_message.model_id IS '实际使用的对话模型标识';
COMMENT ON COLUMN ai_message.create_time IS '创建时间';
CREATE INDEX idx_ai_message_idx_ai_msg_session ON ai_message (session_id);

CREATE TABLE ai_prompt_template (
  id varchar(32) NOT NULL,
  template_name varchar(100) NOT NULL,
  template_desc varchar(500) NULL DEFAULT NULL,
  prompt_content text NULL,
  is_default smallint NULL DEFAULT 0,
  status integer NULL DEFAULT 1,
  del_flag integer NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE ai_prompt_template IS 'AI提示词模板（助手角色设定）';
COMMENT ON COLUMN ai_prompt_template.id IS '主键（雪花）';
COMMENT ON COLUMN ai_prompt_template.template_name IS '模板名称';
COMMENT ON COLUMN ai_prompt_template.template_desc IS '用途说明';
COMMENT ON COLUMN ai_prompt_template.prompt_content IS '角色设定文本（覆盖系统提示词首段；RAG 引用规则由后端拼接不可覆盖）';
COMMENT ON COLUMN ai_prompt_template.is_default IS '是否默认(1是0否；全局最多一条，助手未选模板时使用)';
COMMENT ON COLUMN ai_prompt_template.status IS '状态(1启用0停用)';
COMMENT ON COLUMN ai_prompt_template.del_flag IS '删除标志(0正常1删除)';
COMMENT ON COLUMN ai_prompt_template.create_by IS '创建人';
COMMENT ON COLUMN ai_prompt_template.create_time IS '创建时间';
COMMENT ON COLUMN ai_prompt_template.update_by IS '更新人';
COMMENT ON COLUMN ai_prompt_template.update_time IS '更新时间';
CREATE INDEX idx_ai_prompt_template_idx_ai_prompt_name ON ai_prompt_template (template_name);

CREATE TABLE ai_quota (
  id varchar(32) NOT NULL,
  username varchar(64) NOT NULL,
  quota_date varchar(10) NOT NULL,
  used_count integer NULL DEFAULT 0,
  limit_count integer NULL DEFAULT 0,
  rule_scope varchar(16) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE ai_quota IS 'AI配额（按用户按日计数）';
COMMENT ON COLUMN ai_quota.id IS '主键';
COMMENT ON COLUMN ai_quota.username IS '用户';
COMMENT ON COLUMN ai_quota.quota_date IS '配额日期（yyyy-MM-dd）';
COMMENT ON COLUMN ai_quota.used_count IS '当日已用对话次数';
COMMENT ON COLUMN ai_quota.limit_count IS '当日上限（冗余存储）';
COMMENT ON COLUMN ai_quota.rule_scope IS '额度来源维度：USER/ROLE/DEPT/GLOBAL/ADMIN/YML';
COMMENT ON COLUMN ai_quota.create_time IS '创建时间';
COMMENT ON COLUMN ai_quota.update_time IS '更新时间';
CREATE UNIQUE INDEX idx_ai_quota_uk_ai_quota_user_date ON ai_quota (username, quota_date);

CREATE TABLE ai_quota_rule (
  id varchar(32) NOT NULL,
  scope_type integer NOT NULL,
  scope_value varchar(64) NOT NULL,
  daily_limit integer NULL DEFAULT 0,
  priority integer NULL DEFAULT 0,
  status smallint NULL DEFAULT 1,
  remark varchar(200) NULL DEFAULT NULL,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE ai_quota_rule IS 'AI差异化配额规则';
COMMENT ON COLUMN ai_quota_rule.id IS '主键';
COMMENT ON COLUMN ai_quota_rule.scope_type IS '维度：1=用户 2=角色 3=部门 99=全局';
COMMENT ON COLUMN ai_quota_rule.scope_value IS '对象：username/role_code/dept_code，全局固定GLOBAL';
COMMENT ON COLUMN ai_quota_rule.daily_limit IS '每日上限，0=不限量';
COMMENT ON COLUMN ai_quota_rule.priority IS '排序（仅展示，命中取最严格与此无关）';
COMMENT ON COLUMN ai_quota_rule.status IS '状态（1启用，0停用）';
COMMENT ON COLUMN ai_quota_rule.remark IS '备注';
COMMENT ON COLUMN ai_quota_rule.create_by IS '创建人';
COMMENT ON COLUMN ai_quota_rule.create_time IS '创建时间';
COMMENT ON COLUMN ai_quota_rule.update_by IS '更新人';
COMMENT ON COLUMN ai_quota_rule.update_time IS '更新时间';
CREATE UNIQUE INDEX idx_ai_quota_rule_uk_ai_quota_rule_scope ON ai_quota_rule (scope_type, scope_value);

CREATE TABLE ai_session (
  id varchar(32) NOT NULL,
  user_name varchar(64) NOT NULL,
  title varchar(100) NULL DEFAULT NULL,
  kb_ids text NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE ai_session IS 'AI问答会话';
COMMENT ON COLUMN ai_session.id IS '主键';
COMMENT ON COLUMN ai_session.user_name IS '所属用户（关联 sys_user_account.user_name）';
COMMENT ON COLUMN ai_session.title IS '会话标题（默认取首条提问截断）';
COMMENT ON COLUMN ai_session.kb_ids IS '会话绑定的知识库id列表';
COMMENT ON COLUMN ai_session.create_time IS '创建时间';
COMMENT ON COLUMN ai_session.update_time IS '更新时间';
CREATE INDEX idx_ai_session_idx_ai_session_user ON ai_session (user_name);

-- ----------------------------
-- Table structure for log_ai_web_search
-- ----------------------------
CREATE TABLE log_ai_web_search (
  id varchar(32) NOT NULL,
  username varchar(64) NULL,
  session_id varchar(32) NULL,
  question varchar(500) NULL,
  search_query varchar(500) NULL,
  trace_id varchar(64) NULL,
  client_ip varchar(64) NULL,
  cache_hit boolean NULL DEFAULT 0,
  success boolean NULL DEFAULT 0,
  result_count int NULL DEFAULT 0,
  engine_count int NULL DEFAULT 0,
  fail_count int NULL DEFAULT 0,
  total_ms int NULL DEFAULT 0,
  error_msg varchar(500) NULL,
  create_time timestamp NULL,
  PRIMARY KEY (id)
);
CREATE INDEX idx_ai_web_search_user_time ON log_ai_web_search (username, create_time);
CREATE INDEX idx_ai_web_search_time ON log_ai_web_search (create_time);
COMMENT ON TABLE log_ai_web_search IS 'AI联网搜索审计（主表，一次联网检索一行）';

-- ----------------------------
-- Table structure for log_ai_web_search_attempt
-- ----------------------------
CREATE TABLE log_ai_web_search_attempt (
  id varchar(32) NOT NULL,
  log_id varchar(32) NULL,
  engine varchar(32) NULL,
  status varchar(20) NULL,
  http_status int NULL,
  result_count int NULL DEFAULT 0,
  cost_ms int NULL DEFAULT 0,
  error_msg varchar(500) NULL,
  top_urls text NULL,
  create_time timestamp NULL,
  PRIMARY KEY (id)
);
CREATE INDEX idx_ai_web_search_attempt_log ON log_ai_web_search_attempt (log_id);
CREATE INDEX idx_ai_web_search_attempt_engine ON log_ai_web_search_attempt (engine, create_time);
COMMENT ON TABLE log_ai_web_search_attempt IS 'AI联网搜索审计明细（每个被引擎尝试一行）';

CREATE TABLE api_collect (
  id varchar(32) NOT NULL,
  name varchar(100) NOT NULL,
  api_code varchar(64) NOT NULL,
  source_type varchar(16) NOT NULL DEFAULT 'api',
  protocol_config varchar(1000) NULL DEFAULT NULL,
  cron varchar(50) NOT NULL,
  enabled smallint NOT NULL DEFAULT 1,
  cursor_field varchar(64) NULL DEFAULT NULL,
  cursor_param varchar(64) NULL DEFAULT NULL,
  cursor_value varchar(255) NULL DEFAULT NULL,
  retry_max integer NULL DEFAULT 3,
  retry_backoff integer NULL DEFAULT 60,
  ttl_days integer NULL DEFAULT 0,
  last_run_time timestamp NULL DEFAULT NULL,
  next_run_time timestamp NULL DEFAULT NULL,
  fail_count integer NULL DEFAULT 0,
  last_error varchar(500) NULL DEFAULT NULL,
  ingest_key varchar(64) NULL DEFAULT NULL,
  dead_flag smallint NULL DEFAULT 0,
  dead_time timestamp NULL DEFAULT NULL,
  remark varchar(255) NULL DEFAULT NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE api_collect IS '接口 采集任务';
COMMENT ON COLUMN api_collect.id IS '雪花ID';
COMMENT ON COLUMN api_collect.name IS '任务名称';
COMMENT ON COLUMN api_collect.api_code IS '来源接口编码（source_type=api 时须已发布；industrial 时为统计标识标签）';
COMMENT ON COLUMN api_collect.source_type IS '采集来源类型（api=接口链路，industrial=工业直采）';
COMMENT ON COLUMN api_collect.protocol_config IS '工业协议配置 JSON（industrial 时必填：protocol/endpoint/unitId|rack|slot 等）';
COMMENT ON COLUMN api_collect.cron IS '采集周期 cron（Spring 6 位格式）';
COMMENT ON COLUMN api_collect.enabled IS '是否启用（0停用，1启用）';
COMMENT ON COLUMN api_collect.cursor_field IS '增量游标字段（来源接口按该字段递增取数）';
COMMENT ON COLUMN api_collect.cursor_param IS '游标入参名（空=同 cursor_field）';
COMMENT ON COLUMN api_collect.cursor_value IS '游标当前值（成功后按结果最大值推进）';
COMMENT ON COLUMN api_collect.retry_max IS '连续失败重试次数（超过后回到正常 cron 节奏）';
COMMENT ON COLUMN api_collect.retry_backoff IS '重试退避基数（秒，指数递增，上限1小时）';
COMMENT ON COLUMN api_collect.ttl_days IS '采集数据保留天数（0=永久，仅清理 api_data）';
COMMENT ON COLUMN api_collect.last_run_time IS '上次执行时间';
COMMENT ON COLUMN api_collect.next_run_time IS '下次执行时间（到点即被调度器扫描执行）';
COMMENT ON COLUMN api_collect.fail_count IS '连续失败次数';
COMMENT ON COLUMN api_collect.last_error IS '最近失败原因';
COMMENT ON COLUMN api_collect.ingest_key IS '边缘上报密钥（X-Ingest-Key，空=未启用，重置时明文返回一次）';
COMMENT ON COLUMN api_collect.dead_flag IS '死信状态（0正常，1死信：连续失败超过重试上限，调度跳过）';
COMMENT ON COLUMN api_collect.dead_time IS '进入死信时间';
COMMENT ON COLUMN api_collect.remark IS '备注';
COMMENT ON COLUMN api_collect.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN api_collect.create_by IS '创建人';
COMMENT ON COLUMN api_collect.create_time IS '创建时间';
COMMENT ON COLUMN api_collect.update_by IS '更新人';
COMMENT ON COLUMN api_collect.update_time IS '更新时间';
CREATE INDEX idx_api_collect_idx_api_collect_next ON api_collect (enabled, next_run_time);
CREATE INDEX idx_api_collect_idx_api_collect_code ON api_collect (api_code);

CREATE TABLE api_consumer (
  id varchar(32) NOT NULL,
  app_key varchar(64) NOT NULL,
  app_secret varchar(128) NOT NULL,
  app_name varchar(100) NOT NULL,
  status smallint NOT NULL DEFAULT 1,
  rate_limit integer NULL DEFAULT 60,
  remark varchar(255) NULL DEFAULT NULL,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE api_consumer IS '接口 开放接入方';
COMMENT ON COLUMN api_consumer.id IS '雪花ID';
COMMENT ON COLUMN api_consumer.app_key IS '应用Key（公开标识）';
COMMENT ON COLUMN api_consumer.app_secret IS '应用密钥（用于 HMAC 签名，仅创建/重置时返回一次）';
COMMENT ON COLUMN api_consumer.app_name IS '应用名称';
COMMENT ON COLUMN api_consumer.status IS '状态（0停用，1启用）';
COMMENT ON COLUMN api_consumer.rate_limit IS '每分钟最大调用次数（0=不限）';
COMMENT ON COLUMN api_consumer.remark IS '备注';
COMMENT ON COLUMN api_consumer.create_by IS '创建人';
COMMENT ON COLUMN api_consumer.create_time IS '创建时间';
COMMENT ON COLUMN api_consumer.update_by IS '更新人';
COMMENT ON COLUMN api_consumer.update_time IS '更新时间';
CREATE UNIQUE INDEX idx_api_consumer_uk_consumer_app_key ON api_consumer (app_key);

CREATE TABLE api_data (
  id varchar(32) NOT NULL,
  api_code varchar(64) NOT NULL,
  data text NULL,
  create_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE api_data IS '接口 采集数据';
COMMENT ON COLUMN api_data.id IS '雪花ID';
COMMENT ON COLUMN api_data.api_code IS '来源接口编码';
COMMENT ON COLUMN api_data.data IS '采集数据JSON';
COMMENT ON COLUMN api_data.create_time IS '采集时间';
CREATE INDEX idx_api_data_idx_open_data_code_time ON api_data (api_code, create_time);

CREATE TABLE api_grant (
  id varchar(32) NOT NULL,
  app_key varchar(64) NOT NULL,
  api_code varchar(64) NOT NULL,
  expire_time timestamp NULL DEFAULT NULL,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE api_grant IS '接口 接入方授权';
COMMENT ON COLUMN api_grant.id IS '雪花ID';
COMMENT ON COLUMN api_grant.app_key IS '应用Key';
COMMENT ON COLUMN api_grant.api_code IS '接口编码';
COMMENT ON COLUMN api_grant.expire_time IS '过期时间（空=永久）';
COMMENT ON COLUMN api_grant.create_by IS '创建人';
COMMENT ON COLUMN api_grant.create_time IS '创建时间';
CREATE UNIQUE INDEX idx_api_grant_uk_grant_key_code ON api_grant (app_key, api_code);

CREATE TABLE api_info (
  id varchar(32) NOT NULL,
  api_code varchar(64) NOT NULL,
  api_name varchar(100) NOT NULL,
  api_key varchar(64) NULL DEFAULT NULL,
  status smallint NOT NULL DEFAULT 0,
  steps text NULL,
  remark varchar(255) NULL DEFAULT NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  cache_ttl integer NULL DEFAULT 0,
  alert_users varchar(500) NULL DEFAULT NULL,
  response_schema text NULL,
  mask_fields varchar(500) NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE api_info IS '接口 接口定义';
COMMENT ON COLUMN api_info.id IS '雪花ID';
COMMENT ON COLUMN api_info.api_code IS '接口编码（访问路径 /open/api/{api_code}）';
COMMENT ON COLUMN api_info.api_name IS '接口名称';
COMMENT ON COLUMN api_info.api_key IS '访问密钥（空=免鉴权，非空则请求须带 X-Api-Key 头或 apiKey 参数）';
COMMENT ON COLUMN api_info.status IS '状态（0草稿，1已发布，2已停用）';
COMMENT ON COLUMN api_info.steps IS '步骤链配置JSON（数组：sql/http/map/save 四类步骤）';
COMMENT ON COLUMN api_info.remark IS '备注';
COMMENT ON COLUMN api_info.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN api_info.create_by IS '创建人';
COMMENT ON COLUMN api_info.create_time IS '创建时间';
COMMENT ON COLUMN api_info.update_by IS '更新人';
COMMENT ON COLUMN api_info.update_time IS '更新时间';
COMMENT ON COLUMN api_info.cache_ttl IS '结果缓存秒数（0=不缓存，仅对外分发路径生效）';
COMMENT ON COLUMN api_info.alert_users IS '失败告警用户（登录名，逗号分隔，空=不推送）';
COMMENT ON COLUMN api_info.response_schema IS '响应契约（JSON Schema 子集，非空则调用返回硬校验）';
COMMENT ON COLUMN api_info.mask_fields IS '敏感字段脱敏路径（逗号分隔，支持点路径与数组穿透）';
CREATE UNIQUE INDEX idx_api_info_uk_api_code ON api_info (api_code);

CREATE TABLE api_point (
  id varchar(32) NOT NULL,
  task_id varchar(32) NOT NULL,
  point_code varchar(64) NOT NULL,
  point_name varchar(100) NULL DEFAULT NULL,
  address varchar(128) NOT NULL,
  field_key varchar(64) NOT NULL,
  data_type varchar(16) NOT NULL DEFAULT 'float',
  "scale" numeric(10,4) NULL DEFAULT 1.0000,
  "offset" numeric(10,4) NULL DEFAULT 0.0000,
  dead_zone numeric(10,4) NULL DEFAULT NULL,
  unit varchar(32) NULL DEFAULT NULL,
  enabled smallint NOT NULL DEFAULT 1,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE api_point IS '接口 工业采集位号';
COMMENT ON COLUMN api_point.id IS '雪花ID';
COMMENT ON COLUMN api_point.task_id IS '所属采集任务（api_collect.id）';
COMMENT ON COLUMN api_point.point_code IS '位号编码（任务内唯一）';
COMMENT ON COLUMN api_point.point_name IS '位号名称';
COMMENT ON COLUMN api_point.address IS '协议地址（OPC UA NodeId / Modbus 寄存器 / S7 DB 地址）';
COMMENT ON COLUMN api_point.field_key IS '映射到采集行 JSON 的字段名';
COMMENT ON COLUMN api_point.data_type IS '数据类型（bool/int/float/string）';
COMMENT ON COLUMN api_point."scale" IS '线性缩放系数（原始值×scale）';
COMMENT ON COLUMN api_point."offset" IS '线性偏移（结果+offset）';
COMMENT ON COLUMN api_point.dead_zone IS '死区（与上次值偏差≤dead_zone 跳过上报）';
COMMENT ON COLUMN api_point.unit IS '工程单位';
COMMENT ON COLUMN api_point.enabled IS '是否启用';
COMMENT ON COLUMN api_point.del_flag IS '删除状态';
CREATE UNIQUE INDEX idx_api_point_uk_point_task_code ON api_point (task_id, point_code);
CREATE UNIQUE INDEX idx_api_point_uk_point_task_field ON api_point (task_id, field_key);
CREATE INDEX idx_api_point_idx_point_task ON api_point (task_id);

CREATE TABLE api_schedule (
  id varchar(32) NOT NULL,
  api_code varchar(64) NOT NULL,
  cron varchar(50) NOT NULL,
  enabled smallint NOT NULL DEFAULT 1,
  last_run_time timestamp NULL DEFAULT NULL,
  next_run_time timestamp NULL DEFAULT NULL,
  remark varchar(255) NULL DEFAULT NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE api_schedule IS '接口 定时采集配置';
COMMENT ON COLUMN api_schedule.id IS '雪花ID';
COMMENT ON COLUMN api_schedule.api_code IS '接口编码';
COMMENT ON COLUMN api_schedule.cron IS 'cron 表达式（Spring 6 位格式）';
COMMENT ON COLUMN api_schedule.enabled IS '是否启用（0停用，1启用）';
COMMENT ON COLUMN api_schedule.last_run_time IS '上次执行时间';
COMMENT ON COLUMN api_schedule.next_run_time IS '下次执行时间（到点即被调度器扫描执行）';
COMMENT ON COLUMN api_schedule.remark IS '备注';
COMMENT ON COLUMN api_schedule.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN api_schedule.create_by IS '创建人';
COMMENT ON COLUMN api_schedule.create_time IS '创建时间';
COMMENT ON COLUMN api_schedule.update_by IS '更新人';
COMMENT ON COLUMN api_schedule.update_time IS '更新时间';
CREATE INDEX idx_api_schedule_idx_open_sched_next ON api_schedule (enabled, next_run_time);
CREATE INDEX idx_api_schedule_idx_open_sched_code ON api_schedule (api_code);

CREATE TABLE api_version (
  id varchar(32) NOT NULL,
  api_id varchar(32) NOT NULL,
  api_code varchar(64) NOT NULL,
  version_no integer NOT NULL,
  api_key varchar(64) NULL DEFAULT NULL,
  steps text NULL,
  response_schema text NULL,
  mask_fields varchar(500) NULL DEFAULT NULL,
  change_by varchar(32) NULL DEFAULT NULL,
  change_time timestamp NULL DEFAULT NULL,
  remark varchar(255) NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE api_version IS '接口 配置版本快照';
COMMENT ON COLUMN api_version.id IS '雪花ID';
COMMENT ON COLUMN api_version.api_id IS '接口ID（api_info.id）';
COMMENT ON COLUMN api_version.api_code IS '接口编码';
COMMENT ON COLUMN api_version.version_no IS '版本号（接口内递增）';
COMMENT ON COLUMN api_version.api_key IS '快照：访问密钥';
COMMENT ON COLUMN api_version.steps IS '快照：步骤链配置';
COMMENT ON COLUMN api_version.response_schema IS '快照：响应契约';
COMMENT ON COLUMN api_version.mask_fields IS '快照：脱敏字段';
COMMENT ON COLUMN api_version.change_by IS '操作人';
COMMENT ON COLUMN api_version.change_time IS '操作时间';
COMMENT ON COLUMN api_version.remark IS '变更说明（保存前自动快照/回滚前自动快照）';
CREATE INDEX idx_api_version_idx_api_version ON api_version (api_id, version_no);

CREATE TABLE bpm_definition (
  id varchar(32) NOT NULL,
  name varchar(100) NOT NULL,
  code varchar(64) NOT NULL,
  business_type varchar(64) NOT NULL,
  version integer NOT NULL DEFAULT 1,
  status smallint NOT NULL DEFAULT 0,
  bpmn_xml text NULL,
  online_form_id varchar(32) NULL DEFAULT NULL,
  remark varchar(255) NULL DEFAULT NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE bpm_definition IS '审批流程定义';
COMMENT ON COLUMN bpm_definition.id IS '主键';
COMMENT ON COLUMN bpm_definition.name IS '流程名称';
COMMENT ON COLUMN bpm_definition.code IS '流程编码（唯一）';
COMMENT ON COLUMN bpm_definition.business_type IS '业务类型（业务模块接入标识）';
COMMENT ON COLUMN bpm_definition.version IS '当前版本号';
COMMENT ON COLUMN bpm_definition.status IS '状态（0草稿 1启用 2停用）';
COMMENT ON COLUMN bpm_definition.bpmn_xml IS 'BPMN 2.0 XML（设计器回显/渲染高亮）';
COMMENT ON COLUMN bpm_definition.online_form_id IS '绑定的在线表单ID（可空=不使用在线表单）';
COMMENT ON COLUMN bpm_definition.remark IS '备注';
COMMENT ON COLUMN bpm_definition.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN bpm_definition.create_by IS '创建者';
COMMENT ON COLUMN bpm_definition.create_time IS '创建时间';
COMMENT ON COLUMN bpm_definition.update_by IS '更新者';
COMMENT ON COLUMN bpm_definition.update_time IS '更新时间';
CREATE INDEX idx_bpm_definition_idx_bpm_def_code ON bpm_definition (code);
CREATE INDEX idx_bpm_definition_idx_bpm_def_business ON bpm_definition (business_type);

CREATE TABLE bpm_delegate (
  id varchar(32) NOT NULL,
  user_name varchar(32) NOT NULL,
  delegate_user_name varchar(32) NOT NULL,
  start_time timestamp NULL DEFAULT NULL,
  end_time timestamp NULL DEFAULT NULL,
  status smallint NOT NULL DEFAULT 1,
  remark varchar(255) NULL DEFAULT NULL,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE bpm_delegate IS '审批委托/代理';
COMMENT ON COLUMN bpm_delegate.id IS '主键';
COMMENT ON COLUMN bpm_delegate.user_name IS '委托人（登录名）';
COMMENT ON COLUMN bpm_delegate.delegate_user_name IS '被委托人（登录名）';
COMMENT ON COLUMN bpm_delegate.start_time IS '生效开始时间（空=立即）';
COMMENT ON COLUMN bpm_delegate.end_time IS '生效结束时间（空=长期）';
COMMENT ON COLUMN bpm_delegate.status IS '状态（1启用 0停用）';
COMMENT ON COLUMN bpm_delegate.remark IS '备注（如请假事由）';
COMMENT ON COLUMN bpm_delegate.create_by IS '创建者';
COMMENT ON COLUMN bpm_delegate.create_time IS '创建时间';
CREATE INDEX idx_bpm_delegate_idx_bpm_delegate_user ON bpm_delegate (user_name);

CREATE TABLE bpm_flow (
  id varchar(32) NOT NULL,
  definition_id varchar(32) NOT NULL,
  flow_key varchar(64) NOT NULL,
  from_node_key varchar(64) NOT NULL,
  to_node_key varchar(64) NOT NULL,
  flow_name varchar(100) NULL DEFAULT NULL,
  condition_expr varchar(500) NULL DEFAULT NULL,
  is_default smallint NULL DEFAULT 0,
  sort_no integer NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE bpm_flow IS '审批流程连线';
COMMENT ON COLUMN bpm_flow.id IS '主键';
COMMENT ON COLUMN bpm_flow.definition_id IS '流程定义ID';
COMMENT ON COLUMN bpm_flow.flow_key IS '连线标识（BPMN id）';
COMMENT ON COLUMN bpm_flow.from_node_key IS '源节点标识';
COMMENT ON COLUMN bpm_flow.to_node_key IS '目标节点标识';
COMMENT ON COLUMN bpm_flow.flow_name IS '连线名称';
COMMENT ON COLUMN bpm_flow.condition_expr IS '条件表达式（如 amount > 5000）';
COMMENT ON COLUMN bpm_flow.is_default IS '是否默认流（网关兜底，1是 0否）';
COMMENT ON COLUMN bpm_flow.sort_no IS '排序码';
CREATE INDEX idx_bpm_flow_idx_bpm_flow_def ON bpm_flow (definition_id);

CREATE TABLE bpm_instance (
  id varchar(32) NOT NULL,
  definition_id varchar(32) NOT NULL,
  definition_code varchar(64) NULL DEFAULT NULL,
  definition_name varchar(100) NULL DEFAULT NULL,
  version integer NOT NULL DEFAULT 1,
  business_type varchar(64) NULL DEFAULT NULL,
  business_id varchar(64) NULL DEFAULT NULL,
  business_summary varchar(255) NULL DEFAULT NULL,
  apply_user varchar(32) NOT NULL,
  status smallint NOT NULL DEFAULT 1,
  current_node_key varchar(64) NULL DEFAULT NULL,
  form_data text NULL,
  graph_snapshot text NULL,
  token_state varchar(2000) NULL DEFAULT NULL,
  finish_time timestamp NULL DEFAULT NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE bpm_instance IS '审批流程实例';
COMMENT ON COLUMN bpm_instance.id IS '主键';
COMMENT ON COLUMN bpm_instance.definition_id IS '流程定义ID';
COMMENT ON COLUMN bpm_instance.definition_code IS '流程编码';
COMMENT ON COLUMN bpm_instance.definition_name IS '流程名称';
COMMENT ON COLUMN bpm_instance.version IS '发起时的定义版本（展示用）';
COMMENT ON COLUMN bpm_instance.business_type IS '业务类型';
COMMENT ON COLUMN bpm_instance.business_id IS '业务单据ID';
COMMENT ON COLUMN bpm_instance.business_summary IS '业务摘要（列表展示/待办标题）';
COMMENT ON COLUMN bpm_instance.apply_user IS '发起人（sys_account.user_name）';
COMMENT ON COLUMN bpm_instance.status IS '状态（1审批中 2通过 3驳回 4撤回）';
COMMENT ON COLUMN bpm_instance.current_node_key IS '当前节点标识（多个待处理时为最近推进节点）';
COMMENT ON COLUMN bpm_instance.form_data IS '业务表单快照 JSON（条件表达式上下文）';
COMMENT ON COLUMN bpm_instance.graph_snapshot IS '图模型快照 JSON（nodes/flows/rules，发起时冻结，在途实例不受定义修改影响）';
COMMENT ON COLUMN bpm_instance.token_state IS '并行网关token状态JSON（active存活数+arrivals汇聚计数，办结后清空）';
COMMENT ON COLUMN bpm_instance.finish_time IS '办结时间';
COMMENT ON COLUMN bpm_instance.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN bpm_instance.create_by IS '创建者';
COMMENT ON COLUMN bpm_instance.create_time IS '创建时间（=发起时间）';
COMMENT ON COLUMN bpm_instance.update_by IS '更新者';
COMMENT ON COLUMN bpm_instance.update_time IS '更新时间';
CREATE INDEX idx_bpm_instance_idx_bpm_inst_business ON bpm_instance (business_type, business_id);
CREATE INDEX idx_bpm_instance_idx_bpm_inst_apply ON bpm_instance (apply_user);
CREATE INDEX idx_bpm_instance_idx_bpm_inst_status ON bpm_instance (status);

CREATE TABLE bpm_node (
  id varchar(32) NOT NULL,
  definition_id varchar(32) NOT NULL,
  node_key varchar(64) NOT NULL,
  node_name varchar(100) NULL DEFAULT NULL,
  node_type smallint NOT NULL,
  approval_mode smallint NULL DEFAULT NULL,
  sort_no integer NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE bpm_node IS '审批流程节点';
COMMENT ON COLUMN bpm_node.id IS '主键';
COMMENT ON COLUMN bpm_node.definition_id IS '流程定义ID';
COMMENT ON COLUMN bpm_node.node_key IS '节点标识（BPMN id）';
COMMENT ON COLUMN bpm_node.node_name IS '节点名称';
COMMENT ON COLUMN bpm_node.node_type IS '节点类型（1用户任务 2开始 3结束 4排他网关 5抄送 6并行网关 7服务节点）';
COMMENT ON COLUMN bpm_node.approval_mode IS '审批方式（1或签 2会签，仅用户任务）';
COMMENT ON COLUMN bpm_node.sort_no IS '排序码';
CREATE INDEX idx_bpm_node_idx_bpm_node_def ON bpm_node (definition_id);

CREATE TABLE bpm_node_execution (
  id varchar(32) NOT NULL,
  instance_id varchar(32) NOT NULL,
  node_key varchar(64) NOT NULL,
  node_name varchar(100) NULL DEFAULT NULL,
  handler_code varchar(64) NOT NULL,
  phase varchar(16) NOT NULL,
  enter_round integer NOT NULL DEFAULT 1,
  status smallint NOT NULL DEFAULT 0,
  params text NULL,
  result text NULL,
  error varchar(1000) NULL DEFAULT NULL,
  cost_ms integer NULL DEFAULT NULL,
  retry_count integer NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE bpm_node_execution IS '审批流程节点处理器执行记录';
COMMENT ON COLUMN bpm_node_execution.id IS '主键';
COMMENT ON COLUMN bpm_node_execution.instance_id IS '流程实例ID';
COMMENT ON COLUMN bpm_node_execution.node_key IS '节点标识（BPMN id）';
COMMENT ON COLUMN bpm_node_execution.node_name IS '节点名称';
COMMENT ON COLUMN bpm_node_execution.handler_code IS '处理器标识（BpmNodeHandler.code）';
COMMENT ON COLUMN bpm_node_execution.phase IS '执行阶段（SERVICE/ON_ENTER/ON_APPROVE/ON_REJECT）';
COMMENT ON COLUMN bpm_node_execution.enter_round IS '节点轮次（同一节点第几次进入，驳回重入递增）';
COMMENT ON COLUMN bpm_node_execution.status IS '状态（0待执行 1成功 2失败 3跳过）';
COMMENT ON COLUMN bpm_node_execution.params IS '入参（JSON，已替换变量）';
COMMENT ON COLUMN bpm_node_execution.result IS '出参（JSON）';
COMMENT ON COLUMN bpm_node_execution.error IS '错误信息';
COMMENT ON COLUMN bpm_node_execution.cost_ms IS '耗时（毫秒）';
COMMENT ON COLUMN bpm_node_execution.retry_count IS '重试次数';
COMMENT ON COLUMN bpm_node_execution.create_by IS '创建者（操作人）';
COMMENT ON COLUMN bpm_node_execution.create_time IS '创建时间';
COMMENT ON COLUMN bpm_node_execution.update_time IS '更新时间';
CREATE UNIQUE INDEX idx_bpm_node_execution_uk_bpm_node_execution ON bpm_node_execution (instance_id, node_key, handler_code, phase, enter_round);
CREATE INDEX idx_bpm_node_execution_idx_bpm_node_execution_status ON bpm_node_execution (status);

CREATE TABLE bpm_node_rule (
  id varchar(32) NOT NULL,
  definition_id varchar(32) NOT NULL,
  node_key varchar(64) NOT NULL,
  rule_type smallint NOT NULL,
  rule_value varchar(500) NULL DEFAULT NULL,
  sort_no integer NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE bpm_node_rule IS '审批节点审批人规则';
COMMENT ON COLUMN bpm_node_rule.id IS '主键';
COMMENT ON COLUMN bpm_node_rule.definition_id IS '流程定义ID';
COMMENT ON COLUMN bpm_node_rule.node_key IS '节点标识';
COMMENT ON COLUMN bpm_node_rule.rule_type IS '规则类型（1指定用户 2指定角色 3发起人自选）';
COMMENT ON COLUMN bpm_node_rule.rule_value IS '规则值（用户名逗号分隔/角色编码）';
COMMENT ON COLUMN bpm_node_rule.sort_no IS '排序码';
CREATE INDEX idx_bpm_node_rule_idx_bpm_rule_def ON bpm_node_rule (definition_id);

CREATE TABLE bpm_record (
  id varchar(32) NOT NULL,
  instance_id varchar(32) NOT NULL,
  node_key varchar(64) NULL DEFAULT NULL,
  node_name varchar(100) NULL DEFAULT NULL,
  operator varchar(32) NULL DEFAULT NULL,
  action smallint NOT NULL,
  opinion varchar(500) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE bpm_record IS '审批记录';
COMMENT ON COLUMN bpm_record.id IS '主键';
COMMENT ON COLUMN bpm_record.instance_id IS '流程实例ID';
COMMENT ON COLUMN bpm_record.node_key IS '节点标识';
COMMENT ON COLUMN bpm_record.node_name IS '节点名称';
COMMENT ON COLUMN bpm_record.operator IS '操作人（sys_account.user_name）';
COMMENT ON COLUMN bpm_record.action IS '动作（1提交 2同意 3驳回 4撤回）';
COMMENT ON COLUMN bpm_record.opinion IS '意见';
COMMENT ON COLUMN bpm_record.create_time IS '操作时间';
CREATE INDEX idx_bpm_record_idx_bpm_record_inst ON bpm_record (instance_id);

CREATE TABLE bpm_task (
  id varchar(32) NOT NULL,
  instance_id varchar(32) NOT NULL,
  node_key varchar(64) NOT NULL,
  node_name varchar(100) NULL DEFAULT NULL,
  assignee varchar(32) NOT NULL,
  status smallint NOT NULL DEFAULT 1,
  result smallint NULL DEFAULT NULL,
  opinion varchar(500) NULL DEFAULT NULL,
  handle_time timestamp NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE bpm_task IS '审批任务';
COMMENT ON COLUMN bpm_task.id IS '主键';
COMMENT ON COLUMN bpm_task.instance_id IS '流程实例ID';
COMMENT ON COLUMN bpm_task.node_key IS '节点标识';
COMMENT ON COLUMN bpm_task.node_name IS '节点名称';
COMMENT ON COLUMN bpm_task.assignee IS '审批人（sys_account.user_name）';
COMMENT ON COLUMN bpm_task.status IS '状态（1待处理 2已处理 3已作废）';
COMMENT ON COLUMN bpm_task.result IS '处理结果（1同意 2驳回）';
COMMENT ON COLUMN bpm_task.opinion IS '审批意见';
COMMENT ON COLUMN bpm_task.handle_time IS '处理时间';
COMMENT ON COLUMN bpm_task.create_time IS '创建时间（=任务生成时间）';
CREATE INDEX idx_bpm_task_idx_bpm_task_inst ON bpm_task (instance_id);
CREATE INDEX idx_bpm_task_idx_bpm_task_assignee ON bpm_task (assignee, status);

CREATE TABLE file_collaborator (
  id varchar(32) NOT NULL,
  file_id varchar(32) NOT NULL,
  username varchar(64) NOT NULL,
  permission smallint NOT NULL DEFAULT 1,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE file_collaborator IS '文件协作成员';
COMMENT ON COLUMN file_collaborator.id IS '主键（雪花）';
COMMENT ON COLUMN file_collaborator.file_id IS '文件id（file_info.id）';
COMMENT ON COLUMN file_collaborator.username IS '协作者登录名';
COMMENT ON COLUMN file_collaborator.permission IS '协作权限（1=可编辑，2=只读）';
COMMENT ON COLUMN file_collaborator.create_by IS '创建者（文件属主）';
COMMENT ON COLUMN file_collaborator.create_time IS '创建时间';
CREATE UNIQUE INDEX idx_file_collaborator_uk_file_collab ON file_collaborator (file_id, username);
CREATE INDEX idx_file_collaborator_idx_file_collab_user ON file_collaborator (username);

CREATE TABLE file_folder (
  id varchar(32) NOT NULL,
  folder_name varchar(128) NOT NULL,
  parent_id varchar(32) NOT NULL DEFAULT '0',
  username varchar(64) NOT NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE file_folder IS '文件中心文件夹';
COMMENT ON COLUMN file_folder.id IS '主键（雪花）';
COMMENT ON COLUMN file_folder.folder_name IS '文件夹名';
COMMENT ON COLUMN file_folder.parent_id IS '父文件夹id（0=根目录）';
COMMENT ON COLUMN file_folder.username IS '归属人登录名';
COMMENT ON COLUMN file_folder.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN file_folder.create_by IS '创建者';
COMMENT ON COLUMN file_folder.create_time IS '创建时间';
COMMENT ON COLUMN file_folder.update_by IS '更新者';
COMMENT ON COLUMN file_folder.update_time IS '更新时间';
CREATE INDEX idx_file_folder_idx_file_folder_user ON file_folder (username, parent_id);

CREATE TABLE file_info (
  id varchar(32) NOT NULL,
  bucket varchar(64) NOT NULL,
  object_key varchar(512) NOT NULL,
  original_name varchar(255) NOT NULL,
  ext varchar(16) NOT NULL,
  content_type varchar(128) NULL DEFAULT NULL,
  file_size bigint NULL DEFAULT NULL,
  storage_type smallint NULL DEFAULT 1,
  biz_type varchar(32) NOT NULL DEFAULT 'common',
  username varchar(64) NULL DEFAULT NULL,
  md5 char(32) NULL DEFAULT NULL,
  folder_id varchar(32) NULL DEFAULT NULL,
  del_flag smallint NULL DEFAULT 0,
  delete_time timestamp NULL DEFAULT NULL,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE file_info IS '文件元数据';
COMMENT ON COLUMN file_info.id IS '主键（雪花）';
COMMENT ON COLUMN file_info.bucket IS '存储桶名';
COMMENT ON COLUMN file_info.object_key IS '存储键（bizType/yyyyMM/雪花_原名.ext）';
COMMENT ON COLUMN file_info.original_name IS '原始文件名';
COMMENT ON COLUMN file_info.ext IS '扩展名（小写，jpeg 归一为 jpg）';
COMMENT ON COLUMN file_info.content_type IS 'MIME 类型';
COMMENT ON COLUMN file_info.file_size IS '文件大小（字节）';
COMMENT ON COLUMN file_info.storage_type IS '存储类型（0本地 1MinIO）';
COMMENT ON COLUMN file_info.biz_type IS '业务类型（avatar/photo/common/convert...）';
COMMENT ON COLUMN file_info.username IS '上传人登录名';
COMMENT ON COLUMN file_info.md5 IS '内容MD5（二期秒传去重用）';
COMMENT ON COLUMN file_info.folder_id IS '文件夹id（file_folder.id，空=根目录）';
COMMENT ON COLUMN file_info.del_flag IS '删除状态（0正常，1已删除=回收站）';
COMMENT ON COLUMN file_info.delete_time IS '删除时间（进回收站时记录，超期由定时任务彻底清理）';
COMMENT ON COLUMN file_info.create_by IS '创建者';
COMMENT ON COLUMN file_info.create_time IS '创建时间';
COMMENT ON COLUMN file_info.update_by IS '更新者';
COMMENT ON COLUMN file_info.update_time IS '更新时间';
CREATE INDEX idx_file_info_idx_file_info_user ON file_info (username, create_time);
CREATE INDEX idx_file_info_idx_file_info_biz ON file_info (biz_type);
CREATE INDEX idx_file_info_idx_file_info_md5 ON file_info (md5);
CREATE INDEX idx_file_info_idx_file_info_recycle ON file_info (username, delete_time);
CREATE INDEX idx_file_info_idx_file_info_folder ON file_info (username, folder_id);

CREATE TABLE file_media_transcript (
  id varchar(64) NOT NULL,
  file_id varchar(32) NOT NULL,
  seq integer NOT NULL DEFAULT 0,
  start_ms bigint NOT NULL DEFAULT 0,
  end_ms bigint NOT NULL DEFAULT 0,
  content text NULL,
  create_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE file_media_transcript IS '文件音视频转写时间轴';
COMMENT ON COLUMN file_media_transcript.id IS '主键（fileId + - + seq）';
COMMENT ON COLUMN file_media_transcript.file_id IS '文件ID（= file_info.id）';
COMMENT ON COLUMN file_media_transcript.seq IS '第几句（从1开始）';
COMMENT ON COLUMN file_media_transcript.start_ms IS '开始时间（毫秒）';
COMMENT ON COLUMN file_media_transcript.end_ms IS '结束时间（毫秒）';
COMMENT ON COLUMN file_media_transcript.content IS '该句转写文本';
COMMENT ON COLUMN file_media_transcript.create_time IS '创建时间';
CREATE INDEX idx_file_media_transcript_idx_fmt_file ON file_media_transcript (file_id, seq);

CREATE TABLE file_ocr_text (
  id varchar(32) NOT NULL,
  file_name varchar(255) NULL DEFAULT NULL,
  username varchar(64) NULL DEFAULT NULL,
  status varchar(16) NOT NULL DEFAULT 'processing',
  ocr_text text NULL,
  error_msg varchar(2000) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE file_ocr_text IS '文件 OCR 识别文本';
COMMENT ON COLUMN file_ocr_text.id IS '主键（= file_info.id）';
COMMENT ON COLUMN file_ocr_text.file_name IS '文件名冗余（列表展示）';
COMMENT ON COLUMN file_ocr_text.username IS '上传人登录名（权限校验用）';
COMMENT ON COLUMN file_ocr_text.status IS '识别状态：processing/done/failed';
COMMENT ON COLUMN file_ocr_text.ocr_text IS '识别出的完整文本（done 时有值）';
COMMENT ON COLUMN file_ocr_text.error_msg IS '失败原因（截断 2000 字符）';
COMMENT ON COLUMN file_ocr_text.create_time IS '创建时间';
COMMENT ON COLUMN file_ocr_text.update_time IS '更新时间';
CREATE INDEX idx_file_ocr_text_idx_file_ocr_user ON file_ocr_text (username, create_time);
CREATE INDEX idx_file_ocr_text_idx_file_ocr_status ON file_ocr_text (status);

CREATE TABLE file_quota (
  id varchar(32) NOT NULL,
  username varchar(64) NOT NULL,
  quota_bytes bigint NOT NULL,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE file_quota IS '文件中心用户配额';
COMMENT ON COLUMN file_quota.id IS '主键（雪花）';
COMMENT ON COLUMN file_quota.username IS '登录名';
COMMENT ON COLUMN file_quota.quota_bytes IS '配额上限（字节，0=不限制）';
COMMENT ON COLUMN file_quota.create_by IS '创建者';
COMMENT ON COLUMN file_quota.create_time IS '创建时间';
COMMENT ON COLUMN file_quota.update_by IS '更新者';
COMMENT ON COLUMN file_quota.update_time IS '更新时间';
CREATE UNIQUE INDEX idx_file_quota_uk_file_quota_username ON file_quota (username);

CREATE TABLE file_share (
  id varchar(32) NOT NULL,
  share_no varchar(32) NOT NULL,
  file_id varchar(32) NOT NULL,
  username varchar(64) NOT NULL,
  share_code varchar(8) NULL DEFAULT NULL,
  expire_time timestamp NOT NULL,
  visit_count integer NULL DEFAULT 0,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE file_share IS '文件共享';
COMMENT ON COLUMN file_share.id IS '主键（雪花）';
COMMENT ON COLUMN file_share.share_no IS '分享编号（公开链接使用，随机UUID）';
COMMENT ON COLUMN file_share.file_id IS '文件id（file_info.id）';
COMMENT ON COLUMN file_share.username IS '分享人登录名';
COMMENT ON COLUMN file_share.share_code IS '提取码（空=无需提取码）';
COMMENT ON COLUMN file_share.expire_time IS '失效时间';
COMMENT ON COLUMN file_share.visit_count IS '下载次数';
COMMENT ON COLUMN file_share.del_flag IS '撤销状态（0有效，1已撤销）';
COMMENT ON COLUMN file_share.create_by IS '创建者';
COMMENT ON COLUMN file_share.create_time IS '创建时间';
COMMENT ON COLUMN file_share.update_by IS '更新者';
COMMENT ON COLUMN file_share.update_time IS '更新时间';
CREATE UNIQUE INDEX idx_file_share_uk_file_share_no ON file_share (share_no);
CREATE INDEX idx_file_share_idx_file_share_user ON file_share (username, create_time);
CREATE INDEX idx_file_share_idx_file_share_file ON file_share (file_id);

CREATE TABLE gantt_link (
  id varchar(32) NOT NULL,
  project_id varchar(32) NOT NULL,
  source_task_id varchar(32) NOT NULL,
  target_task_id varchar(32) NOT NULL,
  link_type smallint NOT NULL DEFAULT 0,
  "lag" integer NOT NULL DEFAULT 0,
  del_flag smallint NOT NULL DEFAULT 0,
  create_by varchar(64) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(64) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE gantt_link IS '甘特任务依赖';
COMMENT ON COLUMN gantt_link.id IS '主键';
COMMENT ON COLUMN gantt_link.project_id IS '所属项目（gantt_project.id）';
COMMENT ON COLUMN gantt_link.source_task_id IS '前置任务ID';
COMMENT ON COLUMN gantt_link.target_task_id IS '后置任务ID';
COMMENT ON COLUMN gantt_link.link_type IS '依赖类型（0完成-开始 1开始-开始 2完成-完成 3开始-完成）';
COMMENT ON COLUMN gantt_link."lag" IS '延迟天数';
COMMENT ON COLUMN gantt_link.del_flag IS '删除状态（0正常 1已删除）';
COMMENT ON COLUMN gantt_link.create_by IS '创建者';
COMMENT ON COLUMN gantt_link.create_time IS '创建时间';
COMMENT ON COLUMN gantt_link.update_by IS '更新者';
COMMENT ON COLUMN gantt_link.update_time IS '更新时间';
CREATE INDEX idx_gantt_link_idx_gantt_link_project ON gantt_link (project_id, del_flag);
CREATE INDEX idx_gantt_link_idx_gantt_link_pair ON gantt_link (source_task_id, target_task_id);

CREATE TABLE gantt_project (
  id varchar(32) NOT NULL,
  project_code varchar(64) NOT NULL,
  project_name varchar(200) NOT NULL,
  owner_user_name varchar(64) NOT NULL,
  start_date date NULL DEFAULT NULL,
  end_date date NULL DEFAULT NULL,
  description varchar(500) NULL DEFAULT NULL,
  status smallint NOT NULL DEFAULT 1,
  del_flag smallint NOT NULL DEFAULT 0,
  create_by varchar(64) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(64) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE gantt_project IS '甘特项目';
COMMENT ON COLUMN gantt_project.id IS '主键';
COMMENT ON COLUMN gantt_project.project_code IS '项目编号';
COMMENT ON COLUMN gantt_project.project_name IS '项目名称';
COMMENT ON COLUMN gantt_project.owner_user_name IS '负责人（sys_account.user_name）';
COMMENT ON COLUMN gantt_project.start_date IS '计划开始日（yyyy-MM-dd）';
COMMENT ON COLUMN gantt_project.end_date IS '计划结束日（yyyy-MM-dd）';
COMMENT ON COLUMN gantt_project.description IS '项目说明';
COMMENT ON COLUMN gantt_project.status IS '状态（1进行中 2已完成 3已归档）';
COMMENT ON COLUMN gantt_project.del_flag IS '删除状态（0正常 1已删除）';
COMMENT ON COLUMN gantt_project.create_by IS '创建者';
COMMENT ON COLUMN gantt_project.create_time IS '创建时间';
COMMENT ON COLUMN gantt_project.update_by IS '更新者';
COMMENT ON COLUMN gantt_project.update_time IS '更新时间';
CREATE UNIQUE INDEX idx_gantt_project_uk_gantt_project_code ON gantt_project (project_code);
CREATE INDEX idx_gantt_project_idx_gantt_project_owner ON gantt_project (owner_user_name);

CREATE TABLE gantt_task (
  id varchar(32) NOT NULL,
  project_id varchar(32) NOT NULL,
  parent_id varchar(32) NULL DEFAULT NULL,
  task_name varchar(200) NOT NULL,
  task_type smallint NOT NULL DEFAULT 1,
  start_date date NOT NULL,
  end_date date NOT NULL,
  duration integer NOT NULL DEFAULT 1,
  progress smallint NOT NULL DEFAULT 0,
  assignee_user_name varchar(64) NULL DEFAULT NULL,
  priority smallint NOT NULL DEFAULT 2,
  sort_no integer NOT NULL DEFAULT 0,
  status smallint NOT NULL DEFAULT 1,
  del_flag smallint NOT NULL DEFAULT 0,
  create_by varchar(64) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(64) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE gantt_task IS '甘特任务';
COMMENT ON COLUMN gantt_task.id IS '主键';
COMMENT ON COLUMN gantt_task.project_id IS '所属项目（gantt_project.id）';
COMMENT ON COLUMN gantt_task.parent_id IS '父任务ID（树形结构，根为空）';
COMMENT ON COLUMN gantt_task.task_name IS '任务名称';
COMMENT ON COLUMN gantt_task.task_type IS '类型（1任务 2里程碑 3汇总任务）';
COMMENT ON COLUMN gantt_task.start_date IS '开始日（yyyy-MM-dd）';
COMMENT ON COLUMN gantt_task.end_date IS '结束日（yyyy-MM-dd）';
COMMENT ON COLUMN gantt_task.duration IS '工期（天）';
COMMENT ON COLUMN gantt_task.progress IS '进度百分比（0-100）';
COMMENT ON COLUMN gantt_task.assignee_user_name IS '负责人（sys_account.user_name）';
COMMENT ON COLUMN gantt_task.priority IS '优先级（1高 2中 3低）';
COMMENT ON COLUMN gantt_task.sort_no IS '排序号';
COMMENT ON COLUMN gantt_task.status IS '状态（1正常 2已暂停）';
COMMENT ON COLUMN gantt_task.del_flag IS '删除状态（0正常 1已删除）';
COMMENT ON COLUMN gantt_task.create_by IS '创建者';
COMMENT ON COLUMN gantt_task.create_time IS '创建时间';
COMMENT ON COLUMN gantt_task.update_by IS '更新者';
COMMENT ON COLUMN gantt_task.update_time IS '更新时间';
CREATE INDEX idx_gantt_task_idx_gantt_task_project ON gantt_task (project_id, del_flag);
CREATE INDEX idx_gantt_task_idx_gantt_task_parent ON gantt_task (parent_id);
CREATE INDEX idx_gantt_task_idx_gantt_task_assignee ON gantt_task (assignee_user_name);

CREATE TABLE gen_project_profile (
  id varchar(32) NOT NULL,
  profile_name varchar(64) NOT NULL,
  database_id varchar(32) NULL DEFAULT NULL,
  output_dir varchar(500) NULL DEFAULT NULL,
  backend_rel_path varchar(200) NULL DEFAULT NULL,
  frontend_rel_path varchar(200) NULL DEFAULT NULL,
  package_name varchar(100) NULL DEFAULT NULL,
  module_name varchar(100) NULL DEFAULT NULL,
  parent_menu_id varchar(32) NULL DEFAULT '0',
  template varchar(50) NULL DEFAULT 'crud',
  order_no integer NULL DEFAULT 0,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE gen_project_profile IS '代码生成 项目预设';
COMMENT ON COLUMN gen_project_profile.id IS '主键';
COMMENT ON COLUMN gen_project_profile.profile_name IS '预设名称';
COMMENT ON COLUMN gen_project_profile.database_id IS '默认统一数据源ID（sys_datasource.id）';
COMMENT ON COLUMN gen_project_profile.output_dir IS '输出目录';
COMMENT ON COLUMN gen_project_profile.backend_rel_path IS '后端相对路径';
COMMENT ON COLUMN gen_project_profile.frontend_rel_path IS '前端相对路径';
COMMENT ON COLUMN gen_project_profile.package_name IS '包名';
COMMENT ON COLUMN gen_project_profile.module_name IS '模块名';
COMMENT ON COLUMN gen_project_profile.parent_menu_id IS '上级菜单ID';
COMMENT ON COLUMN gen_project_profile.template IS '生成模板（crud/backend）';
COMMENT ON COLUMN gen_project_profile.order_no IS '排序码';
COMMENT ON COLUMN gen_project_profile.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN gen_project_profile.create_by IS '创建者';
COMMENT ON COLUMN gen_project_profile.create_time IS '创建时间';
COMMENT ON COLUMN gen_project_profile.update_by IS '更新者';
COMMENT ON COLUMN gen_project_profile.update_time IS '更新时间';

CREATE TABLE gen_record (
  id varchar(32) NOT NULL,
  table_id varchar(32) NULL DEFAULT NULL,
  table_name varchar(200) NULL DEFAULT NULL,
  table_comment varchar(500) NULL DEFAULT NULL,
  module_name varchar(100) NULL DEFAULT NULL,
  package_name varchar(100) NULL DEFAULT NULL,
  generate_type varchar(20) NULL DEFAULT NULL,
  template varchar(50) NULL DEFAULT NULL,
  file_count integer NULL DEFAULT 0,
  file_list text NULL,
  success smallint NULL DEFAULT 1,
  message varchar(1000) NULL DEFAULT NULL,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE gen_record IS '代码生成记录';
COMMENT ON COLUMN gen_record.id IS '主键';
COMMENT ON COLUMN gen_record.table_id IS '表配置ID';
COMMENT ON COLUMN gen_record.table_name IS '物理表名';
COMMENT ON COLUMN gen_record.table_comment IS '表注释';
COMMENT ON COLUMN gen_record.module_name IS '模块名';
COMMENT ON COLUMN gen_record.package_name IS '包名';
COMMENT ON COLUMN gen_record.generate_type IS '生成方式（DISK落盘/ZIP下载/PREVIEW预览）';
COMMENT ON COLUMN gen_record.template IS '使用的模板';
COMMENT ON COLUMN gen_record.file_count IS '文件数';
COMMENT ON COLUMN gen_record.file_list IS '文件清单（换行分隔）';
COMMENT ON COLUMN gen_record.success IS '是否成功（1成功，0失败）';
COMMENT ON COLUMN gen_record.message IS '结果说明/失败原因';
COMMENT ON COLUMN gen_record.create_by IS '操作人';
COMMENT ON COLUMN gen_record.create_time IS '生成时间';
CREATE INDEX idx_gen_record_idx_gen_record_table_id ON gen_record (table_id);

CREATE TABLE gen_table (
  id varchar(32) NOT NULL,
  database_id varchar(32) NULL DEFAULT NULL,
  table_name varchar(200) NULL DEFAULT NULL,
  if_create_table smallint NULL DEFAULT 0,
  table_comment varchar(500) NULL DEFAULT NULL,
  sub_table_name varchar(32) NULL DEFAULT NULL,
  parent_menu_id varchar(32) NULL DEFAULT '0',
  sub_table_fk_name varchar(32) NULL DEFAULT NULL,
  template varchar(200) NULL DEFAULT 'crud',
  output_dir varchar(200) NULL DEFAULT '/',
  backend_rel_path varchar(300) NULL DEFAULT NULL,
  frontend_rel_path varchar(300) NULL DEFAULT NULL,
  package_name varchar(100) NULL DEFAULT NULL,
  module_name varchar(30) NULL DEFAULT NULL,
  order_no integer NULL DEFAULT NULL,
  status smallint NULL DEFAULT NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT '',
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT '',
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE gen_table IS '代码生成 表';
COMMENT ON COLUMN gen_table.id IS '主键';
COMMENT ON COLUMN gen_table.database_id IS '统一数据源ID（sys_datasource.id）';
COMMENT ON COLUMN gen_table.table_name IS '表名称';
COMMENT ON COLUMN gen_table.if_create_table IS '是否创建表（1是：目标库无此表，生成前按字段配置建表；0否）';
COMMENT ON COLUMN gen_table.table_comment IS '表注释';
COMMENT ON COLUMN gen_table.sub_table_name IS '关联子表的表名';
COMMENT ON COLUMN gen_table.parent_menu_id IS '上级菜单ID（menu.sql 挂载位置，0为根）';
COMMENT ON COLUMN gen_table.sub_table_fk_name IS '子表关联的外键名';
COMMENT ON COLUMN gen_table.template IS '使用的模板（crud 完整 / backend 仅后端）';
COMMENT ON COLUMN gen_table.output_dir IS '输出目录';
COMMENT ON COLUMN gen_table.backend_rel_path IS '后端输出相对路径（相对输出目录，空=直接输出到根）';
COMMENT ON COLUMN gen_table.frontend_rel_path IS '前端输出相对路径（相对输出目录，空=根/vue）';
COMMENT ON COLUMN gen_table.package_name IS '包名';
COMMENT ON COLUMN gen_table.module_name IS '模块名';
COMMENT ON COLUMN gen_table.order_no IS '排序码';
COMMENT ON COLUMN gen_table.status IS '状态（1启用，0停用）';
COMMENT ON COLUMN gen_table.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN gen_table.create_by IS '创建人';
COMMENT ON COLUMN gen_table.create_time IS '创建时间';
COMMENT ON COLUMN gen_table.update_by IS '更新人';
COMMENT ON COLUMN gen_table.update_time IS '更新时间';

CREATE TABLE gen_table_column (
  id varchar(32) NOT NULL,
  table_id varchar(32) NULL DEFAULT NULL,
  column_scope varchar(10) NOT NULL DEFAULT 'main',
  sub_id varchar(32) NULL DEFAULT NULL,
  column_name varchar(200) NULL DEFAULT NULL,
  column_comment varchar(500) NULL DEFAULT NULL,
  column_type varchar(50) NULL DEFAULT NULL,
  column_length integer NULL DEFAULT NULL,
  column_scale integer NULL DEFAULT NULL,
  column_default varchar(100) NULL DEFAULT NULL,
  column_is_pk smallint NULL DEFAULT NULL,
  column_is_nullable smallint NULL DEFAULT NULL,
  ui_is_query smallint NULL DEFAULT NULL,
  ui_query_type varchar(20) NULL DEFAULT NULL,
  ui_is_edit smallint NULL DEFAULT NULL,
  ui_is_required smallint NULL DEFAULT NULL,
  ui_edit_type varchar(20) NULL DEFAULT NULL,
  ui_dict_code varchar(100) NULL DEFAULT NULL,
  ui_is_list smallint NULL DEFAULT NULL,
  order_no integer NULL DEFAULT NULL,
  status smallint NULL DEFAULT NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT '',
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT '',
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE gen_table_column IS '代码生成 列';
COMMENT ON COLUMN gen_table_column.id IS '主键';
COMMENT ON COLUMN gen_table_column.table_id IS '表ID';
COMMENT ON COLUMN gen_table_column.column_scope IS '字段归属：main主表/sub子表';
COMMENT ON COLUMN gen_table_column.sub_id IS '所属子表配置ID（NULL=主表字段）';
COMMENT ON COLUMN gen_table_column.column_name IS '字段 名称';
COMMENT ON COLUMN gen_table_column.column_comment IS '字段 注释';
COMMENT ON COLUMN gen_table_column.column_type IS '字段 类型';
COMMENT ON COLUMN gen_table_column.column_length IS '字段 长度';
COMMENT ON COLUMN gen_table_column.column_scale IS '字段 小数点';
COMMENT ON COLUMN gen_table_column.column_default IS '字段 默认值';
COMMENT ON COLUMN gen_table_column.column_is_pk IS '字段 是否主键';
COMMENT ON COLUMN gen_table_column.column_is_nullable IS '字段 是否允许为NULL';
COMMENT ON COLUMN gen_table_column.ui_is_query IS '界面 是否查询字段';
COMMENT ON COLUMN gen_table_column.ui_query_type IS '界面 查询方式';
COMMENT ON COLUMN gen_table_column.ui_is_edit IS '界面 是否编辑字段';
COMMENT ON COLUMN gen_table_column.ui_is_required IS '界面 是否必填字段';
COMMENT ON COLUMN gen_table_column.ui_edit_type IS '界面 编辑方式';
COMMENT ON COLUMN gen_table_column.ui_dict_code IS '界面 字典编码（选择类控件）';
COMMENT ON COLUMN gen_table_column.ui_is_list IS '界面 是否列表字段';
COMMENT ON COLUMN gen_table_column.order_no IS '排序码';
COMMENT ON COLUMN gen_table_column.status IS '状态（1启用，0停用）';
COMMENT ON COLUMN gen_table_column.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN gen_table_column.create_by IS '创建人';
COMMENT ON COLUMN gen_table_column.create_time IS '创建时间';
COMMENT ON COLUMN gen_table_column.update_by IS '更新人';
COMMENT ON COLUMN gen_table_column.update_time IS '更新时间';

CREATE TABLE gen_table_sub (
  id varchar(32) NOT NULL,
  table_id varchar(32) NOT NULL,
  sub_table_name varchar(64) NOT NULL,
  sub_fk_name varchar(64) NOT NULL,
  sub_comment varchar(255) NULL DEFAULT NULL,
  order_no integer NULL DEFAULT 0,
  status smallint NULL DEFAULT 1,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT '',
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT '',
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE gen_table_sub IS '代码生成 子表配置';
COMMENT ON COLUMN gen_table_sub.id IS '主键';
COMMENT ON COLUMN gen_table_sub.table_id IS '主表配置ID（gen_table.id）';
COMMENT ON COLUMN gen_table_sub.sub_table_name IS '子表物理表名';
COMMENT ON COLUMN gen_table_sub.sub_fk_name IS '子表关联主表的外键列';
COMMENT ON COLUMN gen_table_sub.sub_comment IS '子表标题（留空取物理表注释）';
COMMENT ON COLUMN gen_table_sub.order_no IS '排序码（决定页面里子表的展示顺序）';
COMMENT ON COLUMN gen_table_sub.status IS '状态（1启用，0停用）';
COMMENT ON COLUMN gen_table_sub.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN gen_table_sub.create_by IS '创建人';
COMMENT ON COLUMN gen_table_sub.create_time IS '创建时间';
COMMENT ON COLUMN gen_table_sub.update_by IS '更新人';
COMMENT ON COLUMN gen_table_sub.update_time IS '更新时间';
CREATE INDEX idx_gen_table_sub_idx_table_id ON gen_table_sub (table_id);

CREATE TABLE log_ai (
  id varchar(32) NOT NULL,
  username varchar(64) NULL DEFAULT NULL,
  action varchar(32) NULL DEFAULT NULL,
  module varchar(32) NULL DEFAULT NULL,
  biz_id varchar(32) NULL DEFAULT NULL,
  detail varchar(500) NULL DEFAULT NULL,
  ip varchar(64) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE log_ai IS '日志 AI';
COMMENT ON COLUMN log_ai.id IS '主键';
COMMENT ON COLUMN log_ai.username IS '操作人';
COMMENT ON COLUMN log_ai.action IS '动作：chat/doc_upload/doc_text/doc_import/doc_parse/doc_reparse/doc_delete/feedback';
COMMENT ON COLUMN log_ai.module IS '模块：ai-chat/ai-kb';
COMMENT ON COLUMN log_ai.biz_id IS '业务id：sessionId/docId';
COMMENT ON COLUMN log_ai.detail IS '详情（问题/文件名等，已截断）';
COMMENT ON COLUMN log_ai.ip IS '客户端IP';
COMMENT ON COLUMN log_ai.create_time IS '创建时间';
CREATE INDEX idx_log_ai_idx_log_ai_user ON log_ai (username);
CREATE INDEX idx_log_ai_idx_log_ai_action ON log_ai (action);

CREATE TABLE log_api (
  id varchar(32) NOT NULL,
  api_code varchar(64) NOT NULL,
  app_key varchar(64) NULL DEFAULT NULL,
  trigger_type smallint NOT NULL DEFAULT 1,
  success smallint NOT NULL DEFAULT 1,
  cost_ms integer NULL DEFAULT NULL,
  error_msg varchar(500) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE log_api IS '日志 接口';
COMMENT ON COLUMN log_api.id IS '雪花ID';
COMMENT ON COLUMN log_api.api_code IS '接口编码';
COMMENT ON COLUMN log_api.app_key IS '调用方应用Key（开放平台接入方，空=站内调用）';
COMMENT ON COLUMN log_api.trigger_type IS '触发方式（1手动调用，2定时采集，3测试运行）';
COMMENT ON COLUMN log_api.success IS '是否成功（0失败，1成功）';
COMMENT ON COLUMN log_api.cost_ms IS '耗时（毫秒）';
COMMENT ON COLUMN log_api.error_msg IS '失败原因';
COMMENT ON COLUMN log_api.create_time IS '调用时间';
CREATE INDEX idx_log_api_idx_open_log_code_time ON log_api (api_code, create_time);
CREATE INDEX idx_log_api_idx_log_api_time ON log_api (create_time);

CREATE TABLE log_job (
  id varchar(32) NOT NULL,
  job_id varchar(32) NOT NULL,
  job_code varchar(64) NOT NULL,
  instance_id varchar(64) NOT NULL,
  trigger_type smallint NOT NULL,
  retry_times integer NOT NULL DEFAULT 0,
  start_time timestamp NOT NULL,
  end_time timestamp NULL DEFAULT NULL,
  duration_ms bigint NULL DEFAULT NULL,
  status smallint NOT NULL,
  error_msg text NULL,
  create_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE log_job IS '日志 统一任务调度';
COMMENT ON COLUMN log_job.instance_id IS '执行实例标识（IP:port:uuid）';
COMMENT ON COLUMN log_job.trigger_type IS '1定时 2手动 3重试';
COMMENT ON COLUMN log_job.status IS '0运行中 1成功 2失败 3超时 4跳过(未抢到锁)';
COMMENT ON COLUMN log_job.error_msg IS '错误摘要 + 堆栈（截断 2000 字）';
CREATE INDEX idx_log_job_idx_log_job_time ON log_job (job_code, start_time);
CREATE INDEX idx_log_job_idx_log_job_status ON log_job (status, start_time);

CREATE TABLE log_login (
  id varchar(32) NOT NULL,
  user_name varchar(32) NOT NULL,
  login_time timestamp NULL DEFAULT NULL,
  ip_address varchar(50) NULL DEFAULT NULL,
  status smallint NULL DEFAULT NULL,
  description text NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE log_login IS '日志 登录';
COMMENT ON COLUMN log_login.id IS '主键';
COMMENT ON COLUMN log_login.user_name IS '用户名';
COMMENT ON COLUMN log_login.login_time IS '登录时间';
COMMENT ON COLUMN log_login.ip_address IS '登录IP地址';
COMMENT ON COLUMN log_login.status IS '登录状态(0失败1成功)';
COMMENT ON COLUMN log_login.description IS '描述信息';
CREATE INDEX idx_log_login_idx_log_login_user_time ON log_login (user_name, login_time);
CREATE INDEX idx_log_login_idx_log_login_status_time ON log_login (status, login_time);

CREATE TABLE log_operation (
  id varchar(32) NOT NULL,
  user_name varchar(32) NOT NULL,
  module varchar(20) NULL DEFAULT NULL,
  ip_address varchar(50) NULL DEFAULT NULL,
  operation_time timestamp NULL DEFAULT NULL,
  operation_type varchar(20) NULL DEFAULT NULL,
  request_url varchar(255) NULL DEFAULT NULL,
  request_params text NULL,
  status smallint NULL DEFAULT NULL,
  description text NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE log_operation IS '日志 操作';
COMMENT ON COLUMN log_operation.id IS '主键';
COMMENT ON COLUMN log_operation.user_name IS '操作用户';
COMMENT ON COLUMN log_operation.module IS '模块';
COMMENT ON COLUMN log_operation.ip_address IS 'IP地址';
COMMENT ON COLUMN log_operation.operation_time IS '操作时间';
COMMENT ON COLUMN log_operation.operation_type IS '操作类型（如：新增、修改、删除等）';
COMMENT ON COLUMN log_operation.request_url IS '请求URL';
COMMENT ON COLUMN log_operation.request_params IS '请求参数';
COMMENT ON COLUMN log_operation.status IS '操作状态(0失败1成功)';
COMMENT ON COLUMN log_operation.description IS '操作描述';
CREATE INDEX idx_log_operation_idx_log_operation_user_time ON log_operation (user_name, operation_time);
CREATE INDEX idx_log_operation_idx_log_operation_time ON log_operation (operation_time);

CREATE TABLE md_dept (
  id varchar(32) NOT NULL,
  dept_code varchar(255) NULL DEFAULT NULL,
  parent_dept_code varchar(32) NULL DEFAULT NULL,
  dept_name varchar(50) NULL DEFAULT NULL,
  is_leaf smallint NULL DEFAULT NULL,
  order_no integer NULL DEFAULT NULL,
  status smallint NULL DEFAULT NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  leader_user varchar(64) NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE md_dept IS '主数据 部门';
COMMENT ON COLUMN md_dept.id IS '部门ID';
COMMENT ON COLUMN md_dept.dept_code IS '部门编码';
COMMENT ON COLUMN md_dept.parent_dept_code IS '父部门编码';
COMMENT ON COLUMN md_dept.dept_name IS '部门名称';
COMMENT ON COLUMN md_dept.is_leaf IS '是否叶子节点（1是，0不是）';
COMMENT ON COLUMN md_dept.order_no IS '排序码';
COMMENT ON COLUMN md_dept.status IS '状态（1启用，0停用）';
COMMENT ON COLUMN md_dept.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN md_dept.create_by IS '创建人';
COMMENT ON COLUMN md_dept.create_time IS '创建时间';
COMMENT ON COLUMN md_dept.update_by IS '更新人';
COMMENT ON COLUMN md_dept.update_time IS '更新时间';
COMMENT ON COLUMN md_dept.leader_user IS '部门负责人（sys_account.user_name 登录名，可空）';

CREATE TABLE md_person (
  id varchar(32) NOT NULL,
  real_name varchar(50) NULL DEFAULT NULL,
  id_card char(18) NULL DEFAULT NULL,
  birthday date NULL DEFAULT NULL,
  nation varchar(20) NULL DEFAULT NULL,
  address varchar(255) NULL DEFAULT NULL,
  native_place varchar(100) NULL DEFAULT NULL,
  gender smallint NULL DEFAULT NULL,
  marital_status smallint NULL DEFAULT NULL,
  education smallint NULL DEFAULT NULL,
  person_code varchar(30) NULL DEFAULT NULL,
  photo varchar(255) NULL DEFAULT NULL,
  mobile varchar(11) NULL DEFAULT NULL,
  emergency_contact varchar(20) NULL DEFAULT NULL,
  emergency_phone varchar(11) NULL DEFAULT NULL,
  email varchar(50) NULL DEFAULT NULL,
  entry_date date NULL DEFAULT NULL,
  leave_date date NULL DEFAULT NULL,
  person_type smallint NULL DEFAULT NULL,
  order_no integer NULL DEFAULT NULL,
  status smallint NULL DEFAULT NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE md_person IS '主数据 人员';
COMMENT ON COLUMN md_person.id IS '主键';
COMMENT ON COLUMN md_person.real_name IS '真实姓名';
COMMENT ON COLUMN md_person.id_card IS '身份证号';
COMMENT ON COLUMN md_person.birthday IS '出生日期';
COMMENT ON COLUMN md_person.nation IS '民族';
COMMENT ON COLUMN md_person.address IS '户籍 / 常住地址';
COMMENT ON COLUMN md_person.native_place IS '籍贯';
COMMENT ON COLUMN md_person.gender IS '性别：1男2女';
COMMENT ON COLUMN md_person.marital_status IS '婚姻状况：1未婚2已婚3离异4丧偶';
COMMENT ON COLUMN md_person.education IS '学历:1小学2初中3高中4大专5本科6研究生';
COMMENT ON COLUMN md_person.person_code IS '人员编码';
COMMENT ON COLUMN md_person.photo IS '人员照片';
COMMENT ON COLUMN md_person.mobile IS '手机号（档案联系方式）';
COMMENT ON COLUMN md_person.emergency_contact IS '紧急联系人';
COMMENT ON COLUMN md_person.emergency_phone IS '紧急联系电话';
COMMENT ON COLUMN md_person.email IS '邮箱（档案联系方式）';
COMMENT ON COLUMN md_person.entry_date IS '入职日期';
COMMENT ON COLUMN md_person.leave_date IS '离职日期';
COMMENT ON COLUMN md_person.person_type IS '人员类型：1正式员工2外协3临时人员';
COMMENT ON COLUMN md_person.order_no IS '排序码';
COMMENT ON COLUMN md_person.status IS '状态（1在职2试用3离职4退休）';
COMMENT ON COLUMN md_person.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN md_person.create_by IS '创建人';
COMMENT ON COLUMN md_person.create_time IS '创建时间';
COMMENT ON COLUMN md_person.update_by IS '更新人';
COMMENT ON COLUMN md_person.update_time IS '更新时间';

CREATE TABLE md_person_dept (
  id varchar(32) NOT NULL,
  person_id varchar(32) NULL DEFAULT NULL,
  dept_id varchar(32) NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE md_person_dept IS '主数据 人员 部门 关系表';
COMMENT ON COLUMN md_person_dept.id IS '主键';
COMMENT ON COLUMN md_person_dept.person_id IS '人员ID';
COMMENT ON COLUMN md_person_dept.dept_id IS '部门ID';

CREATE TABLE md_person_post (
  id varchar(32) NOT NULL,
  person_id varchar(32) NULL DEFAULT NULL,
  post_id varchar(32) NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE md_person_post IS '主数据 人员 岗位 关系表';
COMMENT ON COLUMN md_person_post.id IS '主键';
COMMENT ON COLUMN md_person_post.person_id IS '人员ID';
COMMENT ON COLUMN md_person_post.post_id IS '岗位ID';

CREATE TABLE md_post (
  id varchar(32) NOT NULL,
  post_code varchar(50) NOT NULL,
  post_name varchar(50) NOT NULL,
  post_description varchar(100) NULL DEFAULT NULL,
  order_no integer NULL DEFAULT NULL,
  status smallint NULL DEFAULT NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE md_post IS '主数据 岗位';
COMMENT ON COLUMN md_post.id IS '主键';
COMMENT ON COLUMN md_post.post_code IS '岗位编码';
COMMENT ON COLUMN md_post.post_name IS '岗位名称';
COMMENT ON COLUMN md_post.post_description IS '岗位描述';
COMMENT ON COLUMN md_post.order_no IS '排序码';
COMMENT ON COLUMN md_post.status IS '状态（1启用，0停用）';
COMMENT ON COLUMN md_post.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN md_post.create_by IS '创建人';
COMMENT ON COLUMN md_post.create_time IS '创建时间';
COMMENT ON COLUMN md_post.update_by IS '更新人';
COMMENT ON COLUMN md_post.update_time IS '更新时间';

CREATE TABLE online_diagram (
  id varchar(32) NOT NULL,
  doc_name varchar(100) NOT NULL,
  snapshot text NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE online_diagram IS '在线文档-流程图架构图';
COMMENT ON COLUMN online_diagram.id IS '雪花ID';
COMMENT ON COLUMN online_diagram.doc_name IS '文档名称';
COMMENT ON COLUMN online_diagram.snapshot IS '流程图快照JSON（AntV X6 graph.toJSON）';
COMMENT ON COLUMN online_diagram.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN online_diagram.create_by IS '创建人';
COMMENT ON COLUMN online_diagram.create_time IS '创建时间';
COMMENT ON COLUMN online_diagram.update_by IS '更新人';
COMMENT ON COLUMN online_diagram.update_time IS '更新时间';
CREATE INDEX idx_online_diagram_idx_online_dg_user ON online_diagram (create_by, update_time);

CREATE TABLE online_form (
  id varchar(32) NOT NULL,
  form_name varchar(100) NOT NULL,
  remark varchar(255) NULL DEFAULT NULL,
  schema_json text NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE online_form IS '在线表单（流程审批，可被流程定义绑定）';
COMMENT ON COLUMN online_form.id IS '雪花ID';
COMMENT ON COLUMN online_form.form_name IS '表单名称';
COMMENT ON COLUMN online_form.remark IS '备注';
COMMENT ON COLUMN online_form.schema_json IS '表单设计JSON（字段列表：type/label/key/placeholder/required/options）';
COMMENT ON COLUMN online_form.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN online_form.create_by IS '创建人';
COMMENT ON COLUMN online_form.create_time IS '创建时间';
COMMENT ON COLUMN online_form.update_by IS '更新人';
COMMENT ON COLUMN online_form.update_time IS '更新时间';
CREATE INDEX idx_online_form_idx_online_form_user ON online_form (create_by, update_time);

CREATE TABLE online_mindmap (
  id varchar(32) NOT NULL,
  doc_name varchar(100) NOT NULL,
  snapshot text NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE online_mindmap IS '在线文档-思维导图';
COMMENT ON COLUMN online_mindmap.id IS '雪花ID';
COMMENT ON COLUMN online_mindmap.doc_name IS '文档名称';
COMMENT ON COLUMN online_mindmap.snapshot IS '思维导图快照JSON（simple-mind-map getData）';
COMMENT ON COLUMN online_mindmap.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN online_mindmap.create_by IS '创建人';
COMMENT ON COLUMN online_mindmap.create_time IS '创建时间';
COMMENT ON COLUMN online_mindmap.update_by IS '更新人';
COMMENT ON COLUMN online_mindmap.update_time IS '更新时间';
CREATE INDEX idx_online_mindmap_idx_online_mm_user ON online_mindmap (create_by, update_time);

CREATE TABLE rpt_dataset (
  id varchar(32) NOT NULL,
  template_id varchar(32) NOT NULL,
  ds_id varchar(32) NULL DEFAULT NULL,
  dataset_code varchar(64) NOT NULL,
  dataset_name varchar(100) NOT NULL,
  sql_text text NOT NULL,
  params_json text NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE rpt_dataset IS '报表数据集';
COMMENT ON COLUMN rpt_dataset.id IS '主键';
COMMENT ON COLUMN rpt_dataset.template_id IS '所属模板ID（设计整体在「模板设计」，数据集随模板复用）';
COMMENT ON COLUMN rpt_dataset.ds_id IS '引用数据源ID（为空=使用系统主库）';
COMMENT ON COLUMN rpt_dataset.dataset_code IS '数据集编码（模板内唯一）';
COMMENT ON COLUMN rpt_dataset.dataset_name IS '数据集名称';
COMMENT ON COLUMN rpt_dataset.sql_text IS '查询 SQL（仅 SELECT，执行前经 SqlGuard 校验）';
COMMENT ON COLUMN rpt_dataset.params_json IS '参数定义 JSON 数组';
COMMENT ON COLUMN rpt_dataset.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN rpt_dataset.create_by IS '创建者';
COMMENT ON COLUMN rpt_dataset.create_time IS '创建时间';
COMMENT ON COLUMN rpt_dataset.update_by IS '更新者';
COMMENT ON COLUMN rpt_dataset.update_time IS '更新时间';
CREATE INDEX idx_rpt_dataset_idx_rpt_dataset_template ON rpt_dataset (template_id);

CREATE TABLE rpt_report (
  id varchar(32) NOT NULL,
  report_code varchar(64) NOT NULL,
  report_name varchar(100) NOT NULL,
  report_type char(1) NULL DEFAULT '1',
  template_id varchar(32) NULL DEFAULT NULL,
  config_json text NULL,
  status smallint NULL DEFAULT 0,
  publish_time timestamp NULL DEFAULT NULL,
  remark varchar(255) NULL DEFAULT NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE rpt_report IS '报表主表';
COMMENT ON COLUMN rpt_report.id IS '主键';
COMMENT ON COLUMN rpt_report.report_code IS '报表编码（查看页路由用，全库唯一）';
COMMENT ON COLUMN rpt_report.report_name IS '报表名称';
COMMENT ON COLUMN rpt_report.report_type IS '报表类型（1明细表 2汇总表 3自由格式）';
COMMENT ON COLUMN rpt_report.template_id IS '来源模板ID（新增时选择，创建时复制模板快照，之后解耦）';
COMMENT ON COLUMN rpt_report.config_json IS '报表配置 JSON（Univer snapshot + 参数定义 + 单元格绑定）';
COMMENT ON COLUMN rpt_report.status IS '状态（0草稿 1已发布 2停用）';
COMMENT ON COLUMN rpt_report.publish_time IS '发布时间';
COMMENT ON COLUMN rpt_report.remark IS '备注';
COMMENT ON COLUMN rpt_report.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN rpt_report.create_by IS '创建者';
COMMENT ON COLUMN rpt_report.create_time IS '创建时间';
COMMENT ON COLUMN rpt_report.update_by IS '更新者';
COMMENT ON COLUMN rpt_report.update_time IS '更新时间';
CREATE INDEX idx_rpt_report_idx_rpt_report_code ON rpt_report (report_code);
CREATE INDEX idx_rpt_report_idx_rpt_report_template ON rpt_report (template_id);

CREATE TABLE rpt_template (
  id varchar(32) NOT NULL,
  template_code varchar(64) NOT NULL,
  template_name varchar(100) NOT NULL,
  template_type char(1) NULL DEFAULT '1',
  config_json text NULL,
  status smallint NULL DEFAULT 1,
  remark varchar(255) NULL DEFAULT NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE rpt_template IS '报表模板';
COMMENT ON COLUMN rpt_template.id IS '主键';
COMMENT ON COLUMN rpt_template.template_code IS '模板编码（全库唯一）';
COMMENT ON COLUMN rpt_template.template_name IS '模板名称';
COMMENT ON COLUMN rpt_template.template_type IS '模板类型（1明细表 2汇总表 3自由格式）';
COMMENT ON COLUMN rpt_template.config_json IS '模板配置 JSON（Univer snapshot + 参数定义 + 单元格绑定）';
COMMENT ON COLUMN rpt_template.status IS '状态（1启用 0停用）';
COMMENT ON COLUMN rpt_template.remark IS '备注';
COMMENT ON COLUMN rpt_template.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN rpt_template.create_by IS '创建者';
COMMENT ON COLUMN rpt_template.create_time IS '创建时间';
COMMENT ON COLUMN rpt_template.update_by IS '更新者';
COMMENT ON COLUMN rpt_template.update_time IS '更新时间';
CREATE UNIQUE INDEX idx_rpt_template_uk_rpt_template_code ON rpt_template (template_code);

CREATE TABLE sys_account (
  id varchar(32) NOT NULL,
  person_id varchar(32) NULL DEFAULT NULL,
  user_name varchar(32) NOT NULL,
  nick_name varchar(50) NULL DEFAULT NULL,
  avatar varchar(255) NULL DEFAULT NULL,
  mobile varchar(11) NULL DEFAULT NULL,
  email varchar(50) NULL DEFAULT NULL,
  password varchar(128) NOT NULL,
  pwd_reset_required smallint NOT NULL DEFAULT 0,
  status smallint NULL DEFAULT NULL,
  order_no integer NULL DEFAULT NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  theme varchar(32) NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE sys_account IS '用户账号表';
COMMENT ON COLUMN sys_account.id IS '主键';
COMMENT ON COLUMN sys_account.person_id IS '人员ID';
COMMENT ON COLUMN sys_account.user_name IS '用户名（登录名）';
COMMENT ON COLUMN sys_account.nick_name IS '昵称（系统内展示名）';
COMMENT ON COLUMN sys_account.avatar IS '头像';
COMMENT ON COLUMN sys_account.mobile IS '手机号（登录凭证/短信验证）';
COMMENT ON COLUMN sys_account.email IS '邮箱（找回密码/通知）';
COMMENT ON COLUMN sys_account.password IS '密码';
COMMENT ON COLUMN sys_account.pwd_reset_required IS '是否要求下次登录修改密码（1是0否）';
COMMENT ON COLUMN sys_account.status IS '账号状态（1正常2冻结）';
COMMENT ON COLUMN sys_account.order_no IS '排序码';
COMMENT ON COLUMN sys_account.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN sys_account.create_by IS '创建人';
COMMENT ON COLUMN sys_account.create_time IS '创建时间';
COMMENT ON COLUMN sys_account.update_by IS '更新人';
COMMENT ON COLUMN sys_account.update_time IS '更新时间';
COMMENT ON COLUMN sys_account.theme IS '界面主题偏好（classic/ink/inkDark/tech，空值按 classic 处理）';

CREATE TABLE sys_account_role (
  id varchar(32) NOT NULL,
  account_id varchar(32) NULL DEFAULT NULL,
  role_id varchar(32) NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE sys_account_role IS '账号角色关系表';
COMMENT ON COLUMN sys_account_role.id IS '主键';
COMMENT ON COLUMN sys_account_role.account_id IS '账号ID';
COMMENT ON COLUMN sys_account_role.role_id IS '角色ID';

CREATE TABLE sys_config (
  id varchar(32) NOT NULL,
  config_name varchar(50) NOT NULL,
  config_description varchar(100) NULL DEFAULT NULL,
  config_key varchar(100) NULL DEFAULT NULL,
  config_value varchar(100) NULL DEFAULT NULL,
  config_type smallint NULL DEFAULT NULL,
  order_no integer NULL DEFAULT NULL,
  status smallint NULL DEFAULT NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE sys_config IS '参数配置表';
COMMENT ON COLUMN sys_config.id IS '主键';
COMMENT ON COLUMN sys_config.config_name IS '参数名称';
COMMENT ON COLUMN sys_config.config_description IS '参数描述';
COMMENT ON COLUMN sys_config.config_key IS '参数键名';
COMMENT ON COLUMN sys_config.config_value IS '参数键值';
COMMENT ON COLUMN sys_config.config_type IS '参数类型(1系统2业务)';
COMMENT ON COLUMN sys_config.order_no IS '排序码';
COMMENT ON COLUMN sys_config.status IS '状态（1启用，0停用）';
COMMENT ON COLUMN sys_config.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN sys_config.create_by IS '创建人';
COMMENT ON COLUMN sys_config.create_time IS '创建时间';
COMMENT ON COLUMN sys_config.update_by IS '更新人';
COMMENT ON COLUMN sys_config.update_time IS '更新时间';

CREATE TABLE sys_datasource (
  id varchar(32) NOT NULL,
  ds_name varchar(100) NOT NULL,
  ds_type varchar(20) NOT NULL,
  jdbc_url varchar(500) NOT NULL,
  username varchar(100) NULL DEFAULT NULL,
  password varchar(500) NULL DEFAULT NULL,
  status smallint NULL DEFAULT 1,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE sys_datasource IS '统一数据源（报表/API/大屏/代码生成共用）';
COMMENT ON COLUMN sys_datasource.id IS '主键';
COMMENT ON COLUMN sys_datasource.ds_name IS '数据源名称';
COMMENT ON COLUMN sys_datasource.ds_type IS '数据源类型（mysql/mariadb/postgresql/oracle/sqlserver/dm/kingbase/h2）';
COMMENT ON COLUMN sys_datasource.jdbc_url IS 'JDBC 连接串（支持 mysql/mariadb/postgresql/oracle/sqlserver/dm/kingbase/h2 协议）';
COMMENT ON COLUMN sys_datasource.username IS '用户名';
COMMENT ON COLUMN sys_datasource.password IS '密码（AES/GCM 加密存储，密钥 xuanchen.sys.encrypt-key）';
COMMENT ON COLUMN sys_datasource.status IS '状态（1启用 0停用）';
COMMENT ON COLUMN sys_datasource.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN sys_datasource.create_by IS '创建者';
COMMENT ON COLUMN sys_datasource.create_time IS '创建时间';
COMMENT ON COLUMN sys_datasource.update_by IS '更新者';
COMMENT ON COLUMN sys_datasource.update_time IS '更新时间';

CREATE TABLE sys_dict (
  id varchar(32) NOT NULL,
  dict_code varchar(100) NOT NULL,
  dict_name varchar(100) NOT NULL,
  order_no integer NULL DEFAULT NULL,
  status smallint NULL DEFAULT NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE sys_dict IS '字典表';
COMMENT ON COLUMN sys_dict.id IS '主键';
COMMENT ON COLUMN sys_dict.dict_code IS '字典编码';
COMMENT ON COLUMN sys_dict.dict_name IS '字典名称';
COMMENT ON COLUMN sys_dict.order_no IS '排序码';
COMMENT ON COLUMN sys_dict.status IS '状态（1启用，0停用）';
COMMENT ON COLUMN sys_dict.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN sys_dict.create_by IS '创建人';
COMMENT ON COLUMN sys_dict.create_time IS '创建时间';
COMMENT ON COLUMN sys_dict.update_by IS '更新人';
COMMENT ON COLUMN sys_dict.update_time IS '更新时间';

CREATE TABLE sys_dict_item (
  id varchar(32) NOT NULL,
  dict_code varchar(32) NOT NULL,
  dict_item_text varchar(100) NOT NULL,
  dict_item_value varchar(100) NOT NULL,
  order_no integer NULL DEFAULT NULL,
  status smallint NULL DEFAULT NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  color varchar(32) NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE sys_dict_item IS '字典明细表';
COMMENT ON COLUMN sys_dict_item.id IS '主键';
COMMENT ON COLUMN sys_dict_item.dict_code IS '字典编码';
COMMENT ON COLUMN sys_dict_item.dict_item_text IS '字典文本';
COMMENT ON COLUMN sys_dict_item.dict_item_value IS '字典值';
COMMENT ON COLUMN sys_dict_item.order_no IS '排序码';
COMMENT ON COLUMN sys_dict_item.status IS '状态（1启用，0停用）';
COMMENT ON COLUMN sys_dict_item.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN sys_dict_item.create_by IS '创建人';
COMMENT ON COLUMN sys_dict_item.create_time IS '创建时间';
COMMENT ON COLUMN sys_dict_item.update_by IS '更新人';
COMMENT ON COLUMN sys_dict_item.update_time IS '更新时间';
COMMENT ON COLUMN sys_dict_item.color IS '标签颜色（ant-design-vue 预设色名，如 green/blue/volcano/default）';

CREATE TABLE sys_job (
  id varchar(32) NOT NULL,
  job_code varchar(64) NOT NULL,
  job_name varchar(100) NOT NULL,
  job_group varchar(32) NOT NULL DEFAULT 'system',
  job_type smallint NOT NULL DEFAULT 1,
  handler varchar(128) NOT NULL,
  params varchar(1000) NULL DEFAULT NULL,
  cron varchar(50) NULL DEFAULT NULL,
  fixed_delay_ms bigint NULL DEFAULT NULL,
  enabled smallint NOT NULL DEFAULT 1,
  allow_concurrent smallint NOT NULL DEFAULT 0,
  lock_ttl_seconds integer NOT NULL DEFAULT 300,
  timeout_seconds integer NOT NULL DEFAULT 300,
  retry_max integer NOT NULL DEFAULT 3,
  retry_backoff_seconds integer NOT NULL DEFAULT 60,
  misfire_policy smallint NOT NULL DEFAULT 1,
  next_run_time timestamp NULL DEFAULT NULL,
  last_run_time timestamp NULL DEFAULT NULL,
  last_status smallint NULL DEFAULT NULL,
  last_duration_ms bigint NULL DEFAULT NULL,
  last_error varchar(500) NULL DEFAULT NULL,
  fail_count integer NOT NULL DEFAULT 0,
  dead_flag smallint NOT NULL DEFAULT 0,
  dead_time timestamp NULL DEFAULT NULL,
  owner varchar(64) NULL DEFAULT NULL,
  remark varchar(255) NULL DEFAULT NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE sys_job IS '统一任务调度';
COMMENT ON COLUMN sys_job.id IS '雪花ID';
COMMENT ON COLUMN sys_job.job_code IS '任务编码（唯一，如 fileClean / noticePublish）';
COMMENT ON COLUMN sys_job.job_name IS '任务名称';
COMMENT ON COLUMN sys_job.job_group IS '分组：system/business/file/api/cache';
COMMENT ON COLUMN sys_job.job_type IS '1系统运维任务 2业务配置任务';
COMMENT ON COLUMN sys_job.handler IS 'JobHandler SPI code，或 Spring bean 名';
COMMENT ON COLUMN sys_job.params IS '任务参数 JSON（如 {\"taskId\":\"...\"}）';
COMMENT ON COLUMN sys_job.cron IS 'Spring 6 位 cron；与 fixed_delay_ms 二选一';
COMMENT ON COLUMN sys_job.fixed_delay_ms IS '固定间隔（毫秒）；cron 为空时生效';
COMMENT ON COLUMN sys_job.enabled IS '0停用 1启用';
COMMENT ON COLUMN sys_job.allow_concurrent IS '是否允许同任务并发（默认否）';
COMMENT ON COLUMN sys_job.lock_ttl_seconds IS '分布式锁 TTL';
COMMENT ON COLUMN sys_job.timeout_seconds IS '单次执行超时';
COMMENT ON COLUMN sys_job.retry_max IS '连续失败重试上限';
COMMENT ON COLUMN sys_job.retry_backoff_seconds IS '退避基数（指数，上限 1h）';
COMMENT ON COLUMN sys_job.misfire_policy IS '1立即补跑 2跳过本次 3按最后时间顺延';
COMMENT ON COLUMN sys_job.next_run_time IS '下次执行时间（NULL=尽快）';
COMMENT ON COLUMN sys_job.last_status IS '1成功 2失败 3超时 4跳过';
COMMENT ON COLUMN sys_job.dead_flag IS '1死信（调度跳过，需手动恢复）';
COMMENT ON COLUMN sys_job.owner IS '负责人（告警接收人）';
CREATE UNIQUE INDEX idx_sys_job_uk_sys_job_code ON sys_job (job_code);
CREATE INDEX idx_sys_job_idx_sys_job_next ON sys_job (enabled, dead_flag, next_run_time);

CREATE TABLE sys_menu (
  id varchar(32) NOT NULL,
  parent_id varchar(32) NULL DEFAULT NULL,
  path varchar(255) NULL DEFAULT NULL,
  name varchar(50) NULL DEFAULT NULL,
  component varchar(255) NULL DEFAULT NULL,
  perms varchar(100) NULL DEFAULT NULL,
  title varchar(50) NULL DEFAULT NULL,
  icon varchar(100) NULL DEFAULT NULL,
  menu_type char(1) NULL DEFAULT NULL,
  is_leaf smallint NULL DEFAULT NULL,
  order_no integer NULL DEFAULT NULL,
  status smallint NULL DEFAULT NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE sys_menu IS '菜单权限表';
COMMENT ON COLUMN sys_menu.id IS '菜单ID';
COMMENT ON COLUMN sys_menu.parent_id IS '父菜单ID';
COMMENT ON COLUMN sys_menu.path IS '路由地址';
COMMENT ON COLUMN sys_menu.name IS '路由名称';
COMMENT ON COLUMN sys_menu.component IS '组件路径';
COMMENT ON COLUMN sys_menu.perms IS '权限标识';
COMMENT ON COLUMN sys_menu.title IS '标题';
COMMENT ON COLUMN sys_menu.icon IS '菜单图标';
COMMENT ON COLUMN sys_menu.menu_type IS '菜单类型（M目录 C菜单 F按钮）';
COMMENT ON COLUMN sys_menu.is_leaf IS '是否叶子节点（1是，0不是）';
COMMENT ON COLUMN sys_menu.order_no IS '排序码';
COMMENT ON COLUMN sys_menu.status IS '状态（1启用，0停用）';
COMMENT ON COLUMN sys_menu.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN sys_menu.create_by IS '创建人';
COMMENT ON COLUMN sys_menu.create_time IS '创建时间';
COMMENT ON COLUMN sys_menu.update_by IS '更新人';
COMMENT ON COLUMN sys_menu.update_time IS '更新时间';

CREATE TABLE sys_notice (
  id varchar(32) NOT NULL,
  title varchar(100) NULL DEFAULT NULL,
  content text NULL,
  content_json text NULL,
  content_text varchar(500) NULL DEFAULT NULL,
  content_format smallint NOT NULL DEFAULT 1,
  publish_type smallint NOT NULL DEFAULT 1,
  publish_time timestamp NULL DEFAULT NULL,
  status integer NULL DEFAULT 1,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE sys_notice IS '通知表';
COMMENT ON COLUMN sys_notice.id IS '主键';
COMMENT ON COLUMN sys_notice.title IS '通知标题';
COMMENT ON COLUMN sys_notice.content IS '兼容列：服务端派生的净化 HTML';
COMMENT ON COLUMN sys_notice.content_json IS '权威副本：schema v1 的 Tiptap JSON';
COMMENT ON COLUMN sys_notice.content_text IS '纯文本摘要：列表/检索，服务端派生';
COMMENT ON COLUMN sys_notice.content_format IS '1=存量 Quill HTML 2=Tiptap JSON';
COMMENT ON COLUMN sys_notice.publish_type IS '发布方式(1立即发布 2定时发布)';
COMMENT ON COLUMN sys_notice.publish_time IS '定时发布时间（publish_type=2 时必填）';
COMMENT ON COLUMN sys_notice.status IS '状态(0待发布 1已发布 2已撤销 3已取消定时)';
COMMENT ON COLUMN sys_notice.create_by IS '创建人';
COMMENT ON COLUMN sys_notice.create_time IS '创建时间';
COMMENT ON COLUMN sys_notice.update_by IS '更新人';
COMMENT ON COLUMN sys_notice.update_time IS '更新时间';
CREATE INDEX idx_sys_notice_idx_notice_schedule ON sys_notice (status, publish_time);

CREATE TABLE sys_notice_status (
  id varchar(32) NOT NULL,
  notice_id varchar(32) NULL DEFAULT NULL,
  user_id varchar(32) NULL DEFAULT NULL,
  read_status smallint NULL DEFAULT 0,
  read_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE sys_notice_status IS '通知 阅读状态表';
COMMENT ON COLUMN sys_notice_status.id IS '主键';
COMMENT ON COLUMN sys_notice_status.notice_id IS '通知编码';
COMMENT ON COLUMN sys_notice_status.user_id IS '用户';
COMMENT ON COLUMN sys_notice_status.read_status IS '是否已读(0未读1已读)';
COMMENT ON COLUMN sys_notice_status.read_time IS '阅读时间';
CREATE INDEX idx_sys_notice_status_idx_notice_status_notice ON sys_notice_status (notice_id);
CREATE INDEX idx_sys_notice_status_idx_notice_status_user ON sys_notice_status (user_id, read_status);

CREATE TABLE sys_notice_target (
  id varchar(32) NOT NULL,
  notice_id varchar(32) NOT NULL,
  target_type smallint NOT NULL,
  target_id varchar(64) NULL DEFAULT NULL,
  target_name varchar(200) NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE sys_notice_target IS '通知 接收范围表';
COMMENT ON COLUMN sys_notice_target.id IS '主键';
COMMENT ON COLUMN sys_notice_target.notice_id IS '通知ID';
COMMENT ON COLUMN sys_notice_target.target_type IS '范围类型(1全部人员 2部门 3角色 4人员)';
COMMENT ON COLUMN sys_notice_target.target_id IS '部门编码 / 角色ID / 登录名；全部人员为 NULL';
COMMENT ON COLUMN sys_notice_target.target_name IS '范围显示名（发布时快照）';
CREATE INDEX idx_sys_notice_target_idx_notice_target_notice ON sys_notice_target (notice_id);

CREATE TABLE sys_role (
  id varchar(32) NOT NULL,
  role_code varchar(50) NOT NULL,
  role_name varchar(50) NOT NULL,
  role_description varchar(100) NULL DEFAULT NULL,
  order_no integer NULL DEFAULT NULL,
  status smallint NULL DEFAULT NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE sys_role IS '角色表';
COMMENT ON COLUMN sys_role.id IS '主键';
COMMENT ON COLUMN sys_role.role_code IS '角色编码';
COMMENT ON COLUMN sys_role.role_name IS '角色名称';
COMMENT ON COLUMN sys_role.role_description IS '角色描述';
COMMENT ON COLUMN sys_role.order_no IS '排序码';
COMMENT ON COLUMN sys_role.status IS '状态（1启用，0停用）';
COMMENT ON COLUMN sys_role.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN sys_role.create_by IS '创建人';
COMMENT ON COLUMN sys_role.create_time IS '创建时间';
COMMENT ON COLUMN sys_role.update_by IS '更新人';
COMMENT ON COLUMN sys_role.update_time IS '更新时间';

CREATE TABLE sys_role_menu (
  id varchar(32) NOT NULL,
  role_id varchar(32) NULL DEFAULT NULL,
  menu_id varchar(32) NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE sys_role_menu IS '角色权限关系表';
COMMENT ON COLUMN sys_role_menu.id IS '主键';
COMMENT ON COLUMN sys_role_menu.role_id IS '角色ID';
COMMENT ON COLUMN sys_role_menu.menu_id IS '权限ID';

CREATE TABLE sys_todo (
  id varchar(32) NOT NULL,
  user_name varchar(64) NOT NULL,
  title varchar(200) NOT NULL,
  todo_type varchar(32) NULL DEFAULT NULL,
  priority smallint NOT NULL DEFAULT 2,
  due_date timestamp NULL DEFAULT NULL,
  status smallint NOT NULL DEFAULT 0,
  finish_time timestamp NULL DEFAULT NULL,
  create_by varchar(64) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(64) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE sys_todo IS '系统待办';
COMMENT ON COLUMN sys_todo.id IS '主键';
COMMENT ON COLUMN sys_todo.user_name IS '所属用户（sys_account.user_name）';
COMMENT ON COLUMN sys_todo.title IS '待办事项';
COMMENT ON COLUMN sys_todo.todo_type IS '待办类型（字典 todo_type，接口层必填，历史数据可为空）';
COMMENT ON COLUMN sys_todo.priority IS '优先级（1高 2中 3低）';
COMMENT ON COLUMN sys_todo.due_date IS '截止时间';
COMMENT ON COLUMN sys_todo.status IS '状态（0待办 1完成）';
COMMENT ON COLUMN sys_todo.finish_time IS '完成时间';
COMMENT ON COLUMN sys_todo.create_by IS '创建者';
COMMENT ON COLUMN sys_todo.create_time IS '创建时间';
COMMENT ON COLUMN sys_todo.update_by IS '更新者';
COMMENT ON COLUMN sys_todo.update_time IS '更新时间';
CREATE INDEX idx_sys_todo_idx_sys_todo_user_status ON sys_todo (user_name, status);
CREATE INDEX idx_sys_todo_idx_sys_todo_user_type ON sys_todo (user_name, todo_type);
CREATE INDEX idx_sys_todo_idx_sys_todo_due_date ON sys_todo (due_date);

CREATE TABLE sys_user_shortcut (
  id varchar(32) NOT NULL,
  user_name varchar(64) NOT NULL,
  menu_id varchar(32) NOT NULL,
  sort_no integer NOT NULL DEFAULT 0,
  create_by varchar(64) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(64) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE sys_user_shortcut IS '用户自定义快捷菜单';
COMMENT ON COLUMN sys_user_shortcut.id IS '主键';
COMMENT ON COLUMN sys_user_shortcut.user_name IS '所属用户（sys_account.user_name）';
COMMENT ON COLUMN sys_user_shortcut.menu_id IS '菜单 id（sys_menu.id）';
COMMENT ON COLUMN sys_user_shortcut.sort_no IS '排序号（展示顺序）';
COMMENT ON COLUMN sys_user_shortcut.create_by IS '创建者';
COMMENT ON COLUMN sys_user_shortcut.create_time IS '创建时间';
COMMENT ON COLUMN sys_user_shortcut.update_by IS '更新者';
COMMENT ON COLUMN sys_user_shortcut.update_time IS '更新时间';
CREATE UNIQUE INDEX idx_sys_user_shortcut_uk_sys_user_shortcut_user_menu ON sys_user_shortcut (user_name, menu_id);
CREATE INDEX idx_sys_user_shortcut_idx_sys_user_shortcut_user_sort ON sys_user_shortcut (user_name, sort_no);

CREATE TABLE vis_dataset (
  id varchar(32) NOT NULL,
  screen_id varchar(32) NOT NULL,
  dataset_key varchar(64) NOT NULL,
  dataset_name varchar(100) NOT NULL,
  sql_text text NOT NULL,
  ds_id varchar(32) NULL DEFAULT NULL,
  remark varchar(255) NULL DEFAULT NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE vis_dataset IS '大屏数据集';
COMMENT ON COLUMN vis_dataset.id IS '主键';
COMMENT ON COLUMN vis_dataset.screen_id IS '所属大屏ID';
COMMENT ON COLUMN vis_dataset.dataset_key IS '数据集编码（同一大屏内唯一，组件按它引用）';
COMMENT ON COLUMN vis_dataset.dataset_name IS '数据集名称';
COMMENT ON COLUMN vis_dataset.sql_text IS '查询 SQL（只允许单条 SELECT，服务端做安全校验）';
COMMENT ON COLUMN vis_dataset.ds_id IS '外部数据源ID（为空=系统主库；其他值=sys_datasource.id）';
COMMENT ON COLUMN vis_dataset.remark IS '备注';
COMMENT ON COLUMN vis_dataset.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN vis_dataset.create_by IS '创建者';
COMMENT ON COLUMN vis_dataset.create_time IS '创建时间';
COMMENT ON COLUMN vis_dataset.update_by IS '更新者';
COMMENT ON COLUMN vis_dataset.update_time IS '更新时间';
CREATE INDEX idx_vis_dataset_idx_vis_dataset_screen ON vis_dataset (screen_id);
CREATE INDEX idx_vis_dataset_idx_vis_dataset_key ON vis_dataset (screen_id, dataset_key);

CREATE TABLE vis_screen (
  id varchar(32) NOT NULL,
  screen_code varchar(64) NOT NULL,
  screen_name varchar(100) NOT NULL,
  config_json text NULL,
  thumbnail varchar(255) NULL DEFAULT NULL,
  status smallint NULL DEFAULT 0,
  is_home smallint NOT NULL DEFAULT 0,
  publish_time timestamp NULL DEFAULT NULL,
  remark varchar(255) NULL DEFAULT NULL,
  del_flag smallint NULL DEFAULT 0,
  create_by varchar(32) NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_by varchar(32) NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  screen_type smallint NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
);
COMMENT ON TABLE vis_screen IS '数据大屏';
COMMENT ON COLUMN vis_screen.id IS '主键';
COMMENT ON COLUMN vis_screen.screen_code IS '大屏编码（展示页路由用，全库唯一）';
COMMENT ON COLUMN vis_screen.screen_name IS '大屏名称';
COMMENT ON COLUMN vis_screen.config_json IS '大屏配置 JSON（画布 + 组件布局/样式/数据映射）';
COMMENT ON COLUMN vis_screen.thumbnail IS '缩略图（相对路径，列表/画廊展示用）';
COMMENT ON COLUMN vis_screen.status IS '状态（0草稿 1已发布 2停用）';
COMMENT ON COLUMN vis_screen.is_home IS '大屏首页标记（0否 1是，全局仅一张）';
COMMENT ON COLUMN vis_screen.publish_time IS '发布时间';
COMMENT ON COLUMN vis_screen.remark IS '备注';
COMMENT ON COLUMN vis_screen.del_flag IS '删除状态（0正常，1已删除）';
COMMENT ON COLUMN vis_screen.create_by IS '创建者';
COMMENT ON COLUMN vis_screen.create_time IS '创建时间';
COMMENT ON COLUMN vis_screen.update_by IS '更新者';
COMMENT ON COLUMN vis_screen.update_time IS '更新时间';
COMMENT ON COLUMN vis_screen.screen_type IS '大屏类型（0二维 1三维 2混合；由 config_json 的 mode 派生）';
CREATE INDEX idx_vis_screen_idx_vis_screen_code ON vis_screen (screen_code);
CREATE INDEX idx_vis_screen_idx_vis_screen_status ON vis_screen (status);
