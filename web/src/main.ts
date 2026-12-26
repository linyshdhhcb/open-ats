/*
 * 项目启动入口方法
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

import { createApp, type Component } from 'vue';
import Antd, { message } from 'ant-design-vue';
import * as antIcons from '@ant-design/icons-vue';
import lodash from 'lodash';
import App from '/@/App.vue';
import { errorReporter } from '/@/utils/error-reporting-utils';
import { loginApi } from '/@/api/auth/login-api';
import constantsInfo from '/@/constants/index';
import { privilegeDirective } from '/@/directives/permission-directive';
import i18n from '/@/i18n/index';
import enumPlugin from '/@/plugins/enum-plugin';
import { buildRoutes, router } from '/@/router';
import { store } from '/@/store';
import { useUserStore } from '/@/store/auth/user-store';
import 'ant-design-vue/dist/reset.css';
import '/@/styles/index.less';
import { localRead } from '/@/utils/local-storage-utils';
import LocalStorageKeyConst from '/@/constants/storage-key-constants';
import '/@/plugins/event-polyfill-plugin';

/*
 * -------------------- ※ 着重 解释说明下main.js的初始化逻辑 begin ※ --------------------
 *
 * 1、在main.js里很多框架都是 直接调用初始化的vue方法，创建vue实例，然后挂载路由router、状态管理store等等，但是关于router这块是有问题的；
 * 2、因为现在大部分路由都是从后端接口返回的，如若直接初始化挂载路由，这时前端还没有从后端请求路由的数据，所以只能写到路由拦截器里，这样很绕很不清晰；
 *    正确的做法流程应该是：
 *      2.1）如果存在登录信息，则先ajax请求用户的所有路由，然后加载，再去创建vue实例和挂载路由
 *      2.2）如果不存在路由信息，则创建vue实例和挂载路由（此时的路由应该只有login页面，因为用户拥有哪些路由是登录之后才知道的）
 * 3、以上，在main.js里两个方法，一个是 获取登录信息getLoginInfo，另一个初始化vue: initVue，在最下的if操作里
 *
 * -------------------- ※ 着重 解释说明下main.js的初始化逻辑 end ※ --------------------
 */

/**
 * 获取用户信息和用户权限对应的路由，构建动态路由
 */
async function getLoginInfo() {
  try {
    //获取登录用户信息
    const res = await loginApi.getLoginInfo();
    //构建系统的路由
    let menuRouterList = res.data.menuList.filter((e) => e.path || e.frameUrl);
    buildRoutes(menuRouterList);
    initVue();
    //更新用户信息到pinia
    useUserStore().setUserLoginInfo(res.data);
  } catch (e) {
    message.error(e instanceof Error ? e.message : '登录信息加载失败');
    errorReporter.captureError(e);
    initVue();
  }
}

async function initVue() {
  let vueApp = createApp(App);
  let app = vueApp.use(router).use(store).use(i18n).use(Antd).use(enumPlugin, constantsInfo);
  //注入权限
  app.directive('privilege', {
    mounted(el, binding) {
      privilegeDirective(el, binding);
    },
  });
  // 注册图标组件
  const icons: Record<string, Component> = {};
  for (const [key, icon] of Object.entries(antIcons)) {
    if (
      (typeof icon === 'object' && icon && ('render' in icon || 'setup' in icon)) ||
      (typeof icon === 'function' && /(?:Outlined|Filled|TwoTone)$/.test(key))
    ) {
      icons[key] = icon;
      app.component(key, icon);
    }
  }
  //全局
  app.config.globalProperties.$antIcons = icons;
  app.config.globalProperties.$lodash = lodash;
  //挂载
  app.mount('#app');
}
//不需要获取用户信息、用户菜单、用户菜单动态路由，直接初始化vue即可
let token = localRead(LocalStorageKeyConst.USER_TOKEN);
if (!token) {
  await initVue();
} else {
  await getLoginInfo();
}
