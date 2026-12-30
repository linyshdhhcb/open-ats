import type catalog from './recruiting-catalog.generated.json';

export type RecruitingAction = keyof typeof catalog.actions;
export type RecruitingField = keyof typeof catalog.fields;
export type GrantRole = keyof typeof catalog.roles;
export type ConfigurationAction = keyof typeof catalog.configuration;

export interface GrantScope {
  grantableActions?: string[];
  grantableFields?: string[];
}

export interface AssignmentReceipt {
  companyId: number;
  assignmentId: number;
  version: number;
}

export interface Assignment extends AssignmentReceipt {
  employeeId: number;
  employeeName: string;
  roleCode: 'R02' | GrantRole;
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
  configActions?: string[];
}

export interface InitializeRecruiting {
  requestId: string;
  approvalRef: string;
  companyName: string;
  departmentIds: number[];
  adminEmployeeId: number;
}

export interface GrantAssignment {
  roleCode?: GrantRole;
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
