<script setup lang="ts">
  import { Popconfirm } from 'ant-design-vue';
  import { computed, reactive, ref } from 'vue';
  import { ui } from '/@/i18n/ui';
  import { offerApi } from '/@/api/offer/offer-api';
  import type { Offer, OfferTerms } from '/@/types/offer/offer-types';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import TermsFields from './terms-fields.vue';
  import BasePay from './base-pay.vue';
  import ReviewSubmit from './review-submit.vue';

  const { row, company } = defineProps<{ row: Offer; company: number }>();
  const emit = defineEmits<{ reload: [] }>();
  const state = row.dispatchState ?? '';
  const labels: Record<string,string> = {
    ABANDONED: '已放弃，待核实撤销', EXPIRED: '已过期，待核实撤销', WITHDRAWN: '已撤回，待核实撤销', RELEASED: '已释放',
    EDITING: '旧版失效，待核实通知', NOTIFIED: '通知已核实，待重发', LIVE: '已发放',
  };
  const manage = row.canManageIssue && hasWebPermission('offer:issue');
  const correcting = ['EDITING', 'NOTIFIED'].includes(state);
  const choices = computed(() => {
    const list: Record<string,string> = {};
    if (manage && (state === 'LIVE' || correcting)) {
      if (row.canCorrect && hasWebPermission('offer:create')) list.CORRECT = '更正并立即停用旧版';
      if (state === 'EDITING') list.NOTIFY = '核实已通知候选人';
      if (state === 'NOTIFIED' && row.ruleVersion) list.RESEND = '重新发放';
      list.WITHDRAW = '撤回录用单';
    }
    if (['EXPIRED', 'WITHDRAWN','ABANDONED'].includes(state) && row.canSettle && hasWebPermission('offer:confirmRelease'))
      list.RELEASE = '已核实撤销，释放名额';
    if (manage && row.status === 'ISSUED' && state !== 'RELEASED') list.DISPUTE = '记录争议';
    return Object.entries(list).map(([value,label]) => ({ value, label: ui(label) }));
  });
  const operation = ref<string>();
  const evidence = ref('');
  const verified = ref(false);
  const busy = ref(false);
  const extras = ref<InstanceType<typeof TermsFields>>();
  const pay = reactive<OfferTerms & { amount: string }>({ amount: row.amount ?? '', currency: row.currency,
    period: row.period, agreedDate: row.agreedDate });
  async function submit() {
    if (busy.value || !operation.value || !evidence.value.trim()) return;
    const correct = operation.value === 'CORRECT';
    const values = correct ? extras.value?.values() : undefined;
    if (correct && (!values || !verified.value)) return;
    busy.value = true;
    try {
      await offerApi.followup({ offerId: row.offerId, occupationId: row.occupationId, expectedVersion: row.version,
        contentVersion: row.contentVersion, issueSeq: row.issueSeq, ruleVersion: row.ruleVersion,
        operation: operation.value, requestId: requestId(), evidence: evidence.value.trim(),
        unsignedVerified: correct && verified.value, replacement: correct ? { ...pay, amount: String(pay.amount), ...values } : undefined });
      emit('reload');
    } finally { busy.value = false; }
  }
</script>

<template>
  <p>{{ $ui(labels[state]) }} · #{{ row.issueSeq }}</p>
  <p v-if="row.deadline && state === 'LIVE'">{{ $ui('答复截止时间') }} {{ new Date(row.deadline).toLocaleString() }}</p>
  <ReviewSubmit v-if="correcting && manage" :row="row" @reload="emit('reload')" />
  <a-form v-if="choices.length" layout="vertical" :disabled="busy" @submit.prevent>
    <a-form-item :label="$ui('发放后处置')">
      <a-select v-model:value="operation" allow-clear :options="choices" @change="evidence = ''; verified = false" />
    </a-form-item>
    <template v-if="operation === 'CORRECT'">
      <a-checkbox v-model:checked="verified">{{ $ui('已核实未签署，重新填写完整条款') }}</a-checkbox>
      <BasePay v-model:amount="pay.amount" v-model:currency="pay.currency" v-model:period="pay.period" />
      <a-date-picker v-model:value="pay.agreedDate" value-format="YYYY-MM-DD" :placeholder="$ui('约定入职日')" />
      <TermsFields ref="extras" :company="company" :period="pay.period" :currency="pay.currency" />
    </template>
    <a-form-item v-if="operation" :label="$ui('核实依据')" required>
      <a-textarea v-model:value="evidence" :maxlength="200" />
    </a-form-item>
    <Popconfirm v-if="operation" :title="choices.find(c => c.value === operation)?.label" @confirm="submit">
      <a-button :loading="busy" :disabled="!evidence.trim() || (operation === 'CORRECT' && !verified)">{{ $ui('确认办理') }}</a-button>
    </Popconfirm>
  </a-form>
</template>
