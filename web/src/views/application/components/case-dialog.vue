<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import { vFocusError } from '/@/directives/focus-error-directive';
  import { computed, onScopeDispose, shallowRef, ref, watch } from 'vue';
  import { message } from 'ant-design-vue';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { applicationApi } from '/@/api/application/application-api';
  import { useUserStore } from '/@/store/auth/user-store';
  import { displayTime } from '/@/utils/application-stage-utils';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import type { BoardCard } from '/@/types/application/application-types';
  import type { Decision, CaseType, CaseSide, CaseDetail, CaseCreate, CaseDecision } from '/@/types/application/case-types';
  import CorrectionHistory from './correction-history.vue';
  import CorrectionMetrics from './correction-metrics.vue';
  import { impactTypes, impactStatuses, canReviewMetrics, correctionBody, correctionQuery, type Reviewed } from '../case-policy';
  import ResumeMaterial from '../../candidate/components/resume-material.vue';
  import { materialBody, type ResumeDraft } from '../../candidate/resume-policy';
  import { stageFailure, type BoardAccess } from '../board-policy';
  import { caseAccess, caseSource, caseLabels, options, decisions, proposal, decisionBody, inScope, type CaseDraft } from '../case-policy';

  const props = defineProps<{ access: BoardAccess; caseType?: CaseType; card?: BoardCard; side: CaseSide; detail?: CaseDetail }>();
  const emit = defineEmits<{ close: []; refresh: []; denied: [] }>();
  const eventLabels: Record<string, string> = { ...decisions, CREATE: '提出事项' };
  const caseType = props.detail?.caseType ?? props.caseType ?? 'TRANSFER';
  const correction = caseType === 'CORRECTION';
  const title = correction ? '错投更正' : '转荐';
  const correctionReason = shallowRef('');
  const reviewed = shallowRef<Reviewed>();
  const user = useUserStore();
  const token = user.token;
  const openingId = props.access.openingId;
  const access = computed(() => caseAccess(props.access, hasWebPermission));
  const events = computed(() => {
    const scope = access.value;
    if (!scope || !(scope.decide || (props.side === 'SOURCE' && scope.create))) return [];
    return (props.detail?.events ?? []).filter(event =>
      (event.decision === 'CREATE' || event.decision === 'REVOKE') === (props.side === 'SOURCE'));
  });
  const decisionVisible = computed(() => access.value?.decide && !!props.detail?.decidedBy &&
    (props.side === 'SOURCE') === (props.detail.status === 'REVOKED') &&
    (props.detail.status !== 'CORRECTED' || canReviewMetrics(access.value, props.side, props.detail)));
  let disposed = false;
  onScopeDispose(() => { disposed = true; });
  function current() {
    const scope = access.value;
    return !disposed && user.isCurrentSession(token) && scope?.openingId === openingId &&
      (props.card ? !!caseSource(scope, props.card) : !!props.detail && inScope(scope, props.side, props.detail));
  }

  const search = shallowRef({ keyword: '', pageNum: 1 });
  const query = computed(() => {
    const source = props.card && caseSource(access.value, props.card);
    return source ? { ...source, caseType, ...search.value, pageSize: 10 } : null;
  });
  const { data: targets, loading, ready, refresh } = useAuthorizedQuery(() => query.value, async key => {
    const result = (await applicationApi.caseTargets(key)).data;
    if (result.list.some(item => item.openingId === openingId)) throw Error('职位范围错误');
    return result;
  }, () => emit('denied'));
  const targetId = shallowRef<number>();
  const target = computed(() => targets.value?.list.find(item => item.openingId === targetId.value));
  const choices = computed(() => targets.value?.list.map(item => ({ label: item.title + ' · #' + item.openingId, value: item.openingId })));
  const now = shallowRef(Date.now());
  const actions = computed(() => props.detail && access.value ? options(access.value, props.side, props.detail, now.value)
    .map(value => ({ label: decisions[value], value })) : []);
  const existing = computed(() => props.detail?.existing?.map(row => ({
    label: '本岗应聘 #' + row.applicationId + ' · ' + row.appliedDate + ' · ' + row.stage, value: row.applicationId,
  })));
  const problem = shallowRef('');
  const busy = shallowRef(false);
  const uploading = shallowRef(false);
  const retry = shallowRef<CaseCreate | CaseDecision>();
  const locked = computed(() => busy.value || uploading.value || !!retry.value);
  const empty = (): ResumeDraft => ({ name: '', phone: '', email: '', resumeText: '', evidenceRef: '',
    intentConfirmed: false, precision: 'DATE', bodyFormat: 'MARKDOWN' });
  const material = ref(empty());
  const draft = ref<CaseDraft>({ evidenceRef: '', precision: 'DATE' });
  const correcting = computed(() => draft.value.decision === 'CORRECT_NEW' || draft.value.decision === 'CORRECT_EXISTING');
  const newRecord = computed(() => draft.value.decision === 'ACCEPT_NEW' || draft.value.decision === 'CORRECT_NEW');
  const blocked = computed(() => !!reviewed.value && (!reviewed.value.result.previewDigest || !!reviewed.value.result.blockers.length));
  const submitLabel = computed(() => {
    if (retry.value) return '按原请求重试';
    if (props.card) return correction ? '提交更正提议' : '确认转荐';
    return correcting.value ? reviewed.value && !blocked.value ? '确认更正' : '预览更正' : '确认办理';
  });
  watch(() => draft.value.sameSubmission, () => { reviewed.value = undefined; }, { flush: 'sync' });
  function chooseExisting(targetApplicationId: number) {
    reviewed.value = undefined;
    draft.value = { decision: draft.value.decision, targetApplicationId, evidenceRef: '', precision: 'DATE' };
  }
  function chooseDecision(decision?: Decision) {
    draft.value = { decision, evidenceRef: '', precision: 'DATE' };
    material.value = empty();
    correctionReason.value = '';
    reviewed.value = undefined;
    problem.value = '';
  }
  watch(query, () => { targetId.value = undefined; }, { flush: 'sync' });
  watch(targetId, () => chooseDecision(), { flush: 'sync' });
  watch(() => draft.value.precision, () => { draft.value.time = undefined; });
  watch(() => props.detail?.expiresAt, (expires, _, cleanup) => {
    if (!expires) return;
    const end = Date.parse(expires);
    let timer: number;
    function tick() {
      now.value = Date.now();
      if (now.value < end) timer = window.setTimeout(tick, Math.min(end - now.value, 2147483647));
      else if (!locked.value && draft.value.decision) chooseDecision();
    }
    tick();
    cleanup(() => clearTimeout(timer));
  }, { immediate: true });

  function prepare() {
    const scope = access.value;
    if (!scope || !current()) return '办理范围已变化，请重新核对';
    if (props.card) return proposal(scope, props.card, target.value, draft.value.evidenceRef, requestId(), caseType, correctionReason.value);
    if (!props.detail) return '请重新核对事项';
    if (newRecord.value && !/^[0-9+() -]*$/.test(material.value.phone.trim())) return '请核对联系电话';
    const body = newRecord.value ? materialBody(material.value, scope.contact) : undefined;
    if (typeof body === 'string') return body;
    if (correcting.value && reviewed.value) return correctionBody(scope, props.side, props.detail,
      draft.value, requestId(), reviewed.value, body);
    return decisionBody(scope, props.side, props.detail, draft.value, requestId(), body);
  }
  async function preview() {
    if (!props.detail || !access.value || !current() || locked.value) return;
    const query = correctionQuery(access.value, props.side, props.detail, draft.value);
    if (typeof query === 'string') {
      problem.value = query;
      return;
    }
    busy.value = true;
    problem.value = '';
    reviewed.value = undefined;
    try {
      const result = (await applicationApi.correctionPreview(query)).data;
      if (!current() || !access.value.correct || !access.value.adjust) return;
      if (!Array.isArray(result.blockers) || !Array.isArray(result.impacts) || !Array.isArray(result.metrics)) {
        problem.value = '预览结果不完整，请重新核实。';
        return;
      }
      reviewed.value = { query, result };
    } catch (error) {
      if (!current()) return;
      if (stageFailure(error) === 'denied') return emit('denied');
      problem.value = '无法核实更正影响。请重新打开事项，核对当前授权和办理版本。';
    } finally {
      busy.value = false;
    }
  }
  async function save() {
    if (!current() || busy.value || uploading.value) return;
    if (correcting.value && !retry.value && (!reviewed.value || blocked.value)) return preview();
    if (retry.value && 'decision' in retry.value && (!access.value?.decide ||
      (correcting.value && (!access.value.correct || !access.value.adjust)) ||
      (newRecord.value && (!access.value.register || (retry.value.material?.assetId && !access.value.contact)))))
      return emit('denied');
    const body = retry.value ?? prepare();
    if (typeof body === 'string') {
      problem.value = body;
      return;
    }
    busy.value = true;
    problem.value = '';
    try {
      const result = 'caseType' in body ? await applicationApi.caseCreate(body) :
        body.previewDigest ? await applicationApi.correct(body) : await applicationApi.caseDecision(body);
      if (!current()) return;
      const receipt = result.data;
      if (!receipt.caseId || ('caseId' in body && body.caseId !== receipt.caseId)) message.warning(ui('回执不匹配，请重新核实事项'));
      else message.success(title + '回执 #' + receipt.caseId + ' · ' + caseLabels[receipt.status] + '。当前状态以刷新后为准。');
      emit('refresh');
    } catch (error) {
      if (!current()) return;
      const failure = stageFailure(error);
      if (failure === 'denied') return emit('denied');
      if (failure === 'conflict') {
        message.warning((error as { data?: { msg?: string } }).data?.msg || '请刷新后核对已有事项');
        emit('refresh');
      } else {
        retry.value = body;
        problem.value = '结果未知。请按原请求重试，或关闭后先核实已有事项，避免重复办理。';
      }
    } finally {
      busy.value = false;
    }
  }
