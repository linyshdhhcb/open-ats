import type { App } from 'vue';
import type { Router } from 'vue-router';
import { PAGE_PATH_LOGIN } from '/@/constants/common-constants';

export function registerWorkspaceUi(app: App, router: Router) {
  // 先经过现有路由守卫，首次渲染后台页面之前再安装其全局组件。
  const removeGuard = router.beforeResolve(async (to) => {
    if (to.path === PAGE_PATH_LOGIN) return;
    const [{ installAntComponents }, { installAntIcons }] = await Promise.all([
      import('./ant-components-plugin'),
      import('./ant-icons-plugin'),
    ]);
    app.use(installAntComponents).use(installAntIcons);
    removeGuard();
  });
}
