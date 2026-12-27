/*
 * 首页路由
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import type { RouteRecordRaw } from 'vue-router';
import { HOME_PAGE_NAME } from '/@/constants/home-constants';
import { MENU_TYPE_ENUM } from '/@/constants/permission/menu-constants';
export const loadAppLayout = () => import('/@/layout/app-layout.vue');

export const homeRouters:Array<RouteRecordRaw> = [
  {
    path: '/',
    name: '_home',
    redirect: { name: HOME_PAGE_NAME },
    component: loadAppLayout,
    meta: {
      title: '首页',
      menuType: MENU_TYPE_ENUM.CATALOG.value,
      icon: 'HomeOutlined',
    },
    children: [
      {
        path: '/home',
        name: HOME_PAGE_NAME,
        meta: {
          title: '首页',
          menuType: MENU_TYPE_ENUM.MENU.value,
          icon: 'HomeOutlined',
          parentMenuList: [{ name: '_home', title: '首页' }],
        },
        component: () => import('/@/views/workspace/workspace.vue'),
      },
      {
        path: '/account',
        name: 'Account',
        component: () => import('/@/views/auth/account/account.vue'),
        meta: {
          title: '个人中心',
          hideInMenu: false,
        },
      },
    ],
  },
];
