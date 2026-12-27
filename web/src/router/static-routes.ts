/*
 * 所有路由入口
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import { homeRouters } from './routes/home-routes';
import { loginRouters } from './routes/login-routes';

export const routerArray = [
    ...loginRouters,
     ...homeRouters, 
    { path: '/:pathMatch(.*)*', name: '404', component: () => import('/@/views/error/404.vue') },
    { path: '/403', name: '403', component: () => import('/@/views/error/403.vue') }
];
