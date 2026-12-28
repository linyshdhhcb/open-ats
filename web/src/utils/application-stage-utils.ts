import type { ApplicationReceipt, ApplicationStage } from '/@/types/application/application-types';

export const stageLabels: Record<ApplicationStage, string> = {
  SCREENING: '初筛',
  INTERVIEW: '面试',
  WAIT_RESPONSE: '待回应',
  PENDING_ARRIVAL: '待入职',
  REJECTED: '已拒绝',
  ARRIVED: '已到岗',
};

export function displayStage(row: { stage: string; stageLabel?: string; flowVersion?: number }) {
  if (row.stage === 'CORRECTED') return '错投已更正';
  if (row.stage === 'WITHDRAWN') return '本人已撤回';
  if (row.stage === 'ELIMINATED') return '已淘汰';
  if (row.stageLabel?.trim()) return row.stageLabel;
  if (row.flowVersion === 1 && Object.hasOwn(stageLabels, row.stage)) return stageLabels[row.stage];
  return row.stage ? '阶段 ' + row.stage : '未知阶段';
}

export function receiptText(receipt: ApplicationReceipt, registration = false) {
  const result = '应聘 #' + receipt.applicationId + ' · 流程 v' + receipt.flowVersion + ' · ' + displayStage(receipt);
  const pending = receipt.withdrawalPending ? ' · 撤回待核实，名额仍占用' : '';
  const visit = receipt.visitId ? (registration ? ' · 首访 #' : ' · 访问 #') + receipt.visitId : ' · 已结案';
  return (registration ? '登记回执 · ' : '操作回执 · ') + result + visit + pending +
    (receipt.pauseId ? ' · 暂停记录 #' + receipt.pauseId : '') +
    (registration ? '。当前状态请查阅应聘记录。' : '。当前状态以刷新后的看板为准。');
}

export function displayTime(value: string) {
  return new Date(value).toLocaleString('zh-CN', { timeZone: 'Asia/Shanghai', hour12: false });
}

export function displayDuration(seconds: number) {
  const units = [Math.floor(seconds / 86400), Math.floor(seconds / 3600) % 24, Math.floor(seconds / 60) % 60, seconds % 60];
  const names = ['天', '小时', '分', '秒'];
  return units.map((v, i) => v ? v + names[i] : '').join('') || '0秒';
}
