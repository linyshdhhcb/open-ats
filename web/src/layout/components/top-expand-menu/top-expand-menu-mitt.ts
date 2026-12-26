/*
 * 展开菜单 event bus
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import mitt from 'mitt';
import type { MenuEntry } from '/@/types/permission/menu-types';

export default mitt<{ selectTopMenu: MenuEntry; sideMenuChange: boolean }>();
