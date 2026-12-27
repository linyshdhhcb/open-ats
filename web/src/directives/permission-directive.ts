/*
 * 权限
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

import type { DirectiveBinding } from 'vue';
import { useUserStore } from '/@/store/auth/user-store';

export function hasWebPermission(code: string) {
  const user = useUserStore();
  return user.administratorFlag || user.getPointList.some((point) => point.webPerms === code);
}

export function privilegeDirective(el: HTMLElement, binding: DirectiveBinding<string>) {
  if (!hasWebPermission(binding.value)) el.remove();
}
