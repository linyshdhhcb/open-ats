/*
 * loading 组件
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import { useSpinStore } from '/@/store/ui/spin-store';

export function useLoading() {
  const spin = useSpinStore();
  return { show: () => spin.show(), hide: () => spin.hide() };
}
