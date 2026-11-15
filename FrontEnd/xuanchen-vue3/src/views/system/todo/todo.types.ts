/** 待办记录（历史数据 todoType 可能为空） */
export interface TodoRecord {
  id: string;
  title: string;
  /** 待办类型（字典 todo_type，历史数据可能为空） */
  todoType?: string | null;
  priority?: number;
  status: number;
  dueDate?: string | null;
  overdue?: boolean;
  createTime?: string;
  finishTime?: string;
}

/** 新增/编辑提交参数 */
export interface TodoSaveParams {
  id?: string;
  title: string;
  priority?: number;
  /** 待办类型必填（前端弹窗 + 服务端 add/edit 双重校验） */
  todoType: string;
  dueDate?: string | null;
}
