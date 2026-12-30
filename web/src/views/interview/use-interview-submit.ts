import type { InterviewReceipt } from '/@/types/interview/interview-types';
import { useConfirmedCommand, type CommandEvents } from '/@/composables/use-confirmed-command';

export type SubmitEvents = CommandEvents<InterviewReceipt>;
type Command = () => Promise<{ data: InterviewReceipt }>;

export function useInterviewSubmit(prepare: () => Command | string, allowed: () => boolean,
  emit: <K extends keyof SubmitEvents>(event: K, ...args: SubmitEvents[K]) => void) {
  return useConfirmedCommand<InterviewReceipt>(prepare, allowed, emit, '操作结果未知，请按原请求重试。关闭后请先刷新核对日程。');
}
