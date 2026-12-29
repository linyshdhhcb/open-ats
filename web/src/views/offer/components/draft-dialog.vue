<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import { vFocusError } from '/@/directives/focus-error-directive';
  import { computed, onScopeDispose, reactive, shallowRef, watch } from 'vue';
  import { displayStage } from '/@/utils/application-stage-utils';
  import { applicationApi } from '/@/api/application/application-api';
  import { offerApi } from '/@/api/offer/offer-api';
  import { openingApi } from '/@/api/opening/opening-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import { availableSeat, draftBody, type OfferAccess } from '../offer-policy';
  import type { OfferReceipt, OfferTerms } from '/@/types/offer/offer-types';
  import { useUserStore } from '/@/store/auth/user-store';

  const props = defineProps<{ companyId: number; access: OfferAccess }>();
  const emit = defineEmits<{ close: []; saved: [receipt: OfferReceipt]; denied: [] }>();
  const jobPage = shallowRef(1);
  const cardPage = shallowRef(1);
  const jobId = shallowRef<number>();
  const applicationId = shallowRef<number>();
  const seatId = shallowRef<number>();
  const { data: jobs, loading: jobLoading, ready: jobReady, refresh: reloadJobs } = useAuthorizedQuery(
    () => jobPage.value, async pageNum =>
      (await openingApi.queryPage({ companyId: props.companyId, pageNum, pageSize: 10 })).data
  );
  const options = computed(() => (jobs.value?.list ?? []).filter(props.access.owns).map(row => ({
    label: row.title + ' · #' + row.openingId, value: row.openingId,
  })));
  const job = computed(() => options.value.find(o => o.value === jobId.value) ?? options.value[0]);
  watch(job, () => {
    seatId.value = undefined;
    cardPage.value = 1;
    applicationId.value = undefined;
  }, { flush: 'sync' });
  const key = computed(() => job.value ? { openingId: job.value.value, pageNum: cardPage.value, pageSize: 10 } : null);
  const { data: cards, loading: cardLoading, ready: cardReady, refresh: reloadCards } = useAuthorizedQuery(() => key.value,
    async body => (await applicationApi.queryPage({ ...body, capability: 'DRAFT' })).data
  );
  const eligible = computed(() => (cards.value?.list ?? [])
    .filter(row => !row.closedPeriod && !row.paused && row.openingId === job.value?.value && row.flowVersion > 0 && row.visitId && row.visitId > 0)
    .map(row => ({ ...row, eligibleFor: 'DRAFT' as const })));
  const candidates = computed(() => eligible.value.map(row => ({
    label: row.name + ui(' · 应聘 #') + row.applicationId + ' · v' + row.flowVersion + ' · ' + ui(displayStage(row)), value: row.applicationId,
  })));
  const selected = computed(() => eligible.value.find(row => row.applicationId === applicationId.value) ?? eligible.value[0]);
  const { data: detail, loading, ready, refresh } = useAuthorizedQuery(() => job.value?.value ?? null,
    async id => (await openingApi.detail(id)).data);
  const opening = computed(() => detail.value?.openingId === job.value?.value && detail.value && props.access.owns(detail.value)
    ? detail.value : undefined);
  const seats = computed(() => (opening.value?.seats ?? []).filter(availableSeat).map(s => ({
    value: s.seatId, label: '名额 ' + s.seatNo + (s.targetDate ? ' · 目标 ' + s.targetDate : ''),
  })));
  const draft = reactive<OfferTerms & { amount: string }>({ amount: '', currency: 'CNY', period: 'MONTH' });
  const problem = shallowRef('');
  const sending = shallowRef(false);
  const retry = shallowRef<() => ReturnType<typeof offerApi.create>>();
  const locked = computed(() => sending.value || !!retry.value);
  const user = useUserStore();
  const token = user.token;
  let disposed = false;
  onScopeDispose(() => { disposed = true; });
  const current = () => !disposed && user.isCurrentSession(token) && props.access.create;
  watch(selected, () => {
    draft.amount = '';
    draft.agreedDate = undefined;
    problem.value = '';
  }, { flush: 'sync' });

  async function save() {
    if (sending.value || !current()) return;
    let command = retry.value;
    if (!command) {
      const body = draftBody(props.access, opening.value, selected.value, seatId.value, draft, requestId());
      if (typeof body === 'string') {
        problem.value = body;
        return;
      }
      command = () => offerApi.create(body);
    }
    problem.value = '';
    sending.value = true;
    try {
      const response = await command();
      if (current()) emit('saved', response.data);
    } catch (error) {
      if (!current()) return;
      if (error && typeof error === 'object' && 'data' in error && error.data && typeof error.data === 'object' &&
        'code' in error.data && typeof error.data.code === 'number') {
        retry.value = undefined;
        if (error.data.code === 30005) emit('denied');
        else problem.value = '保存失败，请核实条款、名额和应聘阶段。原访问失效时请关闭并重新选择应聘。';
      } else {
        retry.value = command;
        problem.value = '保存结果未知，请按原请求重试。关闭后请先刷新核对草稿。';
      }
    } finally {
      sending.value = false;
    }
  }
