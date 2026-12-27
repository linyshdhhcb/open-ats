/*
 * 路由
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import nProgress from 'nprogress';
import 'nprogress/nprogress.css';
import { nextTick, type Component } from 'vue';
import { createRouter, createWebHashHistory, type RouteRecordRaw } from 'vue-router';
import { routerArray } from './static-routes';
import legacyViews from './legacy-views.json';
import { PAGE_PATH_404, PAGE_PATH_LOGIN, HOME_PAGE_PATH } from '/@/constants/common-constants';
import type { MenuEntry } from '/@/types/permission/menu-types';
import { loadAppLayout } from './routes/home-routes';
import { useUserStore } from '/@/store/auth/user-store';
import { localRead } from '/@/utils/local-storage-utils';
import LocalStorageKeyConst from '/@/constants/storage-key-constants';

export const router = createRouter({
  history: createWebHashHistory(),
  routes: routerArray,
  strict: true,
  scrollBehavior: () => ({ left: 0, top: 0 }),
});

// ----------------------- 路由加载前 -----------------------
router.beforeEach(async (to, from, next) => {
  // 进度条开启
  nProgress.start();

  // 公共页面，任何时候都可以跳转
  if (to.path === PAGE_PATH_404) {
    next();
    return;
  }

  // 验证登录
  const token = localRead(LocalStorageKeyConst.USER_TOKEN);
  if (!token) {
    useUserStore().logout();
    if (to.path === PAGE_PATH_LOGIN) {
      next();
    } else {
      next({ path: PAGE_PATH_LOGIN });
    }
    return;
  }

  // 登录页，则跳转到首页
  if (to.path === PAGE_PATH_LOGIN) {
    next({ path: HOME_PAGE_PATH });
    return;
  }

  // 首页（ 需要登录 ，但不需要验证权限）
  if (to.path === HOME_PAGE_PATH) {
    next();
    return;
  }

  // 下载路由对应的 页面组件，并修改组件的Name，如果修改过，则不需要修改
  const toRouterInfo = to.name == null ? undefined : routerMap.get(to.name);
  if (toRouterInfo && !toRouterInfo.meta.renameComponentFlag) {
    // 因为组件component 为 lazy load是个方法，所以可以直接执行 component()方法
    toRouterInfo.component().then((val) => {
      // 修改组件的name
      val.default.name = toRouterInfo.meta.componentName;
      // 记录已经修改过 组件的name
      toRouterInfo.meta.renameComponentFlag = true;
    });
  }

  // 设置tagNav
  useUserStore().setTagNav(to, from);

  // 设置keepAlive
  if (to.meta.keepAlive) {
    nextTick(() => {
      useUserStore().pushKeepAliveIncludes(to.meta.componentName);
    });
  }

  next();
});

// ----------------------- 路由加载后 -----------------------
router.afterEach(() => {
  nProgress.done();
});

// ----------------------- 构建router对象 -----------------------
type ViewModule = { default: Component & { name?: string } };
const routerMap = new Map<string | symbol, {
  component: () => Promise<ViewModule>;
  meta: { componentName: string; renameComponentFlag: boolean };
}>();
const views = import.meta.glob<ViewModule>('../views/**/*.vue');
const aliases: Readonly<Record<string, string>> = legacyViews;

export function buildRoutes(menuRouterList?: MenuEntry[]) {
  const menuList = menuRouterList ?? useUserStore().getMenuRouterList ?? [];
  const routerList: RouteRecordRaw[] = [];
  routerMap.clear();

  for (const e of menuList) {
    if (!e.menuId || !e.path || !e.component || e.deletedFlag || e.frameFlag) continue;

    // 兼容旧版菜单，组件只从构建期收集的本地文件中选取。
    const path = e.component.startsWith('/') ? e.component : '/' + e.component;
    const component = views['../views' + (aliases[path] ?? path)];
    if (!component) continue;

    const route = {
      path: e.path.startsWith('/') ? e.path : '/' + e.path,
      name: String(e.menuId),
      component,
      meta: {
        id: String(e.menuId),
        componentName: String(e.menuId),
        title: e.menuName,
        icon: e.icon,
        hideInMenu: !e.visibleFlag,
        keepAlive: e.cacheFlag,
        frameFlag: e.frameFlag,
        frameUrl: e.frameUrl,
        renameComponentFlag: false,
      },
    };
    routerList.push(route);
    routerMap.set(route.name, route);
  }

  router.addRoute({
    path: '/',
    component: loadAppLayout,
    children: routerList,
  });
}
