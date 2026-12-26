export interface Dictionary {
  dictId: number;
  dictCode: string;
  dictName: string;
  disabledFlag: boolean;
  remark?: string;
}

export interface DictItem {
  dictDataId: number;
  dictId: number;
  dictName: string;
  dictCode: string;
  dictDisabledFlag: boolean;
  dataValue: string;
  dataLabel: string;
  dataStyle: string;
  sortOrder: number;
  disabledFlag: boolean;
  remark?: string;
}
