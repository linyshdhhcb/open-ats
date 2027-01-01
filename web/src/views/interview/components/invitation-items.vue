<script setup lang="ts">
  import { reactive } from 'vue';
  import { Popconfirm } from 'ant-design-vue';
  import type { InvitationRow } from '/@/types/interview/invitation-types';
  import { invitationStatus, exclusionReason, retryKey } from '../invitation-policy';

  defineProps<{ items: InvitationRow[]; retryable?: boolean; sending?: number }>();
  const reasons = reactive(new Map<number, string>());
  const emit = defineEmits<{ bounce: [row: InvitationRow, reason: string]; retry: [row: InvitationRow] }>();
  const color = (row: InvitationRow) => {
    if (row.exclusion || row.status === 'INVALID') return 'default';
    if (row.status === 'FAILED' || row.status === 'UNKNOWN' || row.status === 'BOUNCED') return 'warning';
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
          <div v-if="retryable && item.itemId && !item.exclusion && ['ACCEPTED','DELIVERED','UNKNOWN'].includes(item.status)">
            <label>{{ $ui('退信原因') }}
              <select :disabled="!!sending" :value="reasons.get(item.itemId) || 'OTHER'"
                @change="reasons.set(item.itemId!, ($event.target as HTMLSelectElement).value)">
                <option value="ADDRESS">{{ $ui('地址无效') }}</option>
                <option value="MAILBOX">{{ $ui('收件箱不可用') }}</option>
                <option value="POLICY">{{ $ui('收件策略拒绝') }}</option>
                <option value="OTHER">{{ $ui('其他') }}</option>
              </select>
            </label>
            <Popconfirm :title="$ui('已核实本次投递的退信？请线下确认联系渠道。')" :disabled="!!sending"
              @confirm="emit('bounce', item, reasons.get(item.itemId!) || 'OTHER')">
              <a-button size="small" :disabled="!!sending">{{ $ui('登记退信') }}</a-button>
            </Popconfirm>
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
