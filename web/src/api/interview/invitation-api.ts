import { postRequest } from '/@/api/http-client';
import type { Page, PageQuery } from '/@/types/api-types';
import type { InvitationBatch, InvitationPreview, InvitationSubmit } from '/@/types/interview/invitation-types';

type BatchKey = Pick<InvitationBatch, 'companyId' | 'batchId'>;
export const invitationApi = {
  preview: (body: { companyId: number; interviewIds: number[] }) =>
    postRequest<InvitationPreview>('/interview/invitation/preview', body),
  submit: (body: InvitationSubmit) => postRequest<InvitationBatch>('/interview/invitation/submit', body),
  detail: (body: BatchKey) => postRequest<InvitationBatch>('/interview/invitation/detail', body),
  queryPage: (body: PageQuery & { companyId: number }) =>
    postRequest<Page<InvitationBatch>>('/interview/invitation/queryPage', body),
  bounce: (body: BatchKey & { itemId: number; attempt: number; reason: string }) =>
    postRequest<InvitationBatch>('/interview/invitation/bounce', body),
  retry: (body: BatchKey & { itemId: number; attempt: number }) =>
    postRequest<InvitationBatch>('/interview/invitation/retry', body),
};
