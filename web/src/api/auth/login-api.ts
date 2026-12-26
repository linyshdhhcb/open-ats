/*
 *  登录
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import type { LoginForm, SessionInfo } from '/@/types/auth/login-types';
import { getRequest, postRequest } from '/@/api/http-client';

export const loginApi = {
  /**
   * 登录
   */
  login: (param: LoginForm) => {
    return postRequest<SessionInfo>('/login', param);
  },

  /**
   * 退出登录
   */
  logout: () => {
    return getRequest('/login/logout');
  },

  /**
   * 获取验证码
   */
  getCaptcha: () => {
    return getRequest<{ captchaUuid: string; captchaBase64Image: string; expireSeconds: number }>('/login/getCaptcha');
  },

  /**
   * 获取登录信息
   */
  getLoginInfo: () => {
    return getRequest<SessionInfo>('/login/getLoginInfo');
  },

  /**
   * 获取邮箱登录验证码
   */
  sendLoginEmailCode: (loginName: string) => {
    return getRequest(`/login/sendEmailCode/${loginName}`);
  },

  /**
   * 获取双因子登录标识
   */
  getTwoFactorLoginFlag: () => {
    return getRequest<boolean>('/login/getTwoFactorLoginFlag');
  },
};