</script>

<template>
  <a-modal open :title="$ui('新建录用草稿')" :width="660" :mask-closable="false" :closable="!sending" :keyboard="!sending"
    :confirm-loading="sending" :cancel-button-props="{ disabled: sending }" :ok-text="retry ? '按原请求重试' : '保存草稿'"
    @cancel="emit('close')" @ok="save">
    <p>{{ $ui('保存草稿不会占用名额。约定入职日可留空，不会自动采用名额目标日。') }}</p>
    <a-form layout="vertical" :disabled="locked" autocomplete="off" @submit.prevent>
      <div class="pair">
        <a-form-item :label="$ui('负责职位')" required>
          <a-select :loading="jobLoading" :options="options" :value="job?.value" :placeholder="$ui('本页暂无可拟稿职位')"
            :aria-label="$ui('负责职位')" @change="(id: number) => jobId = id" />
          <a-button v-if="!jobLoading && !jobReady" type="link" @click="reloadJobs">{{ $ui('重新加载职位') }}</a-button>
          <a-pagination v-model:current="jobPage" simple hide-on-single-page :disabled="locked" :total="jobs?.total" :page-size="10" />
        </a-form-item>
        <a-form-item :label="$ui('可拟稿应聘')" required :extra="selected ? $ui('流程 v') + selected.flowVersion + $ui(' · 访问 #') + selected.visitId : undefined">
          <a-select :loading="cardLoading" :options="candidates" :value="selected?.applicationId" :placeholder="$ui('本页暂无可拟稿应聘')"
            :aria-label="$ui('可拟稿应聘')" @change="(id: number) => applicationId = id" />
          <a-button v-if="job && !cardLoading && !cardReady" type="link" @click="reloadCards">{{ $ui('重新加载应聘') }}</a-button>
          <a-pagination v-model:current="cardPage" simple hide-on-single-page :disabled="locked" :total="cards?.total" :page-size="10" />
        </a-form-item>
        <a-form-item :label="$ui('录用名额')" required>
          <a-select v-model:value="seatId" :loading="loading" :options="seats" :placeholder="$ui('选择空闲名额')" :aria-label="$ui('录用名额')" />
          <a-button v-if="job && !loading && !ready" type="link" @click="refresh">{{ $ui('重新加载名额') }}</a-button>
        </a-form-item>
        <a-form-item :label="$ui('约定入职日')">
          <a-date-picker v-model:value="draft.agreedDate" value-format="YYYY-MM-DD" :placeholder="$ui('约定入职日')" />
        </a-form-item>
      </div>
      <p v-if="opening">{{ opening.title }} · {{ opening.location }} {{ $ui('· 部门编号') }} {{ opening.departmentId }}</p>
      <div class="terms">
        <a-form-item :label="$ui('报价金额')" required>
          <a-input v-model:value="draft.amount" inputmode="decimal" :placeholder="$ui('报价金额')" :maxlength="13" />
        </a-form-item>
        <a-form-item :label="$ui('币种')" required>
          <a-auto-complete v-model:value="draft.currency" :aria-label="$ui('币种')" :placeholder="$ui('例如 CNY')"
            :options="['CNY','USD','EUR','HKD','JPY','GBP','SGD'].map(value => ({ value }))" />
        </a-form-item>
        <a-form-item :label="$ui('计薪周期')" required>
          <a-select v-model:value="draft.period" :aria-label="$ui('计薪周期')"
            :options="[{ value: 'MONTH', label: $ui('月薪') }, { value: 'YEAR', label: $ui('年薪') }]" />
        </a-form-item>
      </div>
    </a-form>
    <a-alert v-if="problem" v-focus-error="problem" type="warning" show-icon :message="problem" />
  </a-modal>
</template>

<style scoped lang="less">
  .pair, .terms { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0 16px; }
  .terms { grid-template-columns: 2fr 1fr 1fr; }
  :deep(.ant-form-item) { margin-bottom: 14px; }
  .ant-picker { width: 100%; }
  @media (max-width: 580px) { .pair, .terms { grid-template-columns: minmax(0, 1fr); } }
</style>
