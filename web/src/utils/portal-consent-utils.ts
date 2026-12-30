export type ConsentPurpose = 'TALENT' | 'INTERVIEW_CONTACT';
export interface ConsentEvent {
  eventId: number;
  action: 'GRANT' | 'REVOKE';
  noticeVersion: string;
  createdAt: string;
}
export interface ConsentProfile {
  noticeVersion: string;
  history: ConsentEvent[];
  contactNoticeVersion?: string;
  contactHistory?: ConsentEvent[];
}

// Each purpose has its own notice and concurrency key. Never borrow a grant from the other purpose.
export function consentState(profile: ConsentProfile, purpose: ConsentPurpose) {
  const contact = purpose === 'INTERVIEW_CONTACT';
  const history = contact ? profile.contactHistory : profile.history;
  const noticeVersion = contact ? profile.contactNoticeVersion : profile.noticeVersion;
  if (!noticeVersion || !history) return;
  const latest = history[0];
  return { history, noticeVersion, purpose, granted: latest?.action === 'GRANT', expectedEvent: latest?.eventId ?? 0 };
}

export function consentChange(profile: ConsentProfile, purpose: ConsentPurpose) {
  const state = consentState(profile, purpose);
  if (!state) throw new Error('请刷新后重新确认授权状态');
  return { purpose, granted: !state.granted, noticeVersion: state.noticeVersion, expectedEvent: state.expectedEvent };
}
