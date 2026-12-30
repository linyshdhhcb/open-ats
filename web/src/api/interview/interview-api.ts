import { postRequest } from '/@/api/http-client';
import type { Page, PageQuery } from '/@/types/api-types';
import type { Interview, InterviewReceipt, InterviewResult, ReviewSummary, ScheduleInterview } from '/@/types/interview/interview-types';

export const interviewApi = {
  queryPage: (data: PageQuery & { companyId: number; interviewId?: number; from?: string; to?: string }) =>
    postRequest<Page<Interview>>('/interview/queryPage', data),
  schedule: (data: ScheduleInterview) => postRequest<InterviewReceipt>('/interview/schedule', data),
  arrangement: (data: { participationId: number; expectedVersion: number; action: 'CANCEL' | 'RESCHEDULE';
    startLocal?: string; startOffset?: string; zoneId?: string }) =>
    postRequest<number>('/interview/arrangement', data),
  reviewSummary: (interviewId: number) => postRequest<ReviewSummary>('/interview/reviewSummary', { interviewId }),
  result: (data: InterviewResult) => postRequest<InterviewReceipt>('/interview/result', data),
};
