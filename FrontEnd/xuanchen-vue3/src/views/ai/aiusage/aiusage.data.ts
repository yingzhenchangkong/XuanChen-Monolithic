/** 看板表格列定义（统计卡直接内联在页面里，这里只放三张表的列） */

/** 对话用量按日趋势 */
export const chatTrendColumns = [
  { title: '日期', dataIndex: 'date', width: 120 },
  { title: '对话次数', dataIndex: 'used', align: 'center' as const, width: 100 },
  { title: '活跃用户', dataIndex: 'users', align: 'center' as const, width: 100 },
];

/** 用户用量 TOP */
export const chatUserColumns = [
  { title: '用户', dataIndex: 'username', ellipsis: true },
  { title: '对话次数', dataIndex: 'used', align: 'center' as const, width: 100 },
  { title: '使用天数', dataIndex: 'days', align: 'center' as const, width: 100 },
];

/** 反馈按天趋势 */
export const feedbackTrendColumns = [
  { title: '日期', dataIndex: 'date', width: 110 },
  { title: '回答数', dataIndex: 'total', align: 'center' as const, width: 90 },
  { title: '赞', dataIndex: 'likes', align: 'center' as const, width: 70 },
  { title: '踩', dataIndex: 'dislikes', align: 'center' as const, width: 70 },
];

/** 用户反馈 TOP */
export const feedbackUserColumns = [
  { title: '用户', dataIndex: 'username', ellipsis: true },
  { title: '回答数', dataIndex: 'total', align: 'center' as const, width: 90 },
  { title: '赞', dataIndex: 'likes', align: 'center' as const, width: 70 },
  { title: '踩', dataIndex: 'dislikes', align: 'center' as const, width: 70 },
];

/** 审计操作 TOP */
export const auditActionColumns = [
  { title: '操作', dataIndex: 'action', ellipsis: true },
  { title: '次数', dataIndex: 'calls', align: 'center' as const, width: 90 },
];

/** Token / 耗时按天趋势 */
export const metricTrendColumns = [
  { title: '日期', dataIndex: 'date', width: 110 },
  { title: '回答数', dataIndex: 'calls', align: 'center' as const, width: 80 },
  { title: '输入 Token', dataIndex: 'inputTokens', align: 'center' as const, width: 100 },
  { title: '输出 Token', dataIndex: 'outputTokens', align: 'center' as const, width: 100 },
  { title: '平均耗时(ms)', dataIndex: 'avgTotalMs', align: 'center' as const, width: 110 },
];

/** 模型 Token TOP */
export const metricModelColumns = [
  { title: '模型', dataIndex: 'modelId', ellipsis: true },
  { title: '回答数', dataIndex: 'calls', align: 'center' as const, width: 80 },
  { title: '输入 Token', dataIndex: 'inputTokens', align: 'center' as const, width: 100 },
  { title: '输出 Token', dataIndex: 'outputTokens', align: 'center' as const, width: 100 },
  { title: '平均耗时(ms)', dataIndex: 'avgTotalMs', align: 'center' as const, width: 110 },
];

/** 用户 Token TOP */
export const metricUserColumns = [
  { title: '用户', dataIndex: 'username', ellipsis: true },
  { title: '回答数', dataIndex: 'calls', align: 'center' as const, width: 80 },
  { title: '输入 Token', dataIndex: 'inputTokens', align: 'center' as const, width: 100 },
  { title: '输出 Token', dataIndex: 'outputTokens', align: 'center' as const, width: 100 },
];
