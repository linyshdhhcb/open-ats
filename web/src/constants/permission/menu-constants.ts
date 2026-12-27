/*
 * 菜单类型
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

import type { Enum } from '/@/types/enum';

export const MENU_TYPE_ENUM: Enum<number> = {
  CATALOG: {
    value: 1,
    desc: '目录',
  },
  MENU: {
    value: 2,
    desc: '菜单',
  },
  POINTS: {
    value: 3,
    desc: '功能点',
  },
};

/**
 * 权限类型
 */
export const MENU_PERMS_TYPE_ENUM: Enum<number> = {
  SPRING_SECURITY: {
    value: 1,
    desc: 'Spring Security 模式',
  }
};

/**
 * 默认的顶级菜单id为0
 */
export const MENU_DEFAULT_PARENT_ID = 0;

export default {
  MENU_TYPE_ENUM,
  MENU_PERMS_TYPE_ENUM
};
