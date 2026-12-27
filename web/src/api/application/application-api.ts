import { getRequest, postRequest } from '/@/api/http-client';
import type { Page, PageQuery } from '/@/types/api-types';
import type { ApplicationDetail, ApplicationReceipt, Registration, ResumeSummary } from '/@/types/application/application-types';

export const applicationApi = {
  register: (data: Registration) => postRequest<ApplicationReceipt>('/application/register', data),
  resumes: (data: PageQuery & { openingId: number }) => postRequest<Page<ResumeSummary>>('/application/resumes', data),
  detail: (id: number) => getRequest<ApplicationDetail>('/application/detail/' + id),
};
