export interface Department {
  departmentId: number;
  parentId: number;
  departmentName: string;
  managerName?: string;
  managerId?: number;
  sort: number;
  preId?: number;
  nextId?: number;
  children?: Department[];
}
