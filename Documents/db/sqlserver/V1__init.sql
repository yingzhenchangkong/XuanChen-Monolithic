-- XuanChen 初始化脚本（由 Documents/db/gen_ddl.py 生成，请勿手工修改）
-- 目标数据库：sqlserver  |  表数量：75
-- 说明：主键为应用层雪花 ID（varchar(32)），不使用自增/序列；
--       时间由应用层写入；json/长文本统一映射为长文本类型。
-- SQL Server 注意：默认排序规则建议 Chinese_PRC_CI_AS；nvarchar 存中文；
--   本脚本未使用 IF NOT EXISTS，重复执行前请先清空目标库。

USE [xuanchen];
GO

CREATE TABLE [ai_config] (
  [config_key] nvarchar(64) NOT NULL,
  [config_value] nvarchar(max) NULL,
  [update_by] nvarchar(64) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([config_key])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'AI运行时配置（页面覆盖 application-ai.yml，保存即生效）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_config';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'配置键：models / rag.maxResults / rag.minScore / rag.chunkSize / rag.chunkOverlap / webSearch.enabled / webSearch.engines', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_config', @level2type=N'COLUMN', @level2name=N'config_key';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'配置值：models 为 JSON 数组，其余为标量或逗号分隔字符串', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_config', @level2type=N'COLUMN', @level2name=N'config_value';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'最后修改人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_config', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'最后修改时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_config', @level2type=N'COLUMN', @level2name=N'update_time';

CREATE TABLE [ai_document] (
  [id] nvarchar(32) NOT NULL,
  [kb_id] nvarchar(32) NOT NULL,
  [file_name] nvarchar(255) NULL DEFAULT NULL,
  [file_id] nvarchar(64) NULL DEFAULT NULL,
  [file_type] nvarchar(32) NULL DEFAULT NULL,
  [file_size] bigint NULL DEFAULT 0,
  [md5] nvarchar(32) NULL DEFAULT NULL,
  [status] nvarchar(16) NULL DEFAULT N'pending',
  [chunk_count] int NULL DEFAULT 0,
  [error_msg] nvarchar(1000) NULL DEFAULT NULL,
  [del_flag] int NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'AI知识库文档', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_document';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_document', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'所属知识库id', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_document', @level2type=N'COLUMN', @level2name=N'kb_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'文件名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_document', @level2type=N'COLUMN', @level2name=N'file_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'MinIO对象id（复用文件中心存储）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_document', @level2type=N'COLUMN', @level2name=N'file_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'文件类型(pdf/docx/xlsx/txt/md...)', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_document', @level2type=N'COLUMN', @level2name=N'file_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'文件大小(字节)', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_document', @level2type=N'COLUMN', @level2name=N'file_size';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'内容指纹(32位小写MD5,同知识库内容查重用)', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_document', @level2type=N'COLUMN', @level2name=N'md5';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'解析状态(pending待解析/parsing解析中/ready就绪/failed失败)', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_document', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'分块数量', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_document', @level2type=N'COLUMN', @level2name=N'chunk_count';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'解析失败原因', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_document', @level2type=N'COLUMN', @level2name=N'error_msg';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除标志(0正常1删除)', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_document', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_document', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_document', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_document', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_document', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE INDEX [idx_ai_document_idx_ai_doc_kb] ON [ai_document] ([kb_id]);
CREATE INDEX [idx_ai_document_idx_ai_doc_kb_md5] ON [ai_document] ([kb_id], [md5]);
CREATE INDEX [idx_ai_document_idx_ai_doc_status] ON [ai_document] ([status]);

CREATE TABLE [ai_kb] (
  [id] nvarchar(32) NOT NULL,
  [kb_name] nvarchar(100) NOT NULL,
  [kb_desc] nvarchar(500) NULL DEFAULT NULL,
  [embed_model] nvarchar(64) NULL DEFAULT N'bge-m3',
  [chunk_size] int NULL DEFAULT 500,
  [chunk_overlap] int NULL DEFAULT 50,
  [status] int NULL DEFAULT 1,
  [visibility] int NULL DEFAULT 1,
  [del_flag] int NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'AI知识库', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'知识库名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb', @level2type=N'COLUMN', @level2name=N'kb_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'知识库描述', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb', @level2type=N'COLUMN', @level2name=N'kb_desc';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'向量化模型（入库时的模型，更换模型需重新向量化）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb', @level2type=N'COLUMN', @level2name=N'embed_model';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'分块大小（字符）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb', @level2type=N'COLUMN', @level2name=N'chunk_size';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'分块重叠（字符）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb', @level2type=N'COLUMN', @level2name=N'chunk_overlap';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态(1启用0停用)', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'可见性(1公开-全员可见可用 2私有-仅属主与协作者)', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb', @level2type=N'COLUMN', @level2name=N'visibility';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除标志(0正常1删除)', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE INDEX [idx_ai_kb_idx_ai_kb_name] ON [ai_kb] ([kb_name]);

CREATE TABLE [ai_kb_collaborator] (
  [id] nvarchar(32) NOT NULL,
  [kb_id] nvarchar(32) NOT NULL,
  [username] nvarchar(64) NOT NULL,
  [permission] tinyint NOT NULL DEFAULT 2,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'AI知识库协作成员', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb_collaborator';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键（雪花）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb_collaborator', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'知识库id（ai_kb.id）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb_collaborator', @level2type=N'COLUMN', @level2name=N'kb_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'协作者登录名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb_collaborator', @level2type=N'COLUMN', @level2name=N'username';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'协作权限（1=可编辑，2=只读）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb_collaborator', @level2type=N'COLUMN', @level2name=N'permission';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建者（知识库属主）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb_collaborator', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb_collaborator', @level2type=N'COLUMN', @level2name=N'create_time';
CREATE UNIQUE INDEX [idx_ai_kb_collaborator_uk_kb_collab] ON [ai_kb_collaborator] ([kb_id], [username]);
CREATE INDEX [idx_ai_kb_collaborator_idx_kb_collab_user] ON [ai_kb_collaborator] ([username]);

CREATE TABLE [ai_kb_snapshot] (
  [id] nvarchar(32) NOT NULL,
  [kb_id] nvarchar(32) NOT NULL,
  [snapshot_name] nvarchar(100) NULL DEFAULT NULL,
  [config_json] nvarchar(max) NULL,
  [doc_json] nvarchar(max) NULL,
  [doc_count] int NULL DEFAULT 0,
  [remark] nvarchar(500) NULL DEFAULT NULL,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'AI知识库快照（配置+文档清单，回滚走重新解析）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb_snapshot';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键（雪花）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb_snapshot', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'所属知识库id（ai_kb.id）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb_snapshot', @level2type=N'COLUMN', @level2name=N'kb_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'快照名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb_snapshot', @level2type=N'COLUMN', @level2name=N'snapshot_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'知识库配置快照(JSON)：名称/描述/向量模型/分块参数/状态/可见性', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb_snapshot', @level2type=N'COLUMN', @level2name=N'config_json';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'文档清单快照(JSON数组)：fileId/fileName/fileType/md5，不复制文件本体', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb_snapshot', @level2type=N'COLUMN', @level2name=N'doc_json';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'快照时文档数量', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb_snapshot', @level2type=N'COLUMN', @level2name=N'doc_count';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'备注', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb_snapshot', @level2type=N'COLUMN', @level2name=N'remark';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb_snapshot', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_kb_snapshot', @level2type=N'COLUMN', @level2name=N'create_time';
CREATE INDEX [idx_ai_kb_snapshot_idx_ai_kbsnap_kb] ON [ai_kb_snapshot] ([kb_id]);

CREATE TABLE [ai_message] (
  [id] nvarchar(32) NOT NULL,
  [session_id] nvarchar(32) NOT NULL,
  [role] nvarchar(16) NOT NULL,
  [content] nvarchar(max) NULL,
  [refs] nvarchar(max) NULL,
  [feedback] int NULL DEFAULT 0,
  [input_tokens] int NULL DEFAULT NULL,
  [output_tokens] int NULL DEFAULT NULL,
  [first_token_ms] int NULL DEFAULT NULL,
  [total_ms] int NULL DEFAULT NULL,
  [model_id] nvarchar(64) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'AI问答消息', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_message';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_message', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'所属会话id', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_message', @level2type=N'COLUMN', @level2name=N'session_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'角色(user用户/assistant助手)', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_message', @level2type=N'COLUMN', @level2name=N'role';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'消息内容（Markdown）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_message', @level2type=N'COLUMN', @level2name=N'content';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'引用列表（命中的文档名/分块摘要/分块id）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_message', @level2type=N'COLUMN', @level2name=N'refs';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'用户反馈：0无/1赞/-1踩', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_message', @level2type=N'COLUMN', @level2name=N'feedback';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'本轮输入token数（Ollama prompt_eval_count）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_message', @level2type=N'COLUMN', @level2name=N'input_tokens';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'本轮输出token数（Ollama eval_count）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_message', @level2type=N'COLUMN', @level2name=N'output_tokens';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'首token延迟（毫秒，用户消息落库后开始计时）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_message', @level2type=N'COLUMN', @level2name=N'first_token_ms';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'整轮流式总耗时（毫秒）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_message', @level2type=N'COLUMN', @level2name=N'total_ms';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'实际使用的对话模型标识', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_message', @level2type=N'COLUMN', @level2name=N'model_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_message', @level2type=N'COLUMN', @level2name=N'create_time';
CREATE INDEX [idx_ai_message_idx_ai_msg_session] ON [ai_message] ([session_id]);

CREATE TABLE [ai_prompt_template] (
  [id] nvarchar(32) NOT NULL,
  [template_name] nvarchar(100) NOT NULL,
  [template_desc] nvarchar(500) NULL DEFAULT NULL,
  [prompt_content] nvarchar(max) NULL,
  [is_default] tinyint NULL DEFAULT 0,
  [status] int NULL DEFAULT 1,
  [del_flag] int NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'AI提示词模板（助手角色设定）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_prompt_template';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键（雪花）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_prompt_template', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'模板名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_prompt_template', @level2type=N'COLUMN', @level2name=N'template_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'用途说明', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_prompt_template', @level2type=N'COLUMN', @level2name=N'template_desc';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'角色设定文本（覆盖系统提示词首段；RAG 引用规则由后端拼接不可覆盖）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_prompt_template', @level2type=N'COLUMN', @level2name=N'prompt_content';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'是否默认(1是0否；全局最多一条，助手未选模板时使用)', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_prompt_template', @level2type=N'COLUMN', @level2name=N'is_default';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态(1启用0停用)', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_prompt_template', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除标志(0正常1删除)', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_prompt_template', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_prompt_template', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_prompt_template', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_prompt_template', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_prompt_template', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE INDEX [idx_ai_prompt_template_idx_ai_prompt_name] ON [ai_prompt_template] ([template_name]);

CREATE TABLE [ai_quota] (
  [id] nvarchar(32) NOT NULL,
  [username] nvarchar(64) NOT NULL,
  [quota_date] nvarchar(10) NOT NULL,
  [used_count] int NULL DEFAULT 0,
  [limit_count] int NULL DEFAULT 0,
  [rule_scope] nvarchar(16) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'AI配额（按用户按日计数）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_quota';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_quota', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'用户', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_quota', @level2type=N'COLUMN', @level2name=N'username';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'配额日期（yyyy-MM-dd）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_quota', @level2type=N'COLUMN', @level2name=N'quota_date';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'当日已用对话次数', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_quota', @level2type=N'COLUMN', @level2name=N'used_count';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'当日上限（冗余存储）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_quota', @level2type=N'COLUMN', @level2name=N'limit_count';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'额度来源维度：USER/ROLE/DEPT/GLOBAL/ADMIN/YML', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_quota', @level2type=N'COLUMN', @level2name=N'rule_scope';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_quota', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_quota', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE UNIQUE INDEX [idx_ai_quota_uk_ai_quota_user_date] ON [ai_quota] ([username], [quota_date]);

CREATE TABLE [ai_quota_rule] (
  [id] nvarchar(32) NOT NULL,
  [scope_type] int NOT NULL,
  [scope_value] nvarchar(64) NOT NULL,
  [daily_limit] int NULL DEFAULT 0,
  [priority] int NULL DEFAULT 0,
  [status] tinyint NULL DEFAULT 1,
  [remark] nvarchar(200) NULL DEFAULT NULL,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'AI差异化配额规则', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_quota_rule';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_quota_rule', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'维度：1=用户 2=角色 3=部门 99=全局', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_quota_rule', @level2type=N'COLUMN', @level2name=N'scope_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'对象：username/role_code/dept_code，全局固定GLOBAL', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_quota_rule', @level2type=N'COLUMN', @level2name=N'scope_value';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'每日上限，0=不限量', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_quota_rule', @level2type=N'COLUMN', @level2name=N'daily_limit';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'排序（仅展示，命中取最严格与此无关）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_quota_rule', @level2type=N'COLUMN', @level2name=N'priority';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（1启用，0停用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_quota_rule', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'备注', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_quota_rule', @level2type=N'COLUMN', @level2name=N'remark';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_quota_rule', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_quota_rule', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_quota_rule', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_quota_rule', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE UNIQUE INDEX [idx_ai_quota_rule_uk_ai_quota_rule_scope] ON [ai_quota_rule] ([scope_type], [scope_value]);

CREATE TABLE [ai_session] (
  [id] nvarchar(32) NOT NULL,
  [user_name] nvarchar(64) NOT NULL,
  [title] nvarchar(100) NULL DEFAULT NULL,
  [kb_ids] nvarchar(max) NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'AI问答会话', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_session';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_session', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'所属用户（关联 sys_user_account.user_name）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_session', @level2type=N'COLUMN', @level2name=N'user_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'会话标题（默认取首条提问截断）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_session', @level2type=N'COLUMN', @level2name=N'title';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'会话绑定的知识库id列表', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_session', @level2type=N'COLUMN', @level2name=N'kb_ids';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_session', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'ai_session', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE INDEX [idx_ai_session_idx_ai_session_user] ON [ai_session] ([user_name]);

-- ----------------------------
-- Table structure for log_ai_web_search
-- ----------------------------
CREATE TABLE [log_ai_web_search] (
  [id] nvarchar(32) NOT NULL,
  [username] nvarchar(64) NULL,
  [session_id] nvarchar(32) NULL,
  [question] nvarchar(500) NULL,
  [search_query] nvarchar(500) NULL,
  [trace_id] nvarchar(64) NULL,
  [client_ip] nvarchar(64) NULL,
  [cache_hit] bit NULL DEFAULT 0,
  [success] bit NULL DEFAULT 0,
  [result_count] int NULL DEFAULT 0,
  [engine_count] int NULL DEFAULT 0,
  [fail_count] int NULL DEFAULT 0,
  [total_ms] int NULL DEFAULT 0,
  [error_msg] nvarchar(500) NULL,
  [create_time] datetime2(0) NULL,
  PRIMARY KEY ([id])
);
CREATE INDEX idx_ai_web_search_user_time ON [log_ai_web_search] ([username], [create_time]);

-- ----------------------------
-- Table structure for log_ai_web_search_attempt
-- ----------------------------
CREATE TABLE [log_ai_web_search_attempt] (
  [id] nvarchar(32) NOT NULL,
  [log_id] nvarchar(32) NULL,
  [engine] nvarchar(32) NULL,
  [status] nvarchar(20) NULL,
  [http_status] int NULL,
  [result_count] int NULL DEFAULT 0,
  [cost_ms] int NULL DEFAULT 0,
  [error_msg] nvarchar(500) NULL,
  [top_urls] nvarchar(max) NULL,
  [create_time] datetime2(0) NULL,
  PRIMARY KEY ([id])
);
CREATE INDEX idx_ai_web_search_attempt_log ON [log_ai_web_search_attempt] ([log_id]);

CREATE TABLE [api_collect] (
  [id] nvarchar(32) NOT NULL,
  [name] nvarchar(100) NOT NULL,
  [api_code] nvarchar(64) NOT NULL,
  [source_type] nvarchar(16) NOT NULL DEFAULT N'api',
  [protocol_config] nvarchar(1000) NULL DEFAULT NULL,
  [cron] nvarchar(50) NOT NULL,
  [enabled] tinyint NOT NULL DEFAULT 1,
  [cursor_field] nvarchar(64) NULL DEFAULT NULL,
  [cursor_param] nvarchar(64) NULL DEFAULT NULL,
  [cursor_value] nvarchar(255) NULL DEFAULT NULL,
  [retry_max] int NULL DEFAULT 3,
  [retry_backoff] int NULL DEFAULT 60,
  [ttl_days] int NULL DEFAULT 0,
  [last_run_time] datetime2(0) NULL DEFAULT NULL,
  [next_run_time] datetime2(0) NULL DEFAULT NULL,
  [fail_count] int NULL DEFAULT 0,
  [last_error] nvarchar(500) NULL DEFAULT NULL,
  [ingest_key] nvarchar(64) NULL DEFAULT NULL,
  [dead_flag] tinyint NULL DEFAULT 0,
  [dead_time] datetime2(0) NULL DEFAULT NULL,
  [remark] nvarchar(255) NULL DEFAULT NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'接口 采集任务', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'雪花ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'任务名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'来源接口编码（source_type=api 时须已发布；industrial 时为统计标识标签）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'api_code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'采集来源类型（api=接口链路，industrial=工业直采）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'source_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'工业协议配置 JSON（industrial 时必填：protocol/endpoint/unitId|rack|slot 等）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'protocol_config';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'采集周期 cron（Spring 6 位格式）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'cron';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'是否启用（0停用，1启用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'enabled';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'增量游标字段（来源接口按该字段递增取数）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'cursor_field';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'游标入参名（空=同 cursor_field）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'cursor_param';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'游标当前值（成功后按结果最大值推进）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'cursor_value';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'连续失败重试次数（超过后回到正常 cron 节奏）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'retry_max';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'重试退避基数（秒，指数递增，上限1小时）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'retry_backoff';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'采集数据保留天数（0=永久，仅清理 api_data）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'ttl_days';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'上次执行时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'last_run_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'下次执行时间（到点即被调度器扫描执行）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'next_run_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'连续失败次数', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'fail_count';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'最近失败原因', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'last_error';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'边缘上报密钥（X-Ingest-Key，空=未启用，重置时明文返回一次）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'ingest_key';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'死信状态（0正常，1死信：连续失败超过重试上限，调度跳过）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'dead_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'进入死信时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'dead_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'备注', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'remark';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_collect', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE INDEX [idx_api_collect_idx_api_collect_next] ON [api_collect] ([enabled], [next_run_time]);
CREATE INDEX [idx_api_collect_idx_api_collect_code] ON [api_collect] ([api_code]);

CREATE TABLE [api_consumer] (
  [id] nvarchar(32) NOT NULL,
  [app_key] nvarchar(64) NOT NULL,
  [app_secret] nvarchar(128) NOT NULL,
  [app_name] nvarchar(100) NOT NULL,
  [status] tinyint NOT NULL DEFAULT 1,
  [rate_limit] int NULL DEFAULT 60,
  [remark] nvarchar(255) NULL DEFAULT NULL,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'接口 开放接入方', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_consumer';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'雪花ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_consumer', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'应用Key（公开标识）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_consumer', @level2type=N'COLUMN', @level2name=N'app_key';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'应用密钥（用于 HMAC 签名，仅创建/重置时返回一次）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_consumer', @level2type=N'COLUMN', @level2name=N'app_secret';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'应用名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_consumer', @level2type=N'COLUMN', @level2name=N'app_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（0停用，1启用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_consumer', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'每分钟最大调用次数（0=不限）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_consumer', @level2type=N'COLUMN', @level2name=N'rate_limit';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'备注', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_consumer', @level2type=N'COLUMN', @level2name=N'remark';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_consumer', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_consumer', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_consumer', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_consumer', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE UNIQUE INDEX [idx_api_consumer_uk_consumer_app_key] ON [api_consumer] ([app_key]);

CREATE TABLE [api_data] (
  [id] nvarchar(32) NOT NULL,
  [api_code] nvarchar(64) NOT NULL,
  [data] nvarchar(max) NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'接口 采集数据', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_data';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'雪花ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_data', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'来源接口编码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_data', @level2type=N'COLUMN', @level2name=N'api_code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'采集数据JSON', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_data', @level2type=N'COLUMN', @level2name=N'data';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'采集时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_data', @level2type=N'COLUMN', @level2name=N'create_time';
CREATE INDEX [idx_api_data_idx_open_data_code_time] ON [api_data] ([api_code], [create_time]);

CREATE TABLE [api_grant] (
  [id] nvarchar(32) NOT NULL,
  [app_key] nvarchar(64) NOT NULL,
  [api_code] nvarchar(64) NOT NULL,
  [expire_time] datetime2(0) NULL DEFAULT NULL,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'接口 接入方授权', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_grant';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'雪花ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_grant', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'应用Key', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_grant', @level2type=N'COLUMN', @level2name=N'app_key';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'接口编码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_grant', @level2type=N'COLUMN', @level2name=N'api_code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'过期时间（空=永久）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_grant', @level2type=N'COLUMN', @level2name=N'expire_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_grant', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_grant', @level2type=N'COLUMN', @level2name=N'create_time';
CREATE UNIQUE INDEX [idx_api_grant_uk_grant_key_code] ON [api_grant] ([app_key], [api_code]);

CREATE TABLE [api_info] (
  [id] nvarchar(32) NOT NULL,
  [api_code] nvarchar(64) NOT NULL,
  [api_name] nvarchar(100) NOT NULL,
  [api_key] nvarchar(64) NULL DEFAULT NULL,
  [status] tinyint NOT NULL DEFAULT 0,
  [steps] nvarchar(max) NULL,
  [remark] nvarchar(255) NULL DEFAULT NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  [cache_ttl] int NULL DEFAULT 0,
  [alert_users] nvarchar(500) NULL DEFAULT NULL,
  [response_schema] nvarchar(max) NULL,
  [mask_fields] nvarchar(500) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'接口 接口定义', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_info';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'雪花ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_info', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'接口编码（访问路径 /open/api/{api_code}）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_info', @level2type=N'COLUMN', @level2name=N'api_code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'接口名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_info', @level2type=N'COLUMN', @level2name=N'api_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'访问密钥（空=免鉴权，非空则请求须带 X-Api-Key 头或 apiKey 参数）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_info', @level2type=N'COLUMN', @level2name=N'api_key';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（0草稿，1已发布，2已停用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_info', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'步骤链配置JSON（数组：sql/http/map/save 四类步骤）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_info', @level2type=N'COLUMN', @level2name=N'steps';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'备注', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_info', @level2type=N'COLUMN', @level2name=N'remark';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_info', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_info', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_info', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_info', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_info', @level2type=N'COLUMN', @level2name=N'update_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'结果缓存秒数（0=不缓存，仅对外分发路径生效）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_info', @level2type=N'COLUMN', @level2name=N'cache_ttl';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'失败告警用户（登录名，逗号分隔，空=不推送）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_info', @level2type=N'COLUMN', @level2name=N'alert_users';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'响应契约（JSON Schema 子集，非空则调用返回硬校验）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_info', @level2type=N'COLUMN', @level2name=N'response_schema';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'敏感字段脱敏路径（逗号分隔，支持点路径与数组穿透）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_info', @level2type=N'COLUMN', @level2name=N'mask_fields';
CREATE UNIQUE INDEX [idx_api_info_uk_api_code] ON [api_info] ([api_code]);

CREATE TABLE [api_point] (
  [id] nvarchar(32) NOT NULL,
  [task_id] nvarchar(32) NOT NULL,
  [point_code] nvarchar(64) NOT NULL,
  [point_name] nvarchar(100) NULL DEFAULT NULL,
  [address] nvarchar(128) NOT NULL,
  [field_key] nvarchar(64) NOT NULL,
  [data_type] nvarchar(16) NOT NULL DEFAULT N'float',
  [scale] decimal(10,4) NULL DEFAULT 1.0000,
  [offset] decimal(10,4) NULL DEFAULT 0.0000,
  [dead_zone] decimal(10,4) NULL DEFAULT NULL,
  [unit] nvarchar(32) NULL DEFAULT NULL,
  [enabled] tinyint NOT NULL DEFAULT 1,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'接口 工业采集位号', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_point';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'雪花ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_point', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'所属采集任务（api_collect.id）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_point', @level2type=N'COLUMN', @level2name=N'task_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'位号编码（任务内唯一）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_point', @level2type=N'COLUMN', @level2name=N'point_code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'位号名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_point', @level2type=N'COLUMN', @level2name=N'point_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'协议地址（OPC UA NodeId / Modbus 寄存器 / S7 DB 地址）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_point', @level2type=N'COLUMN', @level2name=N'address';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'映射到采集行 JSON 的字段名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_point', @level2type=N'COLUMN', @level2name=N'field_key';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'数据类型（bool/int/float/string）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_point', @level2type=N'COLUMN', @level2name=N'data_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'线性缩放系数（原始值×scale）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_point', @level2type=N'COLUMN', @level2name=N'scale';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'线性偏移（结果+offset）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_point', @level2type=N'COLUMN', @level2name=N'offset';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'死区（与上次值偏差≤dead_zone 跳过上报）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_point', @level2type=N'COLUMN', @level2name=N'dead_zone';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'工程单位', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_point', @level2type=N'COLUMN', @level2name=N'unit';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'是否启用', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_point', @level2type=N'COLUMN', @level2name=N'enabled';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_point', @level2type=N'COLUMN', @level2name=N'del_flag';
CREATE UNIQUE INDEX [idx_api_point_uk_point_task_code] ON [api_point] ([task_id], [point_code]);
CREATE UNIQUE INDEX [idx_api_point_uk_point_task_field] ON [api_point] ([task_id], [field_key]);
CREATE INDEX [idx_api_point_idx_point_task] ON [api_point] ([task_id]);

CREATE TABLE [api_schedule] (
  [id] nvarchar(32) NOT NULL,
  [api_code] nvarchar(64) NOT NULL,
  [cron] nvarchar(50) NOT NULL,
  [enabled] tinyint NOT NULL DEFAULT 1,
  [last_run_time] datetime2(0) NULL DEFAULT NULL,
  [next_run_time] datetime2(0) NULL DEFAULT NULL,
  [remark] nvarchar(255) NULL DEFAULT NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'接口 定时采集配置', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_schedule';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'雪花ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_schedule', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'接口编码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_schedule', @level2type=N'COLUMN', @level2name=N'api_code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'cron 表达式（Spring 6 位格式）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_schedule', @level2type=N'COLUMN', @level2name=N'cron';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'是否启用（0停用，1启用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_schedule', @level2type=N'COLUMN', @level2name=N'enabled';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'上次执行时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_schedule', @level2type=N'COLUMN', @level2name=N'last_run_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'下次执行时间（到点即被调度器扫描执行）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_schedule', @level2type=N'COLUMN', @level2name=N'next_run_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'备注', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_schedule', @level2type=N'COLUMN', @level2name=N'remark';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_schedule', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_schedule', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_schedule', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_schedule', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_schedule', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE INDEX [idx_api_schedule_idx_open_sched_next] ON [api_schedule] ([enabled], [next_run_time]);
CREATE INDEX [idx_api_schedule_idx_open_sched_code] ON [api_schedule] ([api_code]);

CREATE TABLE [api_version] (
  [id] nvarchar(32) NOT NULL,
  [api_id] nvarchar(32) NOT NULL,
  [api_code] nvarchar(64) NOT NULL,
  [version_no] int NOT NULL,
  [api_key] nvarchar(64) NULL DEFAULT NULL,
  [steps] nvarchar(max) NULL,
  [response_schema] nvarchar(max) NULL,
  [mask_fields] nvarchar(500) NULL DEFAULT NULL,
  [change_by] nvarchar(32) NULL DEFAULT NULL,
  [change_time] datetime2(0) NULL DEFAULT NULL,
  [remark] nvarchar(255) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'接口 配置版本快照', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_version';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'雪花ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_version', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'接口ID（api_info.id）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_version', @level2type=N'COLUMN', @level2name=N'api_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'接口编码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_version', @level2type=N'COLUMN', @level2name=N'api_code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'版本号（接口内递增）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_version', @level2type=N'COLUMN', @level2name=N'version_no';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'快照：访问密钥', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_version', @level2type=N'COLUMN', @level2name=N'api_key';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'快照：步骤链配置', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_version', @level2type=N'COLUMN', @level2name=N'steps';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'快照：响应契约', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_version', @level2type=N'COLUMN', @level2name=N'response_schema';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'快照：脱敏字段', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_version', @level2type=N'COLUMN', @level2name=N'mask_fields';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'操作人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_version', @level2type=N'COLUMN', @level2name=N'change_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'操作时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_version', @level2type=N'COLUMN', @level2name=N'change_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'变更说明（保存前自动快照/回滚前自动快照）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'api_version', @level2type=N'COLUMN', @level2name=N'remark';
CREATE INDEX [idx_api_version_idx_api_version] ON [api_version] ([api_id], [version_no]);

CREATE TABLE [bpm_definition] (
  [id] nvarchar(32) NOT NULL,
  [name] nvarchar(100) NOT NULL,
  [code] nvarchar(64) NOT NULL,
  [business_type] nvarchar(64) NOT NULL,
  [version] int NOT NULL DEFAULT 1,
  [status] tinyint NOT NULL DEFAULT 0,
  [bpmn_xml] nvarchar(max) NULL,
  [online_form_id] nvarchar(32) NULL DEFAULT NULL,
  [remark] nvarchar(255) NULL DEFAULT NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'审批流程定义', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_definition';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_definition', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'流程名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_definition', @level2type=N'COLUMN', @level2name=N'name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'流程编码（唯一）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_definition', @level2type=N'COLUMN', @level2name=N'code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'业务类型（业务模块接入标识）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_definition', @level2type=N'COLUMN', @level2name=N'business_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'当前版本号', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_definition', @level2type=N'COLUMN', @level2name=N'version';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（0草稿 1启用 2停用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_definition', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'BPMN 2.0 XML（设计器回显/渲染高亮）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_definition', @level2type=N'COLUMN', @level2name=N'bpmn_xml';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'绑定的在线表单ID（可空=不使用在线表单）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_definition', @level2type=N'COLUMN', @level2name=N'online_form_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'备注', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_definition', @level2type=N'COLUMN', @level2name=N'remark';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_definition', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_definition', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_definition', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_definition', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_definition', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE INDEX [idx_bpm_definition_idx_bpm_def_code] ON [bpm_definition] ([code]);
CREATE INDEX [idx_bpm_definition_idx_bpm_def_business] ON [bpm_definition] ([business_type]);

CREATE TABLE [bpm_delegate] (
  [id] nvarchar(32) NOT NULL,
  [user_name] nvarchar(32) NOT NULL,
  [delegate_user_name] nvarchar(32) NOT NULL,
  [start_time] datetime2(0) NULL DEFAULT NULL,
  [end_time] datetime2(0) NULL DEFAULT NULL,
  [status] tinyint NOT NULL DEFAULT 1,
  [remark] nvarchar(255) NULL DEFAULT NULL,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'审批委托/代理', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_delegate';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_delegate', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'委托人（登录名）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_delegate', @level2type=N'COLUMN', @level2name=N'user_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'被委托人（登录名）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_delegate', @level2type=N'COLUMN', @level2name=N'delegate_user_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'生效开始时间（空=立即）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_delegate', @level2type=N'COLUMN', @level2name=N'start_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'生效结束时间（空=长期）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_delegate', @level2type=N'COLUMN', @level2name=N'end_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（1启用 0停用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_delegate', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'备注（如请假事由）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_delegate', @level2type=N'COLUMN', @level2name=N'remark';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_delegate', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_delegate', @level2type=N'COLUMN', @level2name=N'create_time';
CREATE INDEX [idx_bpm_delegate_idx_bpm_delegate_user] ON [bpm_delegate] ([user_name]);

CREATE TABLE [bpm_flow] (
  [id] nvarchar(32) NOT NULL,
  [definition_id] nvarchar(32) NOT NULL,
  [flow_key] nvarchar(64) NOT NULL,
  [from_node_key] nvarchar(64) NOT NULL,
  [to_node_key] nvarchar(64) NOT NULL,
  [flow_name] nvarchar(100) NULL DEFAULT NULL,
  [condition_expr] nvarchar(500) NULL DEFAULT NULL,
  [is_default] tinyint NULL DEFAULT 0,
  [sort_no] int NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'审批流程连线', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_flow';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_flow', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'流程定义ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_flow', @level2type=N'COLUMN', @level2name=N'definition_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'连线标识（BPMN id）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_flow', @level2type=N'COLUMN', @level2name=N'flow_key';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'源节点标识', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_flow', @level2type=N'COLUMN', @level2name=N'from_node_key';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'目标节点标识', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_flow', @level2type=N'COLUMN', @level2name=N'to_node_key';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'连线名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_flow', @level2type=N'COLUMN', @level2name=N'flow_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'条件表达式（如 amount > 5000）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_flow', @level2type=N'COLUMN', @level2name=N'condition_expr';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'是否默认流（网关兜底，1是 0否）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_flow', @level2type=N'COLUMN', @level2name=N'is_default';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'排序码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_flow', @level2type=N'COLUMN', @level2name=N'sort_no';
CREATE INDEX [idx_bpm_flow_idx_bpm_flow_def] ON [bpm_flow] ([definition_id]);

CREATE TABLE [bpm_instance] (
  [id] nvarchar(32) NOT NULL,
  [definition_id] nvarchar(32) NOT NULL,
  [definition_code] nvarchar(64) NULL DEFAULT NULL,
  [definition_name] nvarchar(100) NULL DEFAULT NULL,
  [version] int NOT NULL DEFAULT 1,
  [business_type] nvarchar(64) NULL DEFAULT NULL,
  [business_id] nvarchar(64) NULL DEFAULT NULL,
  [business_summary] nvarchar(255) NULL DEFAULT NULL,
  [apply_user] nvarchar(32) NOT NULL,
  [status] tinyint NOT NULL DEFAULT 1,
  [current_node_key] nvarchar(64) NULL DEFAULT NULL,
  [form_data] nvarchar(max) NULL,
  [graph_snapshot] nvarchar(max) NULL,
  [token_state] nvarchar(2000) NULL DEFAULT NULL,
  [finish_time] datetime2(0) NULL DEFAULT NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'审批流程实例', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_instance';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_instance', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'流程定义ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_instance', @level2type=N'COLUMN', @level2name=N'definition_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'流程编码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_instance', @level2type=N'COLUMN', @level2name=N'definition_code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'流程名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_instance', @level2type=N'COLUMN', @level2name=N'definition_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'发起时的定义版本（展示用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_instance', @level2type=N'COLUMN', @level2name=N'version';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'业务类型', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_instance', @level2type=N'COLUMN', @level2name=N'business_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'业务单据ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_instance', @level2type=N'COLUMN', @level2name=N'business_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'业务摘要（列表展示/待办标题）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_instance', @level2type=N'COLUMN', @level2name=N'business_summary';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'发起人（sys_account.user_name）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_instance', @level2type=N'COLUMN', @level2name=N'apply_user';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（1审批中 2通过 3驳回 4撤回）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_instance', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'当前节点标识（多个待处理时为最近推进节点）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_instance', @level2type=N'COLUMN', @level2name=N'current_node_key';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'业务表单快照 JSON（条件表达式上下文）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_instance', @level2type=N'COLUMN', @level2name=N'form_data';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'图模型快照 JSON（nodes/flows/rules，发起时冻结，在途实例不受定义修改影响）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_instance', @level2type=N'COLUMN', @level2name=N'graph_snapshot';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'并行网关token状态JSON（active存活数+arrivals汇聚计数，办结后清空）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_instance', @level2type=N'COLUMN', @level2name=N'token_state';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'办结时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_instance', @level2type=N'COLUMN', @level2name=N'finish_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_instance', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_instance', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间（=发起时间）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_instance', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_instance', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_instance', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE INDEX [idx_bpm_instance_idx_bpm_inst_business] ON [bpm_instance] ([business_type], [business_id]);
CREATE INDEX [idx_bpm_instance_idx_bpm_inst_apply] ON [bpm_instance] ([apply_user]);
CREATE INDEX [idx_bpm_instance_idx_bpm_inst_status] ON [bpm_instance] ([status]);

CREATE TABLE [bpm_node] (
  [id] nvarchar(32) NOT NULL,
  [definition_id] nvarchar(32) NOT NULL,
  [node_key] nvarchar(64) NOT NULL,
  [node_name] nvarchar(100) NULL DEFAULT NULL,
  [node_type] tinyint NOT NULL,
  [approval_mode] tinyint NULL DEFAULT NULL,
  [sort_no] int NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'审批流程节点', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'流程定义ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node', @level2type=N'COLUMN', @level2name=N'definition_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'节点标识（BPMN id）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node', @level2type=N'COLUMN', @level2name=N'node_key';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'节点名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node', @level2type=N'COLUMN', @level2name=N'node_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'节点类型（1用户任务 2开始 3结束 4排他网关 5抄送 6并行网关 7服务节点）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node', @level2type=N'COLUMN', @level2name=N'node_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'审批方式（1或签 2会签，仅用户任务）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node', @level2type=N'COLUMN', @level2name=N'approval_mode';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'排序码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node', @level2type=N'COLUMN', @level2name=N'sort_no';
CREATE INDEX [idx_bpm_node_idx_bpm_node_def] ON [bpm_node] ([definition_id]);

CREATE TABLE [bpm_node_execution] (
  [id] nvarchar(32) NOT NULL,
  [instance_id] nvarchar(32) NOT NULL,
  [node_key] nvarchar(64) NOT NULL,
  [node_name] nvarchar(100) NULL DEFAULT NULL,
  [handler_code] nvarchar(64) NOT NULL,
  [phase] nvarchar(16) NOT NULL,
  [enter_round] int NOT NULL DEFAULT 1,
  [status] tinyint NOT NULL DEFAULT 0,
  [params] nvarchar(max) NULL,
  [result] nvarchar(max) NULL,
  [error] nvarchar(1000) NULL DEFAULT NULL,
  [cost_ms] int NULL DEFAULT NULL,
  [retry_count] int NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'审批流程节点处理器执行记录', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node_execution';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node_execution', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'流程实例ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node_execution', @level2type=N'COLUMN', @level2name=N'instance_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'节点标识（BPMN id）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node_execution', @level2type=N'COLUMN', @level2name=N'node_key';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'节点名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node_execution', @level2type=N'COLUMN', @level2name=N'node_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'处理器标识（BpmNodeHandler.code）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node_execution', @level2type=N'COLUMN', @level2name=N'handler_code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'执行阶段（SERVICE/ON_ENTER/ON_APPROVE/ON_REJECT）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node_execution', @level2type=N'COLUMN', @level2name=N'phase';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'节点轮次（同一节点第几次进入，驳回重入递增）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node_execution', @level2type=N'COLUMN', @level2name=N'enter_round';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（0待执行 1成功 2失败 3跳过）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node_execution', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'入参（JSON，已替换变量）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node_execution', @level2type=N'COLUMN', @level2name=N'params';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'出参（JSON）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node_execution', @level2type=N'COLUMN', @level2name=N'result';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'错误信息', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node_execution', @level2type=N'COLUMN', @level2name=N'error';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'耗时（毫秒）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node_execution', @level2type=N'COLUMN', @level2name=N'cost_ms';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'重试次数', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node_execution', @level2type=N'COLUMN', @level2name=N'retry_count';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建者（操作人）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node_execution', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node_execution', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node_execution', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE UNIQUE INDEX [idx_bpm_node_execution_uk_bpm_node_execution] ON [bpm_node_execution] ([instance_id], [node_key], [handler_code], [phase], [enter_round]);
CREATE INDEX [idx_bpm_node_execution_idx_bpm_node_execution_status] ON [bpm_node_execution] ([status]);

CREATE TABLE [bpm_node_rule] (
  [id] nvarchar(32) NOT NULL,
  [definition_id] nvarchar(32) NOT NULL,
  [node_key] nvarchar(64) NOT NULL,
  [rule_type] tinyint NOT NULL,
  [rule_value] nvarchar(500) NULL DEFAULT NULL,
  [sort_no] int NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'审批节点审批人规则', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node_rule';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node_rule', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'流程定义ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node_rule', @level2type=N'COLUMN', @level2name=N'definition_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'节点标识', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node_rule', @level2type=N'COLUMN', @level2name=N'node_key';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'规则类型（1指定用户 2指定角色 3发起人自选）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node_rule', @level2type=N'COLUMN', @level2name=N'rule_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'规则值（用户名逗号分隔/角色编码）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node_rule', @level2type=N'COLUMN', @level2name=N'rule_value';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'排序码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_node_rule', @level2type=N'COLUMN', @level2name=N'sort_no';
CREATE INDEX [idx_bpm_node_rule_idx_bpm_rule_def] ON [bpm_node_rule] ([definition_id]);

CREATE TABLE [bpm_record] (
  [id] nvarchar(32) NOT NULL,
  [instance_id] nvarchar(32) NOT NULL,
  [node_key] nvarchar(64) NULL DEFAULT NULL,
  [node_name] nvarchar(100) NULL DEFAULT NULL,
  [operator] nvarchar(32) NULL DEFAULT NULL,
  [action] tinyint NOT NULL,
  [opinion] nvarchar(500) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'审批记录', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_record';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_record', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'流程实例ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_record', @level2type=N'COLUMN', @level2name=N'instance_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'节点标识', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_record', @level2type=N'COLUMN', @level2name=N'node_key';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'节点名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_record', @level2type=N'COLUMN', @level2name=N'node_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'操作人（sys_account.user_name）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_record', @level2type=N'COLUMN', @level2name=N'operator';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'动作（1提交 2同意 3驳回 4撤回）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_record', @level2type=N'COLUMN', @level2name=N'action';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'意见', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_record', @level2type=N'COLUMN', @level2name=N'opinion';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'操作时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_record', @level2type=N'COLUMN', @level2name=N'create_time';
CREATE INDEX [idx_bpm_record_idx_bpm_record_inst] ON [bpm_record] ([instance_id]);

CREATE TABLE [bpm_task] (
  [id] nvarchar(32) NOT NULL,
  [instance_id] nvarchar(32) NOT NULL,
  [node_key] nvarchar(64) NOT NULL,
  [node_name] nvarchar(100) NULL DEFAULT NULL,
  [assignee] nvarchar(32) NOT NULL,
  [status] tinyint NOT NULL DEFAULT 1,
  [result] tinyint NULL DEFAULT NULL,
  [opinion] nvarchar(500) NULL DEFAULT NULL,
  [handle_time] datetime2(0) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'审批任务', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_task';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_task', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'流程实例ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_task', @level2type=N'COLUMN', @level2name=N'instance_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'节点标识', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_task', @level2type=N'COLUMN', @level2name=N'node_key';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'节点名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_task', @level2type=N'COLUMN', @level2name=N'node_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'审批人（sys_account.user_name）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_task', @level2type=N'COLUMN', @level2name=N'assignee';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（1待处理 2已处理 3已作废）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_task', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'处理结果（1同意 2驳回）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_task', @level2type=N'COLUMN', @level2name=N'result';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'审批意见', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_task', @level2type=N'COLUMN', @level2name=N'opinion';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'处理时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_task', @level2type=N'COLUMN', @level2name=N'handle_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间（=任务生成时间）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'bpm_task', @level2type=N'COLUMN', @level2name=N'create_time';
CREATE INDEX [idx_bpm_task_idx_bpm_task_inst] ON [bpm_task] ([instance_id]);
CREATE INDEX [idx_bpm_task_idx_bpm_task_assignee] ON [bpm_task] ([assignee], [status]);

CREATE TABLE [file_collaborator] (
  [id] nvarchar(32) NOT NULL,
  [file_id] nvarchar(32) NOT NULL,
  [username] nvarchar(64) NOT NULL,
  [permission] tinyint NOT NULL DEFAULT 1,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'文件协作成员', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_collaborator';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键（雪花）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_collaborator', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'文件id（file_info.id）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_collaborator', @level2type=N'COLUMN', @level2name=N'file_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'协作者登录名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_collaborator', @level2type=N'COLUMN', @level2name=N'username';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'协作权限（1=可编辑，2=只读）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_collaborator', @level2type=N'COLUMN', @level2name=N'permission';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建者（文件属主）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_collaborator', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_collaborator', @level2type=N'COLUMN', @level2name=N'create_time';
CREATE UNIQUE INDEX [idx_file_collaborator_uk_file_collab] ON [file_collaborator] ([file_id], [username]);
CREATE INDEX [idx_file_collaborator_idx_file_collab_user] ON [file_collaborator] ([username]);

CREATE TABLE [file_folder] (
  [id] nvarchar(32) NOT NULL,
  [folder_name] nvarchar(128) NOT NULL,
  [parent_id] nvarchar(32) NOT NULL DEFAULT N'0',
  [username] nvarchar(64) NOT NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'文件中心文件夹', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_folder';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键（雪花）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_folder', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'文件夹名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_folder', @level2type=N'COLUMN', @level2name=N'folder_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'父文件夹id（0=根目录）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_folder', @level2type=N'COLUMN', @level2name=N'parent_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'归属人登录名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_folder', @level2type=N'COLUMN', @level2name=N'username';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_folder', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_folder', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_folder', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_folder', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_folder', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE INDEX [idx_file_folder_idx_file_folder_user] ON [file_folder] ([username], [parent_id]);

CREATE TABLE [file_info] (
  [id] nvarchar(32) NOT NULL,
  [bucket] nvarchar(64) NOT NULL,
  [object_key] nvarchar(512) NOT NULL,
  [original_name] nvarchar(255) NOT NULL,
  [ext] nvarchar(16) NOT NULL,
  [content_type] nvarchar(128) NULL DEFAULT NULL,
  [file_size] bigint NULL DEFAULT NULL,
  [storage_type] tinyint NULL DEFAULT 1,
  [biz_type] nvarchar(32) NOT NULL DEFAULT N'common',
  [username] nvarchar(64) NULL DEFAULT NULL,
  [md5] nchar(32) NULL DEFAULT NULL,
  [folder_id] nvarchar(32) NULL DEFAULT NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [delete_time] datetime2(0) NULL DEFAULT NULL,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'文件元数据', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_info';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键（雪花）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_info', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'存储桶名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_info', @level2type=N'COLUMN', @level2name=N'bucket';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'存储键（bizType/yyyyMM/雪花_原名.ext）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_info', @level2type=N'COLUMN', @level2name=N'object_key';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'原始文件名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_info', @level2type=N'COLUMN', @level2name=N'original_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'扩展名（小写，jpeg 归一为 jpg）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_info', @level2type=N'COLUMN', @level2name=N'ext';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'MIME 类型', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_info', @level2type=N'COLUMN', @level2name=N'content_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'文件大小（字节）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_info', @level2type=N'COLUMN', @level2name=N'file_size';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'存储类型（0本地 1MinIO）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_info', @level2type=N'COLUMN', @level2name=N'storage_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'业务类型（avatar/photo/common/convert...）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_info', @level2type=N'COLUMN', @level2name=N'biz_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'上传人登录名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_info', @level2type=N'COLUMN', @level2name=N'username';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'内容MD5（二期秒传去重用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_info', @level2type=N'COLUMN', @level2name=N'md5';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'文件夹id（file_folder.id，空=根目录）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_info', @level2type=N'COLUMN', @level2name=N'folder_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除=回收站）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_info', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除时间（进回收站时记录，超期由定时任务彻底清理）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_info', @level2type=N'COLUMN', @level2name=N'delete_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_info', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_info', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_info', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_info', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE INDEX [idx_file_info_idx_file_info_user] ON [file_info] ([username], [create_time]);
CREATE INDEX [idx_file_info_idx_file_info_biz] ON [file_info] ([biz_type]);
CREATE INDEX [idx_file_info_idx_file_info_md5] ON [file_info] ([md5]);
CREATE INDEX [idx_file_info_idx_file_info_recycle] ON [file_info] ([username], [delete_time]);
CREATE INDEX [idx_file_info_idx_file_info_folder] ON [file_info] ([username], [folder_id]);

CREATE TABLE [file_media_transcript] (
  [id] nvarchar(64) NOT NULL,
  [file_id] nvarchar(32) NOT NULL,
  [seq] int NOT NULL DEFAULT 0,
  [start_ms] bigint NOT NULL DEFAULT 0,
  [end_ms] bigint NOT NULL DEFAULT 0,
  [content] nvarchar(max) NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'文件音视频转写时间轴', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_media_transcript';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键（fileId + - + seq）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_media_transcript', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'文件ID（= file_info.id）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_media_transcript', @level2type=N'COLUMN', @level2name=N'file_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'第几句（从1开始）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_media_transcript', @level2type=N'COLUMN', @level2name=N'seq';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'开始时间（毫秒）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_media_transcript', @level2type=N'COLUMN', @level2name=N'start_ms';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'结束时间（毫秒）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_media_transcript', @level2type=N'COLUMN', @level2name=N'end_ms';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'该句转写文本', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_media_transcript', @level2type=N'COLUMN', @level2name=N'content';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_media_transcript', @level2type=N'COLUMN', @level2name=N'create_time';
CREATE INDEX [idx_file_media_transcript_idx_fmt_file] ON [file_media_transcript] ([file_id], [seq]);

CREATE TABLE [file_ocr_text] (
  [id] nvarchar(32) NOT NULL,
  [file_name] nvarchar(255) NULL DEFAULT NULL,
  [username] nvarchar(64) NULL DEFAULT NULL,
  [status] nvarchar(16) NOT NULL DEFAULT N'processing',
  [ocr_text] nvarchar(max) NULL,
  [error_msg] nvarchar(2000) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'文件 OCR 识别文本', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_ocr_text';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键（= file_info.id）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_ocr_text', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'文件名冗余（列表展示）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_ocr_text', @level2type=N'COLUMN', @level2name=N'file_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'上传人登录名（权限校验用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_ocr_text', @level2type=N'COLUMN', @level2name=N'username';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'识别状态：processing/done/failed', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_ocr_text', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'识别出的完整文本（done 时有值）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_ocr_text', @level2type=N'COLUMN', @level2name=N'ocr_text';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'失败原因（截断 2000 字符）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_ocr_text', @level2type=N'COLUMN', @level2name=N'error_msg';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_ocr_text', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_ocr_text', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE INDEX [idx_file_ocr_text_idx_file_ocr_user] ON [file_ocr_text] ([username], [create_time]);
CREATE INDEX [idx_file_ocr_text_idx_file_ocr_status] ON [file_ocr_text] ([status]);

CREATE TABLE [file_quota] (
  [id] nvarchar(32) NOT NULL,
  [username] nvarchar(64) NOT NULL,
  [quota_bytes] bigint NOT NULL,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'文件中心用户配额', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_quota';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键（雪花）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_quota', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'登录名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_quota', @level2type=N'COLUMN', @level2name=N'username';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'配额上限（字节，0=不限制）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_quota', @level2type=N'COLUMN', @level2name=N'quota_bytes';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_quota', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_quota', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_quota', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_quota', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE UNIQUE INDEX [idx_file_quota_uk_file_quota_username] ON [file_quota] ([username]);

CREATE TABLE [file_share] (
  [id] nvarchar(32) NOT NULL,
  [share_no] nvarchar(32) NOT NULL,
  [file_id] nvarchar(32) NOT NULL,
  [username] nvarchar(64) NOT NULL,
  [share_code] nvarchar(8) NULL DEFAULT NULL,
  [expire_time] datetime2(0) NOT NULL,
  [visit_count] int NULL DEFAULT 0,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'文件共享', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_share';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键（雪花）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_share', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'分享编号（公开链接使用，随机UUID）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_share', @level2type=N'COLUMN', @level2name=N'share_no';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'文件id（file_info.id）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_share', @level2type=N'COLUMN', @level2name=N'file_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'分享人登录名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_share', @level2type=N'COLUMN', @level2name=N'username';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'提取码（空=无需提取码）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_share', @level2type=N'COLUMN', @level2name=N'share_code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'失效时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_share', @level2type=N'COLUMN', @level2name=N'expire_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'下载次数', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_share', @level2type=N'COLUMN', @level2name=N'visit_count';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'撤销状态（0有效，1已撤销）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_share', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_share', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_share', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_share', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'file_share', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE UNIQUE INDEX [idx_file_share_uk_file_share_no] ON [file_share] ([share_no]);
CREATE INDEX [idx_file_share_idx_file_share_user] ON [file_share] ([username], [create_time]);
CREATE INDEX [idx_file_share_idx_file_share_file] ON [file_share] ([file_id]);

CREATE TABLE [gantt_link] (
  [id] nvarchar(32) NOT NULL,
  [project_id] nvarchar(32) NOT NULL,
  [source_task_id] nvarchar(32) NOT NULL,
  [target_task_id] nvarchar(32) NOT NULL,
  [link_type] tinyint NOT NULL DEFAULT 0,
  [lag] int NOT NULL DEFAULT 0,
  [del_flag] tinyint NOT NULL DEFAULT 0,
  [create_by] nvarchar(64) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(64) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'甘特任务依赖', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_link';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_link', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'所属项目（gantt_project.id）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_link', @level2type=N'COLUMN', @level2name=N'project_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'前置任务ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_link', @level2type=N'COLUMN', @level2name=N'source_task_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'后置任务ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_link', @level2type=N'COLUMN', @level2name=N'target_task_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'依赖类型（0完成-开始 1开始-开始 2完成-完成 3开始-完成）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_link', @level2type=N'COLUMN', @level2name=N'link_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'延迟天数', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_link', @level2type=N'COLUMN', @level2name=N'lag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常 1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_link', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_link', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_link', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_link', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_link', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE INDEX [idx_gantt_link_idx_gantt_link_project] ON [gantt_link] ([project_id], [del_flag]);
CREATE INDEX [idx_gantt_link_idx_gantt_link_pair] ON [gantt_link] ([source_task_id], [target_task_id]);

CREATE TABLE [gantt_project] (
  [id] nvarchar(32) NOT NULL,
  [project_code] nvarchar(64) NOT NULL,
  [project_name] nvarchar(200) NOT NULL,
  [owner_user_name] nvarchar(64) NOT NULL,
  [start_date] date NULL DEFAULT NULL,
  [end_date] date NULL DEFAULT NULL,
  [description] nvarchar(500) NULL DEFAULT NULL,
  [status] tinyint NOT NULL DEFAULT 1,
  [del_flag] tinyint NOT NULL DEFAULT 0,
  [create_by] nvarchar(64) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(64) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'甘特项目', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_project';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_project', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'项目编号', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_project', @level2type=N'COLUMN', @level2name=N'project_code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'项目名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_project', @level2type=N'COLUMN', @level2name=N'project_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'负责人（sys_account.user_name）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_project', @level2type=N'COLUMN', @level2name=N'owner_user_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'计划开始日（yyyy-MM-dd）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_project', @level2type=N'COLUMN', @level2name=N'start_date';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'计划结束日（yyyy-MM-dd）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_project', @level2type=N'COLUMN', @level2name=N'end_date';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'项目说明', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_project', @level2type=N'COLUMN', @level2name=N'description';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（1进行中 2已完成 3已归档）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_project', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常 1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_project', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_project', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_project', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_project', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_project', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE UNIQUE INDEX [idx_gantt_project_uk_gantt_project_code] ON [gantt_project] ([project_code]);
CREATE INDEX [idx_gantt_project_idx_gantt_project_owner] ON [gantt_project] ([owner_user_name]);

CREATE TABLE [gantt_task] (
  [id] nvarchar(32) NOT NULL,
  [project_id] nvarchar(32) NOT NULL,
  [parent_id] nvarchar(32) NULL DEFAULT NULL,
  [task_name] nvarchar(200) NOT NULL,
  [task_type] tinyint NOT NULL DEFAULT 1,
  [start_date] date NOT NULL,
  [end_date] date NOT NULL,
  [duration] int NOT NULL DEFAULT 1,
  [progress] tinyint NOT NULL DEFAULT 0,
  [assignee_user_name] nvarchar(64) NULL DEFAULT NULL,
  [priority] tinyint NOT NULL DEFAULT 2,
  [sort_no] int NOT NULL DEFAULT 0,
  [status] tinyint NOT NULL DEFAULT 1,
  [del_flag] tinyint NOT NULL DEFAULT 0,
  [create_by] nvarchar(64) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(64) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'甘特任务', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_task';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_task', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'所属项目（gantt_project.id）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_task', @level2type=N'COLUMN', @level2name=N'project_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'父任务ID（树形结构，根为空）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_task', @level2type=N'COLUMN', @level2name=N'parent_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'任务名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_task', @level2type=N'COLUMN', @level2name=N'task_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'类型（1任务 2里程碑 3汇总任务）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_task', @level2type=N'COLUMN', @level2name=N'task_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'开始日（yyyy-MM-dd）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_task', @level2type=N'COLUMN', @level2name=N'start_date';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'结束日（yyyy-MM-dd）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_task', @level2type=N'COLUMN', @level2name=N'end_date';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'工期（天）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_task', @level2type=N'COLUMN', @level2name=N'duration';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'进度百分比（0-100）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_task', @level2type=N'COLUMN', @level2name=N'progress';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'负责人（sys_account.user_name）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_task', @level2type=N'COLUMN', @level2name=N'assignee_user_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'优先级（1高 2中 3低）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_task', @level2type=N'COLUMN', @level2name=N'priority';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'排序号', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_task', @level2type=N'COLUMN', @level2name=N'sort_no';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（1正常 2已暂停）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_task', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常 1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_task', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_task', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_task', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_task', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gantt_task', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE INDEX [idx_gantt_task_idx_gantt_task_project] ON [gantt_task] ([project_id], [del_flag]);
CREATE INDEX [idx_gantt_task_idx_gantt_task_parent] ON [gantt_task] ([parent_id]);
CREATE INDEX [idx_gantt_task_idx_gantt_task_assignee] ON [gantt_task] ([assignee_user_name]);

CREATE TABLE [gen_project_profile] (
  [id] nvarchar(32) NOT NULL,
  [profile_name] nvarchar(64) NOT NULL,
  [database_id] nvarchar(32) NULL DEFAULT NULL,
  [output_dir] nvarchar(500) NULL DEFAULT NULL,
  [backend_rel_path] nvarchar(200) NULL DEFAULT NULL,
  [frontend_rel_path] nvarchar(200) NULL DEFAULT NULL,
  [package_name] nvarchar(100) NULL DEFAULT NULL,
  [module_name] nvarchar(100) NULL DEFAULT NULL,
  [parent_menu_id] nvarchar(32) NULL DEFAULT N'0',
  [template] nvarchar(50) NULL DEFAULT N'crud',
  [order_no] int NULL DEFAULT 0,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'代码生成 项目预设', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_project_profile';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_project_profile', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'预设名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_project_profile', @level2type=N'COLUMN', @level2name=N'profile_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'默认统一数据源ID（sys_datasource.id）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_project_profile', @level2type=N'COLUMN', @level2name=N'database_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'输出目录', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_project_profile', @level2type=N'COLUMN', @level2name=N'output_dir';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'后端相对路径', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_project_profile', @level2type=N'COLUMN', @level2name=N'backend_rel_path';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'前端相对路径', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_project_profile', @level2type=N'COLUMN', @level2name=N'frontend_rel_path';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'包名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_project_profile', @level2type=N'COLUMN', @level2name=N'package_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'模块名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_project_profile', @level2type=N'COLUMN', @level2name=N'module_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'上级菜单ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_project_profile', @level2type=N'COLUMN', @level2name=N'parent_menu_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'生成模板（crud/backend）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_project_profile', @level2type=N'COLUMN', @level2name=N'template';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'排序码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_project_profile', @level2type=N'COLUMN', @level2name=N'order_no';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_project_profile', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_project_profile', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_project_profile', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_project_profile', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_project_profile', @level2type=N'COLUMN', @level2name=N'update_time';

CREATE TABLE [gen_record] (
  [id] nvarchar(32) NOT NULL,
  [table_id] nvarchar(32) NULL DEFAULT NULL,
  [table_name] nvarchar(200) NULL DEFAULT NULL,
  [table_comment] nvarchar(500) NULL DEFAULT NULL,
  [module_name] nvarchar(100) NULL DEFAULT NULL,
  [package_name] nvarchar(100) NULL DEFAULT NULL,
  [generate_type] nvarchar(20) NULL DEFAULT NULL,
  [template] nvarchar(50) NULL DEFAULT NULL,
  [file_count] int NULL DEFAULT 0,
  [file_list] nvarchar(max) NULL,
  [success] tinyint NULL DEFAULT 1,
  [message] nvarchar(1000) NULL DEFAULT NULL,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'代码生成记录', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_record';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_record', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'表配置ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_record', @level2type=N'COLUMN', @level2name=N'table_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'物理表名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_record', @level2type=N'COLUMN', @level2name=N'table_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'表注释', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_record', @level2type=N'COLUMN', @level2name=N'table_comment';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'模块名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_record', @level2type=N'COLUMN', @level2name=N'module_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'包名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_record', @level2type=N'COLUMN', @level2name=N'package_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'生成方式（DISK落盘/ZIP下载/PREVIEW预览）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_record', @level2type=N'COLUMN', @level2name=N'generate_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'使用的模板', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_record', @level2type=N'COLUMN', @level2name=N'template';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'文件数', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_record', @level2type=N'COLUMN', @level2name=N'file_count';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'文件清单（换行分隔）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_record', @level2type=N'COLUMN', @level2name=N'file_list';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'是否成功（1成功，0失败）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_record', @level2type=N'COLUMN', @level2name=N'success';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'结果说明/失败原因', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_record', @level2type=N'COLUMN', @level2name=N'message';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'操作人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_record', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'生成时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_record', @level2type=N'COLUMN', @level2name=N'create_time';
CREATE INDEX [idx_gen_record_idx_gen_record_table_id] ON [gen_record] ([table_id]);

CREATE TABLE [gen_table] (
  [id] nvarchar(32) NOT NULL,
  [database_id] nvarchar(32) NULL DEFAULT NULL,
  [table_name] nvarchar(200) NULL DEFAULT NULL,
  [if_create_table] tinyint NULL DEFAULT 0,
  [table_comment] nvarchar(500) NULL DEFAULT NULL,
  [sub_table_name] nvarchar(32) NULL DEFAULT NULL,
  [parent_menu_id] nvarchar(32) NULL DEFAULT N'0',
  [sub_table_fk_name] nvarchar(32) NULL DEFAULT NULL,
  [template] nvarchar(200) NULL DEFAULT N'crud',
  [output_dir] nvarchar(200) NULL DEFAULT N'/',
  [backend_rel_path] nvarchar(300) NULL DEFAULT NULL,
  [frontend_rel_path] nvarchar(300) NULL DEFAULT NULL,
  [package_name] nvarchar(100) NULL DEFAULT NULL,
  [module_name] nvarchar(30) NULL DEFAULT NULL,
  [order_no] int NULL DEFAULT NULL,
  [status] tinyint NULL DEFAULT NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT N'',
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT N'',
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'代码生成 表', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'统一数据源ID（sys_datasource.id）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table', @level2type=N'COLUMN', @level2name=N'database_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'表名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table', @level2type=N'COLUMN', @level2name=N'table_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'是否创建表（1是：目标库无此表，生成前按字段配置建表；0否）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table', @level2type=N'COLUMN', @level2name=N'if_create_table';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'表注释', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table', @level2type=N'COLUMN', @level2name=N'table_comment';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'关联子表的表名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table', @level2type=N'COLUMN', @level2name=N'sub_table_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'上级菜单ID（menu.sql 挂载位置，0为根）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table', @level2type=N'COLUMN', @level2name=N'parent_menu_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'子表关联的外键名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table', @level2type=N'COLUMN', @level2name=N'sub_table_fk_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'使用的模板（crud 完整 / backend 仅后端）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table', @level2type=N'COLUMN', @level2name=N'template';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'输出目录', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table', @level2type=N'COLUMN', @level2name=N'output_dir';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'后端输出相对路径（相对输出目录，空=直接输出到根）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table', @level2type=N'COLUMN', @level2name=N'backend_rel_path';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'前端输出相对路径（相对输出目录，空=根/vue）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table', @level2type=N'COLUMN', @level2name=N'frontend_rel_path';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'包名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table', @level2type=N'COLUMN', @level2name=N'package_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'模块名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table', @level2type=N'COLUMN', @level2name=N'module_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'排序码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table', @level2type=N'COLUMN', @level2name=N'order_no';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（1启用，0停用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table', @level2type=N'COLUMN', @level2name=N'update_time';

CREATE TABLE [gen_table_column] (
  [id] nvarchar(32) NOT NULL,
  [table_id] nvarchar(32) NULL DEFAULT NULL,
  [column_scope] nvarchar(10) NOT NULL DEFAULT N'main',
  [sub_id] nvarchar(32) NULL DEFAULT NULL,
  [column_name] nvarchar(200) NULL DEFAULT NULL,
  [column_comment] nvarchar(500) NULL DEFAULT NULL,
  [column_type] nvarchar(50) NULL DEFAULT NULL,
  [column_length] int NULL DEFAULT NULL,
  [column_scale] int NULL DEFAULT NULL,
  [column_default] nvarchar(100) NULL DEFAULT NULL,
  [column_is_pk] tinyint NULL DEFAULT NULL,
  [column_is_nullable] tinyint NULL DEFAULT NULL,
  [ui_is_query] tinyint NULL DEFAULT NULL,
  [ui_query_type] nvarchar(20) NULL DEFAULT NULL,
  [ui_is_edit] tinyint NULL DEFAULT NULL,
  [ui_is_required] tinyint NULL DEFAULT NULL,
  [ui_edit_type] nvarchar(20) NULL DEFAULT NULL,
  [ui_dict_code] nvarchar(100) NULL DEFAULT NULL,
  [ui_is_list] tinyint NULL DEFAULT NULL,
  [order_no] int NULL DEFAULT NULL,
  [status] tinyint NULL DEFAULT NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT N'',
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT N'',
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'代码生成 列', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'表ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'table_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'字段归属：main主表/sub子表', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'column_scope';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'所属子表配置ID（NULL=主表字段）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'sub_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'字段 名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'column_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'字段 注释', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'column_comment';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'字段 类型', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'column_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'字段 长度', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'column_length';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'字段 小数点', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'column_scale';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'字段 默认值', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'column_default';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'字段 是否主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'column_is_pk';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'字段 是否允许为NULL', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'column_is_nullable';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'界面 是否查询字段', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'ui_is_query';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'界面 查询方式', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'ui_query_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'界面 是否编辑字段', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'ui_is_edit';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'界面 是否必填字段', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'ui_is_required';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'界面 编辑方式', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'ui_edit_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'界面 字典编码（选择类控件）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'ui_dict_code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'界面 是否列表字段', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'ui_is_list';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'排序码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'order_no';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（1启用，0停用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_column', @level2type=N'COLUMN', @level2name=N'update_time';

CREATE TABLE [gen_table_sub] (
  [id] nvarchar(32) NOT NULL,
  [table_id] nvarchar(32) NOT NULL,
  [sub_table_name] nvarchar(64) NOT NULL,
  [sub_fk_name] nvarchar(64) NOT NULL,
  [sub_comment] nvarchar(255) NULL DEFAULT NULL,
  [order_no] int NULL DEFAULT 0,
  [status] tinyint NULL DEFAULT 1,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT N'',
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT N'',
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'代码生成 子表配置', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_sub';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_sub', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主表配置ID（gen_table.id）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_sub', @level2type=N'COLUMN', @level2name=N'table_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'子表物理表名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_sub', @level2type=N'COLUMN', @level2name=N'sub_table_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'子表关联主表的外键列', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_sub', @level2type=N'COLUMN', @level2name=N'sub_fk_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'子表标题（留空取物理表注释）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_sub', @level2type=N'COLUMN', @level2name=N'sub_comment';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'排序码（决定页面里子表的展示顺序）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_sub', @level2type=N'COLUMN', @level2name=N'order_no';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（1启用，0停用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_sub', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_sub', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_sub', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_sub', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_sub', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'gen_table_sub', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE INDEX [idx_gen_table_sub_idx_table_id] ON [gen_table_sub] ([table_id]);

CREATE TABLE [log_ai] (
  [id] nvarchar(32) NOT NULL,
  [username] nvarchar(64) NULL DEFAULT NULL,
  [action] nvarchar(32) NULL DEFAULT NULL,
  [module] nvarchar(32) NULL DEFAULT NULL,
  [biz_id] nvarchar(32) NULL DEFAULT NULL,
  [detail] nvarchar(500) NULL DEFAULT NULL,
  [ip] nvarchar(64) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'日志 AI', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_ai';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_ai', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'操作人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_ai', @level2type=N'COLUMN', @level2name=N'username';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'动作：chat/doc_upload/doc_text/doc_import/doc_parse/doc_reparse/doc_delete/feedback', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_ai', @level2type=N'COLUMN', @level2name=N'action';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'模块：ai-chat/ai-kb', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_ai', @level2type=N'COLUMN', @level2name=N'module';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'业务id：sessionId/docId', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_ai', @level2type=N'COLUMN', @level2name=N'biz_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'详情（问题/文件名等，已截断）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_ai', @level2type=N'COLUMN', @level2name=N'detail';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'客户端IP', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_ai', @level2type=N'COLUMN', @level2name=N'ip';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_ai', @level2type=N'COLUMN', @level2name=N'create_time';
CREATE INDEX [idx_log_ai_idx_log_ai_user] ON [log_ai] ([username]);
CREATE INDEX [idx_log_ai_idx_log_ai_action] ON [log_ai] ([action]);

CREATE TABLE [log_api] (
  [id] nvarchar(32) NOT NULL,
  [api_code] nvarchar(64) NOT NULL,
  [app_key] nvarchar(64) NULL DEFAULT NULL,
  [trigger_type] tinyint NOT NULL DEFAULT 1,
  [success] tinyint NOT NULL DEFAULT 1,
  [cost_ms] int NULL DEFAULT NULL,
  [error_msg] nvarchar(500) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'日志 接口', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_api';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'雪花ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_api', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'接口编码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_api', @level2type=N'COLUMN', @level2name=N'api_code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'调用方应用Key（开放平台接入方，空=站内调用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_api', @level2type=N'COLUMN', @level2name=N'app_key';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'触发方式（1手动调用，2定时采集，3测试运行）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_api', @level2type=N'COLUMN', @level2name=N'trigger_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'是否成功（0失败，1成功）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_api', @level2type=N'COLUMN', @level2name=N'success';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'耗时（毫秒）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_api', @level2type=N'COLUMN', @level2name=N'cost_ms';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'失败原因', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_api', @level2type=N'COLUMN', @level2name=N'error_msg';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'调用时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_api', @level2type=N'COLUMN', @level2name=N'create_time';
CREATE INDEX [idx_log_api_idx_open_log_code_time] ON [log_api] ([api_code], [create_time]);
CREATE INDEX [idx_log_api_idx_log_api_time] ON [log_api] ([create_time]);

CREATE TABLE [log_job] (
  [id] nvarchar(32) NOT NULL,
  [job_id] nvarchar(32) NOT NULL,
  [job_code] nvarchar(64) NOT NULL,
  [instance_id] nvarchar(64) NOT NULL,
  [trigger_type] tinyint NOT NULL,
  [retry_times] int NOT NULL DEFAULT 0,
  [start_time] datetime2(0) NOT NULL,
  [end_time] datetime2(0) NULL DEFAULT NULL,
  [duration_ms] bigint NULL DEFAULT NULL,
  [status] tinyint NOT NULL,
  [error_msg] nvarchar(max) NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'日志 统一任务调度', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_job';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'执行实例标识（IP:port:uuid）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_job', @level2type=N'COLUMN', @level2name=N'instance_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'1定时 2手动 3重试', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_job', @level2type=N'COLUMN', @level2name=N'trigger_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'0运行中 1成功 2失败 3超时 4跳过(未抢到锁)', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_job', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'错误摘要 + 堆栈（截断 2000 字）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_job', @level2type=N'COLUMN', @level2name=N'error_msg';
CREATE INDEX [idx_log_job_idx_log_job_time] ON [log_job] ([job_code], [start_time]);
CREATE INDEX [idx_log_job_idx_log_job_status] ON [log_job] ([status], [start_time]);

CREATE TABLE [log_login] (
  [id] nvarchar(32) NOT NULL,
  [user_name] nvarchar(32) NOT NULL,
  [login_time] datetime2(0) NULL DEFAULT NULL,
  [ip_address] nvarchar(50) NULL DEFAULT NULL,
  [status] tinyint NULL DEFAULT NULL,
  [description] nvarchar(max) NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'日志 登录', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_login';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_login', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'用户名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_login', @level2type=N'COLUMN', @level2name=N'user_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'登录时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_login', @level2type=N'COLUMN', @level2name=N'login_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'登录IP地址', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_login', @level2type=N'COLUMN', @level2name=N'ip_address';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'登录状态(0失败1成功)', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_login', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'描述信息', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_login', @level2type=N'COLUMN', @level2name=N'description';
CREATE INDEX [idx_log_login_idx_log_login_user_time] ON [log_login] ([user_name], [login_time]);
CREATE INDEX [idx_log_login_idx_log_login_status_time] ON [log_login] ([status], [login_time]);

CREATE TABLE [log_operation] (
  [id] nvarchar(32) NOT NULL,
  [user_name] nvarchar(32) NOT NULL,
  [module] nvarchar(20) NULL DEFAULT NULL,
  [ip_address] nvarchar(50) NULL DEFAULT NULL,
  [operation_time] datetime2(0) NULL DEFAULT NULL,
  [operation_type] nvarchar(20) NULL DEFAULT NULL,
  [request_url] nvarchar(255) NULL DEFAULT NULL,
  [request_params] nvarchar(max) NULL,
  [status] tinyint NULL DEFAULT NULL,
  [description] nvarchar(max) NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'日志 操作', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_operation';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_operation', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'操作用户', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_operation', @level2type=N'COLUMN', @level2name=N'user_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'模块', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_operation', @level2type=N'COLUMN', @level2name=N'module';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'IP地址', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_operation', @level2type=N'COLUMN', @level2name=N'ip_address';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'操作时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_operation', @level2type=N'COLUMN', @level2name=N'operation_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'操作类型（如：新增、修改、删除等）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_operation', @level2type=N'COLUMN', @level2name=N'operation_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'请求URL', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_operation', @level2type=N'COLUMN', @level2name=N'request_url';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'请求参数', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_operation', @level2type=N'COLUMN', @level2name=N'request_params';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'操作状态(0失败1成功)', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_operation', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'操作描述', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'log_operation', @level2type=N'COLUMN', @level2name=N'description';
CREATE INDEX [idx_log_operation_idx_log_operation_user_time] ON [log_operation] ([user_name], [operation_time]);
CREATE INDEX [idx_log_operation_idx_log_operation_time] ON [log_operation] ([operation_time]);

CREATE TABLE [md_dept] (
  [id] nvarchar(32) NOT NULL,
  [dept_code] nvarchar(255) NULL DEFAULT NULL,
  [parent_dept_code] nvarchar(32) NULL DEFAULT NULL,
  [dept_name] nvarchar(50) NULL DEFAULT NULL,
  [is_leaf] tinyint NULL DEFAULT NULL,
  [order_no] int NULL DEFAULT NULL,
  [status] tinyint NULL DEFAULT NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  [leader_user] nvarchar(64) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主数据 部门', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_dept';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'部门ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_dept', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'部门编码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_dept', @level2type=N'COLUMN', @level2name=N'dept_code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'父部门编码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_dept', @level2type=N'COLUMN', @level2name=N'parent_dept_code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'部门名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_dept', @level2type=N'COLUMN', @level2name=N'dept_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'是否叶子节点（1是，0不是）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_dept', @level2type=N'COLUMN', @level2name=N'is_leaf';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'排序码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_dept', @level2type=N'COLUMN', @level2name=N'order_no';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（1启用，0停用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_dept', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_dept', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_dept', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_dept', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_dept', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_dept', @level2type=N'COLUMN', @level2name=N'update_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'部门负责人（sys_account.user_name 登录名，可空）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_dept', @level2type=N'COLUMN', @level2name=N'leader_user';

CREATE TABLE [md_person] (
  [id] nvarchar(32) NOT NULL,
  [real_name] nvarchar(50) NULL DEFAULT NULL,
  [id_card] nchar(18) NULL DEFAULT NULL,
  [birthday] date NULL DEFAULT NULL,
  [nation] nvarchar(20) NULL DEFAULT NULL,
  [address] nvarchar(255) NULL DEFAULT NULL,
  [native_place] nvarchar(100) NULL DEFAULT NULL,
  [gender] tinyint NULL DEFAULT NULL,
  [marital_status] tinyint NULL DEFAULT NULL,
  [education] tinyint NULL DEFAULT NULL,
  [person_code] nvarchar(30) NULL DEFAULT NULL,
  [photo] nvarchar(255) NULL DEFAULT NULL,
  [mobile] nvarchar(11) NULL DEFAULT NULL,
  [emergency_contact] nvarchar(20) NULL DEFAULT NULL,
  [emergency_phone] nvarchar(11) NULL DEFAULT NULL,
  [email] nvarchar(50) NULL DEFAULT NULL,
  [entry_date] date NULL DEFAULT NULL,
  [leave_date] date NULL DEFAULT NULL,
  [person_type] tinyint NULL DEFAULT NULL,
  [order_no] int NULL DEFAULT NULL,
  [status] tinyint NULL DEFAULT NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主数据 人员', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'真实姓名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'real_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'身份证号', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'id_card';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'出生日期', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'birthday';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'民族', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'nation';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'户籍 / 常住地址', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'address';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'籍贯', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'native_place';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'性别：1男2女', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'gender';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'婚姻状况：1未婚2已婚3离异4丧偶', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'marital_status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'学历:1小学2初中3高中4大专5本科6研究生', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'education';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'人员编码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'person_code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'人员照片', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'photo';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'手机号（档案联系方式）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'mobile';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'紧急联系人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'emergency_contact';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'紧急联系电话', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'emergency_phone';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'邮箱（档案联系方式）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'email';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'入职日期', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'entry_date';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'离职日期', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'leave_date';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'人员类型：1正式员工2外协3临时人员', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'person_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'排序码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'order_no';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（1在职2试用3离职4退休）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person', @level2type=N'COLUMN', @level2name=N'update_time';

CREATE TABLE [md_person_dept] (
  [id] nvarchar(32) NOT NULL,
  [person_id] nvarchar(32) NULL DEFAULT NULL,
  [dept_id] nvarchar(32) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主数据 人员 部门 关系表', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person_dept';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person_dept', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'人员ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person_dept', @level2type=N'COLUMN', @level2name=N'person_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'部门ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person_dept', @level2type=N'COLUMN', @level2name=N'dept_id';

CREATE TABLE [md_person_post] (
  [id] nvarchar(32) NOT NULL,
  [person_id] nvarchar(32) NULL DEFAULT NULL,
  [post_id] nvarchar(32) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主数据 人员 岗位 关系表', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person_post';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person_post', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'人员ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person_post', @level2type=N'COLUMN', @level2name=N'person_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'岗位ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_person_post', @level2type=N'COLUMN', @level2name=N'post_id';

CREATE TABLE [md_post] (
  [id] nvarchar(32) NOT NULL,
  [post_code] nvarchar(50) NOT NULL,
  [post_name] nvarchar(50) NOT NULL,
  [post_description] nvarchar(100) NULL DEFAULT NULL,
  [order_no] int NULL DEFAULT NULL,
  [status] tinyint NULL DEFAULT NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主数据 岗位', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_post';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_post', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'岗位编码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_post', @level2type=N'COLUMN', @level2name=N'post_code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'岗位名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_post', @level2type=N'COLUMN', @level2name=N'post_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'岗位描述', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_post', @level2type=N'COLUMN', @level2name=N'post_description';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'排序码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_post', @level2type=N'COLUMN', @level2name=N'order_no';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（1启用，0停用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_post', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_post', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_post', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_post', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_post', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'md_post', @level2type=N'COLUMN', @level2name=N'update_time';

CREATE TABLE [online_diagram] (
  [id] nvarchar(32) NOT NULL,
  [doc_name] nvarchar(100) NOT NULL,
  [snapshot] nvarchar(max) NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'在线文档-流程图架构图', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_diagram';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'雪花ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_diagram', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'文档名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_diagram', @level2type=N'COLUMN', @level2name=N'doc_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'流程图快照JSON（AntV X6 graph.toJSON）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_diagram', @level2type=N'COLUMN', @level2name=N'snapshot';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_diagram', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_diagram', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_diagram', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_diagram', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_diagram', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE INDEX [idx_online_diagram_idx_online_dg_user] ON [online_diagram] ([create_by], [update_time]);

CREATE TABLE [online_form] (
  [id] nvarchar(32) NOT NULL,
  [form_name] nvarchar(100) NOT NULL,
  [remark] nvarchar(255) NULL DEFAULT NULL,
  [schema_json] nvarchar(max) NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'在线表单（流程审批，可被流程定义绑定）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_form';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'雪花ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_form', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'表单名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_form', @level2type=N'COLUMN', @level2name=N'form_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'备注', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_form', @level2type=N'COLUMN', @level2name=N'remark';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'表单设计JSON（字段列表：type/label/key/placeholder/required/options）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_form', @level2type=N'COLUMN', @level2name=N'schema_json';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_form', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_form', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_form', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_form', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_form', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE INDEX [idx_online_form_idx_online_form_user] ON [online_form] ([create_by], [update_time]);

CREATE TABLE [online_mindmap] (
  [id] nvarchar(32) NOT NULL,
  [doc_name] nvarchar(100) NOT NULL,
  [snapshot] nvarchar(max) NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'在线文档-思维导图', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_mindmap';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'雪花ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_mindmap', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'文档名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_mindmap', @level2type=N'COLUMN', @level2name=N'doc_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'思维导图快照JSON（simple-mind-map getData）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_mindmap', @level2type=N'COLUMN', @level2name=N'snapshot';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_mindmap', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_mindmap', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_mindmap', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_mindmap', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'online_mindmap', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE INDEX [idx_online_mindmap_idx_online_mm_user] ON [online_mindmap] ([create_by], [update_time]);

CREATE TABLE [rpt_dataset] (
  [id] nvarchar(32) NOT NULL,
  [template_id] nvarchar(32) NOT NULL,
  [ds_id] nvarchar(32) NULL DEFAULT NULL,
  [dataset_code] nvarchar(64) NOT NULL,
  [dataset_name] nvarchar(100) NOT NULL,
  [sql_text] nvarchar(max) NOT NULL,
  [params_json] nvarchar(max) NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'报表数据集', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_dataset';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_dataset', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'所属模板ID（设计整体在「模板设计」，数据集随模板复用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_dataset', @level2type=N'COLUMN', @level2name=N'template_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'引用数据源ID（为空=使用系统主库）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_dataset', @level2type=N'COLUMN', @level2name=N'ds_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'数据集编码（模板内唯一）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_dataset', @level2type=N'COLUMN', @level2name=N'dataset_code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'数据集名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_dataset', @level2type=N'COLUMN', @level2name=N'dataset_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'查询 SQL（仅 SELECT，执行前经 SqlGuard 校验）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_dataset', @level2type=N'COLUMN', @level2name=N'sql_text';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'参数定义 JSON 数组', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_dataset', @level2type=N'COLUMN', @level2name=N'params_json';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_dataset', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_dataset', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_dataset', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_dataset', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_dataset', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE INDEX [idx_rpt_dataset_idx_rpt_dataset_template] ON [rpt_dataset] ([template_id]);

CREATE TABLE [rpt_report] (
  [id] nvarchar(32) NOT NULL,
  [report_code] nvarchar(64) NOT NULL,
  [report_name] nvarchar(100) NOT NULL,
  [report_type] nchar(1) NULL DEFAULT N'1',
  [template_id] nvarchar(32) NULL DEFAULT NULL,
  [config_json] nvarchar(max) NULL,
  [status] tinyint NULL DEFAULT 0,
  [publish_time] datetime2(0) NULL DEFAULT NULL,
  [remark] nvarchar(255) NULL DEFAULT NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'报表主表', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_report';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_report', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'报表编码（查看页路由用，全库唯一）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_report', @level2type=N'COLUMN', @level2name=N'report_code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'报表名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_report', @level2type=N'COLUMN', @level2name=N'report_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'报表类型（1明细表 2汇总表 3自由格式）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_report', @level2type=N'COLUMN', @level2name=N'report_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'来源模板ID（新增时选择，创建时复制模板快照，之后解耦）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_report', @level2type=N'COLUMN', @level2name=N'template_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'报表配置 JSON（Univer snapshot + 参数定义 + 单元格绑定）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_report', @level2type=N'COLUMN', @level2name=N'config_json';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（0草稿 1已发布 2停用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_report', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'发布时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_report', @level2type=N'COLUMN', @level2name=N'publish_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'备注', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_report', @level2type=N'COLUMN', @level2name=N'remark';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_report', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_report', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_report', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_report', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_report', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE INDEX [idx_rpt_report_idx_rpt_report_code] ON [rpt_report] ([report_code]);
CREATE INDEX [idx_rpt_report_idx_rpt_report_template] ON [rpt_report] ([template_id]);

CREATE TABLE [rpt_template] (
  [id] nvarchar(32) NOT NULL,
  [template_code] nvarchar(64) NOT NULL,
  [template_name] nvarchar(100) NOT NULL,
  [template_type] nchar(1) NULL DEFAULT N'1',
  [config_json] nvarchar(max) NULL,
  [status] tinyint NULL DEFAULT 1,
  [remark] nvarchar(255) NULL DEFAULT NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'报表模板', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_template';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_template', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'模板编码（全库唯一）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_template', @level2type=N'COLUMN', @level2name=N'template_code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'模板名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_template', @level2type=N'COLUMN', @level2name=N'template_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'模板类型（1明细表 2汇总表 3自由格式）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_template', @level2type=N'COLUMN', @level2name=N'template_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'模板配置 JSON（Univer snapshot + 参数定义 + 单元格绑定）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_template', @level2type=N'COLUMN', @level2name=N'config_json';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（1启用 0停用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_template', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'备注', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_template', @level2type=N'COLUMN', @level2name=N'remark';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_template', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_template', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_template', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_template', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'rpt_template', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE UNIQUE INDEX [idx_rpt_template_uk_rpt_template_code] ON [rpt_template] ([template_code]);

CREATE TABLE [sys_account] (
  [id] nvarchar(32) NOT NULL,
  [person_id] nvarchar(32) NULL DEFAULT NULL,
  [user_name] nvarchar(32) NOT NULL,
  [nick_name] nvarchar(50) NULL DEFAULT NULL,
  [avatar] nvarchar(255) NULL DEFAULT NULL,
  [mobile] nvarchar(11) NULL DEFAULT NULL,
  [email] nvarchar(50) NULL DEFAULT NULL,
  [password] nvarchar(128) NOT NULL,
  [pwd_reset_required] tinyint NOT NULL DEFAULT 0,
  [status] tinyint NULL DEFAULT NULL,
  [order_no] int NULL DEFAULT NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  [theme] nvarchar(32) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'用户账号表', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_account';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_account', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'人员ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_account', @level2type=N'COLUMN', @level2name=N'person_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'用户名（登录名）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_account', @level2type=N'COLUMN', @level2name=N'user_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'昵称（系统内展示名）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_account', @level2type=N'COLUMN', @level2name=N'nick_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'头像', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_account', @level2type=N'COLUMN', @level2name=N'avatar';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'手机号（登录凭证/短信验证）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_account', @level2type=N'COLUMN', @level2name=N'mobile';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'邮箱（找回密码/通知）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_account', @level2type=N'COLUMN', @level2name=N'email';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'密码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_account', @level2type=N'COLUMN', @level2name=N'password';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'是否要求下次登录修改密码（1是0否）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_account', @level2type=N'COLUMN', @level2name=N'pwd_reset_required';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'账号状态（1正常2冻结）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_account', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'排序码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_account', @level2type=N'COLUMN', @level2name=N'order_no';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_account', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_account', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_account', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_account', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_account', @level2type=N'COLUMN', @level2name=N'update_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'界面主题偏好（classic/ink/inkDark/tech，空值按 classic 处理）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_account', @level2type=N'COLUMN', @level2name=N'theme';

CREATE TABLE [sys_account_role] (
  [id] nvarchar(32) NOT NULL,
  [account_id] nvarchar(32) NULL DEFAULT NULL,
  [role_id] nvarchar(32) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'账号角色关系表', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_account_role';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_account_role', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'账号ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_account_role', @level2type=N'COLUMN', @level2name=N'account_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'角色ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_account_role', @level2type=N'COLUMN', @level2name=N'role_id';

CREATE TABLE [sys_config] (
  [id] nvarchar(32) NOT NULL,
  [config_name] nvarchar(50) NOT NULL,
  [config_description] nvarchar(100) NULL DEFAULT NULL,
  [config_key] nvarchar(100) NULL DEFAULT NULL,
  [config_value] nvarchar(100) NULL DEFAULT NULL,
  [config_type] tinyint NULL DEFAULT NULL,
  [order_no] int NULL DEFAULT NULL,
  [status] tinyint NULL DEFAULT NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'参数配置表', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_config';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_config', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'参数名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_config', @level2type=N'COLUMN', @level2name=N'config_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'参数描述', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_config', @level2type=N'COLUMN', @level2name=N'config_description';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'参数键名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_config', @level2type=N'COLUMN', @level2name=N'config_key';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'参数键值', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_config', @level2type=N'COLUMN', @level2name=N'config_value';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'参数类型(1系统2业务)', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_config', @level2type=N'COLUMN', @level2name=N'config_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'排序码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_config', @level2type=N'COLUMN', @level2name=N'order_no';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（1启用，0停用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_config', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_config', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_config', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_config', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_config', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_config', @level2type=N'COLUMN', @level2name=N'update_time';

CREATE TABLE [sys_datasource] (
  [id] nvarchar(32) NOT NULL,
  [ds_name] nvarchar(100) NOT NULL,
  [ds_type] nvarchar(20) NOT NULL,
  [jdbc_url] nvarchar(500) NOT NULL,
  [username] nvarchar(100) NULL DEFAULT NULL,
  [password] nvarchar(500) NULL DEFAULT NULL,
  [status] tinyint NULL DEFAULT 1,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'统一数据源（报表/API/大屏/代码生成共用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_datasource';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_datasource', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'数据源名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_datasource', @level2type=N'COLUMN', @level2name=N'ds_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'数据源类型（mysql/mariadb/postgresql/oracle/sqlserver/dm/kingbase/h2）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_datasource', @level2type=N'COLUMN', @level2name=N'ds_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'JDBC 连接串（支持 mysql/mariadb/postgresql/oracle/sqlserver/dm/kingbase/h2 协议）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_datasource', @level2type=N'COLUMN', @level2name=N'jdbc_url';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'用户名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_datasource', @level2type=N'COLUMN', @level2name=N'username';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'密码（AES/GCM 加密存储，密钥 xuanchen.sys.encrypt-key）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_datasource', @level2type=N'COLUMN', @level2name=N'password';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（1启用 0停用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_datasource', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_datasource', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_datasource', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_datasource', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_datasource', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_datasource', @level2type=N'COLUMN', @level2name=N'update_time';

CREATE TABLE [sys_dict] (
  [id] nvarchar(32) NOT NULL,
  [dict_code] nvarchar(100) NOT NULL,
  [dict_name] nvarchar(100) NOT NULL,
  [order_no] int NULL DEFAULT NULL,
  [status] tinyint NULL DEFAULT NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'字典表', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_dict';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_dict', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'字典编码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_dict', @level2type=N'COLUMN', @level2name=N'dict_code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'字典名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_dict', @level2type=N'COLUMN', @level2name=N'dict_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'排序码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_dict', @level2type=N'COLUMN', @level2name=N'order_no';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（1启用，0停用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_dict', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_dict', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_dict', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_dict', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_dict', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_dict', @level2type=N'COLUMN', @level2name=N'update_time';

CREATE TABLE [sys_dict_item] (
  [id] nvarchar(32) NOT NULL,
  [dict_code] nvarchar(32) NOT NULL,
  [dict_item_text] nvarchar(100) NOT NULL,
  [dict_item_value] nvarchar(100) NOT NULL,
  [order_no] int NULL DEFAULT NULL,
  [status] tinyint NULL DEFAULT NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  [color] nvarchar(32) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'字典明细表', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_dict_item';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_dict_item', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'字典编码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_dict_item', @level2type=N'COLUMN', @level2name=N'dict_code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'字典文本', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_dict_item', @level2type=N'COLUMN', @level2name=N'dict_item_text';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'字典值', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_dict_item', @level2type=N'COLUMN', @level2name=N'dict_item_value';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'排序码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_dict_item', @level2type=N'COLUMN', @level2name=N'order_no';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（1启用，0停用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_dict_item', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_dict_item', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_dict_item', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_dict_item', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_dict_item', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_dict_item', @level2type=N'COLUMN', @level2name=N'update_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'标签颜色（ant-design-vue 预设色名，如 green/blue/volcano/default）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_dict_item', @level2type=N'COLUMN', @level2name=N'color';

CREATE TABLE [sys_job] (
  [id] nvarchar(32) NOT NULL,
  [job_code] nvarchar(64) NOT NULL,
  [job_name] nvarchar(100) NOT NULL,
  [job_group] nvarchar(32) NOT NULL DEFAULT N'system',
  [job_type] tinyint NOT NULL DEFAULT 1,
  [handler] nvarchar(128) NOT NULL,
  [params] nvarchar(1000) NULL DEFAULT NULL,
  [cron] nvarchar(50) NULL DEFAULT NULL,
  [fixed_delay_ms] bigint NULL DEFAULT NULL,
  [enabled] tinyint NOT NULL DEFAULT 1,
  [allow_concurrent] tinyint NOT NULL DEFAULT 0,
  [lock_ttl_seconds] int NOT NULL DEFAULT 300,
  [timeout_seconds] int NOT NULL DEFAULT 300,
  [retry_max] int NOT NULL DEFAULT 3,
  [retry_backoff_seconds] int NOT NULL DEFAULT 60,
  [misfire_policy] tinyint NOT NULL DEFAULT 1,
  [next_run_time] datetime2(0) NULL DEFAULT NULL,
  [last_run_time] datetime2(0) NULL DEFAULT NULL,
  [last_status] tinyint NULL DEFAULT NULL,
  [last_duration_ms] bigint NULL DEFAULT NULL,
  [last_error] nvarchar(500) NULL DEFAULT NULL,
  [fail_count] int NOT NULL DEFAULT 0,
  [dead_flag] tinyint NOT NULL DEFAULT 0,
  [dead_time] datetime2(0) NULL DEFAULT NULL,
  [owner] nvarchar(64) NULL DEFAULT NULL,
  [remark] nvarchar(255) NULL DEFAULT NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'统一任务调度', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_job';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'雪花ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_job', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'任务编码（唯一，如 fileClean / noticePublish）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_job', @level2type=N'COLUMN', @level2name=N'job_code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'任务名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_job', @level2type=N'COLUMN', @level2name=N'job_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'分组：system/business/file/api/cache', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_job', @level2type=N'COLUMN', @level2name=N'job_group';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'1系统运维任务 2业务配置任务', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_job', @level2type=N'COLUMN', @level2name=N'job_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'JobHandler SPI code，或 Spring bean 名', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_job', @level2type=N'COLUMN', @level2name=N'handler';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'任务参数 JSON（如 {\"taskId\":\"...\"}）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_job', @level2type=N'COLUMN', @level2name=N'params';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'Spring 6 位 cron；与 fixed_delay_ms 二选一', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_job', @level2type=N'COLUMN', @level2name=N'cron';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'固定间隔（毫秒）；cron 为空时生效', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_job', @level2type=N'COLUMN', @level2name=N'fixed_delay_ms';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'0停用 1启用', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_job', @level2type=N'COLUMN', @level2name=N'enabled';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'是否允许同任务并发（默认否）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_job', @level2type=N'COLUMN', @level2name=N'allow_concurrent';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'分布式锁 TTL', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_job', @level2type=N'COLUMN', @level2name=N'lock_ttl_seconds';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'单次执行超时', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_job', @level2type=N'COLUMN', @level2name=N'timeout_seconds';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'连续失败重试上限', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_job', @level2type=N'COLUMN', @level2name=N'retry_max';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'退避基数（指数，上限 1h）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_job', @level2type=N'COLUMN', @level2name=N'retry_backoff_seconds';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'1立即补跑 2跳过本次 3按最后时间顺延', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_job', @level2type=N'COLUMN', @level2name=N'misfire_policy';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'下次执行时间（NULL=尽快）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_job', @level2type=N'COLUMN', @level2name=N'next_run_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'1成功 2失败 3超时 4跳过', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_job', @level2type=N'COLUMN', @level2name=N'last_status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'1死信（调度跳过，需手动恢复）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_job', @level2type=N'COLUMN', @level2name=N'dead_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'负责人（告警接收人）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_job', @level2type=N'COLUMN', @level2name=N'owner';
CREATE UNIQUE INDEX [idx_sys_job_uk_sys_job_code] ON [sys_job] ([job_code]);
CREATE INDEX [idx_sys_job_idx_sys_job_next] ON [sys_job] ([enabled], [dead_flag], [next_run_time]);

CREATE TABLE [sys_menu] (
  [id] nvarchar(32) NOT NULL,
  [parent_id] nvarchar(32) NULL DEFAULT NULL,
  [path] nvarchar(255) NULL DEFAULT NULL,
  [name] nvarchar(50) NULL DEFAULT NULL,
  [component] nvarchar(255) NULL DEFAULT NULL,
  [perms] nvarchar(100) NULL DEFAULT NULL,
  [title] nvarchar(50) NULL DEFAULT NULL,
  [icon] nvarchar(100) NULL DEFAULT NULL,
  [menu_type] nchar(1) NULL DEFAULT NULL,
  [is_leaf] tinyint NULL DEFAULT NULL,
  [order_no] int NULL DEFAULT NULL,
  [status] tinyint NULL DEFAULT NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'菜单权限表', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_menu';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'菜单ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_menu', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'父菜单ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_menu', @level2type=N'COLUMN', @level2name=N'parent_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'路由地址', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_menu', @level2type=N'COLUMN', @level2name=N'path';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'路由名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_menu', @level2type=N'COLUMN', @level2name=N'name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'组件路径', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_menu', @level2type=N'COLUMN', @level2name=N'component';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'权限标识', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_menu', @level2type=N'COLUMN', @level2name=N'perms';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'标题', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_menu', @level2type=N'COLUMN', @level2name=N'title';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'菜单图标', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_menu', @level2type=N'COLUMN', @level2name=N'icon';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'菜单类型（M目录 C菜单 F按钮）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_menu', @level2type=N'COLUMN', @level2name=N'menu_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'是否叶子节点（1是，0不是）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_menu', @level2type=N'COLUMN', @level2name=N'is_leaf';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'排序码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_menu', @level2type=N'COLUMN', @level2name=N'order_no';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（1启用，0停用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_menu', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_menu', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_menu', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_menu', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_menu', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_menu', @level2type=N'COLUMN', @level2name=N'update_time';

CREATE TABLE [sys_notice] (
  [id] nvarchar(32) NOT NULL,
  [title] nvarchar(100) NULL DEFAULT NULL,
  [content] nvarchar(max) NULL,
  [content_json] nvarchar(max) NULL,
  [content_text] nvarchar(500) NULL DEFAULT NULL,
  [content_format] tinyint NOT NULL DEFAULT 1,
  [publish_type] tinyint NOT NULL DEFAULT 1,
  [publish_time] datetime2(0) NULL DEFAULT NULL,
  [status] int NULL DEFAULT 1,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'通知表', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'通知标题', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice', @level2type=N'COLUMN', @level2name=N'title';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'兼容列：服务端派生的净化 HTML', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice', @level2type=N'COLUMN', @level2name=N'content';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'权威副本：schema v1 的 Tiptap JSON', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice', @level2type=N'COLUMN', @level2name=N'content_json';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'纯文本摘要：列表/检索，服务端派生', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice', @level2type=N'COLUMN', @level2name=N'content_text';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'1=存量 Quill HTML 2=Tiptap JSON', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice', @level2type=N'COLUMN', @level2name=N'content_format';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'发布方式(1立即发布 2定时发布)', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice', @level2type=N'COLUMN', @level2name=N'publish_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'定时发布时间（publish_type=2 时必填）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice', @level2type=N'COLUMN', @level2name=N'publish_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态(0待发布 1已发布 2已撤销 3已取消定时)', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE INDEX [idx_sys_notice_idx_notice_schedule] ON [sys_notice] ([status], [publish_time]);

CREATE TABLE [sys_notice_status] (
  [id] nvarchar(32) NOT NULL,
  [notice_id] nvarchar(32) NULL DEFAULT NULL,
  [user_id] nvarchar(32) NULL DEFAULT NULL,
  [read_status] tinyint NULL DEFAULT 0,
  [read_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'通知 阅读状态表', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice_status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice_status', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'通知编码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice_status', @level2type=N'COLUMN', @level2name=N'notice_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'用户', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice_status', @level2type=N'COLUMN', @level2name=N'user_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'是否已读(0未读1已读)', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice_status', @level2type=N'COLUMN', @level2name=N'read_status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'阅读时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice_status', @level2type=N'COLUMN', @level2name=N'read_time';
CREATE INDEX [idx_sys_notice_status_idx_notice_status_notice] ON [sys_notice_status] ([notice_id]);
CREATE INDEX [idx_sys_notice_status_idx_notice_status_user] ON [sys_notice_status] ([user_id], [read_status]);

CREATE TABLE [sys_notice_target] (
  [id] nvarchar(32) NOT NULL,
  [notice_id] nvarchar(32) NOT NULL,
  [target_type] tinyint NOT NULL,
  [target_id] nvarchar(64) NULL DEFAULT NULL,
  [target_name] nvarchar(200) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'通知 接收范围表', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice_target';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice_target', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'通知ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice_target', @level2type=N'COLUMN', @level2name=N'notice_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'范围类型(1全部人员 2部门 3角色 4人员)', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice_target', @level2type=N'COLUMN', @level2name=N'target_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'部门编码 / 角色ID / 登录名；全部人员为 NULL', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice_target', @level2type=N'COLUMN', @level2name=N'target_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'范围显示名（发布时快照）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_notice_target', @level2type=N'COLUMN', @level2name=N'target_name';
CREATE INDEX [idx_sys_notice_target_idx_notice_target_notice] ON [sys_notice_target] ([notice_id]);

CREATE TABLE [sys_role] (
  [id] nvarchar(32) NOT NULL,
  [role_code] nvarchar(50) NOT NULL,
  [role_name] nvarchar(50) NOT NULL,
  [role_description] nvarchar(100) NULL DEFAULT NULL,
  [order_no] int NULL DEFAULT NULL,
  [status] tinyint NULL DEFAULT NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'角色表', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_role';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_role', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'角色编码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_role', @level2type=N'COLUMN', @level2name=N'role_code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'角色名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_role', @level2type=N'COLUMN', @level2name=N'role_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'角色描述', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_role', @level2type=N'COLUMN', @level2name=N'role_description';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'排序码', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_role', @level2type=N'COLUMN', @level2name=N'order_no';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（1启用，0停用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_role', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_role', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_role', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_role', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新人', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_role', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_role', @level2type=N'COLUMN', @level2name=N'update_time';

CREATE TABLE [sys_role_menu] (
  [id] nvarchar(32) NOT NULL,
  [role_id] nvarchar(32) NULL DEFAULT NULL,
  [menu_id] nvarchar(32) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'角色权限关系表', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_role_menu';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_role_menu', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'角色ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_role_menu', @level2type=N'COLUMN', @level2name=N'role_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'权限ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_role_menu', @level2type=N'COLUMN', @level2name=N'menu_id';

CREATE TABLE [sys_todo] (
  [id] nvarchar(32) NOT NULL,
  [user_name] nvarchar(64) NOT NULL,
  [title] nvarchar(200) NOT NULL,
  [todo_type] nvarchar(32) NULL DEFAULT NULL,
  [priority] tinyint NOT NULL DEFAULT 2,
  [due_date] datetime2(0) NULL DEFAULT NULL,
  [status] tinyint NOT NULL DEFAULT 0,
  [finish_time] datetime2(0) NULL DEFAULT NULL,
  [create_by] nvarchar(64) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(64) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'系统待办', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_todo';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_todo', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'所属用户（sys_account.user_name）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_todo', @level2type=N'COLUMN', @level2name=N'user_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'待办事项', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_todo', @level2type=N'COLUMN', @level2name=N'title';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'待办类型（字典 todo_type，接口层必填，历史数据可为空）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_todo', @level2type=N'COLUMN', @level2name=N'todo_type';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'优先级（1高 2中 3低）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_todo', @level2type=N'COLUMN', @level2name=N'priority';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'截止时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_todo', @level2type=N'COLUMN', @level2name=N'due_date';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（0待办 1完成）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_todo', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'完成时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_todo', @level2type=N'COLUMN', @level2name=N'finish_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_todo', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_todo', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_todo', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_todo', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE INDEX [idx_sys_todo_idx_sys_todo_user_status] ON [sys_todo] ([user_name], [status]);
CREATE INDEX [idx_sys_todo_idx_sys_todo_user_type] ON [sys_todo] ([user_name], [todo_type]);
CREATE INDEX [idx_sys_todo_idx_sys_todo_due_date] ON [sys_todo] ([due_date]);

CREATE TABLE [sys_user_shortcut] (
  [id] nvarchar(32) NOT NULL,
  [user_name] nvarchar(64) NOT NULL,
  [menu_id] nvarchar(32) NOT NULL,
  [sort_no] int NOT NULL DEFAULT 0,
  [create_by] nvarchar(64) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(64) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'用户自定义快捷菜单', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_user_shortcut';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_user_shortcut', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'所属用户（sys_account.user_name）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_user_shortcut', @level2type=N'COLUMN', @level2name=N'user_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'菜单 id（sys_menu.id）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_user_shortcut', @level2type=N'COLUMN', @level2name=N'menu_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'排序号（展示顺序）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_user_shortcut', @level2type=N'COLUMN', @level2name=N'sort_no';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_user_shortcut', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_user_shortcut', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_user_shortcut', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'sys_user_shortcut', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE UNIQUE INDEX [idx_sys_user_shortcut_uk_sys_user_shortcut_user_menu] ON [sys_user_shortcut] ([user_name], [menu_id]);
CREATE INDEX [idx_sys_user_shortcut_idx_sys_user_shortcut_user_sort] ON [sys_user_shortcut] ([user_name], [sort_no]);

CREATE TABLE [vis_dataset] (
  [id] nvarchar(32) NOT NULL,
  [screen_id] nvarchar(32) NOT NULL,
  [dataset_key] nvarchar(64) NOT NULL,
  [dataset_name] nvarchar(100) NOT NULL,
  [sql_text] nvarchar(max) NOT NULL,
  [ds_id] nvarchar(32) NULL DEFAULT NULL,
  [remark] nvarchar(255) NULL DEFAULT NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'大屏数据集', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_dataset';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_dataset', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'所属大屏ID', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_dataset', @level2type=N'COLUMN', @level2name=N'screen_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'数据集编码（同一大屏内唯一，组件按它引用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_dataset', @level2type=N'COLUMN', @level2name=N'dataset_key';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'数据集名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_dataset', @level2type=N'COLUMN', @level2name=N'dataset_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'查询 SQL（只允许单条 SELECT，服务端做安全校验）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_dataset', @level2type=N'COLUMN', @level2name=N'sql_text';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'外部数据源ID（为空=系统主库；其他值=sys_datasource.id）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_dataset', @level2type=N'COLUMN', @level2name=N'ds_id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'备注', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_dataset', @level2type=N'COLUMN', @level2name=N'remark';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_dataset', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_dataset', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_dataset', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_dataset', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_dataset', @level2type=N'COLUMN', @level2name=N'update_time';
CREATE INDEX [idx_vis_dataset_idx_vis_dataset_screen] ON [vis_dataset] ([screen_id]);
CREATE INDEX [idx_vis_dataset_idx_vis_dataset_key] ON [vis_dataset] ([screen_id], [dataset_key]);

CREATE TABLE [vis_screen] (
  [id] nvarchar(32) NOT NULL,
  [screen_code] nvarchar(64) NOT NULL,
  [screen_name] nvarchar(100) NOT NULL,
  [config_json] nvarchar(max) NULL,
  [thumbnail] nvarchar(255) NULL DEFAULT NULL,
  [status] tinyint NULL DEFAULT 0,
  [is_home] tinyint NOT NULL DEFAULT 0,
  [publish_time] datetime2(0) NULL DEFAULT NULL,
  [remark] nvarchar(255) NULL DEFAULT NULL,
  [del_flag] tinyint NULL DEFAULT 0,
  [create_by] nvarchar(32) NULL DEFAULT NULL,
  [create_time] datetime2(0) NULL DEFAULT NULL,
  [update_by] nvarchar(32) NULL DEFAULT NULL,
  [update_time] datetime2(0) NULL DEFAULT NULL,
  [screen_type] tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY ([id])
);
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'数据大屏', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_screen';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'主键', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_screen', @level2type=N'COLUMN', @level2name=N'id';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'大屏编码（展示页路由用，全库唯一）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_screen', @level2type=N'COLUMN', @level2name=N'screen_code';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'大屏名称', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_screen', @level2type=N'COLUMN', @level2name=N'screen_name';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'大屏配置 JSON（画布 + 组件布局/样式/数据映射）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_screen', @level2type=N'COLUMN', @level2name=N'config_json';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'缩略图（相对路径，列表/画廊展示用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_screen', @level2type=N'COLUMN', @level2name=N'thumbnail';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'状态（0草稿 1已发布 2停用）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_screen', @level2type=N'COLUMN', @level2name=N'status';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'大屏首页标记（0否 1是，全局仅一张）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_screen', @level2type=N'COLUMN', @level2name=N'is_home';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'发布时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_screen', @level2type=N'COLUMN', @level2name=N'publish_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'备注', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_screen', @level2type=N'COLUMN', @level2name=N'remark';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'删除状态（0正常，1已删除）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_screen', @level2type=N'COLUMN', @level2name=N'del_flag';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_screen', @level2type=N'COLUMN', @level2name=N'create_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'创建时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_screen', @level2type=N'COLUMN', @level2name=N'create_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新者', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_screen', @level2type=N'COLUMN', @level2name=N'update_by';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'更新时间', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_screen', @level2type=N'COLUMN', @level2name=N'update_time';
EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N'大屏类型（0二维 1三维 2混合；由 config_json 的 mode 派生）', @level0type=N'SCHEMA', @level0name=N'dbo', @level1type=N'TABLE', @level1name=N'vis_screen', @level2type=N'COLUMN', @level2name=N'screen_type';
CREATE INDEX [idx_vis_screen_idx_vis_screen_code] ON [vis_screen] ([screen_code]);
CREATE INDEX [idx_vis_screen_idx_vis_screen_status] ON [vis_screen] ([status]);
