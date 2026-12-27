/*
 * 登录页面
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

import type { RouteRecordRaw } from 'vue-router';
import { prefetchLoginChallenges } from '/@/views/auth/login/login-challenges';
export const loginRouters: Array<RouteRecordRaw> = [
  {
    path: '/login',
    name: 'Login',
    beforeEnter: (to) => prefetchLoginChallenges(to.meta),
    component: () => import('/@/views/auth/login/login.vue'),
    meta: {
      title: '登录',
      hideInMenu: true,
    },
  },
];
