import { postRequest } from '/@/api/http-client';
import type { Page, PageQuery } from '/@/types/api-types';
import type { Interview, InterviewReceipt, InterviewResult, ScheduleInterview } from '/@/types/interview/interview-types';

export const interviewApi = {
  queryPage: (data: PageQuery & { companyId: number; from?: string; to?: string }) =>
    postRequest<Page<Interview>>('/interview/queryPage', data),
  schedule: (data: ScheduleInterview) => postRequest<InterviewReceipt>('/interview/schedule', data),
  result: (data: InterviewResult) => postRequest<InterviewReceipt>('/interview/result', data),
};
