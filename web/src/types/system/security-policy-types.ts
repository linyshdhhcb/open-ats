export interface SecurityPolicy {
  loginFailMaxTimes: number;
  loginFailLockMinutes: number;
  loginActiveTimeoutMinutes: number;
  twoFactorLoginEnabled: boolean;
  passwordComplexityEnabled: boolean;
  regularChangePasswordMonths: number;
  regularChangePasswordNotAllowRepeatTimes: number;
  fileDetectFlag: boolean;
  maxUploadFileSizeMb: number;
}
