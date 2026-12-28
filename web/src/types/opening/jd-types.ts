import type { PageQuery } from '/@/types/api-types';

export interface JdBody {
  bodyFormat: 'PLAIN' | 'MARKDOWN';
  responsibilities: string;
  requirements: string;
}

export interface JdTemplate extends JdBody {
  templateId: number;
  companyId: number;
  departmentId?: number | null;
  name: string;
  status: 'ACTIVE' | 'DISABLED';
  revisionNo: number;
  createdAt: string;
}

export interface JdRevision extends JdBody {
  openingId: number;
  revisionNo: number;
  templateId?: number | null;
  templateRevisionNo?: number | null;
  effectiveAt: string;
}

export interface TemplateQuery extends PageQuery {
  companyId: number;
  openingId?: number;
  templateId?: number;
  departmentId?: number;
  keyword?: string;
  status?: JdTemplate['status'];
}

export interface TemplateWrite extends JdBody {
  companyId: number;
  templateId?: number;
  expectedVersion: number;
  scope: 'COMPANY' | 'DEPARTMENT';
  departmentId?: number;
  name: string;
  status: JdTemplate['status'];
  requestId: string;
}

export interface RevisionWrite extends JdBody {
  openingId: number;
  expectedVersion: number;
  templateId?: number;
  templateRevisionNo?: number;
  requestId: string;
}
