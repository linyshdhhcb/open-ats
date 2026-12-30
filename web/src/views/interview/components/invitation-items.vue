<script setup lang="ts">
  import { Popconfirm } from 'ant-design-vue';
  import type { InvitationRow } from '/@/types/interview/invitation-types';
  import { invitationStatus, exclusionReason, retryKey } from '../invitation-policy';

  defineProps<{ items: InvitationRow[]; retryable?: boolean; sending?: number }>();
  const emit = defineEmits<{ retry: [row: InvitationRow] }>();
  const color = (row: InvitationRow) => {
    if (row.exclusion || row.status === 'INVALID') return 'default';
    if (row.status === 'FAILED' || row.status === 'UNKNOWN') return 'warning';
    if (row.status === 'DELIVERED') return 'success';
    return 'processing';
  };
</script>

<template>
  <a-list size="small" :data-source="items" :pagination="items.length > 10 ? { pageSize: 10, showSizeChanger: false } : false">
    <template #renderItem="{ item }: { item: InvitationRow }">
      <a-list-item :data-invitation-state="item.status">
        <div class="invitation">
          <div>
            <strong v-if="item.interviewId">{{ $ui('面试 #') }}{{ item.interviewId }}</strong>
            <strong v-else>{{ $ui('对象不可用') }}</strong>
            <span v-if="item.roundNo"> · {{ $ui('轮次') }} {{ item.roundNo }}</span>
            <div v-if="item.recipient">{{ item.recipient }}</div>
          </div>
          <div>
            <a-tag :color="color(item)">{{ $ui(invitationStatus[item.status]) }}</a-tag>
            <a-tag v-if="item.duplicate">{{ $ui('复用已有邀约') }}</a-tag>
            <div v-if="item.exclusion">{{ $ui(exclusionReason[item.exclusion] || '对象不可用') }}</div>
            <small v-else-if="item.attempt">{{ $ui('尝试次数') }} · {{ item.attempt }}</small>
          </div>
          <Popconfirm v-if="retryable && retryKey(item)" :title="$ui('确认重试这封未受理的邮件？')" :disabled="!!sending"
            @confirm="emit('retry', item)">
            <a-button size="small" :disabled="!!sending" :loading="sending === item.itemId">{{ $ui('重试') }}</a-button>
          </Popconfirm>
        </div>
      </a-list-item>
    </template>
  </a-list>
</template>

<style scoped>
  .invitation { display: grid; grid-template-columns: 1fr 1.2fr auto; align-items: center; gap: 8px; width: 100%; overflow-wrap: anywhere; }
  .invitation :deep(.ant-tag) { white-space: normal; }
  small { opacity: .75; }
  @media (max-width: 560px) {
    .invitation { grid-template-columns: 1fr; justify-items: start; }
    :deep(.ant-list-item) { padding-inline: 0; }
  }
</style>
