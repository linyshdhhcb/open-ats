export type Language = 'zh_CN' | 'zh_TW' | 'en_US';
export type Translation = Record<Language, string>;
export type FormCode = 'SOCIAL' | 'CAMPUS' | 'INTERN' | 'HOURLY' | 'DEFAULT';
export type FormKind = 'APPLICATION' | 'INTERVIEW';
export interface Option { key: string; label: Translation; disabled?: boolean }
export type FieldType = 'SHORT' | 'LONG' | 'NUMBER' | 'DATE' | 'SINGLE' | 'MULTI';
export interface Field {
  key: string;
  label: Translation;
  type: FieldType;
  required: boolean;
  maxLength?: number;
  options?: Option[];
  when?: { key: string; is: string };
}
export interface Definition { notice?: Translation; fields: Field[] }
export type FormValue = string | number | string[];
export type FormAnswers = Record<string, FormValue>;
export interface Questionnaire { formRevisionId: number; revision: number; definition: Definition }
export interface Revision extends Questionnaire {
  version: number;
  status: 'DRAFT' | 'PUBLISHED' | 'RETIRED';
  sourceRevisionId?: number;
}
