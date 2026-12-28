import { postRequest } from '/@/api/http-client';
import type { Page } from '/@/types/api-types';
import type { Flow, FlowQuery, FlowCommand, FlowSave, FlowResult } from '/@/types/application/flow-types';

export const flowApi = {
  queryPage: (data: FlowQuery) => postRequest<Page<Flow>>('/application/flow/queryPage', data),
  detail: (data: Pick<FlowCommand, 'companyId' | 'flowRevisionId'>) => postRequest<Flow>('/application/flow/detail', data),
  save: (data: FlowSave) => postRequest<FlowResult>('/application/flow/save', data),
  publish: (data: FlowCommand) => postRequest<FlowResult>('/application/flow/publish', data),
  retire: (data: FlowCommand) => postRequest<FlowResult>('/application/flow/retire', data),
};
