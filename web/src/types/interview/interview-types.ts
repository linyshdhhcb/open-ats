export interface InterviewReceipt {
  interviewId: number;
  participationId: number;
  version: number;
}

export interface Interview extends InterviewReceipt {
  applicationId: number;
  openingId: number;
  interviewerEmployeeId: number;
  startsAt: string;
  endsAt: string;
  zoneId: string;
  localDate: string;
  location: string;
  attendance: 'PENDING' | 'PRESENT' | 'ABSENT';
  actualAt?: string;
  evaluated: boolean;
  conclusion?: string;
  evaluatedAt?: string;
  canAttend: boolean;
  canEvaluate: boolean;
}

export interface ScheduleInterview {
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
  | { operation: 'EVALUATION'; conclusion: string }
);
