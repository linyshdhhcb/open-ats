/**
 * 登录锁定 api 封装
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import type { PageQuery, Page } from '/@/types/api-types';
import type { LoginFail } from '/@/types/auth/login-fail-types';
import { postRequest } from '/@/api/http-client';

export const loginFailApi = {
  /**
   * 分页查询  @author  1024创新实验室-主任-卓大
   */
  getPage: (
    param: PageQuery & { loginName?: string; lockFlag?: boolean | number; loginLockBeginTimeBegin?: string; loginLockBeginTimeEnd?: string }
  ) => {
    return postRequest<Page<LoginFail>>('/support/protect/loginFail/queryPage', param);
  },

  /**
   * 批量删除  @author  1024创新实验室-主任-卓大
   */
  batchRemove: (idList: number[]) => {
    return postRequest('/support/protect/loginFail/batchDelete', idList);
  },
};
