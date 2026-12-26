/*
 * 登录日志
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import type { PageQuery, Page, TimeFilter } from '/@/types/api-types';
import type { LoginLog } from '/@/types/auth/login-log-types';
import { postRequest } from '/@/api/http-client';

export const loginLogApi = {
  // 分页查询
  getPage: (param: PageQuery & TimeFilter & { userName?: string; ip?: string }) => {
    return postRequest<Page<LoginLog>>('/support/loginLog/page/query', param);
  },
  // 分页查询当前登录人信息
  getMyPage: (param: PageQuery & TimeFilter & { userName?: string; ip?: string }) => {
    return postRequest<Page<LoginLog>>('/support/loginLog/page/query/login', param);
  },
};
