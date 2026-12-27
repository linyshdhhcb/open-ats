import { getRequest, postRequest } from '/@/api/http-client';
import type { Page, PageQuery } from '/@/types/api-types';
import type {
  Assignment, AssignmentReceipt, GrantAssignment, InitializeRecruiting, RecruitingCompany, RevokeAssignment,
} from '/@/types/recruiting/assignment-types';

export const assignmentApi = {
  context: () => getRequest<{ companies: RecruitingCompany[] }>('/recruiting/context'),
  assignments: (data: PageQuery & { companyId: number; departmentId?: number }) =>
    postRequest<Page<Assignment>>('/recruiting/assignments', data),
  initialize: (data: InitializeRecruiting) => postRequest<AssignmentReceipt>('/recruiting/initialize', data),
  grant: (data: GrantAssignment) => postRequest<AssignmentReceipt>('/recruiting/grant', data),
  revoke: (data: RevokeAssignment) => postRequest<AssignmentReceipt>('/recruiting/revoke', data),
};
