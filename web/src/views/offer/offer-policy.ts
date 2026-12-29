import type { RecruitingCompany } from '/@/types/recruiting/assignment-types';
import type { OpeningSeat, Opening, OpeningDetail } from '/@/types/opening/opening-types';
import type { BoardCard } from '/@/types/application/application-types';
import type { Offer, OfferCreate, OfferTerms, OfferIssue } from '/@/types/offer/offer-types';

export function availableSeat(seat: OpeningSeat) {
  return seat.status === 'OPEN' && seat.groupCode === 'IDLE' && seat.available === true && seat.frozen === false && seat.anomaly === false;
}

export function offerAccess(company: RecruitingCompany, employeeId: number) {
  const active = company.assignments.filter(item => item.companyId === company.companyId &&
    item.employeeId === employeeId && item.status === 'ACTIVE' &&
    (item.departmentId == null || company.departmentIds.includes(item.departmentId)));
  const readers = active.filter(item => item.roleCode === 'R04' && item.actions.includes('OFFER_READ'));
  const reassign = active.some(item => item.roleCode === 'R03' && item.actions.includes('OFFER_REASSIGN'));
  const creators = readers.filter(item =>
    ['OPENING_READ', 'APPLICATION_READ', 'OFFER_CREATE', 'SALARY_WRITE'].every(action => item.actions.includes(action)));
  return {
    companyId: company.companyId,
    read: readers.length > 0 || reassign,
    reassign,
    respondOffline: readers.some(item => item.actions.includes('OFFER_RESPOND')),
    confirmRelease: readers.some(item => item.actions.includes('OFFER_RELEASE')),
    confirmArrival: readers.some(item => item.actions.includes('OFFER_ARRIVAL')),
    salary: readers.some(item => item.fields.includes('SALARY')),
    issue: readers.some(item => item.actions.includes('OFFER_ISSUE')),
    create: creators.length > 0,
    owns: (job: Opening) => job.intakeStatus !== 'CLOSED' && job.companyId === company.companyId && job.ownerEmployeeId === employeeId &&
      company.departmentIds.includes(job.departmentId) && creators.some(item => (!job.confidential || item.actions.includes('OPENING_CONFIDENTIAL_READ')) &&
        item.assignmentId === job.ownerAssignmentId &&
        (item.departmentId == null || item.departmentId === job.departmentId)),
  };
}
export type OfferAccess = ReturnType<typeof offerAccess>;

// The server projects each row independently. Never infer an amount from the draft or a previous response.
export function quote(access: OfferAccess, offer: Offer, translate = (text: string) => text) {
  if (!access.salary || !offer.amount) return translate('金额不可见');
  return formatSalary(offer.amount, offer.currency, offer.period, translate);
}

export function formatSalary(amount: string | number, currency?: string, period?: string, translate = (text: string) => text) {
  const unit = period === 'MONTH' ? '月' : period === 'YEAR' ? '年' : '';
  return [amount, currency].filter(value => value != null).join(' ') + (unit ? ' / ' + translate(unit) : '');
}

export function canIssue(access: OfferAccess, offer: Offer) {
  return access.issue && !offer.withdrawalPending && offer.currentVisit === true && Number.isSafeInteger(offer.visitId) && offer.visitId > 0 &&
    Number.isSafeInteger(offer.flowVersion) && offer.flowVersion > 0 && offer.status === 'DRAFT' && offer.canIssue === true && !offer.termsChanged &&
    offer.ruleMatched && !!offer.ruleVersion?.trim();
}

export function issueBody(access: OfferAccess, offer: Offer, requestId: string): OfferIssue | undefined {
  if (!canIssue(access, offer) || !offer.ruleVersion) return;
  return { offerId: offer.offerId, expectedVersion: offer.version, contentVersion: offer.contentVersion,
    ruleVersion: offer.ruleVersion, requestId };
}

export function draftBody(access: OfferAccess, job: OpeningDetail | undefined, card: BoardCard | undefined,
  seatId: number | undefined, terms: OfferTerms & { amount: string }, requestId: string): OfferCreate | string {
  const eligible = !card?.closedPeriod && !card?.paused && card?.eligibleFor === 'DRAFT' && Number.isSafeInteger(card.flowVersion) && card.flowVersion > 0 &&
    (card.flowVersion !== 1 || card.stage === 'INTERVIEW');
  if (!job || !access.owns(job) || !card || !eligible || card.openingId !== job.openingId ||
    !card.visitId || !Number.isSafeInteger(card.visitId) || card.visitId < 1)
    return '请选择本人负责职位下可拟稿的应聘';
  if (!seatId || !job.seats.some(s => s.seatId === seatId && availableSeat(s))) return '请选择本职位的空闲名额';
  const amount = terms.amount.trim();
  if (!/^(?:0|[1-9]\d{0,9})(?:\.\d{1,2})?$/.test(amount) || !/[1-9]/.test(amount)) return '请填写正数，最多 10 位整数、2 位小数';
  const currency = terms.currency.trim().toUpperCase();
  if (!/^[A-Z]{3}$/.test(currency)) return '请填写三位币种代码';
  const { period, agreedDate } = terms;
  if (period !== 'MONTH' && period !== 'YEAR') return '请选择计薪周期';
  if (agreedDate && (!/^\d{4}-\d{2}-\d{2}$/.test(agreedDate) || !Number.isFinite(Date.parse(agreedDate)) ||
    new Date(agreedDate).toISOString().slice(0, 10) !== agreedDate)) return '请核对约定入职日';
  return { flowVersion: card.flowVersion, visitId: card.visitId,
    applicationId: card.applicationId, expectedVersion: card.version, seatId, amount, currency, period,
    ...(agreedDate ? { agreedDate } : {}), requestId };
}