</script>

<template>
  <a-modal v-if="current() && access" open :title="card ? title : title + $ui('事项 #') + detail?.caseId" :width="660"
    :mask-closable="false" :closable="!busy" :keyboard="!busy" :confirm-loading="busy" :cancel-button-props="{ disabled: busy }"
    :ok-text="submitLabel"
    :ok-button-props="{ disabled: uploading || (!retry && (card ? !target : !actions.length)) }"
    @ok="save" @cancel="retry ? emit('refresh') : emit('close')">
    <a-form layout="vertical" :disabled="locked" autocomplete="off" @submit.prevent>
      <template v-if="card">
        <p>{{ $ui('来源职位 #') }}{{ openingId }} {{ $ui('· 应聘 #') }}{{ card.applicationId }} · {{ card.name }}</p>
        <a-alert v-if="correction" type="warning" :message="$ui('仅用于有原始申请证据的错投。发起人不能自批。需由具备双岗办理与改计授权的其他员工确认，未确认前原应聘不变。')" />
        <a-alert v-else type="info" :message="$ui('本次只提出转荐。请先核对已有事项，原应聘、原件、评价和报价不会转移。')" />
        <a-input-search :aria-label="$ui('搜索可选职位')" :placeholder="$ui('搜索可选职位名称')" :maxlength="100"
          @search="(value: string) => search = { keyword: value.trim(), pageNum: 1 }" />
        <a-form-item :label="$ui('目标职位')" required>
          <a-select v-model:value="targetId" :aria-label="$ui('目标职位')" :options="choices" :loading="loading" allow-clear />
          <a-pagination simple hide-on-single-page :current="search.pageNum" :total="targets?.total" :page-size="10"
            @change="(pageNum: number) => search = { ...search, pageNum }" />
          <a-button v-if="!loading && !ready" type="link" @click="refresh">{{ $ui('重新加载目标职位') }}</a-button>
        </a-form-item>
        <a-form-item v-if="correction" :label="$ui('更正原因')" required>
          <a-textarea v-model:value="correctionReason" :aria-label="$ui('更正原因')" :aria-invalid="problem.includes('更正原因')" :maxlength="200" :rows="3"
            :disabled="locked || !target" show-count :placeholder="$ui('说明错投事实，不填写联系方式、评价或报价')" />
        </a-form-item>
      </template>
      <template v-else-if="detail">
        <p>{{ side === 'SOURCE' ? $ui('来源岗') : $ui('目标岗') }} #{{ openingId }} · {{ $ui(caseLabels[detail.status]) }} · {{ displayTime(detail.createdAt) }} {{ $ui('登记（北京）') }}</p>
        <p v-if="side === 'SOURCE'">{{ $ui('来源应聘 #') }}{{ detail.sourceApplicationId }}</p>
        <p v-else-if="detail.targetApplicationId">{{ $ui('本岗应聘 #') }}{{ detail.targetApplicationId }}</p>
        <p v-if="detail.intentDate">{{ $ui('意向时间（北京） ·') }} {{ detail.intentAt ? displayTime(detail.intentAt) : detail.intentDate + $ui('（仅日期）') }}</p>
        <p v-if="detail.verifiedAt">{{ $ui('核实于') }} {{ displayTime(detail.verifiedAt) }}{{ $ui('（北京）') }}</p>
        <p v-if="detail.effectiveAt">{{ $ui('决定生效 ·') }} {{ displayTime(detail.effectiveAt) }}{{ $ui('（北京）') }}</p>
        <p v-if="decisionVisible">{{ $ui('决定人 #') }}{{ detail.decidedBy }}</p>
        <details v-if="events.length">
          <summary>{{ $ui('办理历史（北京时间） ·') }} {{ events.length }} {{ $ui('条') }}</summary>
          <p v-for="event in events" :key="event.decisionVersion">
            v{{ event.decisionVersion }} · {{ $ui(eventLabels[event.decision]) || $ui('事项更新') }}<br />
            {{ $ui('发生') }} {{ displayTime(event.occurredAt) }} {{ $ui('· 登记') }} {{ displayTime(event.recordedAt) }}
          </p>
        </details>
        <p v-if="detail.expiresAt">{{ $ui('授权截止') }} {{ displayTime(detail.expiresAt) }}{{ $ui('（北京）') }}</p>
        <a-alert v-if="correction && ['PENDING', 'VERIFIED'].includes(detail.status)" type="info"
          :message="$ui('须按原始申请意向核实日期和依据。发起人不能确认更正，未获双岗及改计授权时请保留待核实状态。')" />
        <p v-if="correction && detail.createdByMe && ['PENDING', 'VERIFIED'].includes(detail.status)">{{ $ui('这是你发起的事项，请交由其他获权员工确认。') }}</p>
        <p v-if="correction && access.correct && access.adjust && detail.correctionReason && !reviewed">{{ $ui('更正原因 ·') }} {{ detail.correctionReason }}</p>
        <CorrectionHistory v-if="canReviewMetrics(access, side, detail)"
          :opening-id="openingId" :case-id="detail.caseId" @denied="emit('denied')" />
        <a-form-item v-if="actions.length" :label="$ui('办理方式')" required>
          <a-select :value="draft.decision" @change="chooseDecision" :aria-label="$ui('办理方式')" :options="actions" />
        </a-form-item>
        <a-alert v-else type="info" :message="$ui('当前无可办理动作。授权到期或分工变化后请重新打开核对。')" />
        <template v-if="draft.decision === 'VERIFY'">
          <a-form-item :label="$ui('已核实本人授权范围')" required>
            <a-radio-group v-model:value="draft.intentScope"><a-radio value="TARGET_APPLICATION">{{ $ui('仅本岗应聘') }}</a-radio></a-radio-group>
          </a-form-item>
          <a-form-item html-for="case-intent-date" :label="$ui('意向日期（北京）')" required>
            <a-date-picker id="case-intent-date" v-model:value="draft.intentDate" value-format="YYYY-MM-DD" />
          </a-form-item>
          <a-form-item :label="$ui('时间精度')" required>
            <a-radio-group v-model:value="draft.precision">
              <a-radio value="DATE">{{ $ui('仅日期') }}</a-radio><a-radio value="INSTANT">{{ $ui('准确时间') }}</a-radio>
            </a-radio-group>
          </a-form-item>
          <a-form-item v-if="draft.precision === 'INSTANT'" html-for="case-time" :label="$ui('意向时刻（北京）')" required>
            <a-time-picker id="case-time" v-model:value="draft.time" value-format="HH:mm:ss" />
          </a-form-item>
          <a-form-item :label="$ui('授权截止时间（北京）')" html-for="case-end" :extra="$ui('只有本人明确授权期限时填写。')">
            <a-date-picker id="case-end" v-model:value="draft.expires" show-time value-format="YYYY-MM-DD HH:mm:ss" />
          </a-form-item>
        </template>
        <template v-if="reviewed">
          <a-alert v-if="blocked" type="warning" :message="$ui('暂时无法更正')"
            :description="reviewed.result.blockers.join('；') || $ui('缺少有效预览凭据，请重新核实。')" />
          <p>{{ $ui('更正原因 ·') }} {{ reviewed.result.correctionReason }}</p>
          <p>{{ $ui('原始依据 ·') }} {{ reviewed.result.evidenceRef }}</p>
          <p>{{ $ui('确认后将保留原始记录，结束原应聘的进行中访问与暂停。原评价、录用和附件不随更正复制。') }}</p>
          <p>{{ $ui('涉及事项') }}</p>
          <p v-if="!reviewed.result.impacts.length">{{ $ui('未发现其他关联事项') }}</p>
          <p v-for="item in reviewed.result.impacts" :key="item.type + item.id">
            {{ $ui(impactTypes[item.type] || item.type) }} #{{ item.id }} · {{ $ui(impactStatuses[item.status] || item.status) }}
          </p>
          <p>{{ $ui('应聘统计影响 · 按原始申请时间归属，不计淘汰') }}</p>
          <CorrectionMetrics preview :rows="reviewed.result.metrics" />
          <a-button type="link" @click="preview">{{ $ui('重新核对影响') }}</a-button>
        </template>
        <template v-if="newRecord && (!correcting || (reviewed && !blocked))">
          <a-alert type="info" :message="$ui('请独立录入本人为本岗提供的资料。不能使用其他职位的文件或评价。')" />
          <a-checkbox v-if="!correction && existing?.length" v-model:checked="draft.independent">{{ $ui('已核实为独立的新申请，与已有提交不同') }}</a-checkbox>
          <ResumeMaterial :draft="material" v-model:uploading="uploading" v-model:problem="problem"
            :opening-id="openingId" :current="current" :contact="access.contact" :locked="locked" />
        </template>
        <a-form-item v-if="draft.decision === 'ACCEPT_EXISTING' || draft.decision === 'CORRECT_EXISTING'" :label="$ui('已核实为同次提交的本岗应聘')" required
          :extra="$ui('只关联已有应聘，不新增投递。无法确认时请暂缓办理。')">
          <a-select :value="draft.targetApplicationId" @change="chooseExisting" :aria-label="$ui('已有应聘')" :options="existing" />
          <a-checkbox v-if="correction" v-model:checked="draft.sameSubmission" :disabled="locked || !draft.targetApplicationId">
            {{ $ui('已核实为同次提交') }}
          </a-checkbox>
        </a-form-item>
      </template>
      <a-form-item v-if="card || draft.decision" :key="[targetId, draft.decision, draft.targetApplicationId].join(':')" :label="$ui('依据编号')" required :extra="$ui('仅填本次凭据短号，字母或数字开头，可含点、下划线和短横线。')">
        <a-input v-model:value="draft.evidenceRef" :aria-label="$ui('依据编号')" :aria-invalid="problem.includes('依据编号')" :maxlength="120" :disabled="locked || (!!card && !target)" />
      </a-form-item>
    </a-form>
    <a-alert v-if="problem" v-focus-error="problem" role="alert" type="warning" :message="problem" />
  </a-modal>
</template>

<style scoped>
  details { margin-bottom: 14px; }
  summary { cursor: pointer; }
  .ant-alert, .ant-input-search, .ant-checkbox-wrapper { margin-bottom: 14px; }
</style>
