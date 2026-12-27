import { computed, onScopeDispose, shallowRef } from 'vue';
import { useUserStore } from '/@/store/auth/user-store';
import type { InterviewReceipt } from '/@/types/interview/interview-types';

export type SubmitEvents = { saved: [receipt: InterviewReceipt]; conflict: []; denied: []; close: [] };
type Command = () => Promise<{ data: InterviewReceipt }>;

export function useInterviewSubmit(prepare: () => Command | string, allowed: () => boolean,
  emit: <K extends keyof SubmitEvents>(event: K, ...args: SubmitEvents[K]) => void) {
  const user = useUserStore();
  const token = user.token;
  const problem = shallowRef('');
  const sending = shallowRef(false);
  const retry = shallowRef<Command>();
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
        problem.value = '操作结果未知，请按原请求重试。关闭后请先刷新核对日程。';
      }
    } finally {
      sending.value = false;
    }
  }
  return { sending, locked, retry, problem, save };
}
