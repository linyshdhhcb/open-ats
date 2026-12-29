/*
 * 项目启动入口方法
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

import { createApp } from 'vue';
import { message } from 'ant-design-vue';
import { registerWorkspaceUi } from '/@/plugins/workspace-ui-plugin';
import isEmpty from 'lodash/isEmpty.js';
import App from '/@/App.vue';
import { errorReporter } from '/@/utils/error-reporting-utils';
import { loginApi } from '/@/api/auth/login-api';
import constantsInfo from '/@/constants/index';
import { privilegeDirective } from '/@/directives/permission-directive';
import { installUiLanguage } from '/@/i18n/ui';
import i18n from '/@/i18n/index';
import enumPlugin from '/@/plugins/enum-plugin';
import { buildRoutes, router } from '/@/router';
import { store } from '/@/store';
import { useUserStore } from '/@/store/auth/user-store';
import 'ant-design-vue/dist/reset.css';
import '/@/styles/index.less';
import LocalStorageKeyConst from '/@/constants/storage-key-constants';
import '/@/plugins/event-polyfill-plugin';

const user = useUserStore(store);

// 其他窗口切换账号时，丢弃本窗口的动态路由、缓存页面和表单，不修改新登录的共享存储。
function syncSession() {
  if (user.isCurrentSession()) return;
  history.replaceState(null, '', '#/');
  location.reload();
}

window.addEventListener('storage', (event) => {
  if (event.key === LocalStorageKeyConst.USER_TOKEN || event.key === null) syncSession();
});
window.addEventListener('pageshow', syncSession);

if (user.token) {
  try {
    const { data } = await loginApi.getLoginInfo();
    if (user.setUserLoginInfo(data)) buildRoutes(user.getMenuRouterList);
  } catch (e) {
    if (user.isCurrentSession()) {
      message.error(e instanceof Error ? e.message : '登录信息加载失败');
      errorReporter.captureError(e);
    }
  }
}

if (user.isCurrentSession()) {
  const app = createApp(App);
  registerWorkspaceUi(app, router);
  installUiLanguage(app, i18n.global.locale);
  app.use(store).use(router).use(i18n).use(enumPlugin, constantsInfo);
  app.directive('privilege', { mounted: privilegeDirective });
  app.config.globalProperties.$lodash = { isEmpty };
  app.mount('#app');
} else {
  syncSession();
}
