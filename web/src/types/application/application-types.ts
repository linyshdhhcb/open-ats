export type SourceCode = 'REFERRAL' | 'EVENT' | 'UNKNOWN';
export type Precision = 'DATE' | 'INSTANT';

export interface ApplicationReceipt {
  applicationId: number;
  version: number;
  stage: 'SCREENING';
}

export interface ResumeSummary extends ApplicationReceipt {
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
  appliedAt?: string;
  acceptedAt: string;
  createdAt: string;
  entryMode: 'HR_MANUAL';
}

export interface Registration {
  openingId: number;
  name: string;
  phone?: string;
  email?: string;
  resumeText: string;
  sourceCode: SourceCode;
  intentConfirmed: true;
  evidenceRef: string;
  appliedDate: string;
  precision: Precision;
  appliedAt?: string;
  reuseApplicationId?: number;
  requestId: string;
}
