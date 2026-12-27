import type { ApplicationStage } from '/@/types/application/application-types';

export const stageLabels: Record<ApplicationStage, string> = {
  SCREENING: '初筛',
  INTERVIEW: '面试',
  WAIT_RESPONSE: '待回应',
  PENDING_ARRIVAL: '待入职',
  REJECTED: '已拒绝',
  ARRIVED: '已到岗',
};

export function displayTime(value: string) {
  return new Date(value).toLocaleString('zh-CN', { timeZone: 'Asia/Shanghai', hour12: false });
}

export function displayDuration(seconds: number) {
  const units = [Math.floor(seconds / 86400), Math.floor(seconds / 3600) % 24, Math.floor(seconds / 60) % 60, seconds % 60];
  const names = ['天', '小时', '分', '秒'];
  return units.map((v, i) => v ? v + names[i] : '').join('') || '0秒';
}
