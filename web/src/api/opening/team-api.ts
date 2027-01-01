import { postRequest } from '/@/api/http-client';

export interface TeamJob {
  departmentId: number;
  openingId: number;
  applicationId?: number;
  owner?: number;
  assignment?: number;
  title: string;
  version: number;
  manage: boolean;
  canTransfer: boolean;
  needsOwner: boolean;
  pending: number;
}
export type Kind = 'MEMBER' | 'READER' | 'COMMENT' | 'TASK' | 'FOLLOW' | 'DELEGATE';
export interface TeamItem {
  id: number;
  actor: number;
  target: number;
  kind: Kind;
  body: string;
  version: number;
  starts_at: string;
  ends_at?: string;
  closed_at?: string;
  active: boolean;
  overdue: boolean;
  taskBody?: string;
  unassigned?: boolean;
  taskVersion?: number;
}
export interface Thread {
  manage: boolean;
  stage?: string;
  people: { employee: number; name: string; active: boolean }[];
  applications: number[];
  items: TeamItem[];
}
export interface Overview {
  jobs: TeamJob[];
  receipts: { opening_id: number; request_id: string; previous_employee_id: number; new_employee_id: number }[];
  totals: { department: number; stage: string; openings: number; applications: number; overdue: number }[];
}
export interface Outcome { openingId: number; allowed: boolean; reasons: string[]; state: string }
export interface Transfer {
  batchId: string;
  items: { openingId: number; previousAssignmentId: number; expectedVersion: number;
    ownerEmployeeId: number; reason: string; requestId: string }[];
}
export interface Write {
  replaceTask?: number; taskVersion?: number;
  kind: Kind; target?: number; body?: string; startsAt?: string; endsAt?: string; requestId: string;
  openingId: number; applicationId?: number; expectedVersion: number;
}
const root = '/opening/team/';
export const teamApi = {
  overview: (companyId: number) => postRequest<Overview>(root + 'overview', { companyId }),
  thread: (companyId: number, openingId: number, applicationId?: number) =>
    postRequest<Thread>(root + 'thread', { companyId, openingId, applicationId }),
  write: (data: Write) => postRequest<number>(root + 'write', data),
  close: (openingId: number, applicationId: number | undefined, itemId: number, version: number) =>
    postRequest<void>(root + 'close', { openingId, applicationId, itemId, version }),
  handoff: (data: Transfer, preview: boolean) => postRequest<Outcome[]>(root + 'handoff', { ...data, preview }),
};
