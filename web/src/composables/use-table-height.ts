/**
 * 计算表格自适应高度
 *
 * @param {*} heightRef
 * @param {*} removeRefArray
 * @param {*} extraRemoveHeight
 * @returns
 */

import { onUnmounted, type Ref } from 'vue';
import { useAppConfigStore } from '/@/store/system/app-config-store';

function calcTableHeight(
  heightRef: Ref<number>,
  removeRefArray: ReadonlyArray<Readonly<Ref<{ $el: HTMLElement } | undefined>>>,
  extraRemoveHeight = 0
) {
  let removeHeight = 0;
  if (removeRefArray && removeRefArray.length > 0) {
    for (const item of removeRefArray) {
      removeHeight = removeHeight + (item.value?.$el.offsetHeight ?? 0);
    }
  }

  let due = 40;
  if (useAppConfigStore().$state.pageTagFlag) {
    due = due + 40;
  }
  if (useAppConfigStore().$state.footerFlag) {
    due = due + 40;
  }

  removeHeight = removeHeight + extraRemoveHeight + due;
  heightRef.value = (document.getElementById('openAtsLayoutContent')?.offsetHeight ?? 0) - removeHeight;
}

export function useTableHeight(...args: Parameters<typeof calcTableHeight>) {
  const recalculate = () => calcTableHeight(...args);
  window.addEventListener('resize', recalculate);
  onUnmounted(() => window.removeEventListener('resize', recalculate));
  return recalculate;
}
