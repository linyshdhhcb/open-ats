import { inject, type ComputedRef, type InjectionKey } from 'vue';

export const selectedRoleKey: InjectionKey<ComputedRef<number | null>> = Symbol('selectedRoleId');

export function useSelectedRoleId() {
  const role = inject(selectedRoleKey);
  if (!role) throw new Error('角色设置需要在角色列表页面内使用');
  return role;
}
