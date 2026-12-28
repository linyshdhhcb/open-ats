import type { PageQuery } from '/@/types/api-types';

export interface FlowNode {
  key: string;
  label: string;
  order: number;
  capabilities: string[];
  metricKey: string;
  start: boolean;
  terminal: boolean;
}

export interface FlowEdge {
  from: string;
  to: string;
  action: string;
  permission: string;
  roles: string[];
  conditions: string[];
  reasonRequired: boolean;
  reasonCodes: string[];
}

export interface FlowDefinition {
  schemaVersion: number;
  nodes: FlowNode[];
  edges: FlowEdge[];
  reasons: { code: string; label: string; needsNote: boolean }[];
}

export interface Flow {
  companyId: number;
  flowRevisionId: number;
  flowKey: string;
  flowVersion: number;
  name: string;
  status: 'DRAFT' | 'PUBLISHED' | 'RETIRED';
  version: number;
  definition?: FlowDefinition;
  publishedAt?: string;
  publishedBy?: number;
  retiredAt?: string;
  retiredBy?: number;
}

export interface FlowQuery extends PageQuery {
  companyId: number;
  keyword?: string;
  status?: Flow['status'];
  openingId?: number;
  departmentId?: number;
}

export interface FlowCommand {
  companyId: number;
  flowRevisionId: number;
  expectedVersion: number;
  requestId: string;
}

export interface FlowSave extends Omit<FlowCommand, 'flowRevisionId'> {
  flowRevisionId?: number;
  sourceRevisionId?: number;
  name: string;
  definition: FlowDefinition;
}

export type FlowResult = Pick<Flow, 'flowRevisionId' | 'flowVersion' | 'version'>;
