import type { FormAnswers, Questionnaire } from '/@/types/application/form-types';

export interface InterviewReceipt {
  interviewId: number;
  participationId: number;
  version: number;
}

export interface Interview extends InterviewReceipt {
  questionnaire?: Questionnaire;
  formAnswers?: FormAnswers;
  arrangementVersion: number;
  canManage: boolean;
  roundNo: number;
  participantRole: 'SCORER' | 'OBSERVER';
  flowVersion: number;
  visitId: number;
  currentVisit: boolean;
  issuedVisit: boolean;
  applicationId: number;
  openingId: number;
  interviewerEmployeeId: number;
  candidateName?: string;
  openingTitle?: string;
  interviewerName?: string;
  startsAt: string;
  endsAt: string;
  zoneId: string;
  localDate: string;
  location: string;
  attendance: 'CANCELLED' | 'INVITED' | 'PENDING' | 'PRESENT' | 'ABSENT';
  actualAt?: string;
  canReadSummary: boolean;
  reviewWaived?: boolean;
  evaluated: boolean;
  conclusion?: string;
  evaluatedAt?: string;
  canAttend: boolean;
  canEvaluate: boolean;
  canCorrect?: boolean;
  draft?: {score?: number; conclusion?: string; privateNote?: string; formAnswers?: FormAnswers};
}

export interface ReviewSummary {
  scorerCount: number;
  submittedCount: number;
  corrections?: { participationId: number; revisionNo: number; previousScore?: number; previousConclusion: string;
    reason: string; changedAt: string }[];
  entries: {
    participationId: number;
    interviewerEmployeeId: number;
    interviewerName?: string;
    submitted: boolean;
    waived: boolean;
    waiverReason?: string;
    waivedBy?: number;
    waivedAt?: string;
    score?: number | null;
    conclusion?: string;
    privateNote?: string;
    submittedAt?: string;
  }[];
}

export interface ScheduleInterview {
  roundNo?: number;
  peerSharing?: boolean;
  additionalScorers?: number[];
  observers?: number[];
  flowVersion: number;
  visitId: number;

  applicationId: number;
  expectedVersion: number;
  interviewerEmployeeId: number;
  startLocal: string;
  endLocal: string;
  zoneId: string;
  startOffset?: string;
  endOffset?: string;
  location: string;
  requestId: string;
}

export type InterviewResult = {
  participationId: number;
  expectedVersion: number;
  requestId: string;
} & (
  | { operation: 'ATTENDANCE'; attendance: 'PRESENT'; actualAt: string }
  | { operation: 'ATTENDANCE'; attendance: 'ABSENT' }
  | { operation: 'EVALUATION'; draft?: boolean; correctionReason?: string; conclusion?: string; score?: number; privateNote?: string; formRevisionId?: number; formAnswers?: FormAnswers }
);
