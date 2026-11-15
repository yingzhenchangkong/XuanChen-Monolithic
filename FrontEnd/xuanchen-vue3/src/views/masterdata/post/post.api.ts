import { getAction, postAction, httpAction } from '@/utils/httpAction';
import type { Result, SelectOption, PageResult } from '@/types/api';
import type { PostModel, UnAssignUserOption } from './post.types';

enum PostApiUrl {
  INDEX_LIST = '/masterdata/post/list',
  INDEX_DELETE = '/masterdata/post/delete',
  INDEX_DELETE_BATCH = '/masterdata/post/deleteBatch',
  INDEX_EXPORT_EXCEL = '/masterdata/post/exportExcel',
  INDEX_IMPORT_EXCEL = '/masterdata/post/importExcel',
  INDEX_CHANGE_STATUS = '/masterdata/post/changeStatus',

  OPERATION_ADD = '/masterdata/post/add',
  OPERATION_EDIT = '/masterdata/post/edit',
  OPERATION_VALIDATE = '/masterdata/post/validate',

  RECBIN_LIST = '/masterdata/post/listRecycleBin',
  RECBIN_DELETE = '/masterdata/post/deleteRecycleBin',
  RECBIN_DELETE_BATCH = '/masterdata/post/deleteRecycleBinBatch',
  RECBIN_REVERT = '/masterdata/post/revertRecycleBin',
  RECBIN_REVERT_BATCH = '/masterdata/post/revertRecycleBinBatch',

  SELECT = '/masterdata/post/select',

  ASSIGN_USER_LIST_ASSIGN_USER = '/masterdata/personpost/listAssignUser',
  ASSIGN_USER_LIST_UN_ASSIGN_USER = '/masterdata/personpost/listUnAssignUser',
  ASSIGN_USER_ASSIGN = '/masterdata/personpost/assign',
  ASSIGN_USER_ASSIGN_BATCH = '/masterdata/personpost/assignBatch',
  ASSIGN_USER_CANCEL_ASSIGN = '/masterdata/personpost/cancelAssign',
  ASSIGN_USER_CANCEL_ASSIGN_BATCH = '/masterdata/personpost/cancelAssignBatch',
}

export { PostApiUrl };

export const getPostSelect = async (): Promise<SelectOption[]> => {
  const res = await getAction<SelectOption[]>(PostApiUrl.SELECT, {});
  return res.data;
}

export const validatePostCodeApi = async (id: string, postCode: string): Promise<void> => {
  const res = await getAction(PostApiUrl.OPERATION_VALIDATE, { id, postCode });
  if (res.code !== 200) {
    return Promise.reject("岗位编码已存在!");
  } else {
    return Promise.resolve();
  }
}

export const validatePostNameApi = async (id: string, postName: string): Promise<void> => {
  const res = await getAction(PostApiUrl.OPERATION_VALIDATE, { id, postName });
  if (res.code !== 200) {
    return Promise.reject("岗位名称已存在!");
  } else {
    return Promise.resolve();
  }
}

export const changeStatusApi = (id: string, status: number): Promise<Result<null>> => {
  return postAction<null>(PostApiUrl.INDEX_CHANGE_STATUS, { id, status });
}

export const saveOrUpdate = (data: PostModel) => {
  const httpUrl = data.id ? PostApiUrl.OPERATION_EDIT : PostApiUrl.OPERATION_ADD;
  const method = data.id ? 'put' : 'post';
  return httpAction(httpUrl, data, method);
};

export const cancelAssignUser = (personId: string, postId: string): Promise<Result<null>> => {
  return postAction<null>(PostApiUrl.ASSIGN_USER_CANCEL_ASSIGN, { personId, postId });
};

export const cancleAssignUserBatch = (personIds: string[], postId: string): Promise<Result<null>> => {
  return postAction<null>(PostApiUrl.ASSIGN_USER_CANCEL_ASSIGN_BATCH, { personIds, postId });
}

export const assignUser = (personId: string, postId: string): Promise<Result<null>> => {
  return postAction<null>(PostApiUrl.ASSIGN_USER_ASSIGN, { personId, postId });
};

export const assignUserBatch = (personIds: string[], postId: string): Promise<Result<null>> => {
  return postAction<null>(PostApiUrl.ASSIGN_USER_ASSIGN_BATCH, { personIds, postId });
}

export const getListUnAssignUser = (postId: string) => {
  return getAction<PageResult<UnAssignUserOption>>(PostApiUrl.ASSIGN_USER_LIST_UN_ASSIGN_USER, { postId });
}
