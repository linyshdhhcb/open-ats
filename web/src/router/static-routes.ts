/*
 * 所有路由入口
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import { homeRouters } from './routes/home-routes';
import { loginRouters } from './routes/login-routes';
import NotFound from '/@/views/error/404.vue';
import NoPrivilege from '/@/views/error/403.vue';

export const routerArray = [
    ...loginRouters,
     ...homeRouters, 
    { path: '/:pathMatch(.*)*', name: '404', component: NotFound },
    { path: '/403', name: '403', component: NoPrivilege }
];
