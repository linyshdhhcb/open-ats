import { getRequest, postRequest } from '/@/api/http-client';
import type { Page, PageQuery } from '/@/types/api-types';
import type {
  AdvanceApplication, ApplicationDetail, ApplicationReceipt, ApplicationStage, BoardCard, Registration, ResumeSummary,
} from '/@/types/application/application-types';

export const applicationApi = {
  queryPage: (data: PageQuery & { openingId: number; stage: ApplicationStage }) =>
    postRequest<Page<BoardCard>>('/application/queryPage', data),
  advance: (data: AdvanceApplication) => postRequest<ApplicationReceipt<'INTERVIEW'>>('/application/advance', data),
  upload: (data: { openingId: number; name: string; pdf: string }) =>
    postRequest<{ assetId: string; text: string }>('/application/upload', data),
  original: (id: number, action: 'preview' | 'download') => getRequest<string>('/application/' + action + '/' + id),
  register: (data: Registration) => postRequest<ApplicationReceipt>('/application/register', data),
  resumes: (data: PageQuery & { openingId: number }) => postRequest<Page<ResumeSummary>>('/application/resumes', data),
  detail: (id: number) => getRequest<ApplicationDetail>('/application/detail/' + id),
};
