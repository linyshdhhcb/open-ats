<script setup lang="ts">
  import { computed, ref, shallowRef } from 'vue';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { offerApi } from '/@/api/offer/offer-api';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import { ui } from '/@/i18n/ui';
  import type { Offer, OfferCreate, OfferVersion } from '/@/types/offer/offer-types';
  import { canReviseTerms } from '../offer-policy';
  import BasePay from './base-pay.vue';
  import TermsFields from './terms-fields.vue';
  import ResumeMarkdown from '../../candidate/components/resume-markdown.vue';

  const props = defineProps<{ row: Offer; company: number; writable: boolean }>();
  const emit = defineEmits<{ reload: []; denied: [] }>();
  const { data, ready, refresh, capture } = useAuthorizedQuery(() => props.row.offerId,
    async id => (await offerApi.history(id)).data, () => emit('denied'));
  const current = computed(() => data.value?.[0]);
  const previous = ref<number>();
  const older = computed(() => data.value?.find(v => v.contentVersion === previous.value) ?? data.value?.[1]);
  const versions = computed(() => [older.value, current.value].filter((v): v is OfferVersion => !!v));
  function changes(v: OfferVersion) {
    return {
      [ui('报价金额')]: v.amount ? [v.amount, v.currency, ui(v.period === 'MONTH' ? '月薪' : '年薪')].join(' ') : undefined,
      [ui('约定入职日')]: v.agreedDate,
      [ui('有效天数')]: v.snapshot?.validDays,
      [ui('录用模板')]: v.snapshot?.templateCode && v.snapshot.templateCode + ' v' + v.snapshot.templateRevision,
      [ui('薪资项')]: v.snapshot?.items.map(i => i.label + ' (' + i.code + ' v' + i.revision + ') ' + i.amount + ' · ' + ui(i.visible ? '候选人可见' : '仅内部')).join(' / ') || '—',
    };
  }
  const editing = ref(false);
  const amount = ref(props.row.amount);
  const currency = ref(props.row.currency);
  const period = ref(props.row.period);
  const agreedDate = ref(props.row.agreedDate);
  const extras = shallowRef<InstanceType<typeof TermsFields>>();
  const busy = ref(false);
  const problem = ref('');
  const retry = shallowRef<OfferCreate>();
  async function save() {
    const row = props.row;
    if (busy.value || !current.value || !props.writable) return;
    if (!canReviseTerms(row, current.value.applicationVersion)) return emit('reload');
    const values = extras.value?.values();
    if (!values || !amount.value) { problem.value = '请核对模板和必填薪资项'; return; }
    const body = retry.value ?? { ...values, amount: String(amount.value), period: period.value, currency: currency.value.trim().toUpperCase(),
      agreedDate: agreedDate.value, applicationId: row.applicationId, seatId: row.seatId, visitId: row.visitId,
      flowVersion: row.flowVersion, expectedVersion: current.value.applicationVersion, reviseOfferId: row.offerId,
      draftVersion: row.version, contentVersion: row.contentVersion, requestId: requestId() };
    busy.value = true;
    const active = capture();
    try {
      await offerApi.create(body);
      if (active()) emit('reload');
    } catch (e) {
      if (!active()) return;
      if (e && typeof e === 'object' && 'data' in e) {
        retry.value = undefined;
        problem.value = '请核对配置版本及模板变量';
      } else {
        retry.value = body;
        problem.value = '保存结果未知，请按原请求重试。关闭后请先刷新核对草稿。';
      }
    } finally { busy.value = false; }
  }
</script>
<template>
  <a-button v-if="!ready" @click="refresh">{{ $ui('刷新') }}</a-button>
  <template v-else-if="current && current.contentVersion === row.contentVersion">
    <a-space wrap>
      <strong>{{ $ui('条款版本') }}</strong>
      <a-select v-if="older" :value="older.contentVersion" style="min-width:100px"
        :options="data?.slice(1).map(v => ({ value: v.contentVersion, label: 'v' + v.contentVersion }))"
        @change="(n: number) => previous = n" />
      <a-button v-if="writable && current.amount && canReviseTerms(row, current.applicationVersion)" @click="editing = true">{{ $ui('修改条款') }}</a-button>
    </a-space>
    <div class="versions">
      <details v-for="v in versions" :key="v.contentVersion" open>
        <summary>v{{ v.contentVersion }}</summary>
        <div v-for="(value, label) in changes(v)" :key="label" :class="{ changed: older && changes(older)[label] !== changes(current)[label] }">
          {{ label }} · {{ value ?? '—' }}
        </div>
        <ResumeMarkdown v-if="v.snapshot?.body" :text="v.snapshot.body" />
      </details>
    </div>
    <a-modal v-if="editing" open :mask-closable="false" :closable="!busy" :keyboard="!busy"
      :cancel-button-props="{disabled:busy}" :ok-text="$ui(retry ? '按原请求重试' : '保存草稿')" :title="$ui('修改条款')" :confirm-loading="busy" @cancel="editing = false" @ok="save">
      <a-form layout="vertical" :disabled="busy || !!retry">
        <BasePay v-model:amount="amount" v-model:period="period" v-model:currency="currency" />
        <a-form-item :label="$ui('约定入职日')"><a-date-picker v-model:value="agreedDate" value-format="YYYY-MM-DD" /></a-form-item>
        <TermsFields ref="extras" :company="company" :initial="current" :period="period" :currency="currency" />
      </a-form>
      <a-alert v-if="problem" type="warning" :message="$ui(problem)" />
    </a-modal>
  </template>
  <a-button v-else @click="emit('reload')">{{ $ui('刷新') }}</a-button>
</template>
<style scoped>
.versions { display:flex; gap:12px; margin:14px 0; flex-wrap:wrap }
details { flex:1 1 190px; overflow-wrap:anywhere; line-height:1.8 }
summary { cursor:pointer; font-weight:600 }
.changed { border-inline-start:3px solid #1677ff; padding-inline-start:6px }
</style>
