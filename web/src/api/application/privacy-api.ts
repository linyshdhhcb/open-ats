import { postRequest } from '/@/api/http-client';

export interface ContactCase { applicationId: number; version: number; basis: string }
export const contactReviewApi = {
  start: (applicationId: number, email: string, basis: string) =>
    postRequest<string>('/application/contact/start', { applicationId, email, basis }),
  queue: (companyId: number) => postRequest<ContactCase[]>('/privacy/contact/queue', { companyId }),
  decide: (companyId: number, row: ContactCase, approve: boolean) => postRequest<void>('/privacy/contact/decide', {
    companyId, applicationId: row.applicationId, version: row.version, approve,
  }),
};

export interface PrivacyItem {
  receipt: { id: number; status: string; dueAt: string; version: number };
  type?: string;
  purpose?: string;
  department: number;
  applicationId?: number;
  accessId?: number;
  candidateId?: number;
  expectedEvent?: number;
  recheckAt?: string;
  retainUntil?: string;
  restoreUntil?: string;
  availableUntil?: string;
  actions: string[];
  handlers: { assignment: number; employee: number }[];
  history: { actor: number; operation: string; result: string; time: string }[];
}

export interface RetentionRule {
  purpose: string;
  outcome: string;
  anchor: string;
  revision: number;
  days: number;
  recoveryDays: number;
  enabled: boolean;
}
export interface RetentionReview {
  application: number;
  department: number;
  rule: number;
  purpose: string;
  expires: string;
}

export type PrivacyCommand = 'register' | 'verify' | 'assign' | 'review' | 'execute' | 'download' | 'policy';

export const privacyApi = {
  query: (companyId: number) => postRequest<{ items: PrivacyItem[]; rules: RetentionRule[]; due: RetentionReview[] }>('/privacy/query', { companyId }),
  targets: (companyId: number, departmentId: number, target: string, id?: number) =>
    postRequest<number[]>('/privacy/targets', { companyId, departmentId, target, id }),
  submit: (action: PrivacyCommand, body: Record<string, unknown>) =>
    postRequest<PrivacyItem['receipt'] | number | string>('/privacy/' + action, body),
};
