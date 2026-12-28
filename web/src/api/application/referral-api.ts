import { postRequest } from '/@/api/http-client';

export interface Job { publication: number; companyName: string; title: string }
export interface Progress { id: number; title: string; name: string; status: string; createdAt: string }
export interface Referral extends Progress {
  employeeName: string; email: string; application?: number; evidence?: string; confirmed?: string;
  untilAt?: string; protectedNow: boolean; rule: number; version: number; winner?: number;
  disputed: boolean; reason?: string; arrived: boolean; expired: boolean;
}
export interface Entry { action: string; currency: string; amount: number; receipt: string; createdAt: string }
export interface Work { row: Referral; entries: Entry[]; verify: boolean; decide: boolean; finance: boolean }
const root = '/application/referral/';
export const referralApi = {
  home: () => postRequest<{ jobs: Job[]; mine: Progress[] }>(root + 'home'),
  queue: () => postRequest<Work[]>(root + 'queue'),
  submit: (publication: number, request: string, name: string, email: string) =>
    postRequest<number>(root + 'submit', { publication, request, name, email }),
  verify: (id: number, accepted: boolean, evidence: string, application?: number, resume?: string, separate?: boolean) =>
    postRequest<void>(root + 'verify', { id, accepted, evidence, application, resume, separate }),
  decide: (id: number, version: number, reason: string) => postRequest<void>(root + 'decide', { id, version, reason }),
  reward: (id: number, version: number, action: string, amount: number, currency: string, receipt: string) =>
    postRequest<void>(root + 'reward', { id, version, action, amount, currency, receipt }),
};
