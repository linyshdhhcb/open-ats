/**
 * 三级等保 api 封装
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import type { SecurityPolicy } from '/@/types/system/security-policy-types';
import { postRequest, getRequest } from '/@/api/http-client';

export const securityPolicyApi = {
  /**
   * 查询 三级等保配置
   */
  getDetail: () => {
    return getRequest('/support/protect/level3protect/getConfig');
  },

  /**
   * 更新三级等保配置
   */
  update: (form: SecurityPolicy) => {
    return postRequest('/support/protect/level3protect/updateConfig', form);
  },
};
