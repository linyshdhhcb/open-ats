<script setup lang="ts">
  import { computed } from 'vue';
  import { invitationApi } from '/@/api/interview/invitation-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { useConfirmedCommand, type CommandEvents } from '/@/composables/use-confirmed-command';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import type { InvitationBatch } from '/@/types/interview/invitation-types';
  import { prepareInvitations } from '../invitation-policy';
  import InvitationItems from './invitation-items.vue';

  const props = defineProps<{ companyId: number; interviewIds: number[] }>();
  const emit = defineEmits<CommandEvents<InvitationBatch>>();
  const key = computed(() => ({ companyId: props.companyId, interviewIds: props.interviewIds }));
  const { data, loading, ready, refresh } = useAuthorizedQuery(() => key.value,
    async body => (await invitationApi.preview(body)).data, () => emit('denied'));
  const available = computed(() => data.value?.items.filter(row => row.snapshot && !row.exclusion).length ?? 0);
  const { sending, retry, problem, save } = useConfirmedCommand<InvitationBatch>(() => {
    const body = data.value && prepareInvitations(props.companyId, props.interviewIds, data.value, requestId());
    if (!body) return '预览已变化，请关闭后重新选择场次。';
    return () => invitationApi.submit(body);
  }, () => ready.value && !!available.value, emit, '操作结果未知。请按原请求重试，或关闭后刷新核对。');
</script>

<template>
  <a-modal open :title="$ui('批量邀约预览')" :width="700" :mask-closable="false" :closable="!sending" :keyboard="!sending"
    :confirm-loading="sending" :ok-button-props="{ disabled: !available }" :cancel-button-props="{ disabled: sending }"
    :ok-text="retry ? $ui('按原请求重试') : $ui('确认邀约')" @cancel="emit('close')" @ok="save">
    <a-spin v-if="loading" />
    <a-result v-else-if="!data" status="warning" :title="$ui('无法加载邀约预览')">
      <template #extra><a-button @click="refresh">{{ $ui('重试') }}</a-button></template>
    </a-result>
    <template v-else>
      <p>{{ $ui('模板版本') }} · {{ data.templateVersion }}　{{ $ui('可提交场次') }} · {{ available }} / {{ interviewIds.length }}</p>
      <a-alert type="info" show-icon :message="$ui('仅向已授权的核验邮箱发送预约邀请。已发起的邀约会沿用原记录，不重复发送。')" />
      <InvitationItems :items="data.items" />
      <a-alert v-if="problem" type="warning" show-icon :message="$ui(problem)" />
    </template>
  </a-modal>
</template>
