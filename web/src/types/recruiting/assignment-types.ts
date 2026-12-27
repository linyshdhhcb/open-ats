export type RecruitingAction = 'OPENING_CREATE' | 'OPENING_REASSIGN' | 'OPENING_READ' | 'APPLICATION_READ'
  | 'APPLICATION_REGISTER' | 'APPLICATION_ADVANCE' | 'RESUME_READ' | 'RESUME_REUSE'
  | 'OFFER_RESPOND' | 'OFFER_REASSIGN' | 'OFFER_RELEASE' | 'OFFER_ARRIVAL'
  | 'OFFER_READ' | 'OFFER_ISSUE' | 'OFFER_CREATE' | 'SALARY_WRITE'
  | 'INTERVIEW_RESULT' | 'INTERVIEW_SCHEDULE' | 'INTERVIEW_ATTENDANCE';
export type RecruitingField = 'CONTACT' | 'SALARY';

export interface AssignmentReceipt {
  companyId: number;
  assignmentId: number;
  version: number;
}

export interface Assignment extends AssignmentReceipt {
  employeeId: number;
  employeeName: string;
  roleCode: 'R02' | 'R03' | 'R04' | 'R09';
  departmentId: number | null;
  actions: string[];
  fields: string[];
  validUntil: string | null;
  status: 'ACTIVE' | 'REVOKED' | 'EXPIRED' | 'INACTIVE';
}

export interface RecruitingCompany {
  companyId: number;
  companyName: string;
  departmentIds: number[];
  departmentNames?: Record<number, string>;
  assignments: Assignment[];
}

export interface InitializeRecruiting {
  requestId: string;
  approvalRef: string;
  companyName: string;
  departmentIds: number[];
  adminEmployeeId: number;
}

export interface GrantAssignment {
  roleCode?: 'R03' | 'R04' | 'R09';
  requestId: string;
  companyId: number;
  employeeId: number;
  departmentId: number | null;
  actions: RecruitingAction[];
  fields: RecruitingField[];
  validUntil: string | null;
  approvalRef: string;
}

export interface RevokeAssignment {
  requestId: string;
  companyId: number;
  assignmentId: number;
  expectedVersion: number;
  reason: string;
}
