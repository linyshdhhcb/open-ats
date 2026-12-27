/*
 * 权限
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

import type { DirectiveBinding } from 'vue';
import { useUserStore } from '/@/store/auth/user-store';
import some from 'lodash/some.js';

export function privilegeDirective(el: HTMLElement, binding: DirectiveBinding<string>) {
  // 超级管理员
  if (useUserStore().administratorFlag) {
    return true;
  }
  // 获取功能点权限
  let userPointsList = useUserStore().getPointList;
  if (!userPointsList) {
    return false;
  }
  // 如果没有权限，删除节点
  if (!some(userPointsList, ['webPerms', binding.value])) {
    el.remove();
  }
  return true;
}
