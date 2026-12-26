/*
 * 心跳
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import type { PageQuery, Page, TimeFilter } from '/@/types/api-types';
import type { Heartbeat } from '/@/types/system/health-types';
import { postRequest } from '/@/api/http-client';

export const healthApi = {
  // 分页查询
  getPage: (param: PageQuery & TimeFilter & { keywords?: string }) => {
    return postRequest<Page<Heartbeat>>('/support/heartBeat/query', param);
  },
};
