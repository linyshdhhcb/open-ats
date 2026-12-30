import { postRequest } from '/@/api/http-client';
import type { WorkManagement, WorkPage, WorkQuery } from '/@/types/workspace/workspace-types';

export const workbenchApi = {
  queryPage: (body: WorkQuery) => postRequest<WorkPage>('/workbench/queryPage', body),
  remind: (body: WorkManagement & { requestId: string }) => postRequest<void>('/workbench/remind', body),
  deadline: (body: WorkManagement & { dueAt: string; expectedDueAt?: string }) => postRequest<void>('/workbench/deadline', body),
};
