<script setup lang="ts">
  import { computed, ref, shallowRef, watch } from 'vue';
  import { offerApi } from '/@/api/offer/offer-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import type { Offer, SubmitReview } from '/@/types/offer/offer-types';
  const props = defineProps<{ row: Offer }>();
  const emit = defineEmits<{ reload: [] }>();
  const { data, loading, refresh, capture } = useAuthorizedQuery(() => props.row.offerId,
    async id => (await offerApi.reviewOptions(id)).data);
  const target = ref<number>();
  const reason = ref('');
  const busy = ref(false);
  const problem = ref(false);
  const retry = shallowRef<SubmitReview>();
  const current = computed(() => data.value?.reviewers.find(r => r.assignmentId === data.value?.reviewerAssignment));
  const choices = computed(() => data.value?.reviewers.filter(r => r.employeeId !== current.value?.employeeId)
    .map(r => ({ label: r.name + ' · #' + r.employeeId, value: r.assignmentId })) ?? []);
  const messages = { RETURNED: '已退回，请修改条款后重新送审', EXEMPT: '明确免审', SINGLE: '单级审批', BLOCKED: '请核对规则、名额和职位条款',
    STALE: '审批规则已变化，请重新拟稿', UNMAPPED: '尚未配置审批模式' };
  watch(data, () => { target.value = undefined; retry.value = undefined; reason.value = ''; });
  async function send() {
    const option = data.value;
    if (!option?.ruleVersion || !target.value || !reason.value.trim() || busy.value) return;
    const active = capture();
    const command = retry.value ?? { offerId: props.row.offerId, expectedVersion: props.row.version,
      contentVersion: props.row.contentVersion, reviewerAssignment: target.value, reason: reason.value.trim(),
      ruleVersion: option.ruleVersion, roundNo: option.roundNo, taskVersion: option.taskVersion, requestId: requestId() };
    busy.value = true;
    problem.value = false;
    try {
      await offerApi.submitReview(command);
      if (active()) emit('reload');
    } catch (e) {
      if (!active()) return;
      if (e && typeof e === 'object' && 'data' in e) { problem.value = true; refresh(); }
      else retry.value = command;
    } finally { busy.value = false; }
  }
</script>
<template>
  <a-spin v-if="loading" />
  <a-button v-else-if="!data" @click="refresh">{{ $ui('刷新') }}</a-button>
  <a-card v-else size="small" :title="$ui(messages[data.mode])">
    <template #extra><a-button type="link" :disabled="busy" @click="refresh">{{ $ui('刷新') }}</a-button></template>
    <p v-if="data.feedback">{{ data.feedback }}</p>
    <a-alert v-if="problem" type="warning" :message="$ui('审批条件已变化，请刷新')" />
    <template v-if="data.mode === 'SINGLE'">
      <p v-if="data.roundNo">{{ $ui('审批轮次') }} {{ data.roundNo }} · {{ current?.name ?? $ui('原审批人已失效') }}</p>
      <a-form v-if="choices.length" layout="vertical" :disabled="busy || !!retry" @submit.prevent>
        <a-form-item :label="$ui('录用审批人')" required><a-select v-model:value="target" :options="choices" /></a-form-item>
        <a-form-item :label="$ui('送审或改派原因')" required><a-textarea v-model:value="reason" :maxlength="200" /></a-form-item>
      </a-form>
      <a-button v-if="choices.length" type="primary" :loading="busy" :disabled="!target || !reason.trim()" @click="send">
        {{ $ui(retry ? '按原请求重试' : data.roundNo ? '改派审批人' : '提交审批') }}
      </a-button>
      <a-alert v-else-if="!current" type="warning" :message="$ui('暂无符合条件的审批人')" />
    </template>
  </a-card>
</template>
