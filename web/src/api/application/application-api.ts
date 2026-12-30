import type { CaseType, CorrectionMetric, CorrectionQuery, CorrectionPreview, CaseScope, CaseStatus, CaseSource, CaseTarget, CaseReceipt, CaseDetail, CaseCreate, CaseDecision } from '/@/types/application/case-types';
import { getRequest, postRequest } from '/@/api/http-client';
import type { Page, PageQuery } from '/@/types/api-types';
import type {
  Pause, Resume, VisitKey, ActionPreview, ReturnStage, Withdraw, Eliminate, Reactivate, StageAction, AdvanceApplication, ApplicationDetail, ApplicationReceipt, ApplicationStage, ApplicationCapability, BoardFlow, BoardCard, Registration, ResumeSummary,
} from '/@/types/application/application-types';

export const applicationApi = {
  intakeQueue: (id: number) => postRequest<{ accessId: number; name: string; email: string; status: string; submittedAt: string }[]>(
    '/application/intakeQueue/' + id),
  resolveIntake: (data: { openingId: number; accessId: number; accept: boolean }) => postRequest<void>('/application/resolveIntake', data),
  issuePortal: (id: number) => postRequest<string>('/application/portal/' + id),
  correctionPreview: (data: CorrectionQuery) => postRequest<CorrectionPreview>('/application/correctionPreview', data),
  correct: (data: CaseDecision) => postRequest<CaseReceipt>('/application/correct', data),
  correctionMetrics: (data: { openingId: number; caseId: number; asOf?: string }) =>
    postRequest<CorrectionMetric[]>('/application/correctionMetrics', data),
  caseTargets: (data: PageQuery & CaseSource & { caseType?: CaseType; keyword?: string }) =>
    postRequest<Page<CaseTarget>>('/application/caseTargets', data),
  casePage: (data: PageQuery & CaseScope & { caseType?: CaseType; status?: CaseStatus }) =>
    postRequest<Page<CaseDetail>>('/application/casePage', data),
  caseDetail: (data: CaseScope & { caseId: number }) => postRequest<CaseDetail>('/application/caseDetail', data),
  caseCreate: (data: CaseCreate) => postRequest<CaseReceipt>('/application/caseCreate', data),
  caseDecision: (data: CaseDecision) => postRequest<CaseReceipt>('/application/caseDecision', data),
  boardFlows: (data: { openingId: number }) => postRequest<BoardFlow[]>('/application/boardFlows', data),
  queryPage: (data: PageQuery & { openingId: number; applicationId?: number } &
    ({ stage: ApplicationStage; flowVersion: number; paused?: boolean; capability?: never } |
      { capability: ApplicationCapability; stage?: never; flowVersion?: never })) =>
    postRequest<Page<BoardCard>>('/application/queryPage', data),
  actionPreview: (data: VisitKey & { action: StageAction }) => postRequest<ActionPreview>('/application/actionPreview', data),
  pause: (data: Pause) => postRequest<ApplicationReceipt>('/application/pause', data),
  resume: (data: Resume) => postRequest<ApplicationReceipt>('/application/resume', data),
  withdraw: (data: Withdraw) => postRequest<ApplicationReceipt>('/application/withdraw', data),
  eliminate: (data: Eliminate) => postRequest<ApplicationReceipt>('/application/eliminate', data),
  reactivate: (data: Reactivate) => postRequest<ApplicationReceipt>('/application/reactivate', data),
  returnStage: (data: ReturnStage) => postRequest<ApplicationReceipt>('/application/returnStage', data),
  advance: (data: AdvanceApplication) => postRequest<ApplicationReceipt>('/application/advance', data),
  upload: (data: { openingId: number; name: string; pdf: string }) =>
    postRequest<{ assetId: string; text: string }>('/application/upload', data),
  original: (id: number, action: 'preview' | 'download') => getRequest<string>('/application/' + action + '/' + id),
  register: (data: Registration) => postRequest<ApplicationReceipt>('/application/register', data),
  resumes: (data: PageQuery & { openingId: number }) => postRequest<Page<ResumeSummary>>('/application/resumes', data),
  detail: (id: number) => getRequest<ApplicationDetail>('/application/detail/' + id),
};
