/*
 * 操作日志
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import type { Page } from '/@/types/api-types';
import type { AuditQuery, AuditLog } from '/@/types/audit/operation-types';
import { postRequest, getRequest } from '/@/api/http-client';

export const operationApi = {
  // 分页查询
  getPage: (param: AuditQuery) => {
    return postRequest<Page<AuditLog>>('/support/operateLog/page/query', param);
  },
  // 详情
  getDetail: (id: number) => {
    return getRequest<AuditLog>(`/support/operateLog/detail/${id}`);
  },
  // 分页查询当前登录人信息
  getMyPage: (param: AuditQuery) => {
    return postRequest<Page<AuditLog>>('/support/operateLog/page/query/login', param);
  },
};
