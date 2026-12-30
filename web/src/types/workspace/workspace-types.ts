import type { PageQuery } from '/@/types/api-types';

export type WorkKind = 'SCREENING' | 'SUPPLEMENT' | 'INTERVIEW' | 'REVIEW' | 'OFFER' | 'ARRIVAL' | 'PRIVACY';
export type WorkStatus = 'PENDING' | 'OVERDUE' | 'DONE';
export type WorkScope = 'MINE' | 'TEAM';

export interface WorkQuery extends PageQuery {
  scope: WorkScope;
  companyId?: number;
  itemKey?: string;
  kind?: WorkKind;
  status?: WorkStatus;
  ownerId?: number;
  keyword?: string;
  from?: string;
  to?: string;
}

export interface WorkItem {
  itemKey: string;
  kind: WorkKind;
  status: WorkStatus;
  companyId: number;
  ownerId: number;
  ownerName: string;
  openingId?: number;
  openingTitle?: string;
  candidateName?: string;
  applicationId?: number;
  visitId?: number;
  flowVersion?: number;
  stage?: string;
  openedAt?: string;
  scheduledAt?: string;
  dueAt?: string;
  taskId?: number;
  offerId?: number;
  interviewId?: number;
  participationId?: number;
  roundNo?: number;
  canAct: boolean;
  canScreen: boolean;
  canRemind?: boolean;
  canSetDeadline?: boolean;
  remainingMinutes?: number;
}

export type WorkManagement = Pick<WorkItem, 'companyId' | 'itemKey' | 'ownerId'>;
export type WorkAction = 'remind' | 'deadline';

export interface WorkPage {
  list: WorkItem[];
  total: number;
  calendar: WorkItem[];
  counts: { pending: number; overdue: number; done: number };
  owners: { id: number; name: string }[];
  canViewTeam: boolean;
}
