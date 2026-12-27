export type SourceCode = 'REFERRAL' | 'EVENT' | 'UNKNOWN';
export type Precision = 'DATE' | 'INSTANT';

export type ApplicationStage = 'SCREENING' | 'INTERVIEW' | 'WAIT_RESPONSE' | 'PENDING_ARRIVAL' | 'REJECTED' | 'ARRIVED';

export interface ApplicationReceipt<S extends ApplicationStage = 'SCREENING'> {
  applicationId: number;
  version: number;
  stage: S;
}

export interface StageVisit {
  visitId: number;
  stage: ApplicationStage;
  previousStage?: ApplicationStage;
  nextStage?: ApplicationStage;
  enteredAt: string;
  exitedAt?: string;
  durationSeconds: number;
  flowVersion: number;
  reason?: string;
}

export interface BoardCard extends ApplicationReceipt<ApplicationStage> {
  openingId: number;
  name: string;
  appliedDate: string;
  enteredAt: string;
  canAdvance: boolean;
}

export interface AdvanceApplication {
  applicationId: number;
  targetStage: 'INTERVIEW';
  expectedVersion: number;
  requestId: string;
  reason?: string;
}

export interface ResumeSummary extends ApplicationReceipt<ApplicationStage> {
  openingId: number;
  name: string;
  resumeVersion: number;
  sourceCode: SourceCode;
  sourceName: string;
  appliedDate: string;
  precision: Precision;
}

export interface ApplicationDetail extends ResumeSummary {
  phone?: string;
  email?: string;
  resumeText?: string;
  attached?: boolean;
  bodyFormat?: 'PLAIN' | 'MARKDOWN';
  appliedAt?: string;
  acceptedAt: string;
  createdAt: string;
  entryMode: 'HR_MANUAL';
  history: StageVisit[];
}

export interface Registration {
  openingId: number;
  name: string;
  phone?: string;
  email?: string;
  resumeText: string;
  assetId?: string;
  bodyFormat?: 'PLAIN' | 'MARKDOWN';
  sourceCode: SourceCode;
  intentConfirmed: true;
  evidenceRef: string;
  appliedDate: string;
  precision: Precision;
  appliedAt?: string;
  reuseApplicationId?: number;
  requestId: string;
}
