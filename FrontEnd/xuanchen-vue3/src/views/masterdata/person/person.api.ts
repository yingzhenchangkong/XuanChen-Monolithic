import { getAction, httpAction } from '@/utils/httpAction';
import type { SelectOption } from '@/types/api';
import type { PersonSaveParams } from './person.types';

enum PersonApiUrl {
  INDEX_LIST = '/masterdata/person/list',
  INDEX_DELETE = '/masterdata/person/delete',
  INDEX_DELETE_BATCH = '/masterdata/person/deleteBatch',
  INDEX_EXPORT_EXCEL = '/masterdata/person/exportExcel',
  INDEX_EXPORT_EXCEL_ASYNC = '/masterdata/person/exportExcelAsync',
  INDEX_IMPORT_EXCEL = '/masterdata/person/importExcel',

  REC_BIN_LIST = '/masterdata/person/listRecycleBin',
  REC_BIN_DELETE = '/masterdata/person/deleteRecycleBin',
  REC_BIN_DELETE_BATCH = '/masterdata/person/deleteRecycleBinBatch',
  REC_BIN_REVERT = '/masterdata/person/revertRecycleBin',
  REC_BIN_REVERT_BATCH = '/masterdata/person/revertRecycleBinBatch',

  OPERATION_ADD = '/masterdata/person/add',
  OPERATION_EDIT = '/masterdata/person/edit',
  OPERATION_VALIDATE = '/masterdata/person/validate',

  SELECT = '/masterdata/person/select',
}

export { PersonApiUrl };

/** 人员下拉（账号绑定等场景使用） */
export const getPersonSelect = async (): Promise<SelectOption[]> => {
  try {
    const res = await getAction<SelectOption[]>(PersonApiUrl.SELECT);
    if (res.code === 200) {
      return res.data ?? [];
    }
    return [];
  } catch (error) {
    console.error('获取人员数据失败:', error);
    return [];
  }
}

export const validateIdCardApi = async (id: string, idCard: string): Promise<void> => {
  const res = await getAction(PersonApiUrl.OPERATION_VALIDATE, { id, idCard });
  if (res.code !== 200) {
    return Promise.reject("身份证号已存在!");
  } else {
    return Promise.resolve();
  }
}

export const validateMobileApi = async (id: string, mobile: string): Promise<void> => {
  const res = await getAction(PersonApiUrl.OPERATION_VALIDATE, { id, mobile });
  if (res.code !== 200) {
    return Promise.reject("手机号已存在!");
  } else {
    return Promise.resolve();
  }
}

export const validateEmailApi = async (id: string, email: string): Promise<void> => {
  const res = await getAction(PersonApiUrl.OPERATION_VALIDATE, { id, email });
  if (res.code !== 200) {
    return Promise.reject("邮箱已存在!");
  } else {
    return Promise.resolve();
  }
}

export const saveOrUpdate = (data: PersonSaveParams) => {
  const httpUrl = data.id ? PersonApiUrl.OPERATION_EDIT : PersonApiUrl.OPERATION_ADD;
  return httpAction(httpUrl, data, 'post');
};
