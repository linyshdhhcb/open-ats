/**
 * 职务表 api 封装
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import type { Position } from '/@/types/organization/position-types';
import { getRequest } from '/@/api/http-client';

export const positionApi = {
  getList: () => {
    return getRequest<Position[]>('/position/queryList');
  },
};
