import { postRequest } from '/@/api/http-client';

export interface Work {
  taskId: number;
  version: number;
  roundNo: number;
  summary: string;
  score?: number;
  comment?: string;
  submitted: boolean;
}
export interface Panel {
  companyId: number;
  departmentId: number;
  visitId: number;
  resumeId: number;
  fields: string[];
  history: {
    round: { roundId: number; resumeId: number; roundNo: number; approvedSummary: string; decision?: string; basis?: string; reviewedBy?: number };
    evaluations: { taskId: number; employeeId: number; replaced: boolean; submitted: boolean; drafted: boolean; score?: number; comment?: string }[];
  }[];
}
const root = '/application/screen/';
export const screenApi = {
  panel: (id: number) => postRequest<Panel>(root + 'panel/' + id),
  mine: () => postRequest<Work[]>(root + 'mine'),
  rate: ({ taskId, version, score, comment }: Work, submit: boolean) =>
    postRequest<void>(root + 'rate', { taskId, version, score, comment, submit }),
  dispatch: (data: { applicationId: number; visitId: number; resumeId: number; roundId: number; employees: number[];
    replaceTask?: number; summary: string[]; approved: boolean }) => postRequest<void>(root + 'dispatch', data),
  review: (applicationId: number, roundId: number, decision: string, basis: string) =>
    postRequest<void>(root + 'review', { applicationId, roundId, decision, basis }),
};
