import { getAction, postAction } from "@/utils/httpAction";
import type { Result } from '@/types/api';
import type { OnlineUserStat } from './onlineuser.types';

enum OnlineUserApiUrl {
  INDEX_LIST = '/monitor/onlineUser/list',
  INDEX_STAT = '/monitor/onlineUser/stat',
  OPERATION_FORCELOGOUT = '/monitor/onlineUser/forceLogout',
}

export { OnlineUserApiUrl };

export const forceLogout = (token: string): Promise<Result<null>> => {
  return postAction<null>(OnlineUserApiUrl.OPERATION_FORCELOGOUT, { token });
};

/** 在线会话概览统计（总数 / PC / 移动端 / 未知） */
export const getOnlineUserStat = (): Promise<Result<OnlineUserStat>> => {
  return getAction<OnlineUserStat>(OnlineUserApiUrl.INDEX_STAT);
};
