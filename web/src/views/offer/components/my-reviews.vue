<script setup lang="ts">
  import { shallowRef, watch } from 'vue';
  import { offerApi } from '/@/api/offer/offer-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import ResumeMarkdown from '../../candidate/components/resume-markdown.vue';
  import { formatSalary } from '../offer-policy';

  import { requestId } from '/@/utils/recruiting-id-utils';
  import type { ReviewDecision } from '/@/types/offer/offer-types';
  const props = defineProps<{ company: number; target?: string }>();
  const emit = defineEmits<{ close: [] }>();
  const reason = shallowRef('');
  const retry = shallowRef<ReviewDecision>();
  const busy = shallowRef(false);
  const selected = shallowRef<number>();
  const { data, loading, refresh } = useAuthorizedQuery(() => props.company,
    async id => (await offerApi.myReviews(id)).data);
  watch(data, rows => {
    selected.value = rows?.find(t => props.target === 'APPROVE-' + t.offerId + '-' + t.roundNo + '-' + t.taskVersion)?.offerId;
  }, { flush: 'sync' });
  const { data: task, loading: fetching, refresh: reload, capture } = useAuthorizedQuery(
    () => data.value?.find(t => t.offerId === selected.value) ?? null,
    async t => (await offerApi.reviewDetail(t.offerId, t.roundNo, t.taskVersion)).data,
    () => { selected.value = undefined; refresh(); });
  watch(task, () => { reason.value = ''; retry.value = undefined; });
  function close() {
    selected.value = undefined;
    if (props.target) emit('close');
  }
  async function decide(decision: ReviewDecision['decision']) {
    const row = task.value;
    if (!row || busy.value || (decision === 'RETURNED' && !reason.value.trim())) return;
    const command = retry.value ?? { decision, offerId: row.offerId, roundNo: row.roundNo, taskVersion: row.taskVersion,
      contentVersion: row.contentVersion, ruleVersion: row.ruleVersion, requestId: requestId(), reason: reason.value.trim() };
    const current = capture();
    busy.value = true;
    try {
      await offerApi.decide(command);
      if (current()) { close(); refresh(); }
    } catch (e) {
      if (!current()) return;
      if (e && typeof e === 'object' && 'data' in e) { close(); refresh(); }
      else retry.value = command;
    } finally { busy.value = false; }
  }
</script>
<template>
  <a-card size="small" :title="$ui('我的录用审批') + ' · ' + (data?.length ?? '—')">
    <template #extra><a-button :loading="loading" @click="refresh">{{ $ui('刷新') }}</a-button></template>
    <a-list v-if="data" :data-source="data" :pagination="{ pageSize: 10, hideOnSinglePage: true }">
      <template #renderItem="{ item }">
        <a-list-item>
          <span>{{ item.title }} · #{{ item.offerId }} · v{{ item.contentVersion }}</span>
          <a-button type="link" @click="selected = item.offerId">{{ $ui('详情') }}</a-button>
        </a-list-item>
      </template>
    </a-list>
    <a-alert v-else-if="!loading" type="warning" :message="$ui('请刷新核对审批权限')" />
    <a-modal v-if="selected" open :title="$ui('我的录用审批')" :footer="null" :closable="!busy" :keyboard="!busy" :mask-closable="false" @cancel="close">
      <a-spin v-if="fetching" />
      <template v-else-if="task && task.offerId === selected">
        <strong style="overflow-wrap:anywhere">{{ task.title }} · #{{ task.offerId }} · v{{ task.contentVersion }}</strong>
        <p>{{ $ui('审批规则') }} {{ task.ruleVersion }} · {{ $ui('审批轮次') }} {{ task.roundNo }} · v{{ task.taskVersion }}</p>
        <p>{{ $ui('报价金额') }} {{ formatSalary(task.amount ?? '—', task.currency, task.period, $ui) }}</p>
        <p v-for="i in task.snapshot?.items" :key="i.code">{{ i.label }} · {{ formatSalary(i.amount, task.currency, task.period, $ui) }}
          · {{ $ui(i.visible ? '候选人可见' : '仅内部') }}</p>
        <p>{{ $ui('约定入职日') }} {{ task.agreedDate || $ui('未约定') }} · {{ $ui('有效天数') }} {{ task.snapshot?.validDays ?? '—' }}</p>
        <ResumeMarkdown v-if="task.snapshot?.body" :text="task.snapshot.body" />
        <a-form layout="vertical">
          <a-form-item :label="$ui('审批意见（退回必填）')">
            <a-textarea :aria-label="$ui('审批意见（退回必填）')" v-model:value="reason" :maxlength="200" :disabled="busy || !!retry" />
          </a-form-item>
        </a-form>
        <a-button v-if="retry" :loading="busy" @click="decide(retry.decision)">{{ $ui('按原请求重试') }}</a-button>
        <a-space v-else wrap>
          <a-button type="primary" :loading="busy" @click="decide('APPROVED')">{{ $ui('通过审批') }}</a-button>
          <a-button danger :disabled="busy || !reason.trim()" @click="decide('RETURNED')">{{ $ui('退回修改') }}</a-button>
          <a-button :disabled="busy" @click="reload">{{ $ui('刷新') }}</a-button>
        </a-space>
      </template>
      <a-button v-else @click="refresh">{{ $ui('请刷新核对审批权限') }}</a-button>
    </a-modal>
  </a-card>
</template>
