/*
 * 配置
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import type { PageQuery, Page, Draft } from '/@/types/api-types';
import type { ConfigItem } from '/@/types/system/config-types';
import { postRequest } from '/@/api/http-client';

export const configApi = {
  // 分页查询
  getPage: (param: PageQuery & { configKey?: string }) => {
    return postRequest<Page<ConfigItem>>('/support/config/query', param);
  },
  // 添加配置参数
  create: (param: Draft<ConfigItem>) => {
    return postRequest('/support/config/add', param);
  },
  // 修改配置参数
  update: (param: Draft<ConfigItem>) => {
    return postRequest('/support/config/update', param);
  },
};
