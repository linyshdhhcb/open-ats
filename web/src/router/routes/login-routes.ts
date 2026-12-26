/*
 * 登录页面
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

import { RouteRecordRaw } from 'vue-router';
export const loginRouters: Array<RouteRecordRaw> = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('/@/views/auth/login/login.vue'),
    meta: {
      title: '登录',
      hideInMenu: true,
    },
  },
];
