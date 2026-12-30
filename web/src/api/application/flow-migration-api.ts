import { postRequest } from '/@/api/http-client';

export interface MigrationRow {
  applicationId: number;
  version: number;
  visitId?: number;
  sourceFlow: number;
  sourceStage: string;
  targetFlow?: number;
  targetStage?: string;
  compensates?: number;
  blocker?: string;
}

export interface MigrationPreview {
  rows: MigrationRow[];
  stageLabels?: Record<number, Record<string, string>>;
  eligible: number;
  allowed: boolean;
  next?: number;
  digest?: string;
}

export interface MigrationCommand {
  openingId: number;
  mappings: Omit<MigrationRow, 'blocker'>[];
  requestId: string;
  previewDigest: string;
  reason: string;
}

interface Receipt {
  batchId: string;
  applicationId: number;
  sourceVisitId: number;
  targetVisitId: number;
}

export const flowMigrationApi = {
  preview: (revert: boolean, query: { openingId: number; ids?: number[]; after?: number }) =>
    postRequest<MigrationPreview>(revert ? '/application/migration/revertPreview' : '/application/migration/preview', query),
  execute: (revert: boolean, command: MigrationCommand) =>
    postRequest<Receipt[]>(revert ? '/application/migration/revert' : '/application/migration/execute', command),
};
