/*
 Navicat Premium Dump SQL

 Source Server         : 本地-MySQL
 Source Server Type    : MySQL
 Source Server Version : 80046 (8.0.46)
 Source Host           : localhost:3306
 Source Schema         : xuanchen-monolithic

 Target Server Type    : MySQL
 Target Server Version : 80046 (8.0.46)
 File Encoding         : 65001

 Date: 27/11/2026 08:15:06
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for ai_config
-- ----------------------------
DROP TABLE IF EXISTS `ai_config`;
CREATE TABLE `ai_config`  (
  `config_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '配置键：models / rag.maxResults / rag.minScore / rag.chunkSize / rag.chunkOverlap / webSearch.enabled / webSearch.engines',
  `config_value` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '配置值：models 为 JSON 数组，其余为标量或逗号分隔字符串',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '最后修改人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '最后修改时间',
  PRIMARY KEY (`config_key`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI运行时配置（页面覆盖 application-ai.yml，保存即生效）' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of ai_config
-- ----------------------------

-- ----------------------------
-- Table structure for ai_document
-- ----------------------------
DROP TABLE IF EXISTS `ai_document`;
CREATE TABLE `ai_document`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `kb_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '所属知识库id',
  `file_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '文件名',
  `file_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'MinIO对象id（复用文件中心存储）',
  `file_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '文件类型(pdf/docx/xlsx/txt/md...)',
  `file_size` bigint NULL DEFAULT 0 COMMENT '文件大小(字节)',
  `md5` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '内容指纹(32位小写MD5,同知识库内容查重用)',
  `status` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'pending' COMMENT '解析状态(pending待解析/parsing解析中/ready就绪/failed失败)',
  `chunk_count` int NULL DEFAULT 0 COMMENT '分块数量',
  `error_msg` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '解析失败原因',
  `del_flag` int NULL DEFAULT 0 COMMENT '删除标志(0正常1删除)',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_ai_doc_kb`(`kb_id` ASC) USING BTREE,
  INDEX `idx_ai_doc_kb_md5`(`kb_id` ASC, `md5` ASC) USING BTREE,
  INDEX `idx_ai_doc_status`(`status` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI知识库文档' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of ai_document
-- ----------------------------

-- ----------------------------
-- Table structure for ai_kb
-- ----------------------------
DROP TABLE IF EXISTS `ai_kb`;
CREATE TABLE `ai_kb`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `kb_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '知识库名称',
  `kb_desc` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '知识库描述',
  `embed_model` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'bge-m3' COMMENT '向量化模型（入库时的模型，更换模型需重新向量化）',
  `chunk_size` int NULL DEFAULT 500 COMMENT '分块大小（字符）',
  `chunk_overlap` int NULL DEFAULT 50 COMMENT '分块重叠（字符）',
  `status` int NULL DEFAULT 1 COMMENT '状态(1启用0停用)',
  `visibility` int NULL DEFAULT 1 COMMENT '可见性(1公开-全员可见可用 2私有-仅属主与协作者)',
  `del_flag` int NULL DEFAULT 0 COMMENT '删除标志(0正常1删除)',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_ai_kb_name`(`kb_name` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI知识库' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of ai_kb
-- ----------------------------
INSERT INTO `ai_kb` VALUES ('2116899184253333506', '个人知识库', NULL, 'bge-m3', 500, 50, 1, 1, 0, 'admin4', '2026-11-01 22:24:30', 'admin4', '2026-11-01 22:24:30');
INSERT INTO `ai_kb` VALUES ('2116899211285622786', '公司知识库', NULL, 'bge-m3', 500, 50, 1, 1, 0, 'admin4', '2026-11-01 22:24:37', 'admin4', '2026-11-01 22:24:37');

-- ----------------------------
-- Table structure for ai_kb_collaborator
-- ----------------------------
DROP TABLE IF EXISTS `ai_kb_collaborator`;
CREATE TABLE `ai_kb_collaborator`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键（雪花）',
  `kb_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '知识库id（ai_kb.id）',
  `username` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '协作者登录名',
  `permission` tinyint(1) NOT NULL DEFAULT 2 COMMENT '协作权限（1=可编辑，2=只读）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建者（知识库属主）',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_kb_collab`(`kb_id` ASC, `username` ASC) USING BTREE,
  INDEX `idx_kb_collab_user`(`username` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI知识库协作成员' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of ai_kb_collaborator
-- ----------------------------

-- ----------------------------
-- Table structure for ai_kb_snapshot
-- ----------------------------
DROP TABLE IF EXISTS `ai_kb_snapshot`;
CREATE TABLE `ai_kb_snapshot`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键（雪花）',
  `kb_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '所属知识库id（ai_kb.id）',
  `snapshot_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '快照名称',
  `config_json` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '知识库配置快照(JSON)：名称/描述/向量模型/分块参数/状态/可见性',
  `doc_json` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '文档清单快照(JSON数组)：fileId/fileName/fileType/md5，不复制文件本体',
  `doc_count` int NULL DEFAULT 0 COMMENT '快照时文档数量',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_ai_kbsnap_kb`(`kb_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI知识库快照（配置+文档清单，回滚走重新解析）' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of ai_kb_snapshot
-- ----------------------------

-- ----------------------------
-- Table structure for ai_message
-- ----------------------------
DROP TABLE IF EXISTS `ai_message`;
CREATE TABLE `ai_message`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `session_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '所属会话id',
  `role` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '角色(user用户/assistant助手)',
  `content` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '消息内容（Markdown）',
  `refs` json NULL COMMENT '引用列表（命中的文档名/分块摘要/分块id）',
  `feedback` int NULL DEFAULT 0 COMMENT '用户反馈：0无/1赞/-1踩',
  `input_tokens` int NULL DEFAULT NULL COMMENT '本轮输入token数（Ollama prompt_eval_count）',
  `output_tokens` int NULL DEFAULT NULL COMMENT '本轮输出token数（Ollama eval_count）',
  `first_token_ms` int NULL DEFAULT NULL COMMENT '首token延迟（毫秒，用户消息落库后开始计时）',
  `total_ms` int NULL DEFAULT NULL COMMENT '整轮流式总耗时（毫秒）',
  `model_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '实际使用的对话模型标识',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_ai_msg_session`(`session_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI问答消息' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of ai_message
-- ----------------------------

-- ----------------------------
-- Table structure for ai_prompt_template
-- ----------------------------
DROP TABLE IF EXISTS `ai_prompt_template`;
CREATE TABLE `ai_prompt_template`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键（雪花）',
  `template_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '模板名称',
  `template_desc` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '用途说明',
  `prompt_content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '角色设定文本（覆盖系统提示词首段；RAG 引用规则由后端拼接不可覆盖）',
  `is_default` tinyint(1) NULL DEFAULT 0 COMMENT '是否默认(1是0否；全局最多一条，助手未选模板时使用)',
  `status` int NULL DEFAULT 1 COMMENT '状态(1启用0停用)',
  `del_flag` int NULL DEFAULT 0 COMMENT '删除标志(0正常1删除)',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_ai_prompt_name`(`template_name` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI提示词模板（助手角色设定）' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of ai_prompt_template
-- ----------------------------
INSERT INTO `ai_prompt_template` VALUES ('2116899300000000001', '通用助手', '默认角色：萱晨管理系统智能助手', '你是萱晨管理系统的智能助手，用简体中文回答，回答使用 Markdown 格式。', 1, 1, 0, 'admin4', '2026-11-21 07:00:00', 'admin4', '2026-11-21 07:00:00');
INSERT INTO `ai_prompt_template` VALUES ('2116899300000000002', '简洁速答', '直击要点，适合快速查询', '你是萱晨管理系统的智能助手。请直接给出结论，避免铺垫，用简体中文分点作答，回答使用 Markdown 格式；无依据的内容不要编造。', 0, 1, 0, 'admin4', '2026-11-21 07:00:00', 'admin4', '2026-11-21 07:00:00');
INSERT INTO `ai_prompt_template` VALUES ('2116899300000000003', '严谨审计', '逐条对照资料，适合制度/流程核对', '你是萱晨管理系统的制度审计助手。请逐条对照提供的资料作答，结论必须能对应到具体引用编号，措辞严谨；资料未覆盖的部分明确说明「现有资料无法确认」，不要推测。回答使用简体中文与 Markdown 格式。', 0, 1, 0, 'admin4', '2026-11-21 07:00:00', 'admin4', '2026-11-21 07:00:00');

-- ----------------------------
-- Table structure for ai_quota
-- ----------------------------
DROP TABLE IF EXISTS `ai_quota`;
CREATE TABLE `ai_quota`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `username` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '用户',
  `quota_date` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '配额日期（yyyy-MM-dd）',
  `used_count` int NULL DEFAULT 0 COMMENT '当日已用对话次数',
  `limit_count` int NULL DEFAULT 0 COMMENT '当日上限（冗余存储）',
  `rule_scope` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '额度来源维度：USER/ROLE/DEPT/GLOBAL/ADMIN/YML',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_ai_quota_user_date`(`username` ASC, `quota_date` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI配额（按用户按日计数）' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of ai_quota
-- ----------------------------

-- ----------------------------
-- Table structure for ai_quota_rule
-- ----------------------------
DROP TABLE IF EXISTS `ai_quota_rule`;
CREATE TABLE `ai_quota_rule`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `scope_type` int NOT NULL COMMENT '维度：1=用户 2=角色 3=部门 99=全局',
  `scope_value` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '对象：username/role_code/dept_code，全局固定GLOBAL',
  `daily_limit` int NULL DEFAULT 0 COMMENT '每日上限，0=不限量',
  `priority` int NULL DEFAULT 0 COMMENT '排序（仅展示，命中取最严格与此无关）',
  `status` tinyint(1) NULL DEFAULT 1 COMMENT '状态（1启用，0停用）',
  `remark` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_ai_quota_rule_scope`(`scope_type` ASC, `scope_value` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI差异化配额规则' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of ai_quota_rule
-- ----------------------------
INSERT INTO `ai_quota_rule` VALUES ('2026112201000000001', 99, 'GLOBAL', 0, 0, 1, '全局默认上限（0=不限量；改此行即改全员默认）', 'admin', '2026-11-22 03:30:00', 'admin', '2026-11-22 03:30:00');
INSERT INTO `ai_quota_rule` VALUES ('2026112201000000002', 1, 'admin', 0, 0, 1, '管理员默认豁免（用户维度；0=不限量；代码层 admin 亦无条件豁免）', 'admin', '2026-11-22 03:30:00', 'admin', '2026-11-22 03:30:00');

-- ----------------------------
-- Table structure for ai_session
-- ----------------------------
DROP TABLE IF EXISTS `ai_session`;
CREATE TABLE `ai_session`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `user_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '所属用户（关联 sys_user_account.user_name）',
  `title` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '会话标题（默认取首条提问截断）',
  `kb_ids` json NULL COMMENT '会话绑定的知识库id列表',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_ai_session_user`(`user_name` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI问答会话' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of ai_session
-- ----------------------------

-- ----------------------------
-- Table structure for ai_web_search_audit
-- ----------------------------
DROP TABLE IF EXISTS `log_ai_web_search`;
CREATE TABLE `log_ai_web_search`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键（雪花ID）',
  `username` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '操作人',
  `session_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '会话id',
  `question` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '用户原始问题（截断500字）',
  `search_query` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'Query改写后的检索词（截断500字）',
  `trace_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '与app.log对齐的traceId',
  `client_ip` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '客户端IP',
  `cache_hit` tinyint(1) NULL DEFAULT 0 COMMENT '是否命中内存缓存（命中时未真正访问上游引擎）',
  `success` tinyint(1) NULL DEFAULT 0 COMMENT '本次联网是否拿到结果',
  `result_count` int NULL DEFAULT 0 COMMENT '联网返回的引用条数（裁剪前）',
  `engine_count` int NULL DEFAULT 0 COMMENT '参与的引擎尝试次数',
  `fail_count` int NULL DEFAULT 0 COMMENT '失败的引擎次数',
  `total_ms` int NULL DEFAULT 0 COMMENT '整次检索耗时（毫秒）',
  `error_msg` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '汇总错误信息（截断500字）',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_ai_web_search_user_time`(`username` ASC, `create_time` ASC) USING BTREE,
  INDEX `idx_ai_web_search_time`(`create_time` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI联网搜索审计（主表，一次联网检索一行）' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of log_ai_web_search
-- ----------------------------

-- ----------------------------
-- Table structure for log_ai_web_search_attempt
-- ----------------------------
DROP TABLE IF EXISTS `log_ai_web_search_attempt`;
CREATE TABLE `log_ai_web_search_attempt`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键（雪花ID）',
  `log_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '关联主表id',
  `engine` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '引擎标识（cache命中为-）',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '状态：success/empty/fail/cooldown_skip/cache',
  `http_status` int NULL DEFAULT NULL COMMENT 'HTTP状态码（缓存/熔断跳过为null）',
  `result_count` int NULL DEFAULT 0 COMMENT '该引擎返回条数',
  `cost_ms` int NULL DEFAULT 0 COMMENT '该引擎耗时（毫秒）',
  `error_msg` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '错误信息（截断500字）',
  `top_urls` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '脱敏后的Top URL列表（JSON数组字符串）',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_ai_web_search_attempt_log`(`log_id` ASC) USING BTREE,
  INDEX `idx_ai_web_search_attempt_engine`(`engine` ASC, `create_time` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI联网搜索审计明细（每个被引擎尝试一行）' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of log_ai_web_search_attempt
-- ----------------------------

-- ----------------------------
-- Table structure for api_collect
-- ----------------------------
DROP TABLE IF EXISTS `api_collect`;
CREATE TABLE `api_collect`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '雪花ID',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '任务名称',
  `api_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '来源接口编码（source_type=api 时须已发布；industrial 时为统计标识标签）',
  `source_type` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'api' COMMENT '采集来源类型（api=接口链路，industrial=工业直采）',
  `protocol_config` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '工业协议配置 JSON（industrial 时必填：protocol/endpoint/unitId|rack|slot 等）',
  `cron` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '采集周期 cron（Spring 6 位格式）',
  `enabled` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否启用（0停用，1启用）',
  `cursor_field` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '增量游标字段（来源接口按该字段递增取数）',
  `cursor_param` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '游标入参名（空=同 cursor_field）',
  `cursor_value` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '游标当前值（成功后按结果最大值推进）',
  `retry_max` int NULL DEFAULT 3 COMMENT '连续失败重试次数（超过后回到正常 cron 节奏）',
  `retry_backoff` int NULL DEFAULT 60 COMMENT '重试退避基数（秒，指数递增，上限1小时）',
  `ttl_days` int NULL DEFAULT 0 COMMENT '采集数据保留天数（0=永久，仅清理 api_data）',
  `last_run_time` datetime NULL DEFAULT NULL COMMENT '上次执行时间',
  `next_run_time` datetime NULL DEFAULT NULL COMMENT '下次执行时间（到点即被调度器扫描执行）',
  `fail_count` int NULL DEFAULT 0 COMMENT '连续失败次数',
  `last_error` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '最近失败原因',
  `ingest_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '边缘上报密钥（X-Ingest-Key，空=未启用，重置时明文返回一次）',
  `dead_flag` tinyint(1) NULL DEFAULT 0 COMMENT '死信状态（0正常，1死信：连续失败超过重试上限，调度跳过）',
  `dead_time` datetime NULL DEFAULT NULL COMMENT '进入死信时间',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_api_collect_next`(`enabled` ASC, `next_run_time` ASC) USING BTREE,
  INDEX `idx_api_collect_code`(`api_code` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '接口 采集任务' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of api_collect
-- ----------------------------

-- ----------------------------
-- Table structure for api_consumer
-- ----------------------------
DROP TABLE IF EXISTS `api_consumer`;
CREATE TABLE `api_consumer`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '雪花ID',
  `app_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '应用Key（公开标识）',
  `app_secret` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '应用密钥（用于 HMAC 签名，仅创建/重置时返回一次）',
  `app_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '应用名称',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态（0停用，1启用）',
  `rate_limit` int NULL DEFAULT 60 COMMENT '每分钟最大调用次数（0=不限）',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_consumer_app_key`(`app_key` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '接口 开放接入方' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of api_consumer
-- ----------------------------

-- ----------------------------
-- Table structure for api_data
-- ----------------------------
DROP TABLE IF EXISTS `api_data`;
CREATE TABLE `api_data`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '雪花ID',
  `api_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '来源接口编码',
  `data` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '采集数据JSON',
  `create_time` datetime NULL DEFAULT NULL COMMENT '采集时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_open_data_code_time`(`api_code` ASC, `create_time` DESC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '接口 采集数据' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of api_data
-- ----------------------------

-- ----------------------------
-- Table structure for api_grant
-- ----------------------------
DROP TABLE IF EXISTS `api_grant`;
CREATE TABLE `api_grant`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '雪花ID',
  `app_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '应用Key',
  `api_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '接口编码',
  `expire_time` datetime NULL DEFAULT NULL COMMENT '过期时间（空=永久）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_grant_key_code`(`app_key` ASC, `api_code` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '接口 接入方授权' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of api_grant
-- ----------------------------

-- ----------------------------
-- Table structure for api_info
-- ----------------------------
DROP TABLE IF EXISTS `api_info`;
CREATE TABLE `api_info`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '雪花ID',
  `api_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '接口编码（访问路径 /open/api/{api_code}）',
  `api_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '接口名称',
  `api_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '访问密钥（空=免鉴权，非空则请求须带 X-Api-Key 头或 apiKey 参数）',
  `status` tinyint(1) NOT NULL DEFAULT 0 COMMENT '状态（0草稿，1已发布，2已停用）',
  `steps` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '步骤链配置JSON（数组：sql/http/map/save 四类步骤）',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `cache_ttl` int NULL DEFAULT 0 COMMENT '结果缓存秒数（0=不缓存，仅对外分发路径生效）',
  `alert_users` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '失败告警用户（登录名，逗号分隔，空=不推送）',
  `response_schema` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '响应契约（JSON Schema 子集，非空则调用返回硬校验）',
  `mask_fields` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '敏感字段脱敏路径（逗号分隔，支持点路径与数组穿透）',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_api_code`(`api_code` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '接口 接口定义' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of api_info
-- ----------------------------
INSERT INTO `api_info` VALUES ('2116897640980148225', 'test', '测试', NULL, 0, '[{\"type\":\"save\",\"name\":\"archive\",\"config\":{\"source\":\"params\"}}]', '', 0, 'admin4', '2026-11-01 22:18:22', 'admin4', '2026-11-01 22:18:22', 0, NULL, NULL, NULL);

-- ----------------------------
-- Table structure for api_point
-- ----------------------------
DROP TABLE IF EXISTS `api_point`;
CREATE TABLE `api_point`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '雪花ID',
  `task_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '所属采集任务（api_collect.id）',
  `point_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '位号编码（任务内唯一）',
  `point_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '位号名称',
  `address` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '协议地址（OPC UA NodeId / Modbus 寄存器 / S7 DB 地址）',
  `field_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '映射到采集行 JSON 的字段名',
  `data_type` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'float' COMMENT '数据类型（bool/int/float/string）',
  `scale` decimal(10, 4) NULL DEFAULT 1.0000 COMMENT '线性缩放系数（原始值×scale）',
  `offset` decimal(10, 4) NULL DEFAULT 0.0000 COMMENT '线性偏移（结果+offset）',
  `dead_zone` decimal(10, 4) NULL DEFAULT NULL COMMENT '死区（与上次值偏差≤dead_zone 跳过上报）',
  `unit` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '工程单位',
  `enabled` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否启用',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `create_time` datetime NULL DEFAULT NULL,
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `update_time` datetime NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_point_task_code`(`task_id` ASC, `point_code` ASC) USING BTREE,
  UNIQUE INDEX `uk_point_task_field`(`task_id` ASC, `field_key` ASC) USING BTREE,
  INDEX `idx_point_task`(`task_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '接口 工业采集位号' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of api_point
-- ----------------------------

-- ----------------------------
-- Table structure for api_schedule
-- ----------------------------
DROP TABLE IF EXISTS `api_schedule`;
CREATE TABLE `api_schedule`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '雪花ID',
  `api_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '接口编码',
  `cron` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT 'cron 表达式（Spring 6 位格式）',
  `enabled` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否启用（0停用，1启用）',
  `last_run_time` datetime NULL DEFAULT NULL COMMENT '上次执行时间',
  `next_run_time` datetime NULL DEFAULT NULL COMMENT '下次执行时间（到点即被调度器扫描执行）',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_open_sched_next`(`enabled` ASC, `next_run_time` ASC) USING BTREE,
  INDEX `idx_open_sched_code`(`api_code` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '接口 定时采集配置' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of api_schedule
-- ----------------------------

-- ----------------------------
-- Table structure for api_version
-- ----------------------------
DROP TABLE IF EXISTS `api_version`;
CREATE TABLE `api_version`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '雪花ID',
  `api_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '接口ID（api_info.id）',
  `api_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '接口编码',
  `version_no` int NOT NULL COMMENT '版本号（接口内递增）',
  `api_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '快照：访问密钥',
  `steps` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '快照：步骤链配置',
  `response_schema` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '快照：响应契约',
  `mask_fields` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '快照：脱敏字段',
  `change_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '操作人',
  `change_time` datetime NULL DEFAULT NULL COMMENT '操作时间',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '变更说明（保存前自动快照/回滚前自动快照）',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_api_version`(`api_id` ASC, `version_no` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '接口 配置版本快照' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of api_version
-- ----------------------------

-- ----------------------------
-- Table structure for bpm_definition
-- ----------------------------
DROP TABLE IF EXISTS `bpm_definition`;
CREATE TABLE `bpm_definition`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '流程名称',
  `code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '流程编码（唯一）',
  `business_type` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '业务类型（业务模块接入标识）',
  `version` int NOT NULL DEFAULT 1 COMMENT '当前版本号',
  `status` tinyint(1) NOT NULL DEFAULT 0 COMMENT '状态（0草稿 1启用 2停用）',
  `bpmn_xml` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT 'BPMN 2.0 XML（设计器回显/渲染高亮）',
  `online_form_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '绑定的在线表单ID（可空=不使用在线表单）',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_bpm_def_code`(`code` ASC) USING BTREE,
  INDEX `idx_bpm_def_business`(`business_type` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '审批流程定义' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of bpm_definition
-- ----------------------------
INSERT INTO `bpm_definition` VALUES ('2116894356189999106', '流程审批-测试001', 'LCSP_TEST001', 'common', 1, 1, '<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<bpmn:definitions xmlns:bpmn=\"http://www.omg.org/spec/BPMN/20100524/MODEL\" xmlns:bpmndi=\"http://www.omg.org/spec/BPMN/20100524/DI\" xmlns:dc=\"http://www.omg.org/spec/DD/20100524/DC\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns:xc=\"http://xuanchen-monolithic.cn/schema/bpmn/xc\" xmlns:di=\"http://www.omg.org/spec/DD/20100524/DI\" id=\"xc-definitions\" targetNamespace=\"http://bpmn.io/schema/bpmn\">\n  <bpmn:process id=\"xc-process\" isExecutable=\"false\">\n    <bpmn:startEvent id=\"StartEvent_1\" name=\"开始\">\n      <bpmn:outgoing>Flow_1nyf6hn</bpmn:outgoing>\n    </bpmn:startEvent>\n    <bpmn:userTask id=\"Activity_1ltn8xy\" xc:rules=\"[{&#34;ruleType&#34;:1,&#34;ruleValue&#34;:&#34;admin4&#34;}]\">\n      <bpmn:incoming>Flow_1nyf6hn</bpmn:incoming>\n      <bpmn:outgoing>Flow_00cs2gv</bpmn:outgoing>\n    </bpmn:userTask>\n    <bpmn:endEvent id=\"Event_1xv0kf8\">\n      <bpmn:incoming>Flow_00cs2gv</bpmn:incoming>\n    </bpmn:endEvent>\n    <bpmn:sequenceFlow id=\"Flow_1nyf6hn\" sourceRef=\"StartEvent_1\" targetRef=\"Activity_1ltn8xy\" />\n    <bpmn:sequenceFlow id=\"Flow_00cs2gv\" sourceRef=\"Activity_1ltn8xy\" targetRef=\"Event_1xv0kf8\" />\n  </bpmn:process>\n  <bpmndi:BPMNDiagram id=\"xc-diagram\">\n    <bpmndi:BPMNPlane id=\"xc-plane\" bpmnElement=\"xc-process\">\n      <bpmndi:BPMNShape id=\"StartEvent_1_di\" bpmnElement=\"StartEvent_1\">\n        <dc:Bounds x=\"-188\" y=\"142\" width=\"36\" height=\"36\" />\n        <bpmndi:BPMNLabel>\n          <dc:Bounds x=\"-181\" y=\"178\" width=\"22\" height=\"14\" />\n        </bpmndi:BPMNLabel>\n      </bpmndi:BPMNShape>\n      <bpmndi:BPMNShape id=\"Activity_1ltn8xy_di\" bpmnElement=\"Activity_1ltn8xy\">\n        <dc:Bounds x=\"-50\" y=\"120\" width=\"100\" height=\"80\" />\n      </bpmndi:BPMNShape>\n      <bpmndi:BPMNShape id=\"Event_1xv0kf8_di\" bpmnElement=\"Event_1xv0kf8\">\n        <dc:Bounds x=\"142\" y=\"142\" width=\"36\" height=\"36\" />\n      </bpmndi:BPMNShape>\n      <bpmndi:BPMNEdge id=\"Flow_1nyf6hn_di\" bpmnElement=\"Flow_1nyf6hn\">\n        <di:waypoint x=\"-152\" y=\"160\" />\n        <di:waypoint x=\"-50\" y=\"160\" />\n      </bpmndi:BPMNEdge>\n      <bpmndi:BPMNEdge id=\"Flow_00cs2gv_di\" bpmnElement=\"Flow_00cs2gv\">\n        <di:waypoint x=\"50\" y=\"160\" />\n        <di:waypoint x=\"142\" y=\"160\" />\n      </bpmndi:BPMNEdge>\n    </bpmndi:BPMNPlane>\n  </bpmndi:BPMNDiagram>\n</bpmn:definitions>\n', '2116893774049964034', '', 0, 'admin4', '2026-11-01 22:05:19', 'admin4', '2026-11-01 22:07:53');
INSERT INTO `bpm_definition` VALUES ('demo-editor-bpmn-001', '采购合同用印审批流程（演示）', 'DEMO_PURCHASE_FLOW', 'common', 1, 0, '<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<bpmn:definitions xmlns:bpmn=\"http://www.omg.org/spec/BPMN/20100524/MODEL\" xmlns:bpmndi=\"http://www.omg.org/spec/BPMN/20100524/DI\" xmlns:dc=\"http://www.omg.org/spec/DD/20100524/DC\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns:xc=\"http://xuanchen-monolithic.cn/schema/bpmn/xc\" xmlns:di=\"http://www.omg.org/spec/DD/20100524/DI\" id=\"xc-definitions\" targetNamespace=\"http://bpmn.io/schema/bpmn\">\n  <bpmn:process id=\"xc-process\" isExecutable=\"false\">\n    <bpmn:startEvent id=\"StartEvent_1\" name=\"开始\">\n      <bpmn:outgoing>Flow_start_dept</bpmn:outgoing>\n    </bpmn:startEvent>\n    <bpmn:userTask id=\"Activity_dept\" name=\"部门经理审批\" xc:approvalMode=\"1\" xc:rules=\"[{&#34;ruleType&#34;:4,&#34;ruleValue&#34;:&#34;&#34;}]\">\n      <bpmn:incoming>Flow_start_dept</bpmn:incoming>\n      <bpmn:outgoing>Flow_dept_gw</bpmn:outgoing>\n    </bpmn:userTask>\n    <bpmn:exclusiveGateway id=\"Gateway_amount\" name=\"金额 ≥ 1万？\" default=\"Flow_gw_finance\">\n      <bpmn:incoming>Flow_dept_gw</bpmn:incoming>\n      <bpmn:outgoing>Flow_gw_legal</bpmn:outgoing>\n      <bpmn:outgoing>Flow_gw_finance</bpmn:outgoing>\n    </bpmn:exclusiveGateway>\n    <bpmn:userTask id=\"Activity_legal\" name=\"法务合规审核\" xc:approvalMode=\"1\" xc:rules=\"[{&#34;ruleType&#34;:2,&#34;ruleValue&#34;:&#34;admin&#34;}]\">\n      <bpmn:incoming>Flow_gw_legal</bpmn:incoming>\n      <bpmn:outgoing>Flow_legal_leader</bpmn:outgoing>\n    </bpmn:userTask>\n    <bpmn:userTask id=\"Activity_leader\" name=\"分管领导审批\" xc:approvalMode=\"2\" xc:rules=\"[{&#34;ruleType&#34;:1,&#34;ruleValue&#34;:&#34;admin4,admin&#34;}]\">\n      <bpmn:incoming>Flow_legal_leader</bpmn:incoming>\n      <bpmn:outgoing>Flow_leader_finance</bpmn:outgoing>\n    </bpmn:userTask>\n    <bpmn:userTask id=\"Activity_finance\" name=\"财务复核\" xc:approvalMode=\"1\" xc:rules=\"[{&#34;ruleType&#34;:5,&#34;ruleValue&#34;:&#34;2&#34;}]\">\n      <bpmn:incoming>Flow_leader_finance</bpmn:incoming>\n      <bpmn:incoming>Flow_gw_finance</bpmn:incoming>\n      <bpmn:outgoing>Flow_finance_cc</bpmn:outgoing>\n    </bpmn:userTask>\n    <bpmn:sendTask id=\"Activity_cc\" name=\"抄送归档\" xc:rules=\"[{&#34;ruleType&#34;:1,&#34;ruleValue&#34;:&#34;admin&#34;}]\">\n      <bpmn:incoming>Flow_finance_cc</bpmn:incoming>\n      <bpmn:outgoing>Flow_cc_end</bpmn:outgoing>\n    </bpmn:sendTask>\n    <bpmn:endEvent id=\"Event_end\" name=\"结束\">\n      <bpmn:incoming>Flow_cc_end</bpmn:incoming>\n    </bpmn:endEvent>\n    <bpmn:textAnnotation id=\"Annotation_1\">\n      <bpmn:text>金额 ≥ 1 万元：\n先法务合规审查 → 分管领导审批\n金额 &lt; 1 万元：直接财务复核</bpmn:text>\n    </bpmn:textAnnotation>\n    <bpmn:association id=\"Association_1\" sourceRef=\"Gateway_amount\" targetRef=\"Annotation_1\" />\n    <bpmn:sequenceFlow id=\"Flow_start_dept\" sourceRef=\"StartEvent_1\" targetRef=\"Activity_dept\" />\n    <bpmn:sequenceFlow id=\"Flow_dept_gw\" sourceRef=\"Activity_dept\" targetRef=\"Gateway_amount\" />\n    <bpmn:sequenceFlow id=\"Flow_gw_legal\" name=\"≥ 1万\" sourceRef=\"Gateway_amount\" targetRef=\"Activity_legal\" xc:condition=\"amount &gt;= 10000\" />\n    <bpmn:sequenceFlow id=\"Flow_legal_leader\" sourceRef=\"Activity_legal\" targetRef=\"Activity_leader\" />\n    <bpmn:sequenceFlow id=\"Flow_leader_finance\" sourceRef=\"Activity_leader\" targetRef=\"Activity_finance\" />\n    <bpmn:sequenceFlow id=\"Flow_gw_finance\" name=\"&lt; 1万\" sourceRef=\"Gateway_amount\" targetRef=\"Activity_finance\" />\n    <bpmn:sequenceFlow id=\"Flow_finance_cc\" sourceRef=\"Activity_finance\" targetRef=\"Activity_cc\" />\n    <bpmn:sequenceFlow id=\"Flow_cc_end\" sourceRef=\"Activity_cc\" targetRef=\"Event_end\" />\n  </bpmn:process>\n  <bpmndi:BPMNDiagram id=\"xc-diagram\">\n    <bpmndi:BPMNPlane id=\"xc-plane\" bpmnElement=\"xc-process\">\n      <bpmndi:BPMNShape id=\"StartEvent_1_di\" bpmnElement=\"StartEvent_1\">\n        <dc:Bounds x=\"160\" y=\"202\" width=\"36\" height=\"36\" />\n        <bpmndi:BPMNLabel>\n          <dc:Bounds x=\"167\" y=\"245\" width=\"22\" height=\"14\" />\n        </bpmndi:BPMNLabel>\n      </bpmndi:BPMNShape>\n      <bpmndi:BPMNShape id=\"Activity_dept_di\" bpmnElement=\"Activity_dept\">\n        <dc:Bounds x=\"240\" y=\"180\" width=\"100\" height=\"80\" />\n      </bpmndi:BPMNShape>\n      <bpmndi:BPMNShape id=\"Gateway_amount_di\" bpmnElement=\"Gateway_amount\" isMarkerVisible=\"true\">\n        <dc:Bounds x=\"390\" y=\"195\" width=\"50\" height=\"50\" />\n        <bpmndi:BPMNLabel>\n          <dc:Bounds x=\"352\" y=\"172\" width=\"126\" height=\"14\" />\n        </bpmndi:BPMNLabel>\n      </bpmndi:BPMNShape>\n      <bpmndi:BPMNShape id=\"Activity_legal_di\" bpmnElement=\"Activity_legal\">\n        <dc:Bounds x=\"500\" y=\"60\" width=\"100\" height=\"80\" />\n      </bpmndi:BPMNShape>\n      <bpmndi:BPMNShape id=\"Activity_leader_di\" bpmnElement=\"Activity_leader\">\n        <dc:Bounds x=\"650\" y=\"60\" width=\"100\" height=\"80\" />\n      </bpmndi:BPMNShape>\n      <bpmndi:BPMNShape id=\"Activity_finance_di\" bpmnElement=\"Activity_finance\">\n        <dc:Bounds x=\"800\" y=\"180\" width=\"100\" height=\"80\" />\n      </bpmndi:BPMNShape>\n      <bpmndi:BPMNShape id=\"Activity_cc_di\" bpmnElement=\"Activity_cc\">\n        <dc:Bounds x=\"960\" y=\"180\" width=\"100\" height=\"80\" />\n      </bpmndi:BPMNShape>\n      <bpmndi:BPMNShape id=\"Event_end_di\" bpmnElement=\"Event_end\">\n        <dc:Bounds x=\"1120\" y=\"202\" width=\"36\" height=\"36\" />\n        <bpmndi:BPMNLabel>\n          <dc:Bounds x=\"1127\" y=\"245\" width=\"22\" height=\"14\" />\n        </bpmndi:BPMNLabel>\n      </bpmndi:BPMNShape>\n      <bpmndi:BPMNShape id=\"Annotation_1_di\" bpmnElement=\"Annotation_1\">\n        <dc:Bounds x=\"300\" y=\"330\" width=\"300\" height=\"64\" />\n      </bpmndi:BPMNShape>\n      <bpmndi:BPMNEdge id=\"Flow_start_dept_di\" bpmnElement=\"Flow_start_dept\">\n        <di:waypoint x=\"196\" y=\"220\" />\n        <di:waypoint x=\"240\" y=\"220\" />\n      </bpmndi:BPMNEdge>\n      <bpmndi:BPMNEdge id=\"Flow_dept_gw_di\" bpmnElement=\"Flow_dept_gw\">\n        <di:waypoint x=\"340\" y=\"220\" />\n        <di:waypoint x=\"390\" y=\"220\" />\n      </bpmndi:BPMNEdge>\n      <bpmndi:BPMNEdge id=\"Flow_gw_legal_di\" bpmnElement=\"Flow_gw_legal\">\n        <di:waypoint x=\"415\" y=\"195\" />\n        <di:waypoint x=\"415\" y=\"30\" />\n        <di:waypoint x=\"550\" y=\"30\" />\n        <di:waypoint x=\"550\" y=\"60\" />\n        <bpmndi:BPMNLabel>\n          <dc:Bounds x=\"447\" y=\"86\" width=\"46\" height=\"14\" />\n        </bpmndi:BPMNLabel>\n      </bpmndi:BPMNEdge>\n      <bpmndi:BPMNEdge id=\"Flow_legal_leader_di\" bpmnElement=\"Flow_legal_leader\">\n        <di:waypoint x=\"600\" y=\"100\" />\n        <di:waypoint x=\"650\" y=\"100\" />\n      </bpmndi:BPMNEdge>\n      <bpmndi:BPMNEdge id=\"Flow_leader_finance_di\" bpmnElement=\"Flow_leader_finance\">\n        <di:waypoint x=\"750\" y=\"100\" />\n        <di:waypoint x=\"775\" y=\"100\" />\n        <di:waypoint x=\"775\" y=\"220\" />\n        <di:waypoint x=\"800\" y=\"220\" />\n      </bpmndi:BPMNEdge>\n      <bpmndi:BPMNEdge id=\"Flow_gw_finance_di\" bpmnElement=\"Flow_gw_finance\">\n        <di:waypoint x=\"440\" y=\"220\" />\n        <di:waypoint x=\"800\" y=\"220\" />\n        <bpmndi:BPMNLabel>\n          <dc:Bounds x=\"592\" y=\"202\" width=\"46\" height=\"14\" />\n        </bpmndi:BPMNLabel>\n      </bpmndi:BPMNEdge>\n      <bpmndi:BPMNEdge id=\"Flow_finance_cc_di\" bpmnElement=\"Flow_finance_cc\">\n        <di:waypoint x=\"900\" y=\"220\" />\n        <di:waypoint x=\"960\" y=\"220\" />\n      </bpmndi:BPMNEdge>\n      <bpmndi:BPMNEdge id=\"Flow_cc_end_di\" bpmnElement=\"Flow_cc_end\">\n        <di:waypoint x=\"1060\" y=\"220\" />\n        <di:waypoint x=\"1120\" y=\"220\" />\n      </bpmndi:BPMNEdge>\n      <bpmndi:BPMNEdge id=\"Association_1_di\" bpmnElement=\"Association_1\">\n        <di:waypoint x=\"415\" y=\"245\" />\n        <di:waypoint x=\"415\" y=\"330\" />\n      </bpmndi:BPMNEdge>\n    </bpmndi:BPMNPlane>\n  </bpmndi:BPMNDiagram>\n</bpmn:definitions>', '2116893774049964034', '流程设计器截图演示数据', 0, 'admin4', '2026-11-13 15:55:00', NULL, NULL);

-- ----------------------------
-- Table structure for bpm_delegate
-- ----------------------------
DROP TABLE IF EXISTS `bpm_delegate`;
CREATE TABLE `bpm_delegate`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `user_name` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '委托人（登录名）',
  `delegate_user_name` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '被委托人（登录名）',
  `start_time` datetime NULL DEFAULT NULL COMMENT '生效开始时间（空=立即）',
  `end_time` datetime NULL DEFAULT NULL COMMENT '生效结束时间（空=长期）',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态（1启用 0停用）',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注（如请假事由）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_bpm_delegate_user`(`user_name` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '审批委托/代理' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of bpm_delegate
-- ----------------------------

-- ----------------------------
-- Table structure for bpm_flow
-- ----------------------------
DROP TABLE IF EXISTS `bpm_flow`;
CREATE TABLE `bpm_flow`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `definition_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '流程定义ID',
  `flow_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '连线标识（BPMN id）',
  `from_node_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '源节点标识',
  `to_node_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '目标节点标识',
  `flow_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '连线名称',
  `condition_expr` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '条件表达式（如 amount > 5000）',
  `is_default` tinyint(1) NULL DEFAULT 0 COMMENT '是否默认流（网关兜底，1是 0否）',
  `sort_no` int NULL DEFAULT NULL COMMENT '排序码',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_bpm_flow_def`(`definition_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '审批流程连线' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of bpm_flow
-- ----------------------------
INSERT INTO `bpm_flow` VALUES ('2116895000338624514', '2116894356189999106', 'Flow_1nyf6hn', 'StartEvent_1', 'Activity_1ltn8xy', '', NULL, 0, 0);
INSERT INTO `bpm_flow` VALUES ('2116895000338624515', '2116894356189999106', 'Flow_00cs2gv', 'Activity_1ltn8xy', 'Event_1xv0kf8', '', NULL, 0, 1);

-- ----------------------------
-- Table structure for bpm_instance
-- ----------------------------
DROP TABLE IF EXISTS `bpm_instance`;
CREATE TABLE `bpm_instance`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `definition_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '流程定义ID',
  `definition_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '流程编码',
  `definition_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '流程名称',
  `version` int NOT NULL DEFAULT 1 COMMENT '发起时的定义版本（展示用）',
  `business_type` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '业务类型',
  `business_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '业务单据ID',
  `business_summary` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '业务摘要（列表展示/待办标题）',
  `apply_user` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '发起人（sys_account.user_name）',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态（1审批中 2通过 3驳回 4撤回）',
  `current_node_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '当前节点标识（多个待处理时为最近推进节点）',
  `form_data` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '业务表单快照 JSON（条件表达式上下文）',
  `graph_snapshot` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '图模型快照 JSON（nodes/flows/rules，发起时冻结，在途实例不受定义修改影响）',
  `token_state` varchar(2000) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '并行网关token状态JSON（active存活数+arrivals汇聚计数，办结后清空）',
  `finish_time` datetime NULL DEFAULT NULL COMMENT '办结时间',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间（=发起时间）',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_bpm_inst_business`(`business_type` ASC, `business_id` ASC) USING BTREE,
  INDEX `idx_bpm_inst_apply`(`apply_user` ASC) USING BTREE,
  INDEX `idx_bpm_inst_status`(`status` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '审批流程实例' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of bpm_instance
-- ----------------------------
INSERT INTO `bpm_instance` VALUES ('2116895220539584513', '2116894356189999106', 'LCSP_TEST001', '流程审批-测试001', 1, 'common', 'apply_1793542125178', '流程审批-测试001-申请摘要', 'admin4', 2, 'Activity_1ltn8xy', '{\"input1\":\"AA\",\"input2\":\"BB\",\"input3\":\"CC\",\"input4\":\"DD\",\"textarea5\":\"EE\",\"number6\":66.66,\"date7\":\"2026-11-11\",\"select8\":\"选项1\",\"radio9\":\"选项2\",\"checkbox10\":[\"选项1\",\"选项2\",\"选项3\"],\"switch11\":true}', '{\"flows\":[{\"condition\":null,\"defaultFlow\":false,\"from\":\"StartEvent_1\",\"key\":\"Flow_1nyf6hn\",\"name\":\"\",\"to\":\"Activity_1ltn8xy\"},{\"condition\":null,\"defaultFlow\":false,\"from\":\"Activity_1ltn8xy\",\"key\":\"Flow_00cs2gv\",\"name\":\"\",\"to\":\"Event_1xv0kf8\"}],\"nodes\":[{\"approvalMode\":null,\"key\":\"StartEvent_1\",\"name\":\"开始\",\"type\":2},{\"approvalMode\":1,\"key\":\"Activity_1ltn8xy\",\"name\":\"\",\"type\":1},{\"approvalMode\":null,\"key\":\"Event_1xv0kf8\",\"name\":\"结束\",\"type\":3}],\"rules\":[{\"nodeKey\":\"Activity_1ltn8xy\",\"ruleType\":1,\"ruleValue\":\"admin4\"}]}', NULL, '2026-11-01 22:09:18', 0, 'admin4', '2026-11-01 22:08:45', 'admin4', '2026-11-01 22:09:18');
INSERT INTO `bpm_instance` VALUES ('demo-dash-inst-a4-01', '2116894356189999106', 'LCSP_TEST001', '流程审批-测试001', 1, 'common', 'DEMO-a4-01', '差旅费报销申请 — 张明 · 北京出差 ¥3,860.00', 'test01', 1, 'Activity_1ltn8xy', '{\"input1\":\"AA\",\"input2\":\"BB\",\"input3\":\"CC\",\"input4\":\"DD\",\"textarea5\":\"EE\",\"number6\":66.66,\"date7\":\"2026-11-11\",\"select8\":\"选项1\",\"radio9\":\"选项2\",\"checkbox10\":[\"选项1\",\"选项2\",\"选项3\"],\"switch11\":true}', '{\"flows\":[{\"condition\":null,\"defaultFlow\":false,\"from\":\"StartEvent_1\",\"key\":\"Flow_1nyf6hn\",\"name\":\"\",\"to\":\"Activity_1ltn8xy\"},{\"condition\":null,\"defaultFlow\":false,\"from\":\"Activity_1ltn8xy\",\"key\":\"Flow_00cs2gv\",\"name\":\"\",\"to\":\"Event_1xv0kf8\"}],\"nodes\":[{\"approvalMode\":null,\"key\":\"StartEvent_1\",\"name\":\"开始\",\"type\":2},{\"approvalMode\":1,\"key\":\"Activity_1ltn8xy\",\"name\":\"\",\"type\":1},{\"approvalMode\":null,\"key\":\"Event_1xv0kf8\",\"name\":\"结束\",\"type\":3}],\"rules\":[{\"nodeKey\":\"Activity_1ltn8xy\",\"ruleType\":1,\"ruleValue\":\"admin4\"}]}', NULL, NULL, 0, 'test01', '2026-11-13 09:42:00', 'test01', '2026-11-13 09:42:00');
INSERT INTO `bpm_instance` VALUES ('demo-dash-inst-a4-02', '2116894356189999106', 'LCSP_TEST001', '流程审批-测试001', 1, 'common', 'DEMO-a4-02', '服务器扩容项目采购合同用印申请', 'test01', 1, 'Activity_1ltn8xy', '{\"input1\":\"AA\",\"input2\":\"BB\",\"input3\":\"CC\",\"input4\":\"DD\",\"textarea5\":\"EE\",\"number6\":66.66,\"date7\":\"2026-11-11\",\"select8\":\"选项1\",\"radio9\":\"选项2\",\"checkbox10\":[\"选项1\",\"选项2\",\"选项3\"],\"switch11\":true}', '{\"flows\":[{\"condition\":null,\"defaultFlow\":false,\"from\":\"StartEvent_1\",\"key\":\"Flow_1nyf6hn\",\"name\":\"\",\"to\":\"Activity_1ltn8xy\"},{\"condition\":null,\"defaultFlow\":false,\"from\":\"Activity_1ltn8xy\",\"key\":\"Flow_00cs2gv\",\"name\":\"\",\"to\":\"Event_1xv0kf8\"}],\"nodes\":[{\"approvalMode\":null,\"key\":\"StartEvent_1\",\"name\":\"开始\",\"type\":2},{\"approvalMode\":1,\"key\":\"Activity_1ltn8xy\",\"name\":\"\",\"type\":1},{\"approvalMode\":null,\"key\":\"Event_1xv0kf8\",\"name\":\"结束\",\"type\":3}],\"rules\":[{\"nodeKey\":\"Activity_1ltn8xy\",\"ruleType\":1,\"ruleValue\":\"admin4\"}]}', NULL, NULL, 0, 'test01', '2026-11-13 10:26:00', 'test01', '2026-11-13 10:26:00');
INSERT INTO `bpm_instance` VALUES ('demo-dash-inst-a4-03', '2116894356189999106', 'LCSP_TEST001', '流程审批-测试001', 1, 'common', 'DEMO-a4-03', '员工请假申请 — 李婷 · 年假 3 天', 'test01', 1, 'Activity_1ltn8xy', '{\"input1\":\"AA\",\"input2\":\"BB\",\"input3\":\"CC\",\"input4\":\"DD\",\"textarea5\":\"EE\",\"number6\":66.66,\"date7\":\"2026-11-11\",\"select8\":\"选项1\",\"radio9\":\"选项2\",\"checkbox10\":[\"选项1\",\"选项2\",\"选项3\"],\"switch11\":true}', '{\"flows\":[{\"condition\":null,\"defaultFlow\":false,\"from\":\"StartEvent_1\",\"key\":\"Flow_1nyf6hn\",\"name\":\"\",\"to\":\"Activity_1ltn8xy\"},{\"condition\":null,\"defaultFlow\":false,\"from\":\"Activity_1ltn8xy\",\"key\":\"Flow_00cs2gv\",\"name\":\"\",\"to\":\"Event_1xv0kf8\"}],\"nodes\":[{\"approvalMode\":null,\"key\":\"StartEvent_1\",\"name\":\"开始\",\"type\":2},{\"approvalMode\":1,\"key\":\"Activity_1ltn8xy\",\"name\":\"\",\"type\":1},{\"approvalMode\":null,\"key\":\"Event_1xv0kf8\",\"name\":\"结束\",\"type\":3}],\"rules\":[{\"nodeKey\":\"Activity_1ltn8xy\",\"ruleType\":1,\"ruleValue\":\"admin4\"}]}', NULL, NULL, 0, 'test01', '2026-11-12 15:18:00', 'test01', '2026-11-12 15:18:00');
INSERT INTO `bpm_instance` VALUES ('demo-dash-inst-a4-04', '2116894356189999106', 'LCSP_TEST001', '流程审批-测试001', 1, 'common', 'DEMO-a4-04', '客户画像平台二期项目立项申请', 'test01', 1, 'Activity_1ltn8xy', '{\"input1\":\"AA\",\"input2\":\"BB\",\"input3\":\"CC\",\"input4\":\"DD\",\"textarea5\":\"EE\",\"number6\":66.66,\"date7\":\"2026-11-11\",\"select8\":\"选项1\",\"radio9\":\"选项2\",\"checkbox10\":[\"选项1\",\"选项2\",\"选项3\"],\"switch11\":true}', '{\"flows\":[{\"condition\":null,\"defaultFlow\":false,\"from\":\"StartEvent_1\",\"key\":\"Flow_1nyf6hn\",\"name\":\"\",\"to\":\"Activity_1ltn8xy\"},{\"condition\":null,\"defaultFlow\":false,\"from\":\"Activity_1ltn8xy\",\"key\":\"Flow_00cs2gv\",\"name\":\"\",\"to\":\"Event_1xv0kf8\"}],\"nodes\":[{\"approvalMode\":null,\"key\":\"StartEvent_1\",\"name\":\"开始\",\"type\":2},{\"approvalMode\":1,\"key\":\"Activity_1ltn8xy\",\"name\":\"\",\"type\":1},{\"approvalMode\":null,\"key\":\"Event_1xv0kf8\",\"name\":\"结束\",\"type\":3}],\"rules\":[{\"nodeKey\":\"Activity_1ltn8xy\",\"ruleType\":1,\"ruleValue\":\"admin4\"}]}', NULL, NULL, 0, 'test01', '2026-11-11 11:05:00', 'test01', '2026-11-11 11:05:00');
INSERT INTO `bpm_instance` VALUES ('demo-dash-inst-a4-05', '2116894356189999106', 'LCSP_TEST001', '流程审批-测试001', 1, 'common', 'DEMO-a4-05', '第四季度办公用品采购申请', 'test01', 1, 'Activity_1ltn8xy', '{\"input1\":\"AA\",\"input2\":\"BB\",\"input3\":\"CC\",\"input4\":\"DD\",\"textarea5\":\"EE\",\"number6\":66.66,\"date7\":\"2026-11-11\",\"select8\":\"选项1\",\"radio9\":\"选项2\",\"checkbox10\":[\"选项1\",\"选项2\",\"选项3\"],\"switch11\":true}', '{\"flows\":[{\"condition\":null,\"defaultFlow\":false,\"from\":\"StartEvent_1\",\"key\":\"Flow_1nyf6hn\",\"name\":\"\",\"to\":\"Activity_1ltn8xy\"},{\"condition\":null,\"defaultFlow\":false,\"from\":\"Activity_1ltn8xy\",\"key\":\"Flow_00cs2gv\",\"name\":\"\",\"to\":\"Event_1xv0kf8\"}],\"nodes\":[{\"approvalMode\":null,\"key\":\"StartEvent_1\",\"name\":\"开始\",\"type\":2},{\"approvalMode\":1,\"key\":\"Activity_1ltn8xy\",\"name\":\"\",\"type\":1},{\"approvalMode\":null,\"key\":\"Event_1xv0kf8\",\"name\":\"结束\",\"type\":3}],\"rules\":[{\"nodeKey\":\"Activity_1ltn8xy\",\"ruleType\":1,\"ruleValue\":\"admin4\"}]}', NULL, NULL, 0, 'test01', '2026-11-10 16:33:00', 'test01', '2026-11-10 16:33:00');
INSERT INTO `bpm_instance` VALUES ('demo-dash-inst-ad-01', '2116894356189999106', 'LCSP_TEST001', '流程审批-测试001', 1, 'common', 'DEMO-ad-01', '差旅费报销申请 — 张明 · 北京出差 ¥3,860.00', 'test01', 1, 'Activity_1ltn8xy', '{\"input1\":\"AA\",\"input2\":\"BB\",\"input3\":\"CC\",\"input4\":\"DD\",\"textarea5\":\"EE\",\"number6\":66.66,\"date7\":\"2026-11-11\",\"select8\":\"选项1\",\"radio9\":\"选项2\",\"checkbox10\":[\"选项1\",\"选项2\",\"选项3\"],\"switch11\":true}', '{\"flows\":[{\"condition\":null,\"defaultFlow\":false,\"from\":\"StartEvent_1\",\"key\":\"Flow_1nyf6hn\",\"name\":\"\",\"to\":\"Activity_1ltn8xy\"},{\"condition\":null,\"defaultFlow\":false,\"from\":\"Activity_1ltn8xy\",\"key\":\"Flow_00cs2gv\",\"name\":\"\",\"to\":\"Event_1xv0kf8\"}],\"nodes\":[{\"approvalMode\":null,\"key\":\"StartEvent_1\",\"name\":\"开始\",\"type\":2},{\"approvalMode\":1,\"key\":\"Activity_1ltn8xy\",\"name\":\"\",\"type\":1},{\"approvalMode\":null,\"key\":\"Event_1xv0kf8\",\"name\":\"结束\",\"type\":3}],\"rules\":[{\"nodeKey\":\"Activity_1ltn8xy\",\"ruleType\":1,\"ruleValue\":\"admin4\"}]}', NULL, NULL, 0, 'test01', '2026-11-13 09:42:00', 'test01', '2026-11-13 09:42:00');
INSERT INTO `bpm_instance` VALUES ('demo-dash-inst-ad-02', '2116894356189999106', 'LCSP_TEST001', '流程审批-测试001', 1, 'common', 'DEMO-ad-02', '服务器扩容项目采购合同用印申请', 'test01', 1, 'Activity_1ltn8xy', '{\"input1\":\"AA\",\"input2\":\"BB\",\"input3\":\"CC\",\"input4\":\"DD\",\"textarea5\":\"EE\",\"number6\":66.66,\"date7\":\"2026-11-11\",\"select8\":\"选项1\",\"radio9\":\"选项2\",\"checkbox10\":[\"选项1\",\"选项2\",\"选项3\"],\"switch11\":true}', '{\"flows\":[{\"condition\":null,\"defaultFlow\":false,\"from\":\"StartEvent_1\",\"key\":\"Flow_1nyf6hn\",\"name\":\"\",\"to\":\"Activity_1ltn8xy\"},{\"condition\":null,\"defaultFlow\":false,\"from\":\"Activity_1ltn8xy\",\"key\":\"Flow_00cs2gv\",\"name\":\"\",\"to\":\"Event_1xv0kf8\"}],\"nodes\":[{\"approvalMode\":null,\"key\":\"StartEvent_1\",\"name\":\"开始\",\"type\":2},{\"approvalMode\":1,\"key\":\"Activity_1ltn8xy\",\"name\":\"\",\"type\":1},{\"approvalMode\":null,\"key\":\"Event_1xv0kf8\",\"name\":\"结束\",\"type\":3}],\"rules\":[{\"nodeKey\":\"Activity_1ltn8xy\",\"ruleType\":1,\"ruleValue\":\"admin4\"}]}', NULL, NULL, 0, 'test01', '2026-11-13 10:26:00', 'test01', '2026-11-13 10:26:00');
INSERT INTO `bpm_instance` VALUES ('demo-dash-inst-ad-03', '2116894356189999106', 'LCSP_TEST001', '流程审批-测试001', 1, 'common', 'DEMO-ad-03', '员工请假申请 — 李婷 · 年假 3 天', 'test01', 1, 'Activity_1ltn8xy', '{\"input1\":\"AA\",\"input2\":\"BB\",\"input3\":\"CC\",\"input4\":\"DD\",\"textarea5\":\"EE\",\"number6\":66.66,\"date7\":\"2026-11-11\",\"select8\":\"选项1\",\"radio9\":\"选项2\",\"checkbox10\":[\"选项1\",\"选项2\",\"选项3\"],\"switch11\":true}', '{\"flows\":[{\"condition\":null,\"defaultFlow\":false,\"from\":\"StartEvent_1\",\"key\":\"Flow_1nyf6hn\",\"name\":\"\",\"to\":\"Activity_1ltn8xy\"},{\"condition\":null,\"defaultFlow\":false,\"from\":\"Activity_1ltn8xy\",\"key\":\"Flow_00cs2gv\",\"name\":\"\",\"to\":\"Event_1xv0kf8\"}],\"nodes\":[{\"approvalMode\":null,\"key\":\"StartEvent_1\",\"name\":\"开始\",\"type\":2},{\"approvalMode\":1,\"key\":\"Activity_1ltn8xy\",\"name\":\"\",\"type\":1},{\"approvalMode\":null,\"key\":\"Event_1xv0kf8\",\"name\":\"结束\",\"type\":3}],\"rules\":[{\"nodeKey\":\"Activity_1ltn8xy\",\"ruleType\":1,\"ruleValue\":\"admin4\"}]}', NULL, NULL, 0, 'test01', '2026-11-12 15:18:00', 'test01', '2026-11-12 15:18:00');
INSERT INTO `bpm_instance` VALUES ('demo-dash-inst-ad-04', '2116894356189999106', 'LCSP_TEST001', '流程审批-测试001', 1, 'common', 'DEMO-ad-04', '客户画像平台二期项目立项申请', 'test01', 1, 'Activity_1ltn8xy', '{\"input1\":\"AA\",\"input2\":\"BB\",\"input3\":\"CC\",\"input4\":\"DD\",\"textarea5\":\"EE\",\"number6\":66.66,\"date7\":\"2026-11-11\",\"select8\":\"选项1\",\"radio9\":\"选项2\",\"checkbox10\":[\"选项1\",\"选项2\",\"选项3\"],\"switch11\":true}', '{\"flows\":[{\"condition\":null,\"defaultFlow\":false,\"from\":\"StartEvent_1\",\"key\":\"Flow_1nyf6hn\",\"name\":\"\",\"to\":\"Activity_1ltn8xy\"},{\"condition\":null,\"defaultFlow\":false,\"from\":\"Activity_1ltn8xy\",\"key\":\"Flow_00cs2gv\",\"name\":\"\",\"to\":\"Event_1xv0kf8\"}],\"nodes\":[{\"approvalMode\":null,\"key\":\"StartEvent_1\",\"name\":\"开始\",\"type\":2},{\"approvalMode\":1,\"key\":\"Activity_1ltn8xy\",\"name\":\"\",\"type\":1},{\"approvalMode\":null,\"key\":\"Event_1xv0kf8\",\"name\":\"结束\",\"type\":3}],\"rules\":[{\"nodeKey\":\"Activity_1ltn8xy\",\"ruleType\":1,\"ruleValue\":\"admin4\"}]}', NULL, NULL, 0, 'test01', '2026-11-11 11:05:00', 'test01', '2026-11-11 11:05:00');
INSERT INTO `bpm_instance` VALUES ('demo-dash-inst-ad-05', '2116894356189999106', 'LCSP_TEST001', '流程审批-测试001', 1, 'common', 'DEMO-ad-05', '第四季度办公用品采购申请', 'test01', 1, 'Activity_1ltn8xy', '{\"input1\":\"AA\",\"input2\":\"BB\",\"input3\":\"CC\",\"input4\":\"DD\",\"textarea5\":\"EE\",\"number6\":66.66,\"date7\":\"2026-11-11\",\"select8\":\"选项1\",\"radio9\":\"选项2\",\"checkbox10\":[\"选项1\",\"选项2\",\"选项3\"],\"switch11\":true}', '{\"flows\":[{\"condition\":null,\"defaultFlow\":false,\"from\":\"StartEvent_1\",\"key\":\"Flow_1nyf6hn\",\"name\":\"\",\"to\":\"Activity_1ltn8xy\"},{\"condition\":null,\"defaultFlow\":false,\"from\":\"Activity_1ltn8xy\",\"key\":\"Flow_00cs2gv\",\"name\":\"\",\"to\":\"Event_1xv0kf8\"}],\"nodes\":[{\"approvalMode\":null,\"key\":\"StartEvent_1\",\"name\":\"开始\",\"type\":2},{\"approvalMode\":1,\"key\":\"Activity_1ltn8xy\",\"name\":\"\",\"type\":1},{\"approvalMode\":null,\"key\":\"Event_1xv0kf8\",\"name\":\"结束\",\"type\":3}],\"rules\":[{\"nodeKey\":\"Activity_1ltn8xy\",\"ruleType\":1,\"ruleValue\":\"admin4\"}]}', NULL, NULL, 0, 'test01', '2026-11-10 16:33:00', 'test01', '2026-11-10 16:33:00');

-- ----------------------------
-- Table structure for bpm_node
-- ----------------------------
DROP TABLE IF EXISTS `bpm_node`;
CREATE TABLE `bpm_node`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `definition_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '流程定义ID',
  `node_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '节点标识（BPMN id）',
  `node_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '节点名称',
  `node_type` tinyint(1) NOT NULL COMMENT '节点类型（1用户任务 2开始 3结束 4排他网关 5抄送 6并行网关 7服务节点）',
  `approval_mode` tinyint(1) NULL DEFAULT NULL COMMENT '审批方式（1或签 2会签，仅用户任务）',
  `sort_no` int NULL DEFAULT NULL COMMENT '排序码',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_bpm_node_def`(`definition_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '审批流程节点' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of bpm_node
-- ----------------------------
INSERT INTO `bpm_node` VALUES ('2116895000279904257', '2116894356189999106', 'StartEvent_1', '开始', 2, NULL, 0);
INSERT INTO `bpm_node` VALUES ('2116895000309264386', '2116894356189999106', 'Activity_1ltn8xy', '', 1, 1, 1);
INSERT INTO `bpm_node` VALUES ('2116895000309264387', '2116894356189999106', 'Event_1xv0kf8', '结束', 3, NULL, 2);

-- ----------------------------
-- Table structure for bpm_node_execution
-- ----------------------------
DROP TABLE IF EXISTS `bpm_node_execution`;
CREATE TABLE `bpm_node_execution`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `instance_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '流程实例ID',
  `node_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '节点标识（BPMN id）',
  `node_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '节点名称',
  `handler_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '处理器标识（BpmNodeHandler.code）',
  `phase` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '执行阶段（SERVICE/ON_ENTER/ON_APPROVE/ON_REJECT）',
  `enter_round` int NOT NULL DEFAULT 1 COMMENT '节点轮次（同一节点第几次进入，驳回重入递增）',
  `status` tinyint(1) NOT NULL DEFAULT 0 COMMENT '状态（0待执行 1成功 2失败 3跳过）',
  `params` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '入参（JSON，已替换变量）',
  `result` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '出参（JSON）',
  `error` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '错误信息',
  `cost_ms` int NULL DEFAULT NULL COMMENT '耗时（毫秒）',
  `retry_count` int NULL DEFAULT 0 COMMENT '重试次数',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建者（操作人）',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_bpm_node_execution`(`instance_id` ASC, `node_key` ASC, `handler_code` ASC, `phase` ASC, `enter_round` ASC) USING BTREE,
  INDEX `idx_bpm_node_execution_status`(`status` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '审批流程节点处理器执行记录' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of bpm_node_execution
-- ----------------------------

-- ----------------------------
-- Table structure for bpm_node_rule
-- ----------------------------
DROP TABLE IF EXISTS `bpm_node_rule`;
CREATE TABLE `bpm_node_rule`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `definition_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '流程定义ID',
  `node_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '节点标识',
  `rule_type` tinyint(1) NOT NULL COMMENT '规则类型（1指定用户 2指定角色 3发起人自选）',
  `rule_value` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '规则值（用户名逗号分隔/角色编码）',
  `sort_no` int NULL DEFAULT NULL COMMENT '排序码',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_bpm_rule_def`(`definition_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '审批节点审批人规则' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of bpm_node_rule
-- ----------------------------
INSERT INTO `bpm_node_rule` VALUES ('2116895000367984641', '2116894356189999106', 'Activity_1ltn8xy', 1, 'admin4', 0);

-- ----------------------------
-- Table structure for bpm_record
-- ----------------------------
DROP TABLE IF EXISTS `bpm_record`;
CREATE TABLE `bpm_record`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `instance_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '流程实例ID',
  `node_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '节点标识',
  `node_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '节点名称',
  `operator` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '操作人（sys_account.user_name）',
  `action` tinyint(1) NOT NULL COMMENT '动作（1提交 2同意 3驳回 4撤回）',
  `opinion` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '意见',
  `create_time` datetime NULL DEFAULT NULL COMMENT '操作时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_bpm_record_inst`(`instance_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '审批记录' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of bpm_record
-- ----------------------------
INSERT INTO `bpm_record` VALUES ('2116895220564750338', '2116895220539584513', NULL, NULL, 'admin4', 1, NULL, '2026-11-01 22:08:45');
INSERT INTO `bpm_record` VALUES ('2116895355667476481', '2116895220539584513', 'Activity_1ltn8xy', '', 'admin4', 2, '同意', '2026-11-01 22:09:17');

-- ----------------------------
-- Table structure for bpm_task
-- ----------------------------
DROP TABLE IF EXISTS `bpm_task`;
CREATE TABLE `bpm_task`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `instance_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '流程实例ID',
  `node_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '节点标识',
  `node_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '节点名称',
  `assignee` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '审批人（sys_account.user_name）',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态（1待处理 2已处理 3已作废）',
  `result` tinyint(1) NULL DEFAULT NULL COMMENT '处理结果（1同意 2驳回）',
  `opinion` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '审批意见',
  `handle_time` datetime NULL DEFAULT NULL COMMENT '处理时间',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间（=任务生成时间）',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_bpm_task_inst`(`instance_id` ASC) USING BTREE,
  INDEX `idx_bpm_task_assignee`(`assignee` ASC, `status` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '审批任务' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of bpm_task
-- ----------------------------
INSERT INTO `bpm_task` VALUES ('2116895220799631362', '2116895220539584513', 'Activity_1ltn8xy', '', 'admin4', 2, 1, '同意', '2026-11-01 22:09:17', '2026-11-01 22:08:45');
INSERT INTO `bpm_task` VALUES ('demo-dash-task-a4-01', 'demo-dash-inst-a4-01', 'Activity_1ltn8xy', '部门经理审批', 'admin4', 1, NULL, NULL, NULL, '2026-11-13 09:42:00');
INSERT INTO `bpm_task` VALUES ('demo-dash-task-a4-02', 'demo-dash-inst-a4-02', 'Activity_1ltn8xy', '法务审核', 'admin4', 1, NULL, NULL, NULL, '2026-11-13 10:26:00');
INSERT INTO `bpm_task` VALUES ('demo-dash-task-a4-03', 'demo-dash-inst-a4-03', 'Activity_1ltn8xy', '人事审批', 'admin4', 1, NULL, NULL, NULL, '2026-11-12 15:18:00');
INSERT INTO `bpm_task` VALUES ('demo-dash-task-a4-04', 'demo-dash-inst-a4-04', 'Activity_1ltn8xy', '分管领导审批', 'admin4', 1, NULL, NULL, NULL, '2026-11-11 11:05:00');
INSERT INTO `bpm_task` VALUES ('demo-dash-task-a4-05', 'demo-dash-inst-a4-05', 'Activity_1ltn8xy', '财务复核', 'admin4', 1, NULL, NULL, NULL, '2026-11-10 16:33:00');
INSERT INTO `bpm_task` VALUES ('demo-dash-task-ad-01', 'demo-dash-inst-ad-01', 'Activity_1ltn8xy', '部门经理审批', 'admin', 1, NULL, NULL, NULL, '2026-11-13 09:42:00');
INSERT INTO `bpm_task` VALUES ('demo-dash-task-ad-02', 'demo-dash-inst-ad-02', 'Activity_1ltn8xy', '法务审核', 'admin', 1, NULL, NULL, NULL, '2026-11-13 10:26:00');
INSERT INTO `bpm_task` VALUES ('demo-dash-task-ad-03', 'demo-dash-inst-ad-03', 'Activity_1ltn8xy', '人事审批', 'admin', 1, NULL, NULL, NULL, '2026-11-12 15:18:00');
INSERT INTO `bpm_task` VALUES ('demo-dash-task-ad-04', 'demo-dash-inst-ad-04', 'Activity_1ltn8xy', '分管领导审批', 'admin', 1, NULL, NULL, NULL, '2026-11-11 11:05:00');
INSERT INTO `bpm_task` VALUES ('demo-dash-task-ad-05', 'demo-dash-inst-ad-05', 'Activity_1ltn8xy', '财务复核', 'admin', 1, NULL, NULL, NULL, '2026-11-10 16:33:00');

-- ----------------------------
-- Table structure for file_collaborator
-- ----------------------------
DROP TABLE IF EXISTS `file_collaborator`;
CREATE TABLE `file_collaborator`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键（雪花）',
  `file_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '文件id（file_info.id）',
  `username` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '协作者登录名',
  `permission` tinyint(1) NOT NULL DEFAULT 1 COMMENT '协作权限（1=可编辑，2=只读）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建者（文件属主）',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_file_collab`(`file_id` ASC, `username` ASC) USING BTREE,
  INDEX `idx_file_collab_user`(`username` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文件协作成员' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of file_collaborator
-- ----------------------------

-- ----------------------------
-- Table structure for file_folder
-- ----------------------------
DROP TABLE IF EXISTS `file_folder`;
CREATE TABLE `file_folder`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键（雪花）',
  `folder_name` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '文件夹名',
  `parent_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '0' COMMENT '父文件夹id（0=根目录）',
  `username` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '归属人登录名',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_file_folder_user`(`username` ASC, `parent_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文件中心文件夹' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of file_folder
-- ----------------------------
INSERT INTO `file_folder` VALUES ('2116891628806074370', '萱晨', '0', 'admin4', 0, 'admin4', '2026-11-01 21:54:29', 'admin4', '2026-11-01 21:54:29');
INSERT INTO `file_folder` VALUES ('2116891772804919298', '烈鹰', '0', 'admin4', 0, 'admin4', '2026-11-01 21:55:03', 'admin4', '2026-11-01 21:55:03');
INSERT INTO `file_folder` VALUES ('2126106250654191618', '个人文件', '0', 'admin', 0, 'admin', '2026-11-27 08:10:06', 'admin', '2026-11-27 08:10:06');
INSERT INTO `file_folder` VALUES ('2126106286288998402', '公司文件', '0', 'admin', 0, 'admin', '2026-11-27 08:10:14', 'admin', '2026-11-27 08:10:14');

-- ----------------------------
-- Table structure for file_info
-- ----------------------------
DROP TABLE IF EXISTS `file_info`;
CREATE TABLE `file_info`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键（雪花）',
  `bucket` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '存储桶名',
  `object_key` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '存储键（bizType/yyyyMM/雪花_原名.ext）',
  `original_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '原始文件名',
  `ext` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '扩展名（小写，jpeg 归一为 jpg）',
  `content_type` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'MIME 类型',
  `file_size` bigint NULL DEFAULT NULL COMMENT '文件大小（字节）',
  `storage_type` tinyint(1) NULL DEFAULT 1 COMMENT '存储类型（0本地 1MinIO）',
  `biz_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'common' COMMENT '业务类型（avatar/photo/common/convert...）',
  `username` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '上传人登录名',
  `md5` char(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '内容MD5（二期秒传去重用）',
  `folder_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '文件夹id（file_folder.id，空=根目录）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除=回收站）',
  `delete_time` datetime NULL DEFAULT NULL COMMENT '删除时间（进回收站时记录，超期由定时任务彻底清理）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_file_info_user`(`username` ASC, `create_time` ASC) USING BTREE,
  INDEX `idx_file_info_biz`(`biz_type` ASC) USING BTREE,
  INDEX `idx_file_info_md5`(`md5` ASC) USING BTREE,
  INDEX `idx_file_info_recycle`(`username` ASC, `delete_time` ASC) USING BTREE,
  INDEX `idx_file_info_folder`(`username` ASC, `folder_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文件元数据' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of file_info
-- ----------------------------
INSERT INTO `file_info` VALUES ('2116893110360076290', 'xc-attach', 'online/202611/系统文档-word-测试001_20261101220022076_19a80.docx', '协同文档-word-测试001.docx', 'docx', 'application/vnd.openxmlformats-officedocument.wordprocessingml.document', 25458, 1, 'online', 'admin4', 'c18328e40720f1891f831fe00bb4d81b', NULL, 0, NULL, 'admin4', '2026-11-01 22:00:22', 'anonymousUser', '2026-11-01 22:01:30');
INSERT INTO `file_info` VALUES ('2116893453626109954', 'xc-attach', 'online/202611/协同文档-excel-测试001_20261101220143965_1772b.xlsx', '协同文档-excel-测试001.xlsx', 'xlsx', 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet', 7902, 1, 'online', 'admin4', '8baf19de1f232038bbbdaa1ecb06f8b4', NULL, 0, NULL, 'admin4', '2026-11-01 22:01:44', 'anonymousUser', '2026-11-01 22:02:06');
INSERT INTO `file_info` VALUES ('2116893597830475777', 'xc-attach', 'online/202611/协同文档-ppt-测试001_20261101220218284_1074e.pptx', '协同文档-ppt-测试001.pptx', 'pptx', 'application/vnd.openxmlformats-officedocument.presentationml.presentation', 36850, 1, 'online', 'admin4', '871dc11dfaceb42c0bd0ddc245ff3282', NULL, 0, NULL, 'admin4', '2026-11-01 22:02:18', 'anonymousUser', '2026-11-01 22:02:49');
INSERT INTO `file_info` VALUES ('demo-dash-doc-01', 'xc-attach', 'online/202611/demo-doc-01.docx', 'Q4 产品规划协同稿.docx', 'docx', 'application/vnd.openxmlformats-officedocument.wordprocessingml.document', 68420, 1, 'online', 'admin4', NULL, NULL, 0, NULL, 'admin4', '2026-11-13 10:12:00', 'admin4', '2026-11-13 11:28:00');
INSERT INTO `file_info` VALUES ('demo-dash-doc-02', 'xc-attach', 'online/202611/demo-doc-02.docx', '经营分析会会议纪要.docx', 'docx', 'application/vnd.openxmlformats-officedocument.wordprocessingml.document', 32580, 1, 'online', 'admin4', NULL, NULL, 0, NULL, 'admin4', '2026-11-13 08:40:00', 'admin4', '2026-11-13 09:55:00');
INSERT INTO `file_info` VALUES ('demo-dash-doc-03', 'xc-attach', 'online/202611/demo-doc-03.xlsx', '项目排期与资源表.xlsx', 'xlsx', 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet', 148360, 1, 'online', 'admin4', NULL, NULL, 0, NULL, 'admin4', '2026-11-12 16:05:00', 'admin4', '2026-11-12 17:36:00');
INSERT INTO `file_info` VALUES ('demo-dash-doc-04', 'xc-attach', 'online/202611/demo-doc-04.docx', '合同评审要点汇总.docx', 'docx', 'application/vnd.openxmlformats-officedocument.wordprocessingml.document', 51240, 1, 'online', 'admin4', NULL, NULL, 0, NULL, 'admin4', '2026-11-11 10:22:00', 'admin4', '2026-11-11 15:08:00');
INSERT INTO `file_info` VALUES ('demo-dash-file-a4-01', 'xc-attach', 'common/202611/a4-01-01', '2026年11月经营分析会材料.pdf', 'pdf', 'application/pdf', 12884210, 1, 'common', 'admin4', NULL, NULL, 0, NULL, 'admin4', '2026-11-13 11:05:00', 'admin4', '2026-11-13 11:05:00');
INSERT INTO `file_info` VALUES ('demo-dash-file-a4-02', 'xc-attach', 'common/202611/a4-02-02', '第四季度预算执行明细.xlsx', 'xlsx', 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet', 1245760, 1, 'common', 'admin4', NULL, NULL, 0, NULL, 'admin4', '2026-11-13 09:38:00', 'admin4', '2026-11-13 10:02:00');
INSERT INTO `file_info` VALUES ('demo-dash-file-a4-03', 'xc-attach', 'common/202611/a4-03-03', '系统操作手册_v2.3.docx', 'docx', 'application/vnd.openxmlformats-officedocument.wordprocessingml.document', 3562880, 1, 'common', 'admin4', NULL, NULL, 0, NULL, 'admin4', '2026-11-12 16:45:00', 'admin4', '2026-11-12 17:20:00');
INSERT INTO `file_info` VALUES ('demo-dash-file-a4-04', 'xc-attach', 'common/202611/a4-04-04', '项目周报-第45周.docx', 'docx', 'application/vnd.openxmlformats-officedocument.wordprocessingml.document', 486320, 1, 'common', 'admin4', NULL, NULL, 0, NULL, 'admin4', '2026-11-12 09:15:00', 'admin4', '2026-11-12 09:15:00');
INSERT INTO `file_info` VALUES ('demo-dash-file-a4-05', 'xc-attach', 'common/202611/a4-05-05', '信息安全培训视频.mp4', 'mp4', 'video/mp4', 28311040, 1, 'common', 'admin4', NULL, NULL, 0, NULL, 'admin4', '2026-11-11 14:20:00', 'admin4', '2026-11-11 14:20:00');
INSERT INTO `file_info` VALUES ('demo-dash-file-a4-06', 'xc-attach', 'common/202611/a4-06-06', '数据大屏设计稿-归档.zip', 'zip', 'application/zip', 15728640, 1, 'common', 'admin4', NULL, NULL, 0, NULL, 'admin4', '2026-11-10 15:30:00', 'admin4', '2026-11-10 15:30:00');
INSERT INTO `file_info` VALUES ('demo-dash-file-ad-01', 'xc-attach', 'common/202611/ad-01-01', '2026年11月经营分析会材料.pdf', 'pdf', 'application/pdf', 12884210, 1, 'common', 'admin', NULL, NULL, 0, NULL, 'admin', '2026-11-13 11:05:00', 'admin', '2026-11-13 11:05:00');
INSERT INTO `file_info` VALUES ('demo-dash-file-ad-02', 'xc-attach', 'common/202611/ad-02-02', '第四季度预算执行明细.xlsx', 'xlsx', 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet', 1245760, 1, 'common', 'admin', NULL, NULL, 0, NULL, 'admin', '2026-11-13 09:38:00', 'admin', '2026-11-13 10:02:00');
INSERT INTO `file_info` VALUES ('demo-dash-file-ad-03', 'xc-attach', 'common/202611/ad-03-03', '系统操作手册_v2.3.docx', 'docx', 'application/vnd.openxmlformats-officedocument.wordprocessingml.document', 3562880, 1, 'common', 'admin', NULL, NULL, 0, NULL, 'admin', '2026-11-12 16:45:00', 'admin', '2026-11-12 17:20:00');
INSERT INTO `file_info` VALUES ('demo-dash-file-ad-04', 'xc-attach', 'common/202611/ad-04-04', '项目周报-第45周.docx', 'docx', 'application/vnd.openxmlformats-officedocument.wordprocessingml.document', 486320, 1, 'common', 'admin', NULL, NULL, 0, NULL, 'admin', '2026-11-12 09:15:00', 'admin', '2026-11-12 09:15:00');
INSERT INTO `file_info` VALUES ('demo-dash-file-ad-05', 'xc-attach', 'common/202611/ad-05-05', '信息安全培训视频.mp4', 'mp4', 'video/mp4', 28311040, 1, 'common', 'admin', NULL, NULL, 0, NULL, 'admin', '2026-11-11 14:20:00', 'admin', '2026-11-11 14:20:00');
INSERT INTO `file_info` VALUES ('demo-dash-file-ad-06', 'xc-attach', 'common/202611/ad-06-06', '数据大屏设计稿-归档.zip', 'zip', 'application/zip', 15728640, 1, 'common', 'admin', NULL, NULL, 0, NULL, 'admin', '2026-11-10 15:30:00', 'admin', '2026-11-10 15:30:00');

-- ----------------------------
-- Table structure for file_media_transcript
-- ----------------------------
DROP TABLE IF EXISTS `file_media_transcript`;
CREATE TABLE `file_media_transcript`  (
  `id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键（fileId + - + seq）',
  `file_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '文件ID（= file_info.id）',
  `seq` int NOT NULL DEFAULT 0 COMMENT '第几句（从1开始）',
  `start_ms` bigint NOT NULL DEFAULT 0 COMMENT '开始时间（毫秒）',
  `end_ms` bigint NOT NULL DEFAULT 0 COMMENT '结束时间（毫秒）',
  `content` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '该句转写文本',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_fmt_file`(`file_id` ASC, `seq` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文件音视频转写时间轴' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of file_media_transcript
-- ----------------------------

-- ----------------------------
-- Table structure for file_ocr_text
-- ----------------------------
DROP TABLE IF EXISTS `file_ocr_text`;
CREATE TABLE `file_ocr_text`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键（= file_info.id）',
  `file_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '文件名冗余（列表展示）',
  `username` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '上传人登录名（权限校验用）',
  `status` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'processing' COMMENT '识别状态：processing/done/failed',
  `ocr_text` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '识别出的完整文本（done 时有值）',
  `error_msg` varchar(2000) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '失败原因（截断 2000 字符）',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_file_ocr_user`(`username` ASC, `create_time` ASC) USING BTREE,
  INDEX `idx_file_ocr_status`(`status` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文件 OCR 识别文本' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of file_ocr_text
-- ----------------------------

-- ----------------------------
-- Table structure for file_quota
-- ----------------------------
DROP TABLE IF EXISTS `file_quota`;
CREATE TABLE `file_quota`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键（雪花）',
  `username` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '登录名',
  `quota_bytes` bigint NOT NULL COMMENT '配额上限（字节，0=不限制）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_file_quota_username`(`username` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文件中心用户配额' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of file_quota
-- ----------------------------
INSERT INTO `file_quota` VALUES ('demo-dash-quota-a4', 'admin4', 104857600, 'admin', '2026-11-01 08:00:00', 'admin', '2026-11-01 08:00:00');
INSERT INTO `file_quota` VALUES ('demo-dash-quota-ad', 'admin', 104857600, 'admin', '2026-11-01 08:00:00', 'admin', '2026-11-01 08:00:00');

-- ----------------------------
-- Table structure for file_share
-- ----------------------------
DROP TABLE IF EXISTS `file_share`;
CREATE TABLE `file_share`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键（雪花）',
  `share_no` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '分享编号（公开链接使用，随机UUID）',
  `file_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '文件id（file_info.id）',
  `username` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '分享人登录名',
  `share_code` varchar(8) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '提取码（空=无需提取码）',
  `expire_time` datetime NOT NULL COMMENT '失效时间',
  `visit_count` int NULL DEFAULT 0 COMMENT '下载次数',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '撤销状态（0有效，1已撤销）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_file_share_no`(`share_no` ASC) USING BTREE,
  INDEX `idx_file_share_user`(`username` ASC, `create_time` ASC) USING BTREE,
  INDEX `idx_file_share_file`(`file_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文件共享' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of file_share
-- ----------------------------

-- ----------------------------
-- Table structure for gantt_link
-- ----------------------------
DROP TABLE IF EXISTS `gantt_link`;
CREATE TABLE `gantt_link`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `project_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '所属项目（gantt_project.id）',
  `source_task_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '前置任务ID',
  `target_task_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '后置任务ID',
  `link_type` tinyint NOT NULL DEFAULT 0 COMMENT '依赖类型（0完成-开始 1开始-开始 2完成-完成 3开始-完成）',
  `lag` int NOT NULL DEFAULT 0 COMMENT '延迟天数',
  `del_flag` tinyint NOT NULL DEFAULT 0 COMMENT '删除状态（0正常 1已删除）',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_gantt_link_project`(`project_id` ASC, `del_flag` ASC) USING BTREE,
  INDEX `idx_gantt_link_pair`(`source_task_id` ASC, `target_task_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '甘特任务依赖' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of gantt_link
-- ----------------------------
INSERT INTO `gantt_link` VALUES ('2026111304000000321', '2026111304000000301', '2026111304000000313', '2026111304000000314', 0, 0, 0, 'admin', '2026-11-13 09:00:00', NULL, NULL);
INSERT INTO `gantt_link` VALUES ('2026111304000000322', '2026111304000000301', '2026111304000000315', '2026111304000000316', 0, 0, 0, 'admin', '2026-11-13 09:00:00', NULL, NULL);
INSERT INTO `gantt_link` VALUES ('2026111304000000323', '2026111304000000301', '2026111304000000316', '2026111304000000317', 0, 0, 0, 'admin', '2026-11-13 09:00:00', NULL, NULL);
INSERT INTO `gantt_link` VALUES ('demo-editor-gantt-l01', 'demo-editor-gantt-001', 'demo-editor-gantt-t04', 'demo-editor-gantt-t06', 0, 0, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);
INSERT INTO `gantt_link` VALUES ('demo-editor-gantt-l02', 'demo-editor-gantt-001', 'demo-editor-gantt-t06', 'demo-editor-gantt-t07', 0, 0, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);
INSERT INTO `gantt_link` VALUES ('demo-editor-gantt-l03', 'demo-editor-gantt-001', 'demo-editor-gantt-t08', 'demo-editor-gantt-t12', 0, 0, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);
INSERT INTO `gantt_link` VALUES ('demo-editor-gantt-l04', 'demo-editor-gantt-001', 'demo-editor-gantt-t09', 'demo-editor-gantt-t14', 0, 0, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);
INSERT INTO `gantt_link` VALUES ('demo-editor-gantt-l05', 'demo-editor-gantt-001', 'demo-editor-gantt-t14', 'demo-editor-gantt-t16', 0, 0, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);
INSERT INTO `gantt_link` VALUES ('demo-editor-gantt-l06', 'demo-editor-gantt-001', 'demo-editor-gantt-t17', 'demo-editor-gantt-m02', 0, 0, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);

-- ----------------------------
-- Table structure for gantt_project
-- ----------------------------
DROP TABLE IF EXISTS `gantt_project`;
CREATE TABLE `gantt_project`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `project_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '项目编号',
  `project_name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '项目名称',
  `owner_user_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '负责人（sys_account.user_name）',
  `start_date` date NULL DEFAULT NULL COMMENT '计划开始日（yyyy-MM-dd）',
  `end_date` date NULL DEFAULT NULL COMMENT '计划结束日（yyyy-MM-dd）',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '项目说明',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态（1进行中 2已完成 3已归档）',
  `del_flag` tinyint NOT NULL DEFAULT 0 COMMENT '删除状态（0正常 1已删除）',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_gantt_project_code`(`project_code` ASC) USING BTREE,
  INDEX `idx_gantt_project_owner`(`owner_user_name` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '甘特项目' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of gantt_project
-- ----------------------------
INSERT INTO `gantt_project` VALUES ('2026111304000000301', 'DEMO-001', '示例项目：甘特图模块上线', 'admin', '2026-11-16', '2026-12-31', '迁移脚本内置的演示数据，可在项目管理中删除', 1, 0, 'admin', '2026-11-13 09:00:00', NULL, NULL);
INSERT INTO `gantt_project` VALUES ('demo-editor-gantt-001', 'DEMO-EDITOR-GANTT-001', '示例项目：萱晨中台 V2.0 迭代计划', 'admin4', '2026-11-02', '2026-12-31', '系统截图演示项目：四阶段迭代、里程碑与任务依赖', 1, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);

-- ----------------------------
-- Table structure for gantt_task
-- ----------------------------
DROP TABLE IF EXISTS `gantt_task`;
CREATE TABLE `gantt_task`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `project_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '所属项目（gantt_project.id）',
  `parent_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '父任务ID（树形结构，根为空）',
  `task_name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '任务名称',
  `task_type` tinyint NOT NULL DEFAULT 1 COMMENT '类型（1任务 2里程碑 3汇总任务）',
  `start_date` date NOT NULL COMMENT '开始日（yyyy-MM-dd）',
  `end_date` date NOT NULL COMMENT '结束日（yyyy-MM-dd）',
  `duration` int NOT NULL DEFAULT 1 COMMENT '工期（天）',
  `progress` tinyint NOT NULL DEFAULT 0 COMMENT '进度百分比（0-100）',
  `assignee_user_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '负责人（sys_account.user_name）',
  `priority` tinyint NOT NULL DEFAULT 2 COMMENT '优先级（1高 2中 3低）',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '排序号',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态（1正常 2已暂停）',
  `del_flag` tinyint NOT NULL DEFAULT 0 COMMENT '删除状态（0正常 1已删除）',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_gantt_task_project`(`project_id` ASC, `del_flag` ASC) USING BTREE,
  INDEX `idx_gantt_task_parent`(`parent_id` ASC) USING BTREE,
  INDEX `idx_gantt_task_assignee`(`assignee_user_name` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '甘特任务' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of gantt_task
-- ----------------------------
INSERT INTO `gantt_task` VALUES ('2026111304000000311', '2026111304000000301', NULL, '需求与选型', 3, '2026-11-16', '2026-11-27', 10, 100, 'admin', 1, 1, 1, 0, 'admin', '2026-11-13 09:00:00', NULL, NULL);
INSERT INTO `gantt_task` VALUES ('2026111304000000312', '2026111304000000301', '2026111304000000311', '插件许可审查', 1, '2026-11-16', '2026-11-20', 5, 100, 'admin', 1, 2, 1, 0, 'admin', '2026-11-13 09:00:00', NULL, NULL);
INSERT INTO `gantt_task` VALUES ('2026111304000000313', '2026111304000000301', '2026111304000000311', '表结构与迁移脚本', 1, '2026-11-18', '2026-11-27', 8, 100, 'admin', 1, 3, 1, 0, 'admin', '2026-11-13 09:00:00', NULL, NULL);
INSERT INTO `gantt_task` VALUES ('2026111304000000314', '2026111304000000301', NULL, '双版本后端实现', 1, '2026-11-23', '2026-12-11', 15, 40, 'admin', 1, 4, 1, 0, 'admin', '2026-11-13 09:00:00', NULL, NULL);
INSERT INTO `gantt_task` VALUES ('2026111304000000315', '2026111304000000301', NULL, '前端甘特组件封装', 1, '2026-11-30', '2026-12-18', 15, 20, 'admin', 1, 5, 1, 0, 'admin', '2026-11-13 09:00:00', NULL, NULL);
INSERT INTO `gantt_task` VALUES ('2026111304000000316', '2026111304000000301', NULL, '联调与回归', 1, '2026-12-21', '2026-12-31', 9, 0, 'admin', 2, 6, 1, 0, 'admin', '2026-11-13 09:00:00', NULL, NULL);
INSERT INTO `gantt_task` VALUES ('2026111304000000317', '2026111304000000301', NULL, '正式上线', 2, '2026-12-31', '2027-01-01', 1, 0, 'admin', 1, 7, 1, 0, 'admin', '2026-11-13 09:00:00', NULL, NULL);
INSERT INTO `gantt_task` VALUES ('demo-editor-gantt-m01', 'demo-editor-gantt-001', NULL, '里程碑：需求冻结', 2, '2026-11-13', '2026-11-13', 1, 100, 'admin4', 1, 5, 1, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);
INSERT INTO `gantt_task` VALUES ('demo-editor-gantt-m02', 'demo-editor-gantt-001', NULL, '里程碑：V2.0 正式发布', 2, '2026-12-31', '2026-12-31', 1, 0, 'admin4', 1, 19, 1, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);
INSERT INTO `gantt_task` VALUES ('demo-editor-gantt-t01', 'demo-editor-gantt-001', NULL, 'P1 需求与设计', 3, '2026-11-02', '2026-11-13', 12, 100, 'admin4', 1, 1, 1, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);
INSERT INTO `gantt_task` VALUES ('demo-editor-gantt-t02', 'demo-editor-gantt-001', 'demo-editor-gantt-t01', '需求调研与评审', 1, '2026-11-02', '2026-11-06', 5, 100, 'admin4', 1, 2, 1, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);
INSERT INTO `gantt_task` VALUES ('demo-editor-gantt-t03', 'demo-editor-gantt-001', 'demo-editor-gantt-t01', '原型与交互设计', 1, '2026-11-05', '2026-11-10', 6, 100, 'admin4', 2, 3, 1, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);
INSERT INTO `gantt_task` VALUES ('demo-editor-gantt-t04', 'demo-editor-gantt-001', 'demo-editor-gantt-t01', '技术方案评审', 1, '2026-11-09', '2026-11-13', 5, 90, 'admin4', 1, 4, 1, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);
INSERT INTO `gantt_task` VALUES ('demo-editor-gantt-t05', 'demo-editor-gantt-001', NULL, 'P2 后端服务开发', 3, '2026-11-16', '2026-12-11', 26, 55, 'admin4', 1, 6, 1, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);
INSERT INTO `gantt_task` VALUES ('demo-editor-gantt-t06', 'demo-editor-gantt-001', 'demo-editor-gantt-t05', '权限与菜单模块', 1, '2026-11-16', '2026-11-24', 9, 100, 'admin4', 1, 7, 1, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);
INSERT INTO `gantt_task` VALUES ('demo-editor-gantt-t07', 'demo-editor-gantt-001', 'demo-editor-gantt-t05', '在线文档服务', 1, '2026-11-20', '2026-12-01', 12, 80, 'admin4', 2, 8, 1, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);
INSERT INTO `gantt_task` VALUES ('demo-editor-gantt-t08', 'demo-editor-gantt-001', 'demo-editor-gantt-t05', '甘特计划接口', 1, '2026-11-25', '2026-12-04', 10, 60, 'admin4', 1, 9, 1, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);
INSERT INTO `gantt_task` VALUES ('demo-editor-gantt-t09', 'demo-editor-gantt-001', 'demo-editor-gantt-t05', '审批引擎改造', 1, '2026-12-02', '2026-12-11', 10, 20, 'admin4', 2, 10, 1, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);
INSERT INTO `gantt_task` VALUES ('demo-editor-gantt-t10', 'demo-editor-gantt-001', NULL, 'P3 前端与联调', 3, '2026-11-23', '2026-12-22', 30, 35, 'admin4', 1, 11, 1, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);
INSERT INTO `gantt_task` VALUES ('demo-editor-gantt-t11', 'demo-editor-gantt-001', 'demo-editor-gantt-t10', '工作台改版', 1, '2026-11-23', '2026-12-02', 10, 90, 'admin4', 2, 12, 1, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);
INSERT INTO `gantt_task` VALUES ('demo-editor-gantt-t12', 'demo-editor-gantt-001', 'demo-editor-gantt-t10', '甘特组件封装', 1, '2026-12-01', '2026-12-10', 10, 45, 'admin4', 1, 13, 1, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);
INSERT INTO `gantt_task` VALUES ('demo-editor-gantt-t13', 'demo-editor-gantt-001', 'demo-editor-gantt-t10', '编辑器工具栏', 1, '2026-12-08', '2026-12-16', 9, 15, 'admin4', 2, 14, 1, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);
INSERT INTO `gantt_task` VALUES ('demo-editor-gantt-t14', 'demo-editor-gantt-001', 'demo-editor-gantt-t10', '全链路联调', 1, '2026-12-15', '2026-12-22', 8, 0, 'admin4', 1, 15, 1, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);
INSERT INTO `gantt_task` VALUES ('demo-editor-gantt-t15', 'demo-editor-gantt-001', NULL, 'P4 测试与发布', 3, '2026-12-21', '2026-12-31', 11, 0, 'admin4', 1, 16, 1, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);
INSERT INTO `gantt_task` VALUES ('demo-editor-gantt-t16', 'demo-editor-gantt-001', 'demo-editor-gantt-t15', '集成测试', 1, '2026-12-21', '2026-12-26', 6, 0, 'admin4', 2, 17, 1, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);
INSERT INTO `gantt_task` VALUES ('demo-editor-gantt-t17', 'demo-editor-gantt-001', 'demo-editor-gantt-t15', '性能与安全测试', 1, '2026-12-24', '2026-12-29', 6, 0, 'admin4', 2, 18, 1, 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);

-- ----------------------------
-- Table structure for gen_project_profile
-- ----------------------------
DROP TABLE IF EXISTS `gen_project_profile`;
CREATE TABLE `gen_project_profile`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `profile_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '预设名称',
  `database_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '默认统一数据源ID（sys_datasource.id）',
  `output_dir` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '输出目录',
  `backend_rel_path` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '后端相对路径',
  `frontend_rel_path` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '前端相对路径',
  `package_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '包名',
  `module_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '模块名',
  `parent_menu_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '上级菜单ID',
  `template` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'crud' COMMENT '生成模板（crud/backend）',
  `order_no` int NULL DEFAULT 0 COMMENT '排序码',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '代码生成 项目预设' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of gen_project_profile
-- ----------------------------

-- ----------------------------
-- Table structure for gen_record
-- ----------------------------
DROP TABLE IF EXISTS `gen_record`;
CREATE TABLE `gen_record`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `table_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '表配置ID',
  `table_name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '物理表名',
  `table_comment` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '表注释',
  `module_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '模块名',
  `package_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '包名',
  `generate_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '生成方式（DISK落盘/ZIP下载/PREVIEW预览）',
  `template` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '使用的模板',
  `file_count` int NULL DEFAULT 0 COMMENT '文件数',
  `file_list` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '文件清单（换行分隔）',
  `success` tinyint(1) NULL DEFAULT 1 COMMENT '是否成功（1成功，0失败）',
  `message` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '结果说明/失败原因',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '操作人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '生成时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_gen_record_table_id`(`table_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '代码生成记录' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of gen_record
-- ----------------------------

-- ----------------------------
-- Table structure for gen_table
-- ----------------------------
DROP TABLE IF EXISTS `gen_table`;
CREATE TABLE `gen_table`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `database_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '统一数据源ID（sys_datasource.id）',
  `table_name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '表名称',
  `if_create_table` tinyint(1) NULL DEFAULT 0 COMMENT '是否创建表（1是：目标库无此表，生成前按字段配置建表；0否）',
  `table_comment` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '表注释',
  `sub_table_name` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '关联子表的表名',
  `parent_menu_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '上级菜单ID（menu.sql 挂载位置，0为根）',
  `sub_table_fk_name` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '子表关联的外键名',
  `template` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'crud' COMMENT '使用的模板（crud 完整 / backend 仅后端）',
  `output_dir` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '/' COMMENT '输出目录',
  `backend_rel_path` varchar(300) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '后端输出相对路径（相对输出目录，空=直接输出到根）',
  `frontend_rel_path` varchar(300) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '前端输出相对路径（相对输出目录，空=根/vue）',
  `package_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '包名',
  `module_name` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '模块名',
  `order_no` int NULL DEFAULT NULL COMMENT '排序码',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '状态（1启用，0停用）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '代码生成 表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of gen_table
-- ----------------------------

-- ----------------------------
-- Table structure for gen_table_column
-- ----------------------------
DROP TABLE IF EXISTS `gen_table_column`;
CREATE TABLE `gen_table_column`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `table_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '表ID',
  `column_scope` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'main' COMMENT '字段归属：main主表/sub子表',
  `sub_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '所属子表配置ID（NULL=主表字段）',
  `column_name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '字段 名称',
  `column_comment` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '字段 注释',
  `column_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '字段 类型',
  `column_length` int NULL DEFAULT NULL COMMENT '字段 长度',
  `column_scale` int NULL DEFAULT NULL COMMENT '字段 小数点',
  `column_default` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '字段 默认值',
  `column_is_pk` tinyint(1) NULL DEFAULT NULL COMMENT '字段 是否主键',
  `column_is_nullable` tinyint(1) NULL DEFAULT NULL COMMENT '字段 是否允许为NULL',
  `ui_is_query` tinyint(1) NULL DEFAULT NULL COMMENT '界面 是否查询字段',
  `ui_query_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '界面 查询方式',
  `ui_is_edit` tinyint(1) NULL DEFAULT NULL COMMENT '界面 是否编辑字段',
  `ui_is_required` tinyint(1) NULL DEFAULT NULL COMMENT '界面 是否必填字段',
  `ui_edit_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '界面 编辑方式',
  `ui_dict_code` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '界面 字典编码（选择类控件）',
  `ui_is_list` tinyint(1) NULL DEFAULT NULL COMMENT '界面 是否列表字段',
  `order_no` int NULL DEFAULT NULL COMMENT '排序码',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '状态（1启用，0停用）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '代码生成 列' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of gen_table_column
-- ----------------------------

-- ----------------------------
-- Table structure for gen_table_sub
-- ----------------------------
DROP TABLE IF EXISTS `gen_table_sub`;
CREATE TABLE `gen_table_sub`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `table_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主表配置ID（gen_table.id）',
  `sub_table_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '子表物理表名',
  `sub_fk_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '子表关联主表的外键列',
  `sub_comment` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '子表标题（留空取物理表注释）',
  `order_no` int NULL DEFAULT 0 COMMENT '排序码（决定页面里子表的展示顺序）',
  `status` tinyint(1) NULL DEFAULT 1 COMMENT '状态（1启用，0停用）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_table_id`(`table_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '代码生成 子表配置' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of gen_table_sub
-- ----------------------------

-- ----------------------------
-- Table structure for log_ai
-- ----------------------------
DROP TABLE IF EXISTS `log_ai`;
CREATE TABLE `log_ai`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `username` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '操作人',
  `action` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '动作：chat/doc_upload/doc_text/doc_import/doc_parse/doc_reparse/doc_delete/feedback',
  `module` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '模块：ai-chat/ai-kb',
  `biz_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '业务id：sessionId/docId',
  `detail` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '详情（问题/文件名等，已截断）',
  `ip` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '客户端IP',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_log_ai_user`(`username` ASC) USING BTREE,
  INDEX `idx_log_ai_action`(`action` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '日志 AI' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of log_ai
-- ----------------------------

-- ----------------------------
-- Table structure for log_api
-- ----------------------------
DROP TABLE IF EXISTS `log_api`;
CREATE TABLE `log_api`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '雪花ID',
  `api_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '接口编码',
  `app_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '调用方应用Key（开放平台接入方，空=站内调用）',
  `trigger_type` tinyint(1) NOT NULL DEFAULT 1 COMMENT '触发方式（1手动调用，2定时采集，3测试运行）',
  `success` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否成功（0失败，1成功）',
  `cost_ms` int NULL DEFAULT NULL COMMENT '耗时（毫秒）',
  `error_msg` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '失败原因',
  `create_time` datetime NULL DEFAULT NULL COMMENT '调用时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_open_log_code_time`(`api_code` ASC, `create_time` DESC) USING BTREE,
  INDEX `idx_log_api_time`(`create_time` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '日志 接口' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of log_api
-- ----------------------------

-- ----------------------------
-- Table structure for log_job
-- ----------------------------
DROP TABLE IF EXISTS `log_job`;
CREATE TABLE `log_job`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `job_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `job_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `instance_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '执行实例标识（IP:port:uuid）',
  `trigger_type` tinyint NOT NULL COMMENT '1定时 2手动 3重试',
  `retry_times` int NOT NULL DEFAULT 0,
  `start_time` datetime NOT NULL,
  `end_time` datetime NULL DEFAULT NULL,
  `duration_ms` bigint NULL DEFAULT NULL,
  `status` tinyint NOT NULL COMMENT '0运行中 1成功 2失败 3超时 4跳过(未抢到锁)',
  `error_msg` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '错误摘要 + 堆栈（截断 2000 字）',
  `create_time` datetime NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_log_job_time`(`job_code` ASC, `start_time` ASC) USING BTREE,
  INDEX `idx_log_job_status`(`status` ASC, `start_time` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '日志 统一任务调度' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of log_job
-- ----------------------------
INSERT INTO `log_job` VALUES ('2126102382105006082', '2026112104000000101', 'aiQuotaClean', 'host:14616@LieYing:78e49664', 1, 0, '2026-11-27 07:54:44', '2026-11-27 07:54:44', 14, 1, NULL, '2026-11-27 07:54:44');

-- ----------------------------
-- Table structure for log_login
-- ----------------------------
DROP TABLE IF EXISTS `log_login`;
CREATE TABLE `log_login`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `user_name` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '用户名',
  `login_time` datetime NULL DEFAULT NULL COMMENT '登录时间',
  `ip_address` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '登录IP地址',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '登录状态(0失败1成功)',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '描述信息',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_log_login_user_time`(`user_name` ASC, `login_time` ASC) USING BTREE,
  INDEX `idx_log_login_status_time`(`status` ASC, `login_time` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '日志 登录' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of log_login
-- ----------------------------
INSERT INTO `log_login` VALUES ('2108835700995158018', 'admin4', '2026-10-10 16:23:06', '127.0.0.1', 0, '用户名或密码错误');
INSERT INTO `log_login` VALUES ('2108835733970776066', 'admin4', '2026-10-10 16:23:14', '127.0.0.1', 1, '登录成功');

-- ----------------------------
-- Table structure for log_operation
-- ----------------------------
DROP TABLE IF EXISTS `log_operation`;
CREATE TABLE `log_operation`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `user_name` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '操作用户',
  `module` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '模块',
  `ip_address` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'IP地址',
  `operation_time` datetime NULL DEFAULT NULL COMMENT '操作时间',
  `operation_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '操作类型（如：新增、修改、删除等）',
  `request_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '请求URL',
  `request_params` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '请求参数',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '操作状态(0失败1成功)',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '操作描述',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_log_operation_user_time`(`user_name` ASC, `operation_time` ASC) USING BTREE,
  INDEX `idx_log_operation_time`(`operation_time` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '日志 操作' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of log_operation
-- ----------------------------
INSERT INTO `log_operation` VALUES ('2108833365971578881', 'admin4', 'system', '127.0.0.1', '2026-10-10 16:13:49', '列表', '/system/config/list', 'configName=&configDescription=& body=[{\"configDescription\":\"\",\"configKey\":null,\"configName\":\"\",\"configType\":null,\"configValue\":null,\"createBy\":null,\"createTime\":null,\"delFlag\":null,\"id\":null,\"orderNo\":null,\"status\":null,\"updateBy\":null,\"updateTime\":null},1,10]', 1, '操作成功!');
INSERT INTO `log_operation` VALUES ('2108834599067594754', 'admin4', 'system', '127.0.0.1', '2026-10-10 16:18:43', '列表', '/system/config/list', 'configName=&configDescription=& body=[{\"configDescription\":\"\",\"configKey\":null,\"configName\":\"\",\"configType\":null,\"configValue\":null,\"createBy\":null,\"createTime\":null,\"delFlag\":null,\"id\":null,\"orderNo\":null,\"status\":null,\"updateBy\":null,\"updateTime\":null},1,10]', 1, '操作成功!');

-- ----------------------------
-- Table structure for md_dept
-- ----------------------------
DROP TABLE IF EXISTS `md_dept`;
CREATE TABLE `md_dept`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '部门ID',
  `dept_code` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '部门编码',
  `parent_dept_code` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '父部门编码',
  `dept_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '部门名称',
  `is_leaf` tinyint(1) NULL DEFAULT NULL COMMENT '是否叶子节点（1是，0不是）',
  `order_no` int NULL DEFAULT NULL COMMENT '排序码',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '状态（1启用，0停用）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `leader_user` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '部门负责人（sys_account.user_name 登录名，可空）',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '主数据 部门' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of md_dept
-- ----------------------------
INSERT INTO `md_dept` VALUES ('1995995435964747777', 'XC001', NULL, '萱晨集团', NULL, 1, 1, 0, 'admin', '2025-12-03 07:16:10', NULL, NULL, NULL);
INSERT INTO `md_dept` VALUES ('1995995478822146050', 'XC001001', 'XC001', '萱晨软件', NULL, 1, 1, 0, 'admin', '2025-12-03 07:16:21', NULL, NULL, NULL);
INSERT INTO `md_dept` VALUES ('1995995543003385857', 'XC001002', 'XC001', '萱晨硬件', NULL, 2, 1, 0, 'admin', '2025-12-03 07:16:36', NULL, NULL, NULL);
INSERT INTO `md_dept` VALUES ('1995995637148733441', 'XC001001001', 'XC001001', '销售部', NULL, 1, 1, 0, 'admin', '2025-12-03 07:16:58', NULL, NULL, NULL);
INSERT INTO `md_dept` VALUES ('1995995682933755905', 'XC001001002', 'XC001001', '工程部', NULL, 2, 1, 0, 'admin', '2025-12-03 07:17:09', NULL, NULL, NULL);
INSERT INTO `md_dept` VALUES ('1995995738382454786', 'XC001001003', 'XC001001', '技术部', NULL, NULL, 1, 0, 'admin', '2025-12-03 07:17:23', NULL, NULL, NULL);
INSERT INTO `md_dept` VALUES ('1995995777896992769', 'XC001001004', 'XC001001', '研发部', NULL, 4, 1, 0, 'admin', '2025-12-03 07:17:32', NULL, NULL, NULL);
INSERT INTO `md_dept` VALUES ('1995995817906458625', 'XC001001005', 'XC001001', '宣传部', NULL, NULL, 1, 0, 'admin', '2025-12-03 07:17:41', NULL, NULL, NULL);
INSERT INTO `md_dept` VALUES ('1995995900093845506', 'XC001002001', 'XC001002', '销售部', NULL, 1, 1, 0, 'admin', '2025-12-03 07:18:01', NULL, NULL, NULL);
INSERT INTO `md_dept` VALUES ('1995995938803077122', 'XC001002002', 'XC001002', '工程部', NULL, 2, 1, 0, 'admin', '2025-12-03 07:18:10', NULL, NULL, NULL);
INSERT INTO `md_dept` VALUES ('1995995976459538433', 'XC001002003', 'XC001002', '技术部', NULL, 3, 1, 0, 'admin', '2025-12-03 07:18:19', NULL, NULL, NULL);
INSERT INTO `md_dept` VALUES ('1995996035045576705', 'XC001002004', 'XC001002', '研发部', NULL, 4, 1, 0, 'admin', '2025-12-03 07:18:33', NULL, NULL, NULL);
INSERT INTO `md_dept` VALUES ('1995996075965206530', 'XC001002005', 'XC001002', '宣传部', NULL, 5, 1, 0, 'admin', '2025-12-03 07:18:43', NULL, NULL, NULL);

-- ----------------------------
-- Table structure for md_person
-- ----------------------------
DROP TABLE IF EXISTS `md_person`;
CREATE TABLE `md_person`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `real_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '真实姓名',
  `id_card` char(18) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '身份证号',
  `birthday` date NULL DEFAULT NULL COMMENT '出生日期',
  `nation` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '民族',
  `address` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '户籍 / 常住地址',
  `native_place` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '籍贯',
  `gender` tinyint NULL DEFAULT NULL COMMENT '性别：1男2女',
  `marital_status` tinyint NULL DEFAULT NULL COMMENT '婚姻状况：1未婚2已婚3离异4丧偶',
  `education` tinyint NULL DEFAULT NULL COMMENT '学历:1小学2初中3高中4大专5本科6研究生',
  `person_code` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '人员编码',
  `photo` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '人员照片',
  `mobile` varchar(11) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '手机号（档案联系方式）',
  `emergency_contact` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '紧急联系人',
  `emergency_phone` varchar(11) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '紧急联系电话',
  `email` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '邮箱（档案联系方式）',
  `entry_date` date NULL DEFAULT NULL COMMENT '入职日期',
  `leave_date` date NULL DEFAULT NULL COMMENT '离职日期',
  `person_type` tinyint NULL DEFAULT NULL COMMENT '人员类型：1正式员工2外协3临时人员',
  `order_no` int NULL DEFAULT NULL COMMENT '排序码',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '状态（1在职2试用3离职4退休）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '主数据 人员' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of md_person
-- ----------------------------
INSERT INTO `md_person` VALUES ('2111585397828644865', '张三', '', NULL, '', '', '', 1, NULL, NULL, 'GH0001', NULL, '18931540689', '', '', 'admin@xuanchen.com', '2008-08-08', NULL, 1, NULL, 1, 0, 'admin4', '2026-10-18 06:29:25', 'admin4', '2026-10-18 06:29:25');
INSERT INTO `md_person` VALUES ('2111585678603743233', '李四', '', NULL, '', '', '', 1, NULL, NULL, 'GH0004', NULL, '18931548689', '', '', 'admin4@xuanchen.com', '2008-09-09', NULL, 1, NULL, 1, 0, 'admin4', '2026-10-18 06:30:32', 'admin4', '2026-10-18 06:30:32');
INSERT INTO `md_person` VALUES ('2111586696175448065', '王五', '', NULL, '', '', '', 1, NULL, NULL, 'GH0002', NULL, '18931541689', '', '', 'test01@xuanchen.com', '2026-10-18', NULL, 1, NULL, 1, 0, 'admin4', '2026-10-18 06:34:34', 'admin4', '2026-10-18 06:34:34');
INSERT INTO `md_person` VALUES ('2111586977894264834', '赵六', '', NULL, '', '', '', 1, NULL, NULL, 'GH0003', NULL, '18931542689', '', '', 'test02@xuanchen.com', '2026-10-18', NULL, 1, NULL, 1, 0, 'admin4', '2026-10-18 06:35:42', 'admin4', '2026-10-18 06:42:57');
INSERT INTO `md_person` VALUES ('2111587377011650562', '孙七', '', NULL, '', '', '', 1, NULL, NULL, 'GH0004', NULL, '18931543689', '', '', 'test03@xuanchen.com', '2026-10-18', NULL, 1, NULL, 1, 0, 'admin4', '2026-10-18 06:37:17', 'admin4', '2026-10-18 06:43:03');
INSERT INTO `md_person` VALUES ('2111587659510607873', '周八', '', NULL, '', '', '', 1, NULL, NULL, 'GH0005', NULL, '18931544689', '', '', 'test04@xuanchen.com', '2026-10-18', NULL, 1, NULL, 1, 0, 'admin4', '2026-10-18 06:38:24', 'admin4', '2026-10-18 06:43:11');
INSERT INTO `md_person` VALUES ('2111587929095303170', '吴九', '', NULL, '', '', '', 1, NULL, NULL, 'GH0006', NULL, '18931545689', '', '', 'test05@xuanchen.com', '2026-10-18', NULL, 1, NULL, 1, 0, 'admin4', '2026-10-18 06:39:28', 'admin4', '2026-10-18 06:43:33');
INSERT INTO `md_person` VALUES ('2111588170670436353', '郑十', '', NULL, '', '', '', 1, NULL, NULL, 'GH0007', NULL, '18931546689', '', '', 'test06@xuanchen.com', '2026-10-18', NULL, 1, NULL, 1, 0, 'admin4', '2026-10-18 06:40:26', 'admin4', '2026-10-18 06:43:29');

-- ----------------------------
-- Table structure for md_person_dept
-- ----------------------------
DROP TABLE IF EXISTS `md_person_dept`;
CREATE TABLE `md_person_dept`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `person_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '人员ID',
  `dept_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '部门ID',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '主数据 人员 部门 关系表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of md_person_dept
-- ----------------------------
INSERT INTO `md_person_dept` VALUES ('2111585397887365122', '2111585397828644865', 'XC001');
INSERT INTO `md_person_dept` VALUES ('2111585678633103362', '2111585678603743233', 'XC001');
INSERT INTO `md_person_dept` VALUES ('2111586696204808193', '2111586696175448065', 'XC001001');
INSERT INTO `md_person_dept` VALUES ('2111588804555599873', '2111586977894264834', 'XC001002');
INSERT INTO `md_person_dept` VALUES ('2111588830010830850', '2111587377011650562', 'XC001001');
INSERT INTO `md_person_dept` VALUES ('2111588864815165442', '2111587659510607873', 'XC001002');
INSERT INTO `md_person_dept` VALUES ('2111588938030936066', '2111588170670436353', 'XC001001');
INSERT INTO `md_person_dept` VALUES ('2111588955273719809', '2111587929095303170', 'XC001002');

-- ----------------------------
-- Table structure for md_person_post
-- ----------------------------
DROP TABLE IF EXISTS `md_person_post`;
CREATE TABLE `md_person_post`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `person_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '人员ID',
  `post_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '岗位ID',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '主数据 人员 岗位 关系表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of md_person_post
-- ----------------------------
INSERT INTO `md_person_post` VALUES ('2111585397916725249', '2111585397828644865', '2010855310054043650');
INSERT INTO `md_person_post` VALUES ('2111585678662463489', '2111585678603743233', '2010855310054043650');
INSERT INTO `md_person_post` VALUES ('2111586696263528450', '2111586696175448065', '2010976279695364098');
INSERT INTO `md_person_post` VALUES ('2111588804555599874', '2111586977894264834', '2010976013071847425');
INSERT INTO `md_person_post` VALUES ('2111588830040190977', '2111587377011650562', '2010976013071847425');
INSERT INTO `md_person_post` VALUES ('2111588864840331266', '2111587659510607873', '2010976815773552641');
INSERT INTO `md_person_post` VALUES ('2111588938060296194', '2111588170670436353', '2010976013071847425');
INSERT INTO `md_person_post` VALUES ('2111588955273719810', '2111587929095303170', '2010976815773552641');

-- ----------------------------
-- Table structure for md_post
-- ----------------------------
DROP TABLE IF EXISTS `md_post`;
CREATE TABLE `md_post`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `post_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '岗位编码',
  `post_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '岗位名称',
  `post_description` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '岗位描述',
  `order_no` int NULL DEFAULT NULL COMMENT '排序码',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '状态（1启用，0停用）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '主数据 岗位' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of md_post
-- ----------------------------
INSERT INTO `md_post` VALUES ('2010855310054043650', 'P0001', '总裁', '', 1, 1, 0, 'admin', '2026-01-13 07:24:00', NULL, NULL);
INSERT INTO `md_post` VALUES ('2010976013071847425', 'P0002', '总经理', '', 2, 1, 0, 'admin', '2026-01-13 15:23:38', NULL, NULL);
INSERT INTO `md_post` VALUES ('2010976279695364098', 'P0003', '副总经理', '', 3, 1, 0, 'admin', '2026-01-13 15:24:42', NULL, NULL);
INSERT INTO `md_post` VALUES ('2010976815773552641', 'P0004', '财务', '', 4, 1, 0, 'admin', '2026-01-13 15:26:50', NULL, NULL);

-- ----------------------------
-- Table structure for online_diagram
-- ----------------------------
DROP TABLE IF EXISTS `online_diagram`;
CREATE TABLE `online_diagram`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '雪花ID',
  `doc_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '文档名称',
  `snapshot` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '流程图快照JSON（AntV X6 graph.toJSON）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_online_dg_user`(`create_by` ASC, `update_time` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '在线文档-流程图架构图' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of online_diagram
-- ----------------------------
INSERT INTO `online_diagram` VALUES ('2116892323139547137', '流程图-测试001', '{\"cells\":[{\"shape\":\"flow-edge\",\"zIndex\":0,\"labels\":[{\"attrs\":{\"labelBody\":{\"fill\":\"#fff\",\"stroke\":\"#D8DCE6\",\"strokeWidth\":1,\"rx\":3,\"ry\":3},\"labelText\":{\"fill\":\"#4E5969\",\"fontSize\":11}}}],\"id\":\"0c3c36f5-db6c-4e65-826a-a7c0964d3b1c\",\"source\":{\"cell\":\"c3e16d50-9b0b-4e4a-a7f5-eede3add21bb\",\"port\":\"8524fe3e-0c18-44df-9f4c-b773ae3ea588\"},\"target\":{\"cell\":\"788ebf24-2691-4525-a005-121a1c9ebda5\",\"port\":\"0a9605d1-079e-4ef3-9f77-87c5bb3d4caa\"}},{\"shape\":\"flow-edge\",\"zIndex\":0,\"labels\":[{\"attrs\":{\"labelBody\":{\"fill\":\"#fff\",\"stroke\":\"#D8DCE6\",\"strokeWidth\":1,\"rx\":3,\"ry\":3},\"labelText\":{\"fill\":\"#4E5969\",\"fontSize\":11}}}],\"id\":\"667437d7-682b-411a-ae6b-9811f511f5dc\",\"source\":{\"cell\":\"788ebf24-2691-4525-a005-121a1c9ebda5\",\"port\":\"3e1e71a2-31d7-47c9-bfe6-f5e36a2ee8f2\"},\"target\":{\"cell\":\"d3be4f38-bfe7-4c85-bf24-c78dc4528d48\",\"port\":\"6b5fbe04-4375-4f9a-8baf-161144e6ea86\"}},{\"shape\":\"flow-edge\",\"zIndex\":0,\"labels\":[{\"attrs\":{\"labelBody\":{\"fill\":\"#fff\",\"stroke\":\"#D8DCE6\",\"strokeWidth\":1,\"rx\":3,\"ry\":3},\"labelText\":{\"fill\":\"#4E5969\",\"fontSize\":11}}}],\"id\":\"f9f11e76-7a42-4b21-bdd7-f724630a75f5\",\"source\":{\"cell\":\"d3be4f38-bfe7-4c85-bf24-c78dc4528d48\",\"port\":\"c7bfb63d-ec55-4db9-8bc7-107dc59572b1\"},\"target\":{\"cell\":\"7dc6da11-ebbe-4197-8360-ef4a6dbad011\",\"port\":\"0a9605d1-079e-4ef3-9f77-87c5bb3d4caa\"}},{\"shape\":\"flow-edge\",\"zIndex\":0,\"labels\":[{\"attrs\":{\"labelBody\":{\"fill\":\"#fff\",\"stroke\":\"#D8DCE6\",\"strokeWidth\":1,\"rx\":3,\"ry\":3},\"labelText\":{\"fill\":\"#4E5969\",\"fontSize\":11}}}],\"id\":\"03de9e89-aa84-4b03-8245-65ef422c91c5\",\"source\":{\"cell\":\"7dc6da11-ebbe-4197-8360-ef4a6dbad011\",\"port\":\"3e1e71a2-31d7-47c9-bfe6-f5e36a2ee8f2\"},\"target\":{\"cell\":\"ff7f5ee1-69cb-4d9f-ba13-1ac1ef15e6c7\",\"port\":\"39fdbf08-1849-4267-8c03-ed15335c66b1\"}},{\"position\":{\"x\":-490,\"y\":-140},\"size\":{\"width\":72,\"height\":40},\"visible\":true,\"shape\":\"flow-start\",\"ports\":{\"groups\":{\"top\":{\"position\":\"top\",\"attrs\":{\"circle\":{\"r\":4,\"magnet\":true,\"stroke\":\"#5F95FF\",\"strokeWidth\":1,\"fill\":\"#fff\",\"style\":{\"visibility\":\"hidden\"}}}},\"right\":{\"position\":\"right\",\"attrs\":{\"circle\":{\"r\":4,\"magnet\":true,\"stroke\":\"#5F95FF\",\"strokeWidth\":1,\"fill\":\"#fff\",\"style\":{\"visibility\":\"hidden\"}}}},\"bottom\":{\"position\":\"bottom\",\"attrs\":{\"circle\":{\"r\":4,\"magnet\":true,\"stroke\":\"#5F95FF\",\"strokeWidth\":1,\"fill\":\"#fff\",\"style\":{\"visibility\":\"hidden\"}}}},\"left\":{\"position\":\"left\",\"attrs\":{\"circle\":{\"r\":4,\"magnet\":true,\"stroke\":\"#5F95FF\",\"strokeWidth\":1,\"fill\":\"#fff\",\"style\":{\"visibility\":\"hidden\"}}}}},\"items\":[{\"group\":\"top\",\"id\":\"268541b6-fd88-489e-92f0-233340784d60\"},{\"group\":\"right\",\"id\":\"8524fe3e-0c18-44df-9f4c-b773ae3ea588\"},{\"group\":\"bottom\",\"id\":\"5270038f-addf-4a5d-b84c-8970d28f8724\"},{\"group\":\"left\",\"id\":\"3d37bd80-72d1-4ed4-a902-11dcaac9cb2a\"}]},\"id\":\"c3e16d50-9b0b-4e4a-a7f5-eede3add21bb\",\"zIndex\":1},{\"position\":{\"x\":120,\"y\":-140},\"size\":{\"width\":72,\"height\":40},\"visible\":true,\"shape\":\"flow-end\",\"ports\":{\"groups\":{\"top\":{\"position\":\"top\",\"attrs\":{\"circle\":{\"r\":4,\"magnet\":true,\"stroke\":\"#5F95FF\",\"strokeWidth\":1,\"fill\":\"#fff\",\"style\":{\"visibility\":\"hidden\"}}}},\"right\":{\"position\":\"right\",\"attrs\":{\"circle\":{\"r\":4,\"magnet\":true,\"stroke\":\"#5F95FF\",\"strokeWidth\":1,\"fill\":\"#fff\",\"style\":{\"visibility\":\"hidden\"}}}},\"bottom\":{\"position\":\"bottom\",\"attrs\":{\"circle\":{\"r\":4,\"magnet\":true,\"stroke\":\"#5F95FF\",\"strokeWidth\":1,\"fill\":\"#fff\",\"style\":{\"visibility\":\"hidden\"}}}},\"left\":{\"position\":\"left\",\"attrs\":{\"circle\":{\"r\":4,\"magnet\":true,\"stroke\":\"#5F95FF\",\"strokeWidth\":1,\"fill\":\"#fff\",\"style\":{\"visibility\":\"hidden\"}}}}},\"items\":[{\"group\":\"top\",\"id\":\"59aff425-1c42-425f-b053-560b3adb0b09\"},{\"group\":\"right\",\"id\":\"405a07ac-167f-40a9-89b8-8aa26af532e0\"},{\"group\":\"bottom\",\"id\":\"40d708a5-f409-4d13-b420-4217a347c287\"},{\"group\":\"left\",\"id\":\"39fdbf08-1849-4267-8c03-ed15335c66b1\"}]},\"id\":\"ff7f5ee1-69cb-4d9f-ba13-1ac1ef15e6c7\",\"zIndex\":2},{\"position\":{\"x\":-340,\"y\":-140},\"size\":{\"width\":84,\"height\":40},\"visible\":true,\"shape\":\"flow-process\",\"ports\":{\"groups\":{\"top\":{\"position\":\"top\",\"attrs\":{\"circle\":{\"r\":4,\"magnet\":true,\"stroke\":\"#5F95FF\",\"strokeWidth\":1,\"fill\":\"#fff\",\"style\":{\"visibility\":\"hidden\"}}}},\"right\":{\"position\":\"right\",\"attrs\":{\"circle\":{\"r\":4,\"magnet\":true,\"stroke\":\"#5F95FF\",\"strokeWidth\":1,\"fill\":\"#fff\",\"style\":{\"visibility\":\"hidden\"}}}},\"bottom\":{\"position\":\"bottom\",\"attrs\":{\"circle\":{\"r\":4,\"magnet\":true,\"stroke\":\"#5F95FF\",\"strokeWidth\":1,\"fill\":\"#fff\",\"style\":{\"visibility\":\"hidden\"}}}},\"left\":{\"position\":\"left\",\"attrs\":{\"circle\":{\"r\":4,\"magnet\":true,\"stroke\":\"#5F95FF\",\"strokeWidth\":1,\"fill\":\"#fff\",\"style\":{\"visibility\":\"hidden\"}}}}},\"items\":[{\"group\":\"top\",\"id\":\"368d0072-1fcc-4372-a534-0229c09bc527\"},{\"group\":\"right\",\"id\":\"3e1e71a2-31d7-47c9-bfe6-f5e36a2ee8f2\"},{\"group\":\"bottom\",\"id\":\"84ee1d0d-fbfa-4eb6-98b6-57d277b9b3d2\"},{\"group\":\"left\",\"id\":\"0a9605d1-079e-4ef3-9f77-87c5bb3d4caa\"}]},\"id\":\"788ebf24-2691-4525-a005-121a1c9ebda5\",\"zIndex\":3},{\"position\":{\"x\":-190,\"y\":-147},\"size\":{\"width\":88,\"height\":54},\"visible\":true,\"shape\":\"flow-decision\",\"ports\":{\"groups\":{\"top\":{\"position\":\"top\",\"attrs\":{\"circle\":{\"r\":4,\"magnet\":true,\"stroke\":\"#5F95FF\",\"strokeWidth\":1,\"fill\":\"#fff\",\"style\":{\"visibility\":\"hidden\"}}}},\"right\":{\"position\":\"right\",\"attrs\":{\"circle\":{\"r\":4,\"magnet\":true,\"stroke\":\"#5F95FF\",\"strokeWidth\":1,\"fill\":\"#fff\",\"style\":{\"visibility\":\"hidden\"}}}},\"bottom\":{\"position\":\"bottom\",\"attrs\":{\"circle\":{\"r\":4,\"magnet\":true,\"stroke\":\"#5F95FF\",\"strokeWidth\":1,\"fill\":\"#fff\",\"style\":{\"visibility\":\"hidden\"}}}},\"left\":{\"position\":\"left\",\"attrs\":{\"circle\":{\"r\":4,\"magnet\":true,\"stroke\":\"#5F95FF\",\"strokeWidth\":1,\"fill\":\"#fff\",\"style\":{\"visibility\":\"hidden\"}}}}},\"items\":[{\"group\":\"top\",\"id\":\"24e7fde2-89c4-4589-9e03-5fa5824e2dd8\"},{\"group\":\"right\",\"id\":\"c7bfb63d-ec55-4db9-8bc7-107dc59572b1\"},{\"group\":\"bottom\",\"id\":\"0d4d2596-d3c8-4d4b-9291-59a7b6b89479\"},{\"group\":\"left\",\"id\":\"6b5fbe04-4375-4f9a-8baf-161144e6ea86\"}]},\"id\":\"d3be4f38-bfe7-4c85-bf24-c78dc4528d48\",\"zIndex\":4},{\"position\":{\"x\":-35,\"y\":-140},\"size\":{\"width\":84,\"height\":40},\"visible\":true,\"shape\":\"flow-process\",\"ports\":{\"groups\":{\"top\":{\"position\":\"top\",\"attrs\":{\"circle\":{\"r\":4,\"magnet\":true,\"stroke\":\"#5F95FF\",\"strokeWidth\":1,\"fill\":\"#fff\",\"style\":{\"visibility\":\"hidden\"}}}},\"right\":{\"position\":\"right\",\"attrs\":{\"circle\":{\"r\":4,\"magnet\":true,\"stroke\":\"#5F95FF\",\"strokeWidth\":1,\"fill\":\"#fff\",\"style\":{\"visibility\":\"hidden\"}}}},\"bottom\":{\"position\":\"bottom\",\"attrs\":{\"circle\":{\"r\":4,\"magnet\":true,\"stroke\":\"#5F95FF\",\"strokeWidth\":1,\"fill\":\"#fff\",\"style\":{\"visibility\":\"hidden\"}}}},\"left\":{\"position\":\"left\",\"attrs\":{\"circle\":{\"r\":4,\"magnet\":true,\"stroke\":\"#5F95FF\",\"strokeWidth\":1,\"fill\":\"#fff\",\"style\":{\"visibility\":\"hidden\"}}}}},\"items\":[{\"group\":\"top\",\"id\":\"368d0072-1fcc-4372-a534-0229c09bc527\"},{\"group\":\"right\",\"id\":\"3e1e71a2-31d7-47c9-bfe6-f5e36a2ee8f2\"},{\"group\":\"bottom\",\"id\":\"84ee1d0d-fbfa-4eb6-98b6-57d277b9b3d2\"},{\"group\":\"left\",\"id\":\"0a9605d1-079e-4ef3-9f77-87c5bb3d4caa\"}]},\"id\":\"7dc6da11-ebbe-4197-8360-ef4a6dbad011\",\"zIndex\":5}]}', 0, 'admin4', '2026-11-01 21:57:14', 'admin4', '2026-11-01 22:00:00');
INSERT INTO `online_diagram` VALUES ('demo-editor-diagram-001', '示例：采购审批业务流程图', '{\"cells\":[{\"id\":\"lane-a\",\"shape\":\"arch-container\",\"zIndex\":0,\"position\":{\"x\":20,\"y\":30},\"size\":{\"width\":230,\"height\":470},\"attrs\":{\"label\":{\"text\":\"申请人\"}}},{\"id\":\"lane-b\",\"shape\":\"arch-container\",\"zIndex\":0,\"position\":{\"x\":265,\"y\":30},\"size\":{\"width\":335,\"height\":470},\"attrs\":{\"label\":{\"text\":\"审批流转\"}}},{\"id\":\"lane-c\",\"shape\":\"arch-container\",\"zIndex\":0,\"position\":{\"x\":615,\"y\":30},\"size\":{\"width\":345,\"height\":470},\"attrs\":{\"label\":{\"text\":\"财务与归档\"}}},{\"id\":\"n01\",\"shape\":\"flow-start\",\"zIndex\":2,\"visible\":true,\"position\":{\"x\":45,\"y\":210},\"size\":{\"width\":80,\"height\":40},\"attrs\":{\"label\":{\"text\":\"发起申请\",\"fontSize\":12,\"fill\":\"#333\"}}},{\"id\":\"n02\",\"shape\":\"flow-process\",\"zIndex\":2,\"visible\":true,\"position\":{\"x\":35,\"y\":285},\"size\":{\"width\":100,\"height\":46},\"attrs\":{\"label\":{\"text\":\"填写申请单\",\"fontSize\":12,\"fill\":\"#333\"}}},{\"id\":\"n03\",\"shape\":\"flow-document\",\"zIndex\":2,\"visible\":true,\"position\":{\"x\":35,\"y\":370},\"size\":{\"width\":100,\"height\":50},\"attrs\":{\"label\":{\"text\":\"上传附件\",\"fontSize\":12,\"fill\":\"#333\"}}},{\"id\":\"n04\",\"shape\":\"flow-note\",\"zIndex\":2,\"visible\":true,\"position\":{\"x\":25,\"y\":445},\"size\":{\"width\":190,\"height\":44},\"attrs\":{\"label\":{\"text\":\"金额≥5000 需比价单\",\"fontSize\":12,\"fill\":\"#333\"}}},{\"id\":\"n17\",\"shape\":\"flow-prepare\",\"zIndex\":2,\"visible\":true,\"position\":{\"x\":285,\"y\":400},\"size\":{\"width\":100,\"height\":46},\"attrs\":{\"label\":{\"text\":\"需求确认\",\"fontSize\":12,\"fill\":\"#333\"}}},{\"id\":\"n05\",\"shape\":\"flow-decision\",\"zIndex\":2,\"visible\":true,\"position\":{\"x\":285,\"y\":105},\"size\":{\"width\":120,\"height\":62},\"attrs\":{\"label\":{\"text\":\"金额是否超标\",\"fontSize\":12,\"fill\":\"#333\"}}},{\"id\":\"n06\",\"shape\":\"flow-process\",\"zIndex\":2,\"visible\":true,\"position\":{\"x\":450,\"y\":70},\"size\":{\"width\":110,\"height\":46},\"attrs\":{\"label\":{\"text\":\"部门经理审批\",\"fontSize\":12,\"fill\":\"#333\"}}},{\"id\":\"n07\",\"shape\":\"flow-process\",\"zIndex\":2,\"visible\":true,\"position\":{\"x\":450,\"y\":170},\"size\":{\"width\":110,\"height\":46},\"attrs\":{\"label\":{\"text\":\"直属主管审批\",\"fontSize\":12,\"fill\":\"#333\"}}},{\"id\":\"n08\",\"shape\":\"flow-gateway\",\"zIndex\":2,\"visible\":true,\"position\":{\"x\":465,\"y\":270},\"size\":{\"width\":76,\"height\":60},\"attrs\":{\"label\":{\"text\":\"会签\",\"fontSize\":12,\"fill\":\"#333\"}}},{\"id\":\"n09\",\"shape\":\"flow-data\",\"zIndex\":2,\"visible\":true,\"position\":{\"x\":285,\"y\":285},\"size\":{\"width\":100,\"height\":44},\"attrs\":{\"label\":{\"text\":\"审批留痕\",\"fontSize\":12,\"fill\":\"#333\"}}},{\"id\":\"n10\",\"shape\":\"flow-decision\",\"zIndex\":2,\"visible\":true,\"position\":{\"x\":640,\"y\":165},\"size\":{\"width\":120,\"height\":62},\"attrs\":{\"label\":{\"text\":\"预算充足?\",\"fontSize\":12,\"fill\":\"#333\"}}},{\"id\":\"n11\",\"shape\":\"flow-subprocess\",\"zIndex\":2,\"visible\":true,\"position\":{\"x\":640,\"y\":70},\"size\":{\"width\":110,\"height\":46},\"attrs\":{\"label\":{\"text\":\"财务复核\",\"fontSize\":12,\"fill\":\"#333\"}}},{\"id\":\"n12\",\"shape\":\"flow-process\",\"zIndex\":2,\"visible\":true,\"position\":{\"x\":800,\"y\":70},\"size\":{\"width\":120,\"height\":46},\"attrs\":{\"label\":{\"text\":\"生成采购订单\",\"fontSize\":12,\"fill\":\"#333\"}}},{\"id\":\"n13\",\"shape\":\"flow-storage\",\"zIndex\":2,\"visible\":true,\"position\":{\"x\":800,\"y\":190},\"size\":{\"width\":120,\"height\":50},\"attrs\":{\"label\":{\"text\":\"归档文件中心\",\"fontSize\":12,\"fill\":\"#333\"}}},{\"id\":\"n14\",\"shape\":\"flow-end\",\"zIndex\":2,\"visible\":true,\"position\":{\"x\":810,\"y\":310},\"size\":{\"width\":80,\"height\":40},\"attrs\":{\"label\":{\"text\":\"流程结束\",\"fontSize\":12,\"fill\":\"#333\"}}},{\"id\":\"n15\",\"shape\":\"flow-note\",\"zIndex\":2,\"visible\":true,\"position\":{\"x\":640,\"y\":310},\"size\":{\"width\":130,\"height\":44},\"attrs\":{\"label\":{\"text\":\"驳回退回修改\",\"fontSize\":12,\"fill\":\"#333\"}}},{\"id\":\"n16\",\"shape\":\"flow-input\",\"zIndex\":2,\"visible\":true,\"position\":{\"x\":640,\"y\":400},\"size\":{\"width\":100,\"height\":44},\"attrs\":{\"label\":{\"text\":\"预算数据\",\"fontSize\":12,\"fill\":\"#333\"}}},{\"id\":\"e01\",\"shape\":\"flow-edge\",\"zIndex\":1,\"source\":{\"cell\":\"n01\"},\"target\":{\"cell\":\"n02\"},\"router\":{\"name\":\"orth\"},\"connector\":{\"name\":\"rounded\",\"args\":{\"radius\":8}},\"attrs\":{\"line\":{\"stroke\":\"#A2B1C6\",\"strokeWidth\":1.5,\"targetMarker\":{\"name\":\"block\",\"width\":10,\"height\":6}}},\"labels\":[]},{\"id\":\"e02\",\"shape\":\"flow-edge\",\"zIndex\":1,\"source\":{\"cell\":\"n02\"},\"target\":{\"cell\":\"n03\"},\"router\":{\"name\":\"orth\"},\"connector\":{\"name\":\"rounded\",\"args\":{\"radius\":8}},\"attrs\":{\"line\":{\"stroke\":\"#A2B1C6\",\"strokeWidth\":1.5,\"targetMarker\":{\"name\":\"block\",\"width\":10,\"height\":6}}},\"labels\":[{\"attrs\":{\"labelBody\":{\"fill\":\"#fff\",\"stroke\":\"#D8DCE6\",\"strokeWidth\":1,\"rx\":3,\"ry\":3},\"labelText\":{\"fill\":\"#4E5969\",\"fontSize\":11,\"text\":\"附件\"}}}]},{\"id\":\"e03\",\"shape\":\"flow-edge\",\"zIndex\":1,\"source\":{\"cell\":\"n03\"},\"target\":{\"cell\":\"n05\"},\"router\":{\"name\":\"orth\"},\"connector\":{\"name\":\"rounded\",\"args\":{\"radius\":8}},\"attrs\":{\"line\":{\"stroke\":\"#A2B1C6\",\"strokeWidth\":1.5,\"targetMarker\":{\"name\":\"block\",\"width\":10,\"height\":6}}},\"labels\":[{\"attrs\":{\"labelBody\":{\"fill\":\"#fff\",\"stroke\":\"#D8DCE6\",\"strokeWidth\":1,\"rx\":3,\"ry\":3},\"labelText\":{\"fill\":\"#4E5969\",\"fontSize\":11,\"text\":\"提交\"}}}]},{\"id\":\"e04\",\"shape\":\"flow-edge\",\"zIndex\":1,\"source\":{\"cell\":\"n17\"},\"target\":{\"cell\":\"n02\"},\"router\":{\"name\":\"orth\"},\"connector\":{\"name\":\"rounded\",\"args\":{\"radius\":8}},\"attrs\":{\"line\":{\"stroke\":\"#A2B1C6\",\"strokeWidth\":1.5,\"targetMarker\":{\"name\":\"block\",\"width\":10,\"height\":6}}},\"labels\":[{\"attrs\":{\"labelBody\":{\"fill\":\"#fff\",\"stroke\":\"#D8DCE6\",\"strokeWidth\":1,\"rx\":3,\"ry\":3},\"labelText\":{\"fill\":\"#4E5969\",\"fontSize\":11,\"text\":\"确认\"}}}]},{\"id\":\"e05\",\"shape\":\"flow-edge\",\"zIndex\":1,\"source\":{\"cell\":\"n05\"},\"target\":{\"cell\":\"n06\"},\"router\":{\"name\":\"orth\"},\"connector\":{\"name\":\"rounded\",\"args\":{\"radius\":8}},\"attrs\":{\"line\":{\"stroke\":\"#A2B1C6\",\"strokeWidth\":1.5,\"targetMarker\":{\"name\":\"block\",\"width\":10,\"height\":6}}},\"labels\":[{\"attrs\":{\"labelBody\":{\"fill\":\"#fff\",\"stroke\":\"#D8DCE6\",\"strokeWidth\":1,\"rx\":3,\"ry\":3},\"labelText\":{\"fill\":\"#4E5969\",\"fontSize\":11,\"text\":\"超标\"}}}]},{\"id\":\"e06\",\"shape\":\"flow-edge\",\"zIndex\":1,\"source\":{\"cell\":\"n05\"},\"target\":{\"cell\":\"n07\"},\"router\":{\"name\":\"orth\"},\"connector\":{\"name\":\"rounded\",\"args\":{\"radius\":8}},\"attrs\":{\"line\":{\"stroke\":\"#A2B1C6\",\"strokeWidth\":1.5,\"targetMarker\":{\"name\":\"block\",\"width\":10,\"height\":6}}},\"labels\":[{\"attrs\":{\"labelBody\":{\"fill\":\"#fff\",\"stroke\":\"#D8DCE6\",\"strokeWidth\":1,\"rx\":3,\"ry\":3},\"labelText\":{\"fill\":\"#4E5969\",\"fontSize\":11,\"text\":\"未超标\"}}}]},{\"id\":\"e07\",\"shape\":\"flow-edge\",\"zIndex\":1,\"source\":{\"cell\":\"n06\"},\"target\":{\"cell\":\"n08\"},\"router\":{\"name\":\"orth\"},\"connector\":{\"name\":\"rounded\",\"args\":{\"radius\":8}},\"attrs\":{\"line\":{\"stroke\":\"#A2B1C6\",\"strokeWidth\":1.5,\"targetMarker\":{\"name\":\"block\",\"width\":10,\"height\":6}}},\"labels\":[]},{\"id\":\"e08\",\"shape\":\"flow-edge\",\"zIndex\":1,\"source\":{\"cell\":\"n07\"},\"target\":{\"cell\":\"n08\"},\"router\":{\"name\":\"orth\"},\"connector\":{\"name\":\"rounded\",\"args\":{\"radius\":8}},\"attrs\":{\"line\":{\"stroke\":\"#A2B1C6\",\"strokeWidth\":1.5,\"targetMarker\":{\"name\":\"block\",\"width\":10,\"height\":6}}},\"labels\":[]},{\"id\":\"e09\",\"shape\":\"flow-edge\",\"zIndex\":1,\"source\":{\"cell\":\"n09\"},\"target\":{\"cell\":\"n08\"},\"router\":{\"name\":\"orth\"},\"connector\":{\"name\":\"rounded\",\"args\":{\"radius\":8}},\"attrs\":{\"line\":{\"stroke\":\"#A2B1C6\",\"strokeWidth\":1.5,\"targetMarker\":{\"name\":\"block\",\"width\":10,\"height\":6}}},\"labels\":[]},{\"id\":\"e10\",\"shape\":\"flow-edge\",\"zIndex\":1,\"source\":{\"cell\":\"n08\"},\"target\":{\"cell\":\"n10\"},\"router\":{\"name\":\"orth\"},\"connector\":{\"name\":\"rounded\",\"args\":{\"radius\":8}},\"attrs\":{\"line\":{\"stroke\":\"#A2B1C6\",\"strokeWidth\":1.5,\"targetMarker\":{\"name\":\"block\",\"width\":10,\"height\":6}}},\"labels\":[]},{\"id\":\"e11\",\"shape\":\"flow-edge\",\"zIndex\":1,\"source\":{\"cell\":\"n10\"},\"target\":{\"cell\":\"n11\"},\"router\":{\"name\":\"orth\"},\"connector\":{\"name\":\"rounded\",\"args\":{\"radius\":8}},\"attrs\":{\"line\":{\"stroke\":\"#A2B1C6\",\"strokeWidth\":1.5,\"targetMarker\":{\"name\":\"block\",\"width\":10,\"height\":6}}},\"labels\":[{\"attrs\":{\"labelBody\":{\"fill\":\"#fff\",\"stroke\":\"#D8DCE6\",\"strokeWidth\":1,\"rx\":3,\"ry\":3},\"labelText\":{\"fill\":\"#4E5969\",\"fontSize\":11,\"text\":\"需复核\"}}}]},{\"id\":\"e12\",\"shape\":\"flow-edge\",\"zIndex\":1,\"source\":{\"cell\":\"n11\"},\"target\":{\"cell\":\"n12\"},\"router\":{\"name\":\"orth\"},\"connector\":{\"name\":\"rounded\",\"args\":{\"radius\":8}},\"attrs\":{\"line\":{\"stroke\":\"#A2B1C6\",\"strokeWidth\":1.5,\"targetMarker\":{\"name\":\"block\",\"width\":10,\"height\":6}}},\"labels\":[]},{\"id\":\"e13\",\"shape\":\"flow-edge\",\"zIndex\":1,\"source\":{\"cell\":\"n10\"},\"target\":{\"cell\":\"n13\"},\"router\":{\"name\":\"orth\"},\"connector\":{\"name\":\"rounded\",\"args\":{\"radius\":8}},\"attrs\":{\"line\":{\"stroke\":\"#A2B1C6\",\"strokeWidth\":1.5,\"targetMarker\":{\"name\":\"block\",\"width\":10,\"height\":6}}},\"labels\":[{\"attrs\":{\"labelBody\":{\"fill\":\"#fff\",\"stroke\":\"#D8DCE6\",\"strokeWidth\":1,\"rx\":3,\"ry\":3},\"labelText\":{\"fill\":\"#4E5969\",\"fontSize\":11,\"text\":\"通过\"}}}]},{\"id\":\"e14\",\"shape\":\"flow-edge\",\"zIndex\":1,\"source\":{\"cell\":\"n12\"},\"target\":{\"cell\":\"n13\"},\"router\":{\"name\":\"orth\"},\"connector\":{\"name\":\"rounded\",\"args\":{\"radius\":8}},\"attrs\":{\"line\":{\"stroke\":\"#A2B1C6\",\"strokeWidth\":1.5,\"targetMarker\":{\"name\":\"block\",\"width\":10,\"height\":6}}},\"labels\":[]},{\"id\":\"e15\",\"shape\":\"flow-edge\",\"zIndex\":1,\"source\":{\"cell\":\"n13\"},\"target\":{\"cell\":\"n14\"},\"router\":{\"name\":\"orth\"},\"connector\":{\"name\":\"rounded\",\"args\":{\"radius\":8}},\"attrs\":{\"line\":{\"stroke\":\"#A2B1C6\",\"strokeWidth\":1.5,\"targetMarker\":{\"name\":\"block\",\"width\":10,\"height\":6}}},\"labels\":[]},{\"id\":\"e16\",\"shape\":\"flow-edge\",\"zIndex\":1,\"source\":{\"cell\":\"n10\"},\"target\":{\"cell\":\"n15\"},\"router\":{\"name\":\"orth\"},\"connector\":{\"name\":\"rounded\",\"args\":{\"radius\":8}},\"attrs\":{\"line\":{\"stroke\":\"#A2B1C6\",\"strokeWidth\":1.5,\"targetMarker\":{\"name\":\"block\",\"width\":10,\"height\":6}}},\"labels\":[{\"attrs\":{\"labelBody\":{\"fill\":\"#fff\",\"stroke\":\"#D8DCE6\",\"strokeWidth\":1,\"rx\":3,\"ry\":3},\"labelText\":{\"fill\":\"#4E5969\",\"fontSize\":11,\"text\":\"驳回\"}}}]},{\"id\":\"e17\",\"shape\":\"flow-edge\",\"zIndex\":1,\"source\":{\"cell\":\"n16\"},\"target\":{\"cell\":\"n10\"},\"router\":{\"name\":\"orth\"},\"connector\":{\"name\":\"rounded\",\"args\":{\"radius\":8}},\"attrs\":{\"line\":{\"stroke\":\"#A2B1C6\",\"strokeWidth\":1.5,\"targetMarker\":{\"name\":\"block\",\"width\":10,\"height\":6}}},\"labels\":[{\"attrs\":{\"labelBody\":{\"fill\":\"#fff\",\"stroke\":\"#D8DCE6\",\"strokeWidth\":1,\"rx\":3,\"ry\":3},\"labelText\":{\"fill\":\"#4E5969\",\"fontSize\":11,\"text\":\"校验\"}}}]}],\"diagramMeta\":{\"version\":2,\"canvas\":{\"backgroundColor\":\"#fafafa\",\"gridVisible\":true,\"gridSize\":10,\"snapline\":true},\"edge\":{\"router\":\"orth\",\"connector\":\"rounded\",\"stroke\":\"#A2B1C6\",\"strokeWidth\":1.5,\"dash\":\"\",\"sourceMarker\":\"none\",\"targetMarker\":\"block\"},\"theme\":\"classic\"}}', 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);

-- ----------------------------
-- Table structure for online_form
-- ----------------------------
DROP TABLE IF EXISTS `online_form`;
CREATE TABLE `online_form`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '雪花ID',
  `form_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '表单名称',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  `schema_json` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '表单设计JSON（字段列表：type/label/key/placeholder/required/options）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_online_form_user`(`create_by` ASC, `update_time` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '在线表单（流程审批，可被流程定义绑定）' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of online_form
-- ----------------------------
INSERT INTO `online_form` VALUES ('2116893774049964034', '在线表单-测试001', '', '{\"fields\":[{\"type\":\"input\",\"label\":\"单行输入1\",\"key\":\"input1\",\"placeholder\":\"\",\"required\":false,\"span\":6},{\"type\":\"input\",\"label\":\"单行输入2\",\"key\":\"input2\",\"placeholder\":\"\",\"required\":false,\"span\":6},{\"type\":\"input\",\"label\":\"单行输入3\",\"key\":\"input3\",\"placeholder\":\"\",\"required\":false,\"span\":6},{\"type\":\"input\",\"label\":\"单行输入4\",\"key\":\"input4\",\"placeholder\":\"\",\"required\":false,\"span\":6},{\"type\":\"textarea\",\"label\":\"多行输入\",\"key\":\"textarea5\",\"placeholder\":\"\",\"required\":false,\"span\":24},{\"type\":\"number\",\"label\":\"数字\",\"key\":\"number6\",\"placeholder\":\"\",\"required\":false,\"span\":12},{\"type\":\"date\",\"label\":\"日期\",\"key\":\"date7\",\"placeholder\":\"\",\"required\":false,\"span\":12},{\"type\":\"select\",\"label\":\"下拉选择\",\"key\":\"select8\",\"placeholder\":\"\",\"required\":false,\"span\":12,\"options\":[\"选项1\",\"选项2\",\"选项3\"]},{\"type\":\"radio\",\"label\":\"单选\",\"key\":\"radio9\",\"placeholder\":\"\",\"required\":false,\"span\":12,\"options\":[\"选项1\",\"选项2\",\"选项3\"]},{\"type\":\"checkbox\",\"label\":\"多选\",\"key\":\"checkbox10\",\"placeholder\":\"\",\"required\":false,\"span\":12,\"options\":[\"选项1\",\"选项2\",\"选项3\"]},{\"type\":\"switch\",\"label\":\"开关\",\"key\":\"switch11\",\"placeholder\":\"\",\"required\":false,\"span\":12}]}', 0, 'admin4', '2026-11-01 22:03:00', 'admin4', '2026-11-01 22:04:25');

-- ----------------------------
-- Table structure for online_mindmap
-- ----------------------------
DROP TABLE IF EXISTS `online_mindmap`;
CREATE TABLE `online_mindmap`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '雪花ID',
  `doc_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '文档名称',
  `snapshot` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '思维导图快照JSON（simple-mind-map getData）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_online_mm_user`(`create_by` ASC, `update_time` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '在线文档-思维导图' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of online_mindmap
-- ----------------------------
INSERT INTO `online_mindmap` VALUES ('2116891899250601985', '思维导图-测试001', '{\"data\":{\"text\":\"思维导图-测试001\",\"expand\":true,\"uid\":\"f5fc3025-aeab-42fd-b2df-26b9d21327ef\",\"isActive\":false},\"children\":[{\"data\":{\"text\":\"二级节点1\",\"uid\":\"4923cc83-81ec-4a97-b784-77014f68676e\",\"expand\":true,\"richText\":false,\"isActive\":false},\"children\":[{\"data\":{\"text\":\"分支主题\",\"uid\":\"912d7bc2-69cf-47e3-a6af-87c1eac02c21\",\"expand\":true,\"richText\":false,\"isActive\":false},\"children\":[{\"data\":{\"text\":\"分支主题\",\"uid\":\"d4241245-a10d-4014-848c-a3deb1dd1454\",\"expand\":true,\"richText\":false,\"isActive\":false},\"children\":[]}]},{\"data\":{\"text\":\"分支主题\",\"expand\":true,\"richText\":false,\"isActive\":false,\"uid\":\"feb54549-a79b-4346-95b5-26d9b44d75e2\"},\"children\":[{\"data\":{\"text\":\"分支主题\",\"uid\":\"108f5b6d-9b24-4d56-b63c-b49eb4c606d1\",\"expand\":true,\"richText\":false,\"isActive\":false},\"children\":[{\"data\":{\"text\":\"分支主题\",\"uid\":\"8e06c61c-1160-42da-a222-39540408dd12\",\"expand\":true,\"richText\":false,\"isActive\":false},\"children\":[]}]}]}]},{\"data\":{\"text\":\"二级节点2\",\"expand\":true,\"richText\":false,\"isActive\":false,\"uid\":\"8317841c-20df-4162-8b85-73a87bf272cb\"},\"children\":[{\"data\":{\"text\":\"分支主题\",\"uid\":\"010dec47-a04d-469f-a59e-103af85814ea\",\"expand\":true,\"richText\":false,\"isActive\":false},\"children\":[{\"data\":{\"text\":\"分支主题\",\"uid\":\"d7e70c8a-fd03-4b09-93f9-4edde82cd790\",\"expand\":true,\"richText\":false,\"isActive\":false},\"children\":[]}]},{\"data\":{\"text\":\"分支主题\",\"expand\":true,\"richText\":false,\"isActive\":false,\"uid\":\"c769f19f-9bc1-4d68-b055-187796e11b9e\"},\"children\":[{\"data\":{\"text\":\"分支主题\",\"uid\":\"b3086095-6191-4f45-abe1-af978aff2638\",\"expand\":true,\"richText\":false,\"isActive\":false},\"children\":[]}]}]}],\"smmVersion\":\"0.14.0-fix.3\"}', 0, 'admin4', '2026-11-01 21:55:33', 'admin4', '2026-11-01 21:56:39');
INSERT INTO `online_mindmap` VALUES ('demo-editor-mindmap-001', '示例：萱晨中台产品规划', '{\"version\":2,\"root\":{\"data\":{\"text\":\"萱晨中台 · 产品规划\",\"expand\":true,\"uid\":\"demo-mm-047\",\"isActive\":false,\"richText\":false},\"children\":[{\"data\":{\"text\":\"平台底座\",\"expand\":true,\"uid\":\"demo-mm-009\",\"isActive\":false,\"richText\":false},\"children\":[{\"data\":{\"text\":\"双版本后端\",\"expand\":true,\"uid\":\"demo-mm-003\",\"isActive\":false,\"richText\":false},\"children\":[{\"data\":{\"text\":\"Spring Boot 3 · JDK 17\",\"expand\":true,\"uid\":\"demo-mm-001\",\"isActive\":false,\"richText\":false},\"children\":[]},{\"data\":{\"text\":\"Spring Boot 4 · JDK 25\",\"expand\":true,\"uid\":\"demo-mm-002\",\"isActive\":false,\"richText\":false},\"children\":[]}]},{\"data\":{\"text\":\"统一鉴权与会话\",\"expand\":true,\"uid\":\"demo-mm-006\",\"isActive\":false,\"richText\":false},\"children\":[{\"data\":{\"text\":\"Shiro\",\"expand\":true,\"uid\":\"demo-mm-004\",\"isActive\":false,\"richText\":false},\"children\":[]},{\"data\":{\"text\":\"Spring Security + JWT\",\"expand\":true,\"uid\":\"demo-mm-005\",\"isActive\":false,\"richText\":false},\"children\":[]}]},{\"data\":{\"text\":\"三级缓存与分布式锁\",\"expand\":true,\"uid\":\"demo-mm-007\",\"isActive\":false,\"richText\":false},\"children\":[]},{\"data\":{\"text\":\"代码生成器\",\"expand\":true,\"uid\":\"demo-mm-008\",\"isActive\":false,\"richText\":false},\"children\":[]}]},{\"data\":{\"text\":\"协同办公\",\"expand\":true,\"uid\":\"demo-mm-019\",\"isActive\":false,\"richText\":false},\"children\":[{\"data\":{\"text\":\"在线 Office 文档\",\"expand\":true,\"uid\":\"demo-mm-012\",\"isActive\":false,\"richText\":false},\"children\":[{\"data\":{\"text\":\"Word / Excel / PPT\",\"expand\":true,\"uid\":\"demo-mm-010\",\"isActive\":false,\"richText\":false},\"children\":[]},{\"data\":{\"text\":\"ONLYOFFICE 协同\",\"expand\":true,\"uid\":\"demo-mm-011\",\"isActive\":false,\"richText\":false},\"children\":[]}]},{\"data\":{\"text\":\"思维导图编辑\",\"expand\":true,\"uid\":\"demo-mm-013\",\"isActive\":false,\"richText\":false},\"children\":[]},{\"data\":{\"text\":\"流程图编辑\",\"expand\":true,\"uid\":\"demo-mm-014\",\"isActive\":false,\"richText\":false},\"children\":[]},{\"data\":{\"text\":\"甘特计划\",\"expand\":true,\"uid\":\"demo-mm-018\",\"isActive\":false,\"richText\":false},\"children\":[{\"data\":{\"text\":\"任务排期\",\"expand\":true,\"uid\":\"demo-mm-015\",\"isActive\":false,\"richText\":false},\"children\":[]},{\"data\":{\"text\":\"依赖连线\",\"expand\":true,\"uid\":\"demo-mm-016\",\"isActive\":false,\"richText\":false},\"children\":[]},{\"data\":{\"text\":\"进度跟踪\",\"expand\":true,\"uid\":\"demo-mm-017\",\"isActive\":false,\"richText\":false},\"children\":[]}]}]},{\"data\":{\"text\":\"业务流程\",\"expand\":true,\"uid\":\"demo-mm-026\",\"isActive\":false,\"richText\":false},\"children\":[{\"data\":{\"text\":\"自研 BPM 引擎\",\"expand\":true,\"uid\":\"demo-mm-020\",\"isActive\":false,\"richText\":false},\"children\":[]},{\"data\":{\"text\":\"在线表单设计\",\"expand\":true,\"uid\":\"demo-mm-021\",\"isActive\":false,\"richText\":false},\"children\":[]},{\"data\":{\"text\":\"待办与审批\",\"expand\":true,\"uid\":\"demo-mm-025\",\"isActive\":false,\"richText\":false},\"children\":[{\"data\":{\"text\":\"待我审批\",\"expand\":true,\"uid\":\"demo-mm-022\",\"isActive\":false,\"richText\":false},\"children\":[]},{\"data\":{\"text\":\"我已审批\",\"expand\":true,\"uid\":\"demo-mm-023\",\"isActive\":false,\"richText\":false},\"children\":[]},{\"data\":{\"text\":\"委托转办\",\"expand\":true,\"uid\":\"demo-mm-024\",\"isActive\":false,\"richText\":false},\"children\":[]}]}]},{\"data\":{\"text\":\"数据能力\",\"expand\":true,\"uid\":\"demo-mm-033\",\"isActive\":false,\"richText\":false},\"children\":[{\"data\":{\"text\":\"报表模板设计\",\"expand\":true,\"uid\":\"demo-mm-027\",\"isActive\":false,\"richText\":false},\"children\":[]},{\"data\":{\"text\":\"数据集与数据源\",\"expand\":true,\"uid\":\"demo-mm-028\",\"isActive\":false,\"richText\":false},\"children\":[]},{\"data\":{\"text\":\"可视化大屏\",\"expand\":true,\"uid\":\"demo-mm-031\",\"isActive\":false,\"richText\":false},\"children\":[{\"data\":{\"text\":\"组件拖拽\",\"expand\":true,\"uid\":\"demo-mm-029\",\"isActive\":false,\"richText\":false},\"children\":[]},{\"data\":{\"text\":\"首页大屏\",\"expand\":true,\"uid\":\"demo-mm-030\",\"isActive\":false,\"richText\":false},\"children\":[]}]},{\"data\":{\"text\":\"接口服务编排\",\"expand\":true,\"uid\":\"demo-mm-032\",\"isActive\":false,\"richText\":false},\"children\":[]}]},{\"data\":{\"text\":\"文件与知识\",\"expand\":true,\"uid\":\"demo-mm-040\",\"isActive\":false,\"richText\":false},\"children\":[{\"data\":{\"text\":\"文件中心\",\"expand\":true,\"uid\":\"demo-mm-036\",\"isActive\":false,\"richText\":false},\"children\":[{\"data\":{\"text\":\"秒传与分片\",\"expand\":true,\"uid\":\"demo-mm-034\",\"isActive\":false,\"richText\":false},\"children\":[]},{\"data\":{\"text\":\"分享与配额\",\"expand\":true,\"uid\":\"demo-mm-035\",\"isActive\":false,\"richText\":false},\"children\":[]}]},{\"data\":{\"text\":\"CAD / 文本预览\",\"expand\":true,\"uid\":\"demo-mm-037\",\"isActive\":false,\"richText\":false},\"children\":[]},{\"data\":{\"text\":\"AI 知识库 RAG\",\"expand\":true,\"uid\":\"demo-mm-038\",\"isActive\":false,\"richText\":false},\"children\":[]},{\"data\":{\"text\":\"回收站\",\"expand\":true,\"uid\":\"demo-mm-039\",\"isActive\":false,\"richText\":false},\"children\":[]}]},{\"data\":{\"text\":\"安全与运维\",\"expand\":true,\"uid\":\"demo-mm-046\",\"isActive\":false,\"richText\":false},\"children\":[{\"data\":{\"text\":\"菜单级动态路由\",\"expand\":true,\"uid\":\"demo-mm-041\",\"isActive\":false,\"richText\":false},\"children\":[]},{\"data\":{\"text\":\"接口级鉴权\",\"expand\":true,\"uid\":\"demo-mm-042\",\"isActive\":false,\"richText\":false},\"children\":[]},{\"data\":{\"text\":\"登录失败锁定\",\"expand\":true,\"uid\":\"demo-mm-043\",\"isActive\":false,\"richText\":false},\"children\":[]},{\"data\":{\"text\":\"日志与监控\",\"expand\":true,\"uid\":\"demo-mm-044\",\"isActive\":false,\"richText\":false},\"children\":[]},{\"data\":{\"text\":\"通知公告\",\"expand\":true,\"uid\":\"demo-mm-045\",\"isActive\":false,\"richText\":false},\"children\":[]}]}]},\"layout\":\"mindMap\",\"style\":\"blue\",\"config\":{\"backgroundColor\":\"#f4f8ff\",\"lineColor\":\"#3b6fc0\",\"lineWidth\":2}}', 0, 'admin4', '2026-11-13 14:30:00', NULL, NULL);

-- ----------------------------
-- Table structure for rpt_dataset
-- ----------------------------
DROP TABLE IF EXISTS `rpt_dataset`;
CREATE TABLE `rpt_dataset`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `template_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '所属模板ID（设计整体在「模板设计」，数据集随模板复用）',
  `ds_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '引用数据源ID（为空=使用系统主库）',
  `dataset_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '数据集编码（模板内唯一）',
  `dataset_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '数据集名称',
  `sql_text` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '查询 SQL（仅 SELECT，执行前经 SqlGuard 校验）',
  `params_json` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '参数定义 JSON 数组',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_rpt_dataset_template`(`template_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '报表数据集' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of rpt_dataset
-- ----------------------------
INSERT INTO `rpt_dataset` VALUES ('2116896191269302274', '2116895747914592258', NULL, 'mdPerson', '人员', 'SELECT\n  real_name,\n  mobile\nFROM\n  md_person', NULL, 0, 'admin4', '2026-11-01 22:12:37', 'admin4', '2026-11-01 22:15:58');

-- ----------------------------
-- Table structure for rpt_report
-- ----------------------------
DROP TABLE IF EXISTS `rpt_report`;
CREATE TABLE `rpt_report`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `report_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '报表编码（查看页路由用，全库唯一）',
  `report_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '报表名称',
  `report_type` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '1' COMMENT '报表类型（1明细表 2汇总表 3自由格式）',
  `template_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '来源模板ID（新增时选择，创建时复制模板快照，之后解耦）',
  `config_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '报表配置 JSON（Univer snapshot + 参数定义 + 单元格绑定）',
  `status` tinyint(1) NULL DEFAULT 0 COMMENT '状态（0草稿 1已发布 2停用）',
  `publish_time` datetime NULL DEFAULT NULL COMMENT '发布时间',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_rpt_report_code`(`report_code` ASC) USING BTREE,
  INDEX `idx_rpt_report_template`(`template_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '报表主表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of rpt_report
-- ----------------------------
INSERT INTO `rpt_report` VALUES ('2116897535627620353', 'BB_TEST001', '报表-测试001', '1', '2116895747914592258', '{\"snapshot\":{\"id\":\"report-template\",\"sheetOrder\":[\"sheet1\"],\"name\":\"报表模板\",\"appVersion\":\"1.1.0\",\"locale\":\"zhCN\",\"styles\":{},\"sheets\":{\"sheet1\":{\"id\":\"sheet1\",\"name\":\"Sheet1\",\"rowCount\":60,\"columnCount\":20,\"cellData\":{},\"tabColor\":\"\",\"hidden\":0,\"zoomRatio\":1,\"freeze\":{\"startRow\":-1,\"startColumn\":-1,\"ySplit\":0,\"xSplit\":0},\"scrollTop\":0,\"scrollLeft\":0,\"defaultColumnWidth\":88,\"defaultRowHeight\":24,\"mergeData\":[],\"rowData\":{},\"columnData\":{},\"showGridlines\":1,\"rowHeader\":{\"width\":46,\"hidden\":0},\"columnHeader\":{\"height\":20,\"hidden\":0},\"rightToLeft\":0}},\"resources\":[{\"name\":\"SHEET_RANGE_PROTECTION_PLUGIN\",\"data\":\"\"},{\"name\":\"SHEET_AuthzIoMockService_PLUGIN\",\"data\":\"{}\"},{\"name\":\"SHEET_WORKSHEET_PROTECTION_PLUGIN\",\"data\":\"{}\"},{\"name\":\"SHEET_WORKSHEET_PROTECTION_POINT_PLUGIN\",\"data\":\"{}\"},{\"name\":\"SHEET_DEFINED_NAME_PLUGIN\",\"data\":\"{}\"},{\"name\":\"SHEET_RANGE_THEME_MODEL_PLUGIN\",\"data\":\"{}\"}],\"editable\":true,\"calculationSettings\":{\"iterativeCalculation\":false,\"maxIterations\":100,\"maxChange\":0.001}},\"params\":[],\"bindings\":{\"list:A1:T1\":{\"type\":\"list\",\"anchor\":\"A1\",\"range\":\"A1:T1\",\"dataset\":\"mdPerson\",\"columns\":{\"A\":\"real_name\",\"B\":\"mobile\"}}}}', 0, NULL, '', 0, 'admin4', '2026-11-01 22:17:57', 'admin4', '2026-11-01 22:17:57');
INSERT INTO `rpt_report` VALUES ('demo-dash-rpt-01', 'RPT_DEMO_MONTH_BIZ', '月度经营指标汇总表', '1', NULL, '{}', 1, '2026-11-12 09:00:00', '各事业部营收、成本与毛利月度汇总', 0, 'admin', '2026-11-12 09:00:00', 'admin', '2026-11-12 09:00:00');
INSERT INTO `rpt_report` VALUES ('demo-dash-rpt-02', 'RPT_DEMO_DEPT_COST', '部门费用执行明细表', '1', NULL, '{}', 1, '2026-11-11 14:20:00', '按部门统计预算执行率与同比变化', 0, 'admin', '2026-11-11 14:20:00', 'admin', '2026-11-11 14:20:00');
INSERT INTO `rpt_report` VALUES ('demo-dash-rpt-03', 'RPT_DEMO_SUPPLIER', '供应商交付准时率分析', '2', NULL, '{}', 1, '2026-11-10 10:15:00', '按季度对比重点供应商交付表现', 0, 'admin', '2026-11-10 10:15:00', 'admin', '2026-11-10 10:15:00');
INSERT INTO `rpt_report` VALUES ('demo-dash-rpt-04', 'RPT_DEMO_HR_MONTH', '人力资源月度统计表', '1', NULL, '{}', 0, NULL, '编制中：在职人数、入离职与考勤口径待确认', 0, 'admin', '2026-11-09 16:40:00', 'admin', '2026-11-13 08:20:00');
INSERT INTO `rpt_report` VALUES ('demo-dash-rpt-05', 'RPT_DEMO_PROJECT', '项目进度与里程碑看板', '3', NULL, '{}', 0, NULL, '草稿：关联甘特图项目与任务数据', 0, 'admin', '2026-11-08 11:30:00', 'admin', '2026-11-12 15:10:00');
INSERT INTO `rpt_report` VALUES ('demo-dash-rpt-06', 'RPT_DEMO_SALES_YEAR', '年度销售回款汇总', '2', NULL, '{}', 1, '2026-11-07 09:50:00', '按区域与产品线汇总回款完成率', 0, 'admin', '2026-11-07 09:50:00', 'admin', '2026-11-07 09:50:00');

-- ----------------------------
-- Table structure for rpt_template
-- ----------------------------
DROP TABLE IF EXISTS `rpt_template`;
CREATE TABLE `rpt_template`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `template_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '模板编码（全库唯一）',
  `template_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '模板名称',
  `template_type` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '1' COMMENT '模板类型（1明细表 2汇总表 3自由格式）',
  `config_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '模板配置 JSON（Univer snapshot + 参数定义 + 单元格绑定）',
  `status` tinyint(1) NULL DEFAULT 1 COMMENT '状态（1启用 0停用）',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_rpt_template_code`(`template_code` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '报表模板' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of rpt_template
-- ----------------------------
INSERT INTO `rpt_template` VALUES ('2116895747914592258', 'BBMB_TEST001', '报表模板-测试001', '1', '{\"snapshot\":{\"id\":\"report-template\",\"sheetOrder\":[\"sheet1\"],\"name\":\"报表模板\",\"appVersion\":\"1.1.0\",\"locale\":\"zhCN\",\"styles\":{},\"sheets\":{\"sheet1\":{\"id\":\"sheet1\",\"name\":\"Sheet1\",\"rowCount\":60,\"columnCount\":20,\"cellData\":{},\"tabColor\":\"\",\"hidden\":0,\"zoomRatio\":1,\"freeze\":{\"startRow\":-1,\"startColumn\":-1,\"ySplit\":0,\"xSplit\":0},\"scrollTop\":0,\"scrollLeft\":0,\"defaultColumnWidth\":88,\"defaultRowHeight\":24,\"mergeData\":[],\"rowData\":{},\"columnData\":{},\"showGridlines\":1,\"rowHeader\":{\"width\":46,\"hidden\":0},\"columnHeader\":{\"height\":20,\"hidden\":0},\"rightToLeft\":0}},\"resources\":[{\"name\":\"SHEET_RANGE_PROTECTION_PLUGIN\",\"data\":\"\"},{\"name\":\"SHEET_AuthzIoMockService_PLUGIN\",\"data\":\"{}\"},{\"name\":\"SHEET_WORKSHEET_PROTECTION_PLUGIN\",\"data\":\"{}\"},{\"name\":\"SHEET_WORKSHEET_PROTECTION_POINT_PLUGIN\",\"data\":\"{}\"},{\"name\":\"SHEET_DEFINED_NAME_PLUGIN\",\"data\":\"{}\"},{\"name\":\"SHEET_RANGE_THEME_MODEL_PLUGIN\",\"data\":\"{}\"}],\"editable\":true,\"calculationSettings\":{\"iterativeCalculation\":false,\"maxIterations\":100,\"maxChange\":0.001}},\"params\":[],\"bindings\":{\"list:A1:T1\":{\"type\":\"list\",\"anchor\":\"A1\",\"range\":\"A1:T1\",\"dataset\":\"mdPerson\",\"columns\":{\"A\":\"real_name\",\"B\":\"mobile\"}}}}', 1, '', 0, 'admin4', '2026-11-01 22:10:51', 'admin4', '2026-11-01 22:16:25');

-- ----------------------------
-- Table structure for sys_account
-- ----------------------------
DROP TABLE IF EXISTS `sys_account`;
CREATE TABLE `sys_account`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `person_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '人员ID',
  `user_name` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '用户名（登录名）',
  `nick_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '昵称（系统内展示名）',
  `avatar` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '头像',
  `mobile` varchar(11) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '手机号（登录凭证/短信验证）',
  `email` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '邮箱（找回密码/通知）',
  `password` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '密码',
  `pwd_reset_required` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否要求下次登录修改密码（1是0否）',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '账号状态（1正常2冻结）',
  `order_no` int NULL DEFAULT NULL COMMENT '排序码',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `theme` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '界面主题偏好（classic/ink/inkDark/tech，空值按 classic 处理）',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户账号表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_account
-- ----------------------------
INSERT INTO `sys_account` VALUES ('1757768950749499393', '2111585397828644865', 'admin', '管理员', NULL, '18931540689', 'admin@xuanchen.com', '$2a$10$2hP6PMP/Scm4.Z8YukXEl./n6PxGthxQzaNLA1kMHnZbOM4DTH8WG', 0, 1, NULL, 0, 'super', '2024-02-14 22:09:10', 'admin4', '2026-10-18 06:30:50', 'classic');
INSERT INTO `sys_account` VALUES ('1757769284339273730', '2111586696175448065', 'test01', '测试01', NULL, '18931541689', 'test01@xuanchen.com', '$2a$10$EOPQH61IWychCof5ynyLze2hX7M/w3i1JqFB7b1FZF1RhT2UQczJm', 0, 1, NULL, 0, NULL, '2024-02-14 22:10:30', NULL, '2026-10-18 06:35:52', NULL);
INSERT INTO `sys_account` VALUES ('1757769358909804546', '2111586977894264834', 'test02', '测试02', NULL, '18931542689', 'test02@xuanchen.com', '$2a$10$boUO.qjsEqCFpgHtCm5kRe.l5jyYpooZIN4DvG0o8jpooDKU./dk6', 0, 1, NULL, 0, NULL, '2024-02-14 22:10:48', NULL, '2026-10-18 06:36:02', NULL);
INSERT INTO `sys_account` VALUES ('1772395839434694658', '2111587377011650562', 'test03', '测试03', NULL, '18931543689', 'test03@xuanchen.com', '$2a$10$q68Oex3mVrpRJagWXL4qI.ZgE2Wrr0qiJagy0AXJc0sxqoTekoaRK', 0, 1, NULL, 0, NULL, '2024-03-26 06:51:12', NULL, '2026-10-18 06:37:26', NULL);
INSERT INTO `sys_account` VALUES ('1772396269187276802', '2111587659510607873', 'test04', '测试04', NULL, '18931544689', 'test04@xuanchen.com', '$2a$10$slGUgdwbaDOGW/zL7xKZpumnsc20w.XyGW4Drht2TLpxMRvtBFtZi', 0, 1, NULL, 0, NULL, '2024-03-26 06:52:55', NULL, '2026-10-18 06:38:32', NULL);
INSERT INTO `sys_account` VALUES ('1779508954504761345', '2111587929095303170', 'test05', '测试05', NULL, '18931545689', 'test05@xuanchen.com', '$2a$10$KioTkvS5cOMavkbIyax2EON.pBlAlbOQTjJsebjCXyjrLnoVTZnae', 0, 1, NULL, 0, NULL, '2024-04-14 21:56:11', NULL, '2026-10-18 06:39:43', NULL);
INSERT INTO `sys_account` VALUES ('1779511801023696897', '2111588170670436353', 'test06', '测试06', NULL, '18931546689', 'test06@xuanchen.com', '$2a$10$/2vQHtqZIhhmYFEqcMKCqeH1a1hH3qVPrftS64XUWpNl2LTZijdr.', 0, 1, NULL, 0, NULL, '2024-04-14 22:07:30', NULL, '2026-10-18 06:40:35', NULL);
INSERT INTO `sys_account` VALUES ('1779511801023696898', '2111585678603743233', 'admin4', '管理员4', NULL, '18931548689', 'admin4@xuanchen.com', '$2a$10$lSSiQQ4P1atDCM89UxYZJOMWLSeseVtecdmIifTJNCzRJ1dbPi6EW', 0, 1, NULL, 0, 'super', '2026-03-27 09:48:15', 'admin4', '2026-10-18 06:30:43', 'classic');

-- ----------------------------
-- Table structure for sys_account_role
-- ----------------------------
DROP TABLE IF EXISTS `sys_account_role`;
CREATE TABLE `sys_account_role`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `account_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '账号ID',
  `role_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '角色ID',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '账号角色关系表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_account_role
-- ----------------------------
INSERT INTO `sys_account_role` VALUES ('2111585725693194242', '1779511801023696898', '1750881083171422209');
INSERT INTO `sys_account_role` VALUES ('2111585755195928578', '1757768950749499393', '1750881083171422209');
INSERT INTO `sys_account_role` VALUES ('2111587021720547330', '1757769284339273730', '1745438525662351362');
INSERT INTO `sys_account_role` VALUES ('2111587062178803713', '1757769358909804546', '1745438525662351362');
INSERT INTO `sys_account_role` VALUES ('2111587414957518850', '1772395839434694658', '1745438525662351362');
INSERT INTO `sys_account_role` VALUES ('2111587694751150081', '1772396269187276802', '1745438525662351362');
INSERT INTO `sys_account_role` VALUES ('2111587989258399746', '1779508954504761345', '1745438525662351362');
INSERT INTO `sys_account_role` VALUES ('2111588209111232513', '1779511801023696897', '1745438525662351362');

-- ----------------------------
-- Table structure for sys_config
-- ----------------------------
DROP TABLE IF EXISTS `sys_config`;
CREATE TABLE `sys_config`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `config_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '参数名称',
  `config_description` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '参数描述',
  `config_key` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '参数键名',
  `config_value` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '参数键值',
  `config_type` tinyint NULL DEFAULT NULL COMMENT '参数类型(1系统2业务)',
  `order_no` int NULL DEFAULT NULL COMMENT '排序码',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '状态（1启用，0停用）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '参数配置表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_config
-- ----------------------------
INSERT INTO `sys_config` VALUES ('2015795773986979841', '验证码开关', '是否启用验证码true启用false关闭', 'captchaEnabled', 'true', 1, 1, 1, 0, 'admin', '2026-01-26 22:35:39', 'admin', '2026-02-14 22:51:18');
INSERT INTO `sys_config` VALUES ('2015795773986979842', '验证码类型', '验证码背景图生成方式：dynamic动态渐变生成，static使用预设静态图片', 'captchaType', 'dynamic', 1, 2, 1, 0, 'admin', '2026-10-10 20:00:00', 'admin', '2026-10-10 20:00:00');

-- ----------------------------
-- Table structure for sys_datasource
-- ----------------------------
DROP TABLE IF EXISTS `sys_datasource`;
CREATE TABLE `sys_datasource`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `ds_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '数据源名称',
  `ds_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '数据源类型（mysql/mariadb/postgresql/oracle/sqlserver/dm/kingbase/h2）',
  `jdbc_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT 'JDBC 连接串（支持 mysql/mariadb/postgresql/oracle/sqlserver/dm/kingbase/h2 协议）',
  `username` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '用户名',
  `password` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '密码（AES/GCM 加密存储，密钥 xuanchen.sys.encrypt-key）',
  `status` tinyint(1) NULL DEFAULT 1 COMMENT '状态（1启用 0停用）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '统一数据源（报表/API/大屏/代码生成共用）' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_datasource
-- ----------------------------

-- ----------------------------
-- Table structure for sys_dict
-- ----------------------------
DROP TABLE IF EXISTS `sys_dict`;
CREATE TABLE `sys_dict`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `dict_code` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '字典编码',
  `dict_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '字典名称',
  `order_no` int NULL DEFAULT NULL COMMENT '排序码',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '状态（1启用，0停用）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '字典表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_dict
-- ----------------------------
INSERT INTO `sys_dict` VALUES ('1988219272327151617', 'yes_no', '是否', 1, 1, 0, 'admin', '2025-11-11 20:16:29', NULL, NULL);
INSERT INTO `sys_dict` VALUES ('2012158527658344450', 'config_type', '参数类型', 3, 1, 0, 'admin', '2026-01-16 21:42:32', 'admin', '2026-02-14 22:52:43');
INSERT INTO `sys_dict` VALUES ('2015181385600995330', 'account_status', '账号状态', 4, 1, 0, 'admin', '2026-01-25 05:54:17', 'admin', '2026-02-14 22:52:47');
INSERT INTO `sys_dict` VALUES ('2022685399402033153', 'succ_fail', '成功失败', 2, 1, 0, 'admin', '2026-02-14 22:52:34', NULL, NULL);
INSERT INTO `sys_dict` VALUES ('2026111414000000001', 'todo_type', '待办类型', 14, 1, 0, 'admin', '2026-11-14 14:00:00', NULL, NULL);
INSERT INTO `sys_dict` VALUES ('2026841705318932481', 'ds_type_options', '数据库连接类型', 5, 1, 0, 'admin', '2026-02-26 10:08:14', NULL, NULL);
INSERT INTO `sys_dict` VALUES ('2026844564127178753', 'db_table_column_type', '数据库表字段类型', 6, 1, 0, 'admin', '2026-02-26 10:19:36', NULL, NULL);
INSERT INTO `sys_dict` VALUES ('2026846530785992706', 'ui_control_type', '前端控件类型', 7, 1, 0, 'admin', '2026-02-26 10:27:25', NULL, NULL);
INSERT INTO `sys_dict` VALUES ('2069281000000000001', 'del_flag', '删除状态', 8, 1, 0, 'admin', '2026-09-28 14:00:00', NULL, NULL);
INSERT INTO `sys_dict` VALUES ('2110984292941885441', 'gender', '性别', 9, 1, 0, 'admin4', '2026-10-16 14:40:50', 'admin4', '2026-10-16 14:40:50');
INSERT INTO `sys_dict` VALUES ('2110984511192494081', 'marital_status', '婚姻状况', 10, 1, 0, 'admin4', '2026-10-16 14:41:42', 'admin4', '2026-10-16 14:41:57');
INSERT INTO `sys_dict` VALUES ('2110984843473645570', 'education', '学历', 11, 1, 0, 'admin4', '2026-10-16 14:43:02', 'admin4', '2026-10-16 14:43:02');
INSERT INTO `sys_dict` VALUES ('2110985368617283586', 'person_type', '人员类型', 12, 1, 0, 'admin4', '2026-10-16 14:45:07', 'admin4', '2026-10-16 14:45:07');
INSERT INTO `sys_dict` VALUES ('2111180307926011906', 'person_status', '人员状态', 13, 1, 0, 'admin4', '2026-10-17 03:39:44', 'admin4', '2026-10-17 03:39:44');
INSERT INTO `sys_dict` VALUES ('2026120201400000001', 'file_type_options', '文件类型筛选', 15, 1, 0, 'admin', '2026-12-02 01:40:00', NULL, NULL);

-- ----------------------------
-- Table structure for sys_dict_item
-- ----------------------------
DROP TABLE IF EXISTS `sys_dict_item`;
CREATE TABLE `sys_dict_item`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `dict_code` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '字典编码',
  `dict_item_text` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '字典文本',
  `dict_item_value` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '字典值',
  `order_no` int NULL DEFAULT NULL COMMENT '排序码',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '状态（1启用，0停用）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `color` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '标签颜色（ant-design-vue 预设色名，如 green/blue/volcano/default）',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '字典明细表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_dict_item
-- ----------------------------
INSERT INTO `sys_dict_item` VALUES ('1988219316371537922', 'yes_no', '是', '1', 1, 1, 0, 'admin', '2025-11-11 20:16:39', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('1988219354069942274', 'yes_no', '否', '0', 2, 1, 0, 'admin', '2025-11-11 20:16:48', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2012158582834413569', 'config_type', '系统', '1', 1, 1, 0, 'admin', '2026-01-16 21:42:45', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2012158635976245250', 'config_type', '业务', '2', 2, 1, 0, 'admin', '2026-01-16 21:42:58', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2015181432967270402', 'account_status', '正常', '1', 1, 1, 0, 'admin', '2026-01-25 05:54:29', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2015181480673284097', 'account_status', '冻结', '2', 2, 1, 0, 'admin', '2026-01-25 05:54:40', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2022685559305678850', 'succ_fail', '成功', '1', 1, 1, 0, 'admin', '2026-02-14 22:53:12', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2022685602842554369', 'succ_fail', '失败', '0', 2, 1, 0, 'admin', '2026-02-14 22:53:22', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026111414000000011', 'todo_type', '个人', 'personal', 1, 1, 0, 'admin', '2026-11-14 14:00:00', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026111414000000012', 'todo_type', '公司', 'company', 2, 1, 0, 'admin', '2026-11-14 14:00:00', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026111414000000013', 'todo_type', '生活', 'life', 3, 1, 0, 'admin', '2026-11-14 14:00:00', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026111414000000014', 'todo_type', '运动', 'sport', 4, 1, 0, 'admin', '2026-11-14 14:00:00', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026111414000000015', 'todo_type', '其他', 'other', 5, 1, 0, 'admin', '2026-11-14 14:00:00', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026841998664359937', 'ds_type_options', 'MySQL', 'mysql', 1, 1, 0, 'admin', '2026-02-26 10:09:24', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026842286813044738', 'ds_type_options', 'PostgreSQL', 'postgresql', 2, 1, 0, 'admin', '2026-02-26 10:10:33', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026843088566837249', 'ds_type_options', 'SQL Server', 'sqlserver', 3, 1, 0, 'admin', '2026-02-26 10:13:44', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026843177993592833', 'ds_type_options', 'Oracle', 'oracle', 4, 1, 0, 'admin', '2026-02-26 10:14:05', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026843269253259266', 'ds_type_options', 'SQLite', 'sqlite', 5, 0, 0, 'admin', '2026-02-26 10:14:27', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026843366229762049', 'ds_type_options', 'MariaDB', 'mariadb', 6, 1, 0, 'admin', '2026-02-26 10:14:50', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026843487893938178', 'ds_type_options', 'MongoDB', 'mongodb', 7, 0, 0, 'admin', '2026-02-26 10:15:19', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026843554365267970', 'ds_type_options', 'Redis', 'redis', 8, 0, 0, 'admin', '2026-02-26 10:15:35', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026113001400000001', 'ds_type_options', '达梦', 'dm', 9, 1, 0, 'admin', '2026-11-30 13:31:32', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026113001400000002', 'ds_type_options', '人大金仓', 'kingbase', 10, 1, 0, 'admin', '2026-11-30 13:31:32', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026113001400000003', 'ds_type_options', 'H2', 'h2', 11, 1, 0, 'admin', '2026-11-30 13:31:32', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026844723154214914', 'db_table_column_type', 'String', 'string', 1, 1, 0, 'admin', '2026-02-26 10:20:14', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026844802783076353', 'db_table_column_type', 'Integer', 'integer', 2, 1, 0, 'admin', '2026-02-26 10:20:33', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026844852905009153', 'db_table_column_type', 'Double', 'double', 3, 1, 0, 'admin', '2026-02-26 10:20:45', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026844889617752066', 'db_table_column_type', 'Date', 'date', 4, 1, 0, 'admin', '2026-02-26 10:20:53', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026845480372887554', 'db_table_column_type', 'Datetime', 'datetime', 5, 1, 0, 'admin', '2026-02-26 10:23:14', 'admin', '2026-02-26 10:23:47', NULL);
INSERT INTO `sys_dict_item` VALUES ('2026845590905380865', 'db_table_column_type', 'BigDecimal', 'bigdecimal', 6, 1, 0, 'admin', '2026-02-26 10:23:41', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026845661281607681', 'db_table_column_type', 'Text', 'text', 7, 1, 0, 'admin', '2026-02-26 10:23:57', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026845720861696001', 'db_table_column_type', 'Blob', 'blob', 8, 1, 0, 'admin', '2026-02-26 10:24:11', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026846966465126401', 'ui_control_type', '多选框', 'Checkbox', 1, 1, 0, 'admin', '2026-02-26 10:29:08', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026847064116912129', 'ui_control_type', '日期选择框', 'DatePicker', 2, 1, 0, 'admin', '2026-02-26 10:29:32', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026847154495774722', 'ui_control_type', '输入框', 'Input', 3, 1, 0, 'admin', '2026-02-26 10:29:53', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026847231180234754', 'ui_control_type', '数字输入框', 'InputNumber', 4, 1, 0, 'admin', '2026-02-26 10:30:12', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026847308724527105', 'ui_control_type', '单选框', 'Radio', 5, 1, 0, 'admin', '2026-02-26 10:30:30', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026847400722391041', 'ui_control_type', '选择器', 'Select', 6, 1, 0, 'admin', '2026-02-26 10:30:52', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026847532792635393', 'ui_control_type', '开关', 'Switch', 7, 1, 0, 'admin', '2026-02-26 10:31:23', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026847639797719042', 'ui_control_type', '时间选择框', 'TimePicker', 8, 1, 0, 'admin', '2026-02-26 10:31:49', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026847740272271361', 'ui_control_type', '树选择', 'TreeSelect', 9, 1, 0, 'admin', '2026-02-26 10:32:13', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026847819431370754', 'ui_control_type', '上传', 'Upload', 10, 1, 0, 'admin', '2026-02-26 10:32:32', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2069281000000000002', 'del_flag', '正常', '0', 1, 1, 0, 'admin', '2026-09-28 14:00:00', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2069281000000000003', 'del_flag', '已删除', '1', 2, 1, 0, 'admin', '2026-09-28 14:00:00', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2110984358213644290', 'gender', '男', '1', 1, 1, 0, 'admin4', '2026-10-16 14:41:06', 'admin4', '2026-10-16 14:41:06', NULL);
INSERT INTO `sys_dict_item` VALUES ('2110984389498957825', 'gender', '女', '2', 2, 1, 0, 'admin4', '2026-10-16 14:41:13', 'admin4', '2026-10-16 14:41:13', NULL);
INSERT INTO `sys_dict_item` VALUES ('2110984632978305025', 'marital_status', '未婚', '1', 1, 1, 0, 'admin4', '2026-10-16 14:42:11', 'admin4', '2026-10-16 14:42:11', NULL);
INSERT INTO `sys_dict_item` VALUES ('2110984664880181250', 'marital_status', '已婚', '2', 2, 1, 0, 'admin4', '2026-10-16 14:42:19', 'admin4', '2026-10-16 14:42:19', NULL);
INSERT INTO `sys_dict_item` VALUES ('2110984700594679810', 'marital_status', '离异', '3', 3, 1, 0, 'admin4', '2026-10-16 14:42:27', 'admin4', '2026-10-16 14:42:27', NULL);
INSERT INTO `sys_dict_item` VALUES ('2110984733608046594', 'marital_status', '丧偶', '4', 4, 1, 0, 'admin4', '2026-10-16 14:42:35', 'admin4', '2026-10-16 14:42:35', NULL);
INSERT INTO `sys_dict_item` VALUES ('2110984890105917442', 'education', '小学', '1', 1, 1, 0, 'admin4', '2026-10-16 14:43:13', 'admin4', '2026-10-16 14:43:13', NULL);
INSERT INTO `sys_dict_item` VALUES ('2110985107530248194', 'education', '初中', '2', 2, 1, 0, 'admin4', '2026-10-16 14:44:05', 'admin4', '2026-10-16 14:44:05', NULL);
INSERT INTO `sys_dict_item` VALUES ('2110985151377502209', 'education', '高中', '3', 3, 1, 0, 'admin4', '2026-10-16 14:44:15', 'admin4', '2026-10-16 14:44:15', NULL);
INSERT INTO `sys_dict_item` VALUES ('2110985190703296513', 'education', '大专', '4', 4, 1, 0, 'admin4', '2026-10-16 14:44:24', 'admin4', '2026-10-16 14:44:24', NULL);
INSERT INTO `sys_dict_item` VALUES ('2110985228133265409', 'education', '本科', '5', 5, 1, 0, 'admin4', '2026-10-16 14:44:33', 'admin4', '2026-10-16 14:44:33', NULL);
INSERT INTO `sys_dict_item` VALUES ('2110985259619905537', 'education', '研究生', '6', 6, 1, 0, 'admin4', '2026-10-16 14:44:41', 'admin4', '2026-10-16 14:44:41', NULL);
INSERT INTO `sys_dict_item` VALUES ('2110985443263311873', 'person_type', '正式工', '1', 1, 1, 0, 'admin4', '2026-10-16 14:45:25', 'admin4', '2026-10-16 14:45:25', 'green');
INSERT INTO `sys_dict_item` VALUES ('2110985521520635905', 'person_type', '外协工', '2', 2, 1, 0, 'admin4', '2026-10-16 14:45:43', 'admin4', '2026-10-16 14:45:43', 'blue');
INSERT INTO `sys_dict_item` VALUES ('2110985561794342914', 'person_type', '临时工', '3', 3, 1, 0, 'admin4', '2026-10-16 14:45:53', 'admin4', '2026-10-16 14:45:53', 'orange');
INSERT INTO `sys_dict_item` VALUES ('2111180596120834049', 'person_status', '在职', '1', 1, 1, 0, 'admin4', '2026-10-17 03:40:53', 'admin4', '2026-10-17 03:40:53', 'green');
INSERT INTO `sys_dict_item` VALUES ('2111180640840503297', 'person_status', '试用', '2', 2, 1, 0, 'admin4', '2026-10-17 03:41:03', 'admin4', '2026-10-17 03:41:03', 'blue');
INSERT INTO `sys_dict_item` VALUES ('2111180677419028482', 'person_status', '离职', '3', 3, 1, 0, 'admin4', '2026-10-17 03:41:12', 'admin4', '2026-10-17 03:41:12', 'volcano');
INSERT INTO `sys_dict_item` VALUES ('2111180714828025857', 'person_status', '退休', '4', 4, 1, 0, 'admin4', '2026-10-17 03:41:21', 'admin4', '2026-10-17 03:41:21', 'default');
INSERT INTO `sys_dict_item` VALUES ('2026120201400000011', 'file_type_options', '图片', 'jpg,png,gif,webp,bmp,svg', 1, 1, 0, 'admin', '2026-12-02 01:40:00', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026120201400000012', 'file_type_options', 'PDF', 'pdf', 2, 1, 0, 'admin', '2026-12-02 01:40:00', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026120201400000013', 'file_type_options', 'Word', 'doc,docx', 3, 1, 0, 'admin', '2026-12-02 01:40:00', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026120201400000014', 'file_type_options', 'Excel', 'xls,xlsx', 4, 1, 0, 'admin', '2026-12-02 01:40:00', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026120201400000015', 'file_type_options', 'PPT', 'ppt,pptx', 5, 1, 0, 'admin', '2026-12-02 01:40:00', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026120201400000016', 'file_type_options', '文本', 'txt,md,csv,json,xml,html,htm,rtf,epub', 6, 1, 0, 'admin', '2026-12-02 01:40:00', NULL, NULL, NULL);
INSERT INTO `sys_dict_item` VALUES ('2026120201400000017', 'file_type_options', '压缩包', 'zip,rar,7z', 7, 1, 0, 'admin', '2026-12-02 01:40:00', NULL, NULL, NULL);

-- ----------------------------
-- Table structure for sys_job
-- ----------------------------
DROP TABLE IF EXISTS `sys_job`;
CREATE TABLE `sys_job`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '雪花ID',
  `job_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '任务编码（唯一，如 fileClean / noticePublish）',
  `job_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '任务名称',
  `job_group` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'system' COMMENT '分组：system/business/file/api/cache',
  `job_type` tinyint NOT NULL DEFAULT 1 COMMENT '1系统运维任务 2业务配置任务',
  `handler` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT 'JobHandler SPI code，或 Spring bean 名',
  `params` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '任务参数 JSON（如 {\"taskId\":\"...\"}）',
  `cron` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'Spring 6 位 cron；与 fixed_delay_ms 二选一',
  `fixed_delay_ms` bigint NULL DEFAULT NULL COMMENT '固定间隔（毫秒）；cron 为空时生效',
  `enabled` tinyint NOT NULL DEFAULT 1 COMMENT '0停用 1启用',
  `allow_concurrent` tinyint NOT NULL DEFAULT 0 COMMENT '是否允许同任务并发（默认否）',
  `lock_ttl_seconds` int NOT NULL DEFAULT 300 COMMENT '分布式锁 TTL',
  `timeout_seconds` int NOT NULL DEFAULT 300 COMMENT '单次执行超时',
  `retry_max` int NOT NULL DEFAULT 3 COMMENT '连续失败重试上限',
  `retry_backoff_seconds` int NOT NULL DEFAULT 60 COMMENT '退避基数（指数，上限 1h）',
  `misfire_policy` tinyint NOT NULL DEFAULT 1 COMMENT '1立即补跑 2跳过本次 3按最后时间顺延',
  `next_run_time` datetime NULL DEFAULT NULL COMMENT '下次执行时间（NULL=尽快）',
  `last_run_time` datetime NULL DEFAULT NULL,
  `last_status` tinyint NULL DEFAULT NULL COMMENT '1成功 2失败 3超时 4跳过',
  `last_duration_ms` bigint NULL DEFAULT NULL,
  `last_error` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `fail_count` int NOT NULL DEFAULT 0,
  `dead_flag` tinyint NOT NULL DEFAULT 0 COMMENT '1死信（调度跳过，需手动恢复）',
  `dead_time` datetime NULL DEFAULT NULL,
  `owner` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '负责人（告警接收人）',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `del_flag` tinyint NULL DEFAULT 0,
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `create_time` datetime NULL DEFAULT NULL,
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `update_time` datetime NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_sys_job_code`(`job_code` ASC) USING BTREE,
  INDEX `idx_sys_job_next`(`enabled` ASC, `dead_flag` ASC, `next_run_time` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '统一任务调度' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_job
-- ----------------------------
INSERT INTO `sys_job` VALUES ('2026111504000000101', 'fileClean', '文件中心清理', 'file', 1, 'fileClean', NULL, '0 0 3 * * ?', NULL, 0, 0, 1800, 1800, 3, 300, 1, '2026-11-22 03:00:00', '2026-11-21 09:31:52', 1, 46, NULL, 0, 0, NULL, 'admin', '回收站超期删除+过期共享撤销+分片上传超期清理', 0, 'admin', '2026-11-15 00:00:00', 'admin', '2026-11-21 21:46:48');
INSERT INTO `sys_job` VALUES ('2026111504000000102', 'noticePublish', '定时通知发布', 'system', 1, 'noticePublish', NULL, '0/30 * * * * ?', NULL, 0, 0, 60, 120, 3, 120, 1, '2026-11-21 21:47:00', '2026-11-21 21:46:30', 1, 17, NULL, 0, 0, NULL, 'admin', '扫描到点待发布通知并逐条发布', 0, 'admin', '2026-11-15 00:00:00', 'admin', '2026-11-21 21:46:53');
INSERT INTO `sys_job` VALUES ('2026111504000000103', 'apiScheduleScan', '接口定时采集扫描', 'api', 2, 'apiScheduleScan', NULL, '0/5 * * * * ?', NULL, 0, 0, 600, 600, 3, 300, 1, '2026-11-21 21:46:45', '2026-11-21 21:46:40', 1, 18, NULL, 0, 0, NULL, 'admin', '扫描 api_schedule 到期任务并直驱执行引擎', 0, 'admin', '2026-11-15 00:00:00', 'admin', '2026-11-21 21:46:45');
INSERT INTO `sys_job` VALUES ('2026111504000000104', 'apiCollectScan', '采集任务扫描', 'api', 2, 'apiCollectScan', NULL, '0/5 * * * * ?', NULL, 0, 0, 600, 600, 3, 300, 1, '2026-11-21 21:46:45', '2026-11-21 21:46:40', 1, 14, NULL, 0, 0, NULL, 'admin', '扫描 api_collect 到期任务并直驱执行', 0, 'admin', '2026-11-15 00:00:00', 'admin', '2026-11-21 21:46:42');
INSERT INTO `sys_job` VALUES ('2026111504000000105', 'apiDataTtlClean', '采集数据TTL清理', 'api', 2, 'apiDataTtlClean', NULL, '0 10 3 * * ?', NULL, 0, 0, 1800, 1800, 2, 600, 1, '2026-11-22 03:10:00', '2026-11-21 09:31:52', 1, 16, NULL, 0, 0, NULL, 'admin', '按 ttl_days 清理超期 api_data', 0, 'admin', '2026-11-15 00:00:00', 'admin', '2026-11-21 21:46:43');
INSERT INTO `sys_job` VALUES ('2026111504000000106', 'cacheReconcile', '缓存全量对齐', 'cache', 1, 'cacheReconcile', NULL, '0 0 * * * ?', NULL, 0, 0, 120, 600, 2, 300, 1, '2026-11-21 22:00:00', '2026-11-21 21:41:58', 1, 27, NULL, 0, 0, NULL, 'admin', '递增各域版本号使旧缓存键失效', 0, 'admin', '2026-11-15 00:00:00', 'admin', '2026-11-21 21:46:47');
INSERT INTO `sys_job` VALUES ('2026111504000000107', 'jobLogClean', '执行日志清理', 'system', 1, 'jobLogClean', NULL, '0 20 3 * * ?', NULL, 0, 0, 600, 600, 1, 600, 1, '2026-11-22 03:20:00', '2026-11-21 09:31:52', 1, 16, NULL, 0, 0, NULL, 'admin', '清理超过保留天数的 log_job', 0, 'admin', '2026-11-15 00:00:00', 'admin', '2026-11-21 21:46:51');
INSERT INTO `sys_job` VALUES ('2026111504000000108', 'exportArtifactClean', '导出残留清理', 'system', 1, 'exportArtifactClean', NULL, '0 40 3 * * ?', NULL, 0, 0, 600, 600, 1, 600, 1, '2026-11-22 03:40:00', '2026-11-21 09:31:52', 1, 12, NULL, 0, 0, NULL, 'admin', '兜底清理异步导出临时目录中超过 24 小时的残留文件', 0, 'admin', '2026-11-15 00:00:00', 'admin', '2026-11-21 21:46:50');
INSERT INTO `sys_job` VALUES ('2026112104000000101', 'aiQuotaClean', 'AI配额清理', 'ai', 1, 'aiQuotaClean', NULL, '0 50 3 * * ?', NULL, 0, 0, 600, 600, 1, 600, 1, '2026-11-28 03:50:00', '2026-11-27 07:54:44', 1, 14, NULL, 0, 0, NULL, 'admin', '清理超过90天的 ai_quota 按日计数行', 0, 'admin', '2026-11-21 22:10:00', 'admin', '2026-11-27 07:55:01');

-- ----------------------------
-- Table structure for sys_menu
-- ----------------------------
DROP TABLE IF EXISTS `sys_menu`;
CREATE TABLE `sys_menu`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '菜单ID',
  `parent_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '父菜单ID',
  `path` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '路由地址',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '路由名称',
  `component` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '组件路径',
  `perms` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '权限标识',
  `title` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '标题',
  `icon` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '菜单图标',
  `menu_type` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '菜单类型（M目录 C菜单 F按钮）',
  `is_leaf` tinyint(1) NULL DEFAULT NULL COMMENT '是否叶子节点（1是，0不是）',
  `order_no` int NULL DEFAULT NULL COMMENT '排序码',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '状态（1启用，0停用）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '菜单权限表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_menu
-- ----------------------------
INSERT INTO `sys_menu` VALUES ('1749431870600404994', NULL, '/system', 'system', NULL, NULL, '系统管理', 'SettingOutlined', 'M', 0, 2, 1, 0, NULL, NULL, 'admin4', '2026-10-22 14:02:19');
INSERT INTO `sys_menu` VALUES ('1749432380376113154', '1749431870600404994', '/system/role', 'systemrole', 'system/role/RoleList', 'system:role:list', '角色管理', 'UserSwitchOutlined', 'C', 1, 3, 1, 0, NULL, NULL, 'admin', '2026-11-27 07:59:14');
INSERT INTO `sys_menu` VALUES ('1749432380376113155', '2113149146301628418', '/masterdata/dept', 'masterdatadept', 'masterdata/dept/DeptList', 'system:dept:list', '部门管理', 'ApartmentOutlined', 'C', 1, 4, 1, 0, NULL, NULL, 'admin4', '2026-10-22 14:05:20');
INSERT INTO `sys_menu` VALUES ('1749432617295568897', '1749431870600404994', '/system/menu', 'systemmenu', 'system/menu/MenuList', 'system:menu:list', '菜单管理', 'MenuOutlined', 'C', 1, 6, 1, 0, NULL, NULL, 'admin', '2026-11-27 07:59:19');
INSERT INTO `sys_menu` VALUES ('1749432617295568898', '1749431870600404994', '/system/dict', 'systemdict', 'system/dict/DictList', 'system:dict:list', '字典管理', 'CopyOutlined', 'C', 1, 7, 1, 0, NULL, NULL, 'admin', '2026-11-27 07:59:25');
INSERT INTO `sys_menu` VALUES ('1754784215470551042', NULL, '/monitor', 'monitor', NULL, NULL, '系统监控', 'FundProjectionScreenOutlined', 'M', 0, 3, 1, 0, NULL, NULL, 'admin4', '2026-10-22 14:02:16');
INSERT INTO `sys_menu` VALUES ('1754785169498550273', '1754784215470551042', '/monitor/onlineuser', 'monitoronlineuser', 'auth/onlineuser/OnLineUserList', 'auth:onlineuser:list', '在线用户', 'TeamOutlined', 'C', 1, 1, 1, 0, NULL, NULL, 'admin', '2026-11-27 08:00:53');
INSERT INTO `sys_menu` VALUES ('1754788628566224898', '1754784215470551042', '/monitor/server', 'monitorserver', 'monitor/server/ServerIndex', 'monitor:server:list', '性能监控', 'ThunderboltOutlined', 'C', 1, 2, 1, 0, NULL, NULL, 'admin', '2026-11-27 08:00:25');
INSERT INTO `sys_menu` VALUES ('1754788962474766338', '2026111705000000101', '/log/login', 'loglogin', 'auth/loglogin/LogLoginList', 'auth:log:list', '登录日志', 'FileTextOutlined', 'C', 1, 1, 1, 0, NULL, NULL, 'admin', '2026-11-27 07:56:59');
INSERT INTO `sys_menu` VALUES ('1755046069899927554', '1754784215470551042', '/monitor/cache', 'monitorcache', 'monitor/cache/CacheIndex', 'monitor:cache:list', '缓存监控', 'HddOutlined', 'C', 1, 3, 1, 0, NULL, NULL, 'admin', '2026-11-27 08:00:33');
INSERT INTO `sys_menu` VALUES ('1755046069899927566', '2113139662246281218', '/generator/generator', 'generatorgenerator', 'generator/gentable/GenTableList', 'tool:generator:Index', '代码生成', 'CodeOutlined', 'C', 1, 3, 1, 0, NULL, NULL, 'admin4', '2026-10-22 13:42:07');
INSERT INTO `sys_menu` VALUES ('1980379819136446465', NULL, '/notice', 'notice', '', '', '通知公告', 'SoundOutlined', 'M', 0, 9, 1, 0, 'admin', '2025-10-21 05:05:17', 'admin4', '2026-10-25 15:18:29');
INSERT INTO `sys_menu` VALUES ('1980380019431239681', '1980379819136446465', '/notice/issue', 'noticeissue', 'system/notice/Issue', 'system:notice:Issue', '发布通知', 'SoundOutlined', 'C', 1, 1, 1, 0, 'admin', '2025-10-21 05:06:05', NULL, NULL);
INSERT INTO `sys_menu` VALUES ('1980380162117267458', '1980379819136446465', '/notice/manage', 'noticemanage', 'system/notice/ManageList', 'system:notice:Manage', '通知管理', 'SoundOutlined', 'C', 1, 2, 1, 0, 'admin', '2025-10-21 05:06:39', 'admin4', '2026-10-10 16:30:04');
INSERT INTO `sys_menu` VALUES ('1980380293801635841', '1980379819136446465', '/notice/list', 'noticelist', 'system/notice/NoticeList', 'system:notice:Index', '通知列表', 'SoundOutlined', 'C', 1, 3, 1, 0, 'admin', '2025-10-21 05:07:10', 'admin4', '2026-10-10 16:18:42');
INSERT INTO `sys_menu` VALUES ('2010005313825574914', '2113149146301628418', '/masterdata/post', 'masterdatapost', 'masterdata/post/PostList', '', '岗位管理', 'ContactsOutlined', NULL, 1, 5, 1, 0, 'admin', '2026-01-10 23:06:26', 'admin4', '2026-10-22 14:05:29');
INSERT INTO `sys_menu` VALUES ('2010005751476031490', '1749431870600404994', '/system/config', 'systemconfig', 'system/config/ConfigList', '', '参数配置', 'SettingOutlined', NULL, 1, 8, 1, 0, 'admin', '2026-01-10 23:08:10', 'admin', '2026-11-27 07:59:31');
INSERT INTO `sys_menu` VALUES ('2018684546272215041', '2026111705000000101', '/log/logoperation', 'logoperation', 'monitor/logoperation/LogOperationList', '', '操作日志', 'FileTextOutlined', NULL, 1, 2, 1, 0, 'admin', '2026-02-03 21:54:36', 'admin', '2026-11-27 07:56:34');
INSERT INTO `sys_menu` VALUES ('2026101704000000001', '1749431870600404994', '/system/account', 'systemaccount', 'system/account/AccountList', 'system:account:list', '账号管理', 'UserOutlined', 'C', 1, 2, 1, 0, 'admin4', '2026-10-17 04:02:00', 'admin', '2026-11-27 07:59:07');
INSERT INTO `sys_menu` VALUES ('2026101704000000002', '2113149146301628418', '/masterdata/person', 'masterdataperson', 'masterdata/person/PersonList', 'system:person:list', '人员管理', 'IdcardOutlined', 'C', 1, 3, 1, 0, 'admin4', '2026-10-17 04:02:00', 'admin4', '2026-10-22 14:05:11');
INSERT INTO `sys_menu` VALUES ('2026102204000000001', NULL, '/report', 'report', NULL, NULL, '报表管理', 'BarChartOutlined', 'M', 0, 6, 1, 0, NULL, NULL, 'admin4', '2026-10-22 14:02:06');
INSERT INTO `sys_menu` VALUES ('2026102204000000002', '2026102204000000001', '/report/list', 'reportlist', 'report/ReportList', 'report:list', '报表列表', 'TableOutlined', 'C', 1, 2, 1, 0, 'admin', '2026-10-22 13:23:18', 'admin4', '2026-10-22 13:29:36');
INSERT INTO `sys_menu` VALUES ('2026102204000000010', '2026102204000000001', '/report/template', 'reporttemplate', 'report/template/TemplateList', 'report:template:list', '模板设计', 'HighlightOutlined', 'C', 1, 1, 1, 0, 'admin', '2026-10-22 13:23:18', 'admin4', '2026-10-22 13:29:12');
INSERT INTO `sys_menu` VALUES ('2026102304000000001', NULL, '/todo', 'todo', 'system/todo/TodoList', 'system:todo:list', '待办事项', 'CarryOutOutlined', 'C', 1, 8, 1, 0, 'admin4', '2026-10-23 16:45:00', 'admin4', '2026-10-24 17:57:06');
INSERT INTO `sys_menu` VALUES ('2026102304000000101', NULL, '/businessprocess', 'businessprocess', NULL, NULL, '流程审批', 'PartitionOutlined', 'M', 0, 5, 1, 0, 'admin', '2026-10-23 11:00:00', 'admin4', '2026-10-24 17:56:46');
INSERT INTO `sys_menu` VALUES ('2026102304000000102', '2026102304000000101', '/businessprocess/definition', 'businessprocessdefinition', 'businessprocess/definition/DefinitionList', 'businessprocess:definition:list', '流程配置', 'NodeIndexOutlined', 'C', 1, 2, 1, 0, 'admin', '2026-10-23 11:00:00', 'admin4', '2026-11-01 22:06:59');
INSERT INTO `sys_menu` VALUES ('2026102304000000103', '2026102304000000101', '/businessprocess/apply', 'businessprocessapply', 'businessprocess/apply/ApplyList', 'businessprocess:apply:list', '发起申请', 'SendOutlined', 'C', 1, 3, 1, 0, 'admin', '2026-10-23 11:00:00', 'admin4', '2026-11-01 22:06:53');
INSERT INTO `sys_menu` VALUES ('2026102304000000104', '2026102304000000101', '/businessprocess/todo', 'businessprocesstodo', 'businessprocess/todo/TodoList', 'businessprocess:task:todo', '待我审批', 'AuditOutlined', 'C', 1, 4, 1, 0, 'admin', '2026-10-23 11:00:00', 'admin4', '2026-11-01 22:06:49');
INSERT INTO `sys_menu` VALUES ('2026102304000000105', '2026102304000000101', '/businessprocess/mine', 'businessprocessmine', 'businessprocess/mine/MineList', 'businessprocess:instance:mine', '我的申请', 'FileDoneOutlined', 'C', 1, 5, 1, 0, 'admin', '2026-10-23 11:00:00', 'admin4', '2026-11-01 22:06:46');
INSERT INTO `sys_menu` VALUES ('2026102304000000106', '2026102304000000101', '/businessprocess/done', 'businessprocessdone', 'businessprocess/done/DoneList', 'businessprocess:task:done', '我已审批', 'CheckSquareOutlined', 'C', 1, 6, 1, 0, 'admin', '2026-10-23 11:00:00', 'admin4', '2026-11-01 22:06:42');
INSERT INTO `sys_menu` VALUES ('2026102504000000101', NULL, '/filecenter', 'filecenter', NULL, NULL, '文件中心', 'FolderOpenOutlined', 'M', 0, 4, 1, 0, NULL, NULL, 'admin4', '2026-10-25 15:17:53');
INSERT INTO `sys_menu` VALUES ('2026102504000000102', '2026102504000000101', '/filecenter/my', 'filecentermy', 'filemanage/my/MyFileList', 'filemanage:file:my', '我的文件', 'FolderOutlined', 'C', 1, 1, 1, 0, 'admin4', '2026-10-25 09:30:00', NULL, NULL);
INSERT INTO `sys_menu` VALUES ('2026102504000000104', '2026102504000000101', '/filecenter/recycle', 'filecenterrecycle', 'filemanage/recycle/RecycleList', 'filemanage:file:recycle', '回收站', 'DeleteOutlined', 'C', 1, 3, 1, 0, 'admin4', '2026-10-25 10:30:00', NULL, NULL);
INSERT INTO `sys_menu` VALUES ('2026102504000000105', '2026102504000000101', '/filecenter/quota', 'filecenterquota', 'filemanage/quota/QuotaList', 'filemanage:quota:list', '配额管理', 'PieChartOutlined', 'C', 1, 4, 1, 0, 'admin4', '2026-10-25 10:30:00', NULL, NULL);
INSERT INTO `sys_menu` VALUES ('2026102515000000101', NULL, '/onlinedoc', 'onlinedoc', NULL, NULL, '在线文档', 'BookOutlined', 'M', 0, 5, 1, 0, NULL, NULL, 'admin4', '2026-10-25 15:05:00');
INSERT INTO `sys_menu` VALUES ('2026102515000000102', '2026102515000000101', '/onlinedoc/mindmap', 'onlinedocmindmap', 'online/mindmap/MindMapList', 'online:mindmap:list', '思维导图', 'PartitionOutlined', 'C', 1, 1, 1, 0, 'admin4', '2026-10-25 15:05:00', NULL, NULL);
INSERT INTO `sys_menu` VALUES ('2026102515000000103', '2026102515000000101', '/onlinedoc/diagram', 'onlinedocdiagram', 'online/diagram/DiagramList', 'online:diagram:list', '流程图', 'ApartmentOutlined', 'C', 1, 2, 1, 0, 'admin4', '2026-10-25 15:05:00', NULL, NULL);
INSERT INTO `sys_menu` VALUES ('2026102515000000104', '2026102515000000101', '/onlinedoc/doc', 'onlinedocdoc', 'online/doc/DocList', 'online:doc:list', 'Office文档', 'FileTextOutlined', 'C', 1, 4, 1, 0, 'admin4', '2026-11-07 22:10:00', NULL, NULL);
INSERT INTO `sys_menu` VALUES ('2026102516000000101', NULL, '/api', 'api', NULL, NULL, '接口服务', 'ApiOutlined', 'M', 0, 6, 1, 0, NULL, NULL, 'admin', '2026-11-27 08:01:55');
INSERT INTO `sys_menu` VALUES ('2026102516000000102', '2026102516000000101', '/apiservice/list', 'apiservicelist', 'api/designer/ApiList', 'api:api:list', '接口管理', 'LinkOutlined', 'C', 1, 1, 1, 0, 'admin4', '2026-10-25 16:20:00', 'admin', '2026-11-27 08:02:00');
INSERT INTO `sys_menu` VALUES ('2026102516000000103', '2026102516000000106', '/collect/data', 'collectdata', 'api/data/DataList', 'api:data:list', '采集数据', 'DatabaseOutlined', 'C', 1, 2, 1, 0, 'admin4', '2026-10-25 16:20:00', 'admin', '2026-11-27 08:03:06');
INSERT INTO `sys_menu` VALUES ('2026102516000000104', '2026102516000000101', '/apiservice/consumer', 'apiserviceconsumer', 'api/consumer/ConsumerList', 'api:consumer:list', '接入方管理', 'TeamOutlined', 'C', 1, 2, 1, 0, 'admin4', '2026-11-14 08:00:00', 'admin', '2026-11-27 08:02:07');
INSERT INTO `sys_menu` VALUES ('2026102516000000105', '2026102516000000101', '/apiservice/docs', 'apiservicedocs', 'api/docs/OpenDocs', 'api:docs:list', '接口文档', 'BookOutlined', 'C', 1, 3, 1, 0, 'admin4', '2026-11-14 08:00:00', 'admin', '2026-11-27 08:02:13');
INSERT INTO `sys_menu` VALUES ('2026102516000000106', NULL, '/collect', 'collect', NULL, NULL, '数据采集', 'CloudDownloadOutlined', 'M', 0, 7, 1, 0, NULL, NULL, 'admin4', '2026-11-14 08:00:00');
INSERT INTO `sys_menu` VALUES ('2026102516000000107', '2026102516000000106', '/collect/task', 'collecttask', 'api/collect/CollectList', 'api:collect:list', '采集任务', 'CloudSyncOutlined', 'C', 1, 1, 1, 0, 'admin4', '2026-11-14 08:00:00', NULL, NULL);
INSERT INTO `sys_menu` VALUES ('2026102804000000101', '2026102304000000101', '/businessprocess/form', 'businessprocessform', 'businessprocess/form/FormList', 'businessprocess:form:list', '在线表单', 'FormOutlined', 'C', 1, 1, 1, 0, 'admin', '2026-10-28 11:00:00', 'admin4', '2026-11-01 22:06:30');
INSERT INTO `sys_menu` VALUES ('2026102807000000101', '2026111705000000101', '/log/api', 'logapi', 'api/logapi/LogApiList', 'api:logapi:list', '接口日志', 'ApiOutlined', 'C', 1, 3, 1, 0, 'admin', '2026-10-28 13:00:00', 'admin', '2026-11-27 07:56:48');
INSERT INTO `sys_menu` VALUES ('2026102807000000102', '2113139662246281218', '/generator/record', 'generatorrecord', 'generator/genrecord/GenRecordList', 'generator:genrecord:list', '生成记录', 'CodeOutlined', 'C', 1, 4, 1, 0, 'admin', '2026-10-28 13:00:00', 'admin', '2026-11-27 08:13:23');
INSERT INTO `sys_menu` VALUES ('2026102914000000001', NULL, '/ai', 'ai', NULL, NULL, 'AI管理', 'RobotOutlined', NULL, 0, 11, 1, 0, 'admin', '2026-10-29 14:06:45', 'admin', '2026-11-27 08:04:03');
INSERT INTO `sys_menu` VALUES ('2026102914000000002', '2026102914000000001', '/ai/kb', 'aikb', 'ai/knowledge/KnowledgeList', NULL, '知识库管理', 'BookOutlined', 'C', 1, 1, 1, 0, 'admin', '2026-10-29 14:06:45', 'admin', '2026-11-27 08:04:33');
INSERT INTO `sys_menu` VALUES ('2026102914000000003', '2026102914000000001', '/ai/kbsearchtest', 'aikbsearchtest', 'ai/knowledge/SearchTest', NULL, '检索测试', 'SearchOutlined', 'C', 1, 2, 1, 0, 'admin', '2026-10-29 14:06:45', 'admin', '2026-11-27 08:05:16');
INSERT INTO `sys_menu` VALUES ('2026102914000000004', '2026102914000000001', '/ai/prompt', 'aiprompt', 'ai/prompt/PromptList', 'ai:prompt:list', '提示词模板', 'BulbOutlined', 'C', 1, 3, 1, 0, 'admin', '2026-11-21 07:00:00', 'admin', '2026-11-27 08:05:34');
INSERT INTO `sys_menu` VALUES ('2026110501000000001', '1749431870600404994', '/system/datasource', 'systemdatasource', 'system/datasource/DatasourceList', 'system:datasource:list', '数据源配置', 'DatabaseOutlined', 'C', 1, 9, 1, 0, 'admin', '2026-11-05 12:00:00', 'admin', '2026-11-27 07:59:39');
INSERT INTO `sys_menu` VALUES ('2026111305000000102', '2026102515000000101', '/onlinedoc/gantt', 'onlinedocgantt', 'plan/PlanList', 'gantt:project:list', '甘特图', 'BarChartOutlined', 'C', 1, 3, 1, 0, 'admin', '2026-11-13 12:00:00', NULL, NULL);
INSERT INTO `sys_menu` VALUES ('2026111504000000201', '1749431870600404994', '/system/job', 'systemjob', 'system/job/JobList', 'system:job:list', '定时任务', 'ScheduleOutlined', 'C', 1, 50, 1, 0, NULL, NULL, 'admin', '2026-11-27 07:59:47');
INSERT INTO `sys_menu` VALUES ('2026111504000000202', '2026111705000000101', '/log/job', 'logjob', 'system/job/JobLog', 'system:job:log', '定时任务', 'FileTextOutlined', 'C', 1, 5, 1, 0, NULL, NULL, 'admin', '2026-11-27 07:58:06');
INSERT INTO `sys_menu` VALUES ('2026111705000000101', NULL, '/log', 'log', NULL, NULL, '日志管理', 'FileTextOutlined', 'M', 0, 4, 1, 0, 'admin', '2026-11-17 05:30:00', NULL, NULL);
INSERT INTO `sys_menu` VALUES ('2026112101000000101', '2026111705000000101', '/log/ai', 'logai', 'ai/aiaudit/AiAuditList', 'ai:aiaudit:list', 'AI日志', 'AuditOutlined', 'C', 1, 4, 1, 0, 'admin', '2026-11-21 01:00:00', 'admin', '2026-11-27 07:57:57');
INSERT INTO `sys_menu` VALUES ('2026112101000000102', '2026102914000000001', '/ai/quota', 'aiquota', 'ai/aiquota/AiQuotaList', 'ai:aiquota:list', '配额管理', 'DashboardOutlined', 'C', 1, 4, 1, 0, 'admin', '2026-11-21 01:00:00', 'admin', '2026-11-27 08:06:46');
INSERT INTO `sys_menu` VALUES ('2026112101000000103', '2026102914000000001', '/ai/usage', 'aiusage', 'ai/aiusage/AiUsageList', 'ai:aiusage:list', '用量看板', 'BarChartOutlined', 'C', 1, 5, 1, 0, 'admin', '2026-11-21 08:10:00', 'admin', '2026-11-27 08:06:52');
INSERT INTO `sys_menu` VALUES ('2026112201000000104', '2026102914000000001', '/ai/config', 'aiconfig', 'ai/config/ConfigList', 'ai:config:list', 'AI配置', 'SettingOutlined', 'C', 1, 6, 1, 0, 'admin', '2026-11-22 08:00:00', 'admin', '2026-11-27 08:07:00');
INSERT INTO `sys_menu` VALUES ('2026112201000000105', '2026102914000000001', '/ai/health', 'aihealth', 'ai/health/HealthList', 'ai:health:list', '健康检查', 'HeartOutlined', 'C', 1, 7, 1, 0, 'admin', '2026-11-22 08:40:00', 'admin', '2026-11-27 08:07:07');
INSERT INTO `sys_menu` VALUES ('2026112201000000106', '2026102914000000001', '/ai/session', 'aisession', 'ai/session/SessionList', 'ai:session:list', '会话管理', 'MessageOutlined', 'C', 1, 8, 1, 0, 'admin', '2026-11-22 08:45:00', 'admin', '2026-11-27 08:07:14');
INSERT INTO `sys_menu` VALUES ('2111231618197430273', NULL, '/visualization', 'visualization', 'visualization/VisualizationDesign', 'visualization:design', '数据大屏', 'FundProjectionScreenOutlined', 'C', 1, 7, 1, 0, 'admin4', '2026-10-17 07:03:37', 'admin', '2026-10-23 16:41:17');
INSERT INTO `sys_menu` VALUES ('2112062509100000001', '2113139662246281218', '/generator/profile', 'generatorprofile', 'generator/profile/GenProfileList', '', '项目预设', 'SettingOutlined', 'C', 1, 2, 1, 0, 'admin4', '2026-10-20 09:10:00', 'admin4', '2026-10-22 13:42:54');
INSERT INTO `sys_menu` VALUES ('2113139662246281218', NULL, '/generator', 'generator', '', '', '代码生成', 'CodeOutlined', NULL, 0, 10, 1, 0, 'admin4', '2026-10-22 13:25:30', 'admin', '2026-11-27 08:13:16');
INSERT INTO `sys_menu` VALUES ('2113149146301628418', NULL, '/masterdata', 'masterdata', '', '', '基础数据', 'DatabaseOutlined', NULL, 0, 1, 1, 0, 'admin4', '2026-10-22 14:03:12', 'admin4', '2026-10-22 14:03:50');
INSERT INTO `sys_menu` VALUES ('2026112915000000001', NULL, '/helpcenter', 'helpcenter', 'system/helpcenter/HelpCenter', 'system:helpcenter:list', '帮助中心', 'QuestionCircleOutlined', 'C', 1, 12, 1, 0, 'admin', '2026-11-29 15:06:08', NULL, NULL);

-- ----------------------------
-- Table structure for sys_notice
-- ----------------------------
DROP TABLE IF EXISTS `sys_notice`;
CREATE TABLE `sys_notice`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `title` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '通知标题',
  `content` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '兼容列：服务端派生的净化 HTML',
  `content_json` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '权威副本：schema v1 的 Tiptap JSON',
  `content_text` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '纯文本摘要：列表/检索，服务端派生',
  `content_format` tinyint NOT NULL DEFAULT 1 COMMENT '1=存量 Quill HTML 2=Tiptap JSON',
  `publish_type` tinyint NOT NULL DEFAULT 1 COMMENT '发布方式(1立即发布 2定时发布)',
  `publish_time` datetime NULL DEFAULT NULL COMMENT '定时发布时间（publish_type=2 时必填）',
  `status` int NULL DEFAULT 1 COMMENT '状态(0待发布 1已发布 2已撤销 3已取消定时)',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_notice_schedule`(`status` ASC, `publish_time` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '通知表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_notice
-- ----------------------------
INSERT INTO `sys_notice` VALUES ('2116899043685429249', '通知-测试001', '<p>通知</p><p><br></p><p>测试001</p>', NULL, '通知 测试001', 1, 1, NULL, 1, 'admin4', '2026-11-01 22:23:57', 'admin4', '2026-11-01 22:23:57');
INSERT INTO `sys_notice` VALUES ('demo-dash-notice-01', '关于开展 2026 年度信息安全培训的通知', '<p>请各部门于 11 月 20 日前组织完成年度信息安全培训并反馈签到表。</p>', NULL, '请各部门于 11 月 20 日前组织完成年度信息安全培训并反馈签到表。', 1, 1, '2026-11-09 09:05:00', 1, 'admin', '2026-11-09 09:05:00', 'admin', '2026-11-09 09:05:00');
INSERT INTO `sys_notice` VALUES ('demo-dash-notice-02', '数据大屏与报表模块功能更新说明', '<p>本次更新新增大屏首页设置、报表异步导出与数据集缓存策略，详见附件。</p>', NULL, '本次更新新增大屏首页设置、报表异步导出与数据集缓存策略。', 1, 1, '2026-11-10 11:20:00', 1, 'admin', '2026-11-10 11:20:00', 'admin', '2026-11-10 11:20:00');
INSERT INTO `sys_notice` VALUES ('demo-dash-notice-03', '11 月员工生日会及文体活动安排', '<p>本月生日会定于 11 月 21 日下午 15:30 在三层多功能厅举行，欢迎参加。</p>', NULL, '本月生日会定于 11 月 21 日下午 15:30 在三层多功能厅举行。', 1, 1, '2026-11-11 14:35:00', 1, 'admin', '2026-11-11 14:35:00', 'admin', '2026-11-11 14:35:00');
INSERT INTO `sys_notice` VALUES ('demo-dash-notice-04', '关于启用统一身份认证与密码策略的通知', '<p>系统将于下周启用统一身份认证，密码有效期调整为 90 天，请及时更新。</p>', NULL, '系统将于下周启用统一身份认证，密码有效期调整为 90 天。', 1, 1, '2026-11-12 10:05:00', 1, 'admin', '2026-11-12 10:05:00', 'admin', '2026-11-12 10:05:00');
INSERT INTO `sys_notice` VALUES ('demo-dash-notice-05', '新版《费用报销管理规范》上线公告', '<p>新版报销规范自 11 月 16 日起执行，出差申请需同步上传行程单与票据。</p>', NULL, '新版报销规范自 11 月 16 日起执行，出差申请需同步上传行程单与票据。', 1, 1, '2026-11-12 16:20:00', 1, 'admin', '2026-11-12 16:20:00', 'admin', '2026-11-12 16:20:00');
INSERT INTO `sys_notice` VALUES ('demo-dash-notice-06', '第四季度经营分析会材料提交通知', '<p>请各部门于 11 月 14 日 17:00 前提交 Q4 经营分析材料至经营管理部。</p>', NULL, '请各部门于 11 月 14 日 17:00 前提交 Q4 经营分析材料。', 1, 1, '2026-11-13 08:30:00', 1, 'admin', '2026-11-13 08:30:00', 'admin', '2026-11-13 08:30:00');
INSERT INTO `sys_notice` VALUES ('demo-dash-notice-07', '关于 11 月 15 日系统维护窗口的通知', '<p>11 月 15 日 22:00 至次日 02:00 进行数据库与缓存集群维护，期间系统暂停服务。</p>', NULL, '11 月 15 日 22:00 至次日 02:00 进行系统维护，期间暂停服务。', 1, 1, '2026-11-13 09:12:00', 1, 'admin', '2026-11-13 09:12:00', 'admin', '2026-11-13 09:12:00');

-- ----------------------------
-- Table structure for sys_notice_status
-- ----------------------------
DROP TABLE IF EXISTS `sys_notice_status`;
CREATE TABLE `sys_notice_status`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `notice_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '通知编码',
  `user_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '用户',
  `read_status` tinyint(1) NULL DEFAULT 0 COMMENT '是否已读(0未读1已读)',
  `read_time` datetime NULL DEFAULT NULL COMMENT '阅读时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_notice_status_notice`(`notice_id` ASC) USING BTREE,
  INDEX `idx_notice_status_user`(`user_id` ASC, `read_status` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '通知 阅读状态表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_notice_status
-- ----------------------------
INSERT INTO `sys_notice_status` VALUES ('2116899043714789377', '2116899043685429249', 'admin4', 0, NULL);
INSERT INTO `sys_notice_status` VALUES ('demo-dash-ns-a4-01', 'demo-dash-notice-01', 'admin4', 1, '2026-11-09 10:18:00');
INSERT INTO `sys_notice_status` VALUES ('demo-dash-ns-a4-02', 'demo-dash-notice-02', 'admin4', 0, NULL);
INSERT INTO `sys_notice_status` VALUES ('demo-dash-ns-a4-03', 'demo-dash-notice-03', 'admin4', 0, NULL);
INSERT INTO `sys_notice_status` VALUES ('demo-dash-ns-a4-04', 'demo-dash-notice-04', 'admin4', 0, NULL);
INSERT INTO `sys_notice_status` VALUES ('demo-dash-ns-a4-05', 'demo-dash-notice-05', 'admin4', 0, NULL);
INSERT INTO `sys_notice_status` VALUES ('demo-dash-ns-a4-06', 'demo-dash-notice-06', 'admin4', 0, NULL);
INSERT INTO `sys_notice_status` VALUES ('demo-dash-ns-a4-07', 'demo-dash-notice-07', 'admin4', 0, NULL);
INSERT INTO `sys_notice_status` VALUES ('demo-dash-ns-ad-01', 'demo-dash-notice-01', 'admin', 1, '2026-11-09 10:18:00');
INSERT INTO `sys_notice_status` VALUES ('demo-dash-ns-ad-02', 'demo-dash-notice-02', 'admin', 0, NULL);
INSERT INTO `sys_notice_status` VALUES ('demo-dash-ns-ad-03', 'demo-dash-notice-03', 'admin', 0, NULL);
INSERT INTO `sys_notice_status` VALUES ('demo-dash-ns-ad-04', 'demo-dash-notice-04', 'admin', 0, NULL);
INSERT INTO `sys_notice_status` VALUES ('demo-dash-ns-ad-05', 'demo-dash-notice-05', 'admin', 0, NULL);
INSERT INTO `sys_notice_status` VALUES ('demo-dash-ns-ad-06', 'demo-dash-notice-06', 'admin', 0, NULL);
INSERT INTO `sys_notice_status` VALUES ('demo-dash-ns-ad-07', 'demo-dash-notice-07', 'admin', 0, NULL);

-- ----------------------------
-- Table structure for sys_notice_target
-- ----------------------------
DROP TABLE IF EXISTS `sys_notice_target`;
CREATE TABLE `sys_notice_target`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `notice_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '通知ID',
  `target_type` tinyint NOT NULL COMMENT '范围类型(1全部人员 2部门 3角色 4人员)',
  `target_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '部门编码 / 角色ID / 登录名；全部人员为 NULL',
  `target_name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '范围显示名（发布时快照）',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_notice_target_notice`(`notice_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '通知 接收范围表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_notice_target
-- ----------------------------
INSERT INTO `sys_notice_target` VALUES ('demo-dash-nt-01', 'demo-dash-notice-01', 1, NULL, '全部人员');
INSERT INTO `sys_notice_target` VALUES ('demo-dash-nt-02', 'demo-dash-notice-02', 1, NULL, '全部人员');
INSERT INTO `sys_notice_target` VALUES ('demo-dash-nt-03', 'demo-dash-notice-03', 1, NULL, '全部人员');
INSERT INTO `sys_notice_target` VALUES ('demo-dash-nt-04', 'demo-dash-notice-04', 1, NULL, '全部人员');
INSERT INTO `sys_notice_target` VALUES ('demo-dash-nt-05', 'demo-dash-notice-05', 1, NULL, '全部人员');
INSERT INTO `sys_notice_target` VALUES ('demo-dash-nt-06', 'demo-dash-notice-06', 1, NULL, '全部人员');
INSERT INTO `sys_notice_target` VALUES ('demo-dash-nt-07', 'demo-dash-notice-07', 1, NULL, '全部人员');

-- ----------------------------
-- Table structure for sys_role
-- ----------------------------
DROP TABLE IF EXISTS `sys_role`;
CREATE TABLE `sys_role`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `role_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '角色编码',
  `role_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '角色名称',
  `role_description` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '角色描述',
  `order_no` int NULL DEFAULT NULL COMMENT '排序码',
  `status` tinyint(1) NULL DEFAULT NULL COMMENT '状态（1启用，0停用）',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '角色表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_role
-- ----------------------------
INSERT INTO `sys_role` VALUES ('1745438525662351362', 'common', '普通用户', '普通用户', 2, 1, 0, NULL, NULL, 'admin', '2024-04-16 22:25:46');
INSERT INTO `sys_role` VALUES ('1750881083171422209', 'admin', '管理员', '管理员', 1, 1, 0, 'admin', '2024-01-26 21:59:15', 'admin', '2024-04-16 20:20:04');

-- ----------------------------
-- Table structure for sys_role_menu
-- ----------------------------
DROP TABLE IF EXISTS `sys_role_menu`;
CREATE TABLE `sys_role_menu`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `role_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '角色ID',
  `menu_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '权限ID',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '角色权限关系表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_role_menu
-- ----------------------------
INSERT INTO `sys_role_menu` VALUES ('2126105747790696449', '1750881083171422209', '2026102304000000001');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696450', '1750881083171422209', '1754784215470551042');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696451', '1750881083171422209', '1755046069899927554');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696452', '1750881083171422209', '2026102204000000001');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696453', '1750881083171422209', '2026102204000000010');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696454', '1750881083171422209', '2026102914000000001');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696455', '1750881083171422209', '2026102914000000003');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696456', '1750881083171422209', '2026102914000000004');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696457', '1750881083171422209', '1980379819136446465');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696458', '1750881083171422209', '1980380162117267458');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696459', '1750881083171422209', '1754785169498550273');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696460', '1750881083171422209', '2113139662246281218');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696461', '1750881083171422209', '2112062509100000001');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696462', '1750881083171422209', '2026102914000000002');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696463', '1750881083171422209', '2113149146301628418');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696464', '1750881083171422209', '1749432380376113155');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696465', '1750881083171422209', '1749431870600404994');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696466', '1750881083171422209', '1749432380376113154');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696467', '1750881083171422209', '2026111705000000101');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696468', '1750881083171422209', '2026111504000000202');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696469', '1750881083171422209', '1754788962474766338');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696470', '1750881083171422209', '1755046069899927566');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696471', '1750881083171422209', '2026111504000000201');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696472', '1750881083171422209', '2026102304000000101');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696473', '1750881083171422209', '2026102804000000101');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696474', '1750881083171422209', '2026102515000000101');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696475', '1750881083171422209', '2026111305000000102');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696476', '1750881083171422209', '2026102304000000102');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696477', '1750881083171422209', '1754788628566224898');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696478', '1750881083171422209', '2026102304000000103');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696479', '1750881083171422209', '2026102304000000104');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696480', '1750881083171422209', '1749432617295568897');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696481', '1750881083171422209', '2010005751476031490');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696482', '1750881083171422209', '1749432617295568898');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696483', '1750881083171422209', '2026101704000000002');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696484', '1750881083171422209', '2026101704000000001');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696485', '1750881083171422209', '2010005313825574914');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696486', '1750881083171422209', '2026102304000000105');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696487', '1750881083171422209', '2026102304000000106');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696488', '1750881083171422209', '1980380293801635841');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696489', '1750881083171422209', '2026102504000000101');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696490', '1750881083171422209', '2026102504000000105');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696491', '1750881083171422209', '2026110501000000001');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696492', '1750881083171422209', '2026102504000000104');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696493', '1750881083171422209', '2026102807000000101');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696494', '1750881083171422209', '2111231618197430273');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696495', '1750881083171422209', '2026102504000000102');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696496', '1750881083171422209', '2026102807000000102');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696497', '1750881083171422209', '2026102516000000106');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696498', '1750881083171422209', '2026102516000000107');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696499', '1750881083171422209', '2026112201000000106');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696500', '1750881083171422209', '2026102516000000101');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696501', '1750881083171422209', '2026102516000000105');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696502', '1750881083171422209', '2026102516000000104');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696503', '1750881083171422209', '2026102516000000103');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696504', '1750881083171422209', '2026102516000000102');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696505', '1750881083171422209', '2026112201000000104');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696506', '1750881083171422209', '2026112201000000105');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696507', '1750881083171422209', '2026102515000000104');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696508', '1750881083171422209', '2026102515000000103');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696509', '1750881083171422209', '2026102515000000102');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696510', '1750881083171422209', '2026102204000000002');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696511', '1750881083171422209', '2026112101000000103');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696512', '1750881083171422209', '1980380019431239681');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696513', '1750881083171422209', '2026112101000000101');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696514', '1750881083171422209', '2026112101000000102');
INSERT INTO `sys_role_menu` VALUES ('2126105747790696515', '1750881083171422209', '2018684546272215041');
INSERT INTO `sys_role_menu` VALUES ('2126105932285546498', '1745438525662351362', '1980379819136446465');
INSERT INTO `sys_role_menu` VALUES ('2126105932285546499', '1745438525662351362', '1980380293801635841');
INSERT INTO `sys_role_menu` VALUES ('2126105932285546500', '1745438525662351362', '2026102304000000101');
INSERT INTO `sys_role_menu` VALUES ('2126105932285546501', '1745438525662351362', '2026102304000000103');
INSERT INTO `sys_role_menu` VALUES ('2126105932285546502', '1745438525662351362', '2026102504000000101');
INSERT INTO `sys_role_menu` VALUES ('2126105932285546503', '1745438525662351362', '2026102504000000104');
INSERT INTO `sys_role_menu` VALUES ('2126105932285546504', '1745438525662351362', '2111231618197430273');
INSERT INTO `sys_role_menu` VALUES ('2126105932285546505', '1745438525662351362', '2026102504000000102');
INSERT INTO `sys_role_menu` VALUES ('2126105932285546506', '1745438525662351362', '2026102304000000001');
INSERT INTO `sys_role_menu` VALUES ('2126105932285546507', '1745438525662351362', '2026101704000000002');
INSERT INTO `sys_role_menu` VALUES ('2126105932285546508', '1745438525662351362', '2113149146301628418');
INSERT INTO `sys_role_menu` VALUES ('2126105932285546509', '1745438525662351362', '2026102515000000104');
INSERT INTO `sys_role_menu` VALUES ('2126105932285546510', '1745438525662351362', '2026102515000000103');
INSERT INTO `sys_role_menu` VALUES ('2126105932285546511', '1745438525662351362', '2026102515000000102');
INSERT INTO `sys_role_menu` VALUES ('2126105932285546512', '1745438525662351362', '2026102204000000001');
INSERT INTO `sys_role_menu` VALUES ('2126105932285546513', '1745438525662351362', '2026102204000000002');
INSERT INTO `sys_role_menu` VALUES ('2126105932285546514', '1745438525662351362', '2026102515000000101');
INSERT INTO `sys_role_menu` VALUES ('2126105932285546515', '1745438525662351362', '2010005313825574914');
INSERT INTO `sys_role_menu` VALUES ('2126105932285546516', '1745438525662351362', '2026111305000000102');
INSERT INTO `sys_role_menu` VALUES ('2126105932285546517', '1745438525662351362', '2026102304000000105');
INSERT INTO `sys_role_menu` VALUES ('2126105932285546518', '1745438525662351362', '1749432380376113155');
INSERT INTO `sys_role_menu` VALUES ('2126112915000000001', '1750881083171422209', '2026112915000000001');
INSERT INTO `sys_role_menu` VALUES ('2126112915000000002', '1745438525662351362', '2026112915000000001');

-- ----------------------------
-- Table structure for sys_todo
-- ----------------------------
DROP TABLE IF EXISTS `sys_todo`;
CREATE TABLE `sys_todo`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `user_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '所属用户（sys_account.user_name）',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '待办事项',
  `todo_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '待办类型（字典 todo_type，接口层必填，历史数据可为空）',
  `priority` tinyint NOT NULL DEFAULT 2 COMMENT '优先级（1高 2中 3低）',
  `due_date` datetime NULL DEFAULT NULL COMMENT '截止时间',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态（0待办 1完成）',
  `finish_time` datetime NULL DEFAULT NULL COMMENT '完成时间',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_sys_todo_user_status`(`user_name` ASC, `status` ASC) USING BTREE,
  INDEX `idx_sys_todo_user_type`(`user_name` ASC, `todo_type` ASC) USING BTREE,
  INDEX `idx_sys_todo_due_date`(`due_date` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '系统待办' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_todo
-- ----------------------------
INSERT INTO `sys_todo` VALUES ('2116898604042678274', 'admin4', '代办-测试001', NULL, 2, '2036-06-06 06:06:06', 0, NULL, 'admin4', '2026-11-01 22:22:12', 'admin4', '2026-11-01 22:22:12');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-a4-01', 'admin4', '跟进统一身份认证与 OA 联调进度', 'company', 1, '2026-11-08 18:00:00', 0, NULL, 'admin4', '2026-11-05 09:10:00', 'admin4', '2026-11-05 09:10:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-a4-02', 'admin4', '汇总各部门 Q4 预算执行明细', 'company', 1, '2026-11-13 18:00:00', 0, NULL, 'admin4', '2026-11-10 09:12:00', 'admin4', '2026-11-10 09:12:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-a4-03', 'admin4', '审核费用报销流程节点配置变更', 'company', 1, '2026-11-13 15:30:00', 0, NULL, 'admin4', '2026-11-11 10:24:00', 'admin4', '2026-11-11 10:24:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-a4-04', 'admin4', '与市场部确认评审会会议室及议程', 'company', 2, '2026-11-13 17:00:00', 0, NULL, 'admin4', '2026-11-11 15:40:00', 'admin4', '2026-11-11 15:40:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-a4-05', 'admin4', '更新数据大屏首页指标口径说明', 'company', 2, '2026-11-13 12:00:00', 1, '2026-11-13 12:00:00', 'admin4', '2026-11-12 08:30:00', 'admin4', '2026-11-12 08:30:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-a4-06', 'admin4', '确认甘特图演示项目排期', 'company', 2, '2026-11-12 18:00:00', 1, '2026-11-12 18:00:00', 'admin4', '2026-11-09 14:05:00', 'admin4', '2026-11-09 14:05:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-a4-07', 'admin4', '提交 11 月信息安全培训签到表', 'company', 3, '2026-11-14 18:00:00', 0, NULL, 'admin4', '2026-11-10 16:32:00', 'admin4', '2026-11-10 16:32:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-a4-08', 'admin4', '复核供应商准入资料与资质附件', 'company', 2, '2026-11-17 18:00:00', 0, NULL, 'admin4', '2026-11-12 11:08:00', 'admin4', '2026-11-12 11:08:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-a4-09', 'admin4', '整理年度资产盘点差异清单', 'company', 2, '2026-11-20 18:00:00', 0, NULL, 'admin4', '2026-11-12 17:45:00', 'admin4', '2026-11-12 17:45:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-a4-10', 'admin4', '编写接口服务压测报告', 'company', 3, '2026-11-25 18:00:00', 0, NULL, 'admin4', '2026-11-13 09:20:00', 'admin4', '2026-11-13 09:20:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-a4-11', 'admin4', '完成第四季度绩效自评', 'company', 2, '2026-11-28 18:00:00', 0, NULL, 'admin4', '2026-11-13 09:26:00', 'admin4', '2026-11-13 09:26:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-a4-12', 'admin4', '归档 11 月项目周报与会议纪要', 'company', 3, '2026-11-30 18:00:00', 0, NULL, 'admin4', '2026-11-13 09:31:00', 'admin4', '2026-11-13 09:31:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-ad-01', 'admin', '跟进统一身份认证与 OA 联调进度', 'company', 1, '2026-11-08 18:00:00', 0, NULL, 'admin', '2026-11-05 09:10:00', 'admin', '2026-11-05 09:10:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-ad-02', 'admin', '汇总各部门 Q4 预算执行明细', 'company', 1, '2026-11-13 18:00:00', 0, NULL, 'admin', '2026-11-10 09:12:00', 'admin', '2026-11-10 09:12:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-ad-03', 'admin', '审核费用报销流程节点配置变更', 'company', 1, '2026-11-13 15:30:00', 0, NULL, 'admin', '2026-11-11 10:24:00', 'admin', '2026-11-11 10:24:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-ad-04', 'admin', '与市场部确认评审会会议室及议程', 'company', 2, '2026-11-13 17:00:00', 0, NULL, 'admin', '2026-11-11 15:40:00', 'admin', '2026-11-11 15:40:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-ad-05', 'admin', '更新数据大屏首页指标口径说明', 'company', 2, '2026-11-13 12:00:00', 1, '2026-11-13 12:00:00', 'admin', '2026-11-12 08:30:00', 'admin', '2026-11-12 08:30:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-ad-06', 'admin', '确认甘特图演示项目排期', 'company', 2, '2026-11-12 18:00:00', 1, '2026-11-12 18:00:00', 'admin', '2026-11-09 14:05:00', 'admin', '2026-11-09 14:05:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-ad-07', 'admin', '提交 11 月信息安全培训签到表', 'company', 3, '2026-11-14 18:00:00', 0, NULL, 'admin', '2026-11-10 16:32:00', 'admin', '2026-11-10 16:32:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-ad-08', 'admin', '复核供应商准入资料与资质附件', 'company', 2, '2026-11-17 18:00:00', 0, NULL, 'admin', '2026-11-12 11:08:00', 'admin', '2026-11-12 11:08:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-ad-09', 'admin', '整理年度资产盘点差异清单', 'company', 2, '2026-11-20 18:00:00', 0, NULL, 'admin', '2026-11-12 17:45:00', 'admin', '2026-11-12 17:45:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-ad-10', 'admin', '编写接口服务压测报告', 'company', 3, '2026-11-25 18:00:00', 0, NULL, 'admin', '2026-11-13 09:20:00', 'admin', '2026-11-13 09:20:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-ad-11', 'admin', '完成第四季度绩效自评', 'company', 2, '2026-11-28 18:00:00', 0, NULL, 'admin', '2026-11-13 09:26:00', 'admin', '2026-11-13 09:26:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-ad-12', 'admin', '归档 11 月项目周报与会议纪要', 'company', 3, '2026-11-30 18:00:00', 0, NULL, 'admin', '2026-11-13 09:31:00', 'admin', '2026-11-13 09:31:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-ad-13', 'admin', '预约周末体检并取报告', 'life', 3, '2026-11-21 10:00:00', 0, NULL, 'admin', '2026-11-14 09:05:00', 'admin', '2026-11-14 09:05:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-ad-14', 'admin', '周三傍晚 5 公里慢跑', 'sport', 3, '2026-11-18 19:30:00', 0, NULL, 'admin', '2026-11-14 09:06:00', 'admin', '2026-11-14 09:06:00');
INSERT INTO `sys_todo` VALUES ('demo-dash-todo-ad-15', 'admin', '整理个人年度学习计划', 'personal', 3, '2026-11-24 21:00:00', 0, NULL, 'admin', '2026-11-14 09:07:00', 'admin', '2026-11-14 09:07:00');

-- ----------------------------
-- Table structure for sys_user_shortcut
-- ----------------------------
DROP TABLE IF EXISTS `sys_user_shortcut`;
CREATE TABLE `sys_user_shortcut`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `user_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '所属用户（sys_account.user_name）',
  `menu_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '菜单 id（sys_menu.id）',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '排序号（展示顺序）',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_sys_user_shortcut_user_menu`(`user_name` ASC, `menu_id` ASC) USING BTREE,
  INDEX `idx_sys_user_shortcut_user_sort`(`user_name` ASC, `sort_no` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户自定义快捷菜单' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_user_shortcut
-- ----------------------------
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-a4-01', 'admin4', '2026101704000000002', 1, 'admin4', '2026-11-13 08:00:00', 'admin4', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-a4-02', 'admin4', '1749432380376113155', 2, 'admin4', '2026-11-13 08:00:00', 'admin4', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-a4-03', 'admin4', '2026101704000000001', 3, 'admin4', '2026-11-13 08:00:00', 'admin4', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-a4-04', 'admin4', '1749432380376113154', 4, 'admin4', '2026-11-13 08:00:00', 'admin4', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-a4-05', 'admin4', '1749432617295568897', 5, 'admin4', '2026-11-13 08:00:00', 'admin4', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-a4-06', 'admin4', '1749432617295568898', 6, 'admin4', '2026-11-13 08:00:00', 'admin4', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-a4-07', 'admin4', '1980380293801635841', 7, 'admin4', '2026-11-13 08:00:00', 'admin4', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-a4-08', 'admin4', '2026102304000000001', 8, 'admin4', '2026-11-13 08:00:00', 'admin4', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-a4-09', 'admin4', '2026102304000000104', 9, 'admin4', '2026-11-13 08:00:00', 'admin4', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-a4-10', 'admin4', '2026102204000000002', 10, 'admin4', '2026-11-13 08:00:00', 'admin4', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-a4-11', 'admin4', '2026102504000000102', 11, 'admin4', '2026-11-13 08:00:00', 'admin4', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-a4-12', 'admin4', '2026102515000000104', 12, 'admin4', '2026-11-13 08:00:00', 'admin4', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-a4-13', 'admin4', '2026102515000000103', 13, 'admin4', '2026-11-13 08:00:00', 'admin4', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-a4-14', 'admin4', '2026111305000000102', 14, 'admin4', '2026-11-13 08:00:00', 'admin4', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-a4-15', 'admin4', '2111231618197430273', 15, 'admin4', '2026-11-13 08:00:00', 'admin4', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-a4-16', 'admin4', '1754785169498550273', 16, 'admin4', '2026-11-13 08:00:00', 'admin4', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-ad-01', 'admin', '2026101704000000002', 1, 'admin', '2026-11-13 08:00:00', 'admin', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-ad-02', 'admin', '1749432380376113155', 2, 'admin', '2026-11-13 08:00:00', 'admin', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-ad-03', 'admin', '2026101704000000001', 3, 'admin', '2026-11-13 08:00:00', 'admin', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-ad-04', 'admin', '1749432380376113154', 4, 'admin', '2026-11-13 08:00:00', 'admin', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-ad-05', 'admin', '1749432617295568897', 5, 'admin', '2026-11-13 08:00:00', 'admin', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-ad-06', 'admin', '1749432617295568898', 6, 'admin', '2026-11-13 08:00:00', 'admin', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-ad-07', 'admin', '1980380293801635841', 7, 'admin', '2026-11-13 08:00:00', 'admin', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-ad-08', 'admin', '2026102304000000001', 8, 'admin', '2026-11-13 08:00:00', 'admin', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-ad-09', 'admin', '2026102304000000104', 9, 'admin', '2026-11-13 08:00:00', 'admin', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-ad-10', 'admin', '2026102204000000002', 10, 'admin', '2026-11-13 08:00:00', 'admin', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-ad-11', 'admin', '2026102504000000102', 11, 'admin', '2026-11-13 08:00:00', 'admin', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-ad-12', 'admin', '2026102515000000104', 12, 'admin', '2026-11-13 08:00:00', 'admin', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-ad-13', 'admin', '2026102515000000103', 13, 'admin', '2026-11-13 08:00:00', 'admin', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-ad-14', 'admin', '2026111305000000102', 14, 'admin', '2026-11-13 08:00:00', 'admin', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-ad-15', 'admin', '2111231618197430273', 15, 'admin', '2026-11-13 08:00:00', 'admin', '2026-11-13 08:00:00');
INSERT INTO `sys_user_shortcut` VALUES ('demo-dash-sc-ad-16', 'admin', '1754785169498550273', 16, 'admin', '2026-11-13 08:00:00', 'admin', '2026-11-13 08:00:00');

-- ----------------------------
-- Table structure for vis_dataset
-- ----------------------------
DROP TABLE IF EXISTS `vis_dataset`;
CREATE TABLE `vis_dataset`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `screen_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '所属大屏ID',
  `dataset_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '数据集编码（同一大屏内唯一，组件按它引用）',
  `dataset_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '数据集名称',
  `sql_text` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '查询 SQL（只允许单条 SELECT，服务端做安全校验）',
  `ds_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '外部数据源ID（为空=系统主库；其他值=sys_datasource.id）',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_vis_dataset_screen`(`screen_id` ASC) USING BTREE,
  INDEX `idx_vis_dataset_key`(`screen_id` ASC, `dataset_key` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '大屏数据集' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of vis_dataset
-- ----------------------------

-- ----------------------------
-- Table structure for vis_screen
-- ----------------------------
DROP TABLE IF EXISTS `vis_screen`;
CREATE TABLE `vis_screen`  (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主键',
  `screen_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '大屏编码（展示页路由用，全库唯一）',
  `screen_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '大屏名称',
  `config_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '大屏配置 JSON（画布 + 组件布局/样式/数据映射）',
  `thumbnail` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '缩略图（相对路径，列表/画廊展示用）',
  `status` tinyint(1) NULL DEFAULT 0 COMMENT '状态（0草稿 1已发布 2停用）',
  `is_home` tinyint(1) NOT NULL DEFAULT 0 COMMENT '大屏首页标记（0否 1是，全局仅一张）',
  `publish_time` datetime NULL DEFAULT NULL COMMENT '发布时间',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  `del_flag` tinyint(1) NULL DEFAULT 0 COMMENT '删除状态（0正常，1已删除）',
  `create_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `screen_type` tinyint(1) NOT NULL DEFAULT 0 COMMENT '大屏类型（0二维 1三维 2混合；由 config_json 的 mode 派生）',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_vis_screen_code`(`screen_code` ASC) USING BTREE,
  INDEX `idx_vis_screen_status`(`status` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '数据大屏' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of vis_screen
-- ----------------------------
INSERT INTO `vis_screen` VALUES ('2116897896685891585', 'DP_TEST001', '大屏-测试001', '{\"canvas\":{\"width\":1920,\"height\":1080,\"background\":\"#0b1020\",\"backgroundImage\":\"\",\"scaleMode\":\"fit\",\"showGrid\":true},\"widgets\":[{\"id\":\"w_mvxx24c2_n9rxt\",\"type\":\"number\",\"name\":\"数值指标\",\"x\":100,\"y\":100,\"w\":320,\"h\":150,\"zIndex\":1,\"props\":{\"title\":\"指标名称\",\"unit\":\"\",\"precision\":0,\"fontSize\":40,\"color\":\"#40a9ff\",\"titleColor\":\"#cfe3ff\",\"background\":\"rgba(23,44,86,0.55)\",\"borderColor\":\"rgba(64,169,255,0.35)\"},\"data\":{\"mode\":\"static\",\"datasetKey\":\"\",\"staticRows\":[{\"name\":\"一月\",\"value\":120},{\"name\":\"二月\",\"value\":180},{\"name\":\"三月\",\"value\":150},{\"name\":\"四月\",\"value\":240}],\"mapping\":{\"x\":\"name\",\"y\":\"value\",\"name\":\"name\",\"value\":\"value\"}}},{\"id\":\"w_mvxx27nb_mgr9f\",\"type\":\"text\",\"name\":\"文本\",\"x\":596,\"y\":40,\"w\":420,\"h\":64,\"zIndex\":2,\"props\":{\"text\":\"文本内容\",\"fontSize\":28,\"color\":\"#ffffff\",\"fontWeight\":\"bold\",\"align\":\"left\",\"background\":\"transparent\",\"letterSpacing\":0},\"data\":{\"mode\":\"static\",\"datasetKey\":\"\",\"staticRows\":[],\"mapping\":{}}},{\"id\":\"w_mvxx2cub_4ubtm\",\"type\":\"bar\",\"name\":\"柱状图\",\"x\":556,\"y\":144,\"w\":620,\"h\":340,\"zIndex\":3,\"props\":{\"title\":\"柱状图\",\"color\":\"\",\"showLegend\":true},\"data\":{\"mode\":\"static\",\"datasetKey\":\"\",\"staticRows\":[{\"name\":\"一月\",\"value\":120},{\"name\":\"二月\",\"value\":180},{\"name\":\"三月\",\"value\":150},{\"name\":\"四月\",\"value\":240}],\"mapping\":{\"x\":\"name\",\"y\":\"value\",\"name\":\"name\",\"value\":\"value\"}}},{\"id\":\"w_mvxx2wd5_wbu6i\",\"type\":\"line\",\"name\":\"折线图\",\"x\":1280,\"y\":104,\"w\":620,\"h\":340,\"zIndex\":4,\"props\":{\"title\":\"折线图\",\"color\":\"\",\"showLegend\":true,\"smooth\":true,\"area\":true},\"data\":{\"mode\":\"static\",\"datasetKey\":\"\",\"staticRows\":[{\"name\":\"一月\",\"value\":120},{\"name\":\"二月\",\"value\":180},{\"name\":\"三月\",\"value\":150},{\"name\":\"四月\",\"value\":240}],\"mapping\":{\"x\":\"name\",\"y\":\"value\",\"name\":\"name\",\"value\":\"value\"}}},{\"id\":\"w_mvxx32lb_xugo7\",\"type\":\"number\",\"name\":\"数值指标\",\"x\":100,\"y\":292,\"w\":320,\"h\":150,\"zIndex\":5,\"props\":{\"title\":\"指标名称\",\"unit\":\"\",\"precision\":0,\"fontSize\":40,\"color\":\"#40a9ff\",\"titleColor\":\"#cfe3ff\",\"background\":\"rgba(23,44,86,0.55)\",\"borderColor\":\"rgba(64,169,255,0.35)\"},\"data\":{\"mode\":\"static\",\"datasetKey\":\"\",\"staticRows\":[{\"name\":\"一月\",\"value\":120},{\"name\":\"二月\",\"value\":180},{\"name\":\"三月\",\"value\":150},{\"name\":\"四月\",\"value\":240}],\"mapping\":{\"x\":\"name\",\"y\":\"value\",\"name\":\"name\",\"value\":\"value\"}}},{\"id\":\"w_mvxx3a45_mow9e\",\"type\":\"pie\",\"name\":\"饼图\",\"x\":100,\"y\":544,\"w\":460,\"h\":340,\"zIndex\":6,\"props\":{\"title\":\"饼图\",\"color\":\"\",\"showLegend\":true,\"roseType\":false},\"data\":{\"mode\":\"static\",\"datasetKey\":\"\",\"staticRows\":[{\"name\":\"一月\",\"value\":120},{\"name\":\"二月\",\"value\":180},{\"name\":\"三月\",\"value\":150},{\"name\":\"四月\",\"value\":240}],\"mapping\":{\"x\":\"name\",\"y\":\"value\",\"name\":\"name\",\"value\":\"value\"}}},{\"id\":\"w_mvxx3eel_c3jnu\",\"type\":\"table\",\"name\":\"表格\",\"x\":612,\"y\":552,\"w\":720,\"h\":360,\"zIndex\":7,\"props\":{\"title\":\"数据表格\",\"headerBg\":\"rgba(64,169,255,0.18)\",\"fontSize\":14,\"color\":\"#e6f0ff\",\"striped\":true,\"maxRows\":10},\"data\":{\"mode\":\"static\",\"datasetKey\":\"\",\"staticRows\":[{\"name\":\"一月\",\"value\":120},{\"name\":\"二月\",\"value\":180},{\"name\":\"三月\",\"value\":150},{\"name\":\"四月\",\"value\":240}],\"mapping\":{\"x\":\"name\",\"y\":\"value\",\"name\":\"name\",\"value\":\"value\"}}},{\"id\":\"w_mvxx3i8u_3fgh4\",\"type\":\"image\",\"name\":\"图片\",\"x\":1436,\"y\":548,\"w\":400,\"h\":260,\"zIndex\":8,\"props\":{\"src\":\"\",\"fit\":\"cover\",\"radius\":4},\"data\":{\"mode\":\"static\",\"datasetKey\":\"\",\"staticRows\":[],\"mapping\":{}}},{\"id\":\"w_mvxx3lto_i15r3\",\"type\":\"border\",\"name\":\"边框容器\",\"x\":1360,\"y\":508,\"w\":528,\"h\":368,\"zIndex\":9,\"props\":{\"title\":\"分组标题\",\"borderColor\":\"rgba(64,169,255,0.45)\",\"color\":\"#40a9ff\",\"background\":\"rgba(13,32,64,0.35)\"},\"data\":{\"mode\":\"static\",\"datasetKey\":\"\",\"staticRows\":[],\"mapping\":{}}}]}', '', 1, 1, '2026-11-01 22:21:03', '', 0, 'admin4', '2026-11-01 22:19:23', 'admin', '2026-11-27 08:12:28', 0);

SET FOREIGN_KEY_CHECKS = 1;
