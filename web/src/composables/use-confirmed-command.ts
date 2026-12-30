import { computed, onScopeDispose, shallowRef } from 'vue';
import { useUserStore } from '/@/store/auth/user-store';

export type CommandEvents<T> = { saved: [receipt: T]; conflict: []; denied: []; close: [] };
type Command<T> = () => Promise<{ data: T }>;

// A network failure may happen after commit. Keep the exact payload and request ID for a retry.
export function useConfirmedCommand<T>(prepare: () => Command<T> | string, allowed: () => boolean,
  emit: <K extends keyof CommandEvents<T>>(event: K, ...args: CommandEvents<T>[K]) => void, unknownResult: string) {
  const user = useUserStore();
  const token = user.token;
  const problem = shallowRef('');
  const sending = shallowRef(false);
  const retry = shallowRef<Command<T>>();
  const locked = computed(() => sending.value || !!retry.value);
  let disposed = false;
  onScopeDispose(() => { disposed = true; });
  const current = () => !disposed && user.isCurrentSession(token) && allowed();
  async function save() {
    if (sending.value || !current()) return;
    const command = retry.value ?? prepare();
    if (typeof command === 'string') {
      problem.value = command;
      return;
    }
    problem.value = '';
    sending.value = true;
    try {
      const response = await command();
      if (current()) emit('saved', response.data);
    } catch (error) {
      if (!current()) return;
      if (error && typeof error === 'object' && 'data' in error && error.data && typeof error.data === 'object' &&
        'code' in error.data && typeof error.data.code === 'number') {
        if (error.data.code === 30005) emit('denied');
        else emit('conflict');
      } else {
        retry.value = command;
        problem.value = unknownResult;
      }
    } finally {
      sending.value = false;
    }
  }
  return { sending, locked, retry, problem, save };
}
