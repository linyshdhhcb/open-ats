import { computed, onScopeDispose, shallowRef, watch } from 'vue';
import { useUserStore } from '/@/store/auth/user-store';
import { errorReporter } from '/@/utils/error-reporting-utils';

/** A null key suspends the query. Selection, permission or session changes discard stale responses. */
export function useAuthorizedQuery<K, T>(key: () => K | null, load: (key: K) => Promise<T>) {
  const user = useUserStore();
  const data = shallowRef<T>();
  const loading = shallowRef(false);
  const ready = computed(() => data.value != null && key() !== null);
  let generation = 0;
  let disposed = false;

  function capture() {
    const request = generation;
    const target = key();
    const token = user.token;
    return () => !disposed && request === generation && target !== null && target === key() && user.isCurrentSession(token);
  }

  async function refresh() {
    if (disposed) return;
    generation++;
    data.value = undefined;
    const target = key();
    loading.value = false;
    if (target === null || !user.token || !user.isCurrentSession()) return;
    const current = capture();
    loading.value = true;
    try {
      const result = await load(target);
      if (current()) data.value = result;
    } catch (error) {
      if (current()) errorReporter.captureError(error);
    } finally {
      if (current()) loading.value = false;
    }
  }

  watch([key, () => user.token], refresh, { immediate: true, flush: 'sync' });
  onScopeDispose(() => { disposed = true; });
  return { data, ready, loading, refresh, capture };
}
