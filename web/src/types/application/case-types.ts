import type { Precision, Registration } from './application-types';

export type CaseType = 'TRANSFER' | 'CORRECTION';
export type CaseSide = 'SOURCE' | 'TARGET';
export type CaseStatus = 'PENDING' | 'VERIFIED' | 'REJECTED' | 'REVOKED' | 'EXPIRED' | 'ACCEPTED' | 'CORRECTED';
export type Decision = 'VERIFY' | 'ACCEPT_NEW' | 'ACCEPT_EXISTING' | 'REJECT' | 'REVOKE' | 'EXPIRE' | 'CORRECT_NEW' | 'CORRECT_EXISTING';
export interface CaseScope { openingId: number; side: CaseSide }
export interface CaseTarget { openingId: number; title: string; version: number }
export interface CaseSource { sourceApplicationId: number; sourceVersion: number }
export interface CaseCreate extends CaseSource {
  targetOpeningId: number;
  targetOpeningVersion: number;
  caseType: CaseType;
  correctionReason?: string;
  evidenceRef: string;
  requestId: string;
}
export interface CaseReceipt {
  caseId: number;
  status: CaseStatus;
  version: number;
  targetApplicationId?: number;
}
export interface CaseDetail extends CaseReceipt {
  caseType: CaseType;
  sourceVersion: number;
  targetOpeningVersion: number;
  sourceApplicationId?: number;
  targetOpeningId?: number;
  createdAt: string;
  verifiedAt?: string;
  intentDate?: string;
  intentAt?: string;
  precision?: Precision;
  expiresAt?: string;
  createdByMe?: boolean;
  correctionReason?: string;
  decidedBy?: number;
  effectiveAt?: string;
  events?: { decisionVersion: number; decision: string; occurredAt: string; recordedAt: string }[];
  canMetrics?: boolean;
  allowedDecisions?: Decision[];
  existing?: { applicationId: number; version: number; appliedDate: string; stage: string }[];
}
export type CaseMaterial = Pick<Registration, 'name' | 'phone' | 'email' | 'resumeText' | 'bodyFormat' | 'assetId' | 'sourceCode'>;
export interface CaseDecision extends CaseScope {
  caseId: number;
  expectedVersion: number;
  sourceVersion: number;
  targetOpeningVersion: number;
  decision: Decision;
  previewDigest?: string;
  evidenceRef: string;
  requestId: string;
  intentScope?: 'TARGET_APPLICATION';
  intentDate?: string;
  precision?: Precision;
  intentAt?: string;
  expiresAt?: string;
  material?: CaseMaterial;
  independent?: boolean;
  targetApplicationId?: number;
  targetVersion?: number;
}

export interface CorrectionMetric {
  correctionMonth?: string | null;
  correctionCount: number;
  openingId: number;
  month: string;
  original: number;
  revised: number;
  delta: number;
}
export type CorrectionQuery = Pick<CaseDecision, 'openingId' | 'side' | 'caseId' | 'expectedVersion' | 'sourceVersion' |
  'targetOpeningVersion' | 'decision' | 'targetApplicationId' | 'targetVersion'>;
export interface CorrectionPreview {
  previewDigest?: string;
  blockers: string[];
  impacts: { type: string; id: number; version: number; status: string }[];
  metrics: CorrectionMetric[];
  correctionReason: string;
  evidenceRef: string;
}
