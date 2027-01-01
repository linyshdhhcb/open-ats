<script setup lang="ts">
  import { computed, shallowRef } from 'vue';
  import { message } from 'ant-design-vue';
  import { invitationApi } from '/@/api/interview/invitation-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { displayTime } from '/@/utils/application-stage-utils';
  import { ui } from '/@/i18n/ui';
  import type { InvitationBatch, InvitationRow } from '/@/types/interview/invitation-types';
  import { retryKey } from '../invitation-policy';
  import InvitationItems from './invitation-items.vue';

  const props = defineProps<{ companyId: number; initialBatchId?: number }>();
  const emit = defineEmits<{ close: []; denied: [] }>();
  const page = shallowRef(1);
  const sending = shallowRef<number>();
  const batchId = shallowRef(props.initialBatchId);
  const listKey = computed(() => batchId.value ? null : { companyId: props.companyId, pageNum: page.value, pageSize: 10 });
  const detailKey = computed(() => batchId.value ? { companyId: props.companyId, batchId: batchId.value } : null);
  const { data: history, loading: listing, refresh: reload } = useAuthorizedQuery(() => listKey.value,
    async body => (await invitationApi.queryPage(body)).data, () => emit('denied'));
  const { data: batch, loading, refresh, capture } = useAuthorizedQuery(() => detailKey.value,
    async body => (await invitationApi.detail(body)).data, () => emit('denied'));
  async function retry(row: InvitationRow, reason?: string) {
    const key = reason && row.itemId && row.attempt ? { itemId: row.itemId, attempt: row.attempt } : retryKey(row);
    const selected = detailKey.value;
    if (!key || !selected || sending.value || !batch.value?.items.includes(row)) return;
    const current = capture();
    sending.value = key.itemId;
    try {
      if (reason) await invitationApi.bounce({ ...selected, ...key, reason });
      else await invitationApi.retry({ ...selected, ...key });
      if (current()) message.success(ui(reason ? '已退信，请线下核实联系渠道' : '重试已提交'));
    } catch {
      if (current()) message.warning(ui('请核对最新发送状态，避免重复提交。'));
    } finally {
      sending.value = undefined;
      if (current()) refresh();
    }
  }
</script>

<template>
  <a-drawer open width="min(700px, 100vw)" :title="$ui('我的邀约批次')" :closable="!sending" :keyboard="!sending" :mask-closable="!sending" @close="emit('close')">
    <template #extra>
      <a-button :disabled="!!sending" :loading="loading || listing" @click="batchId ? refresh() : reload()">
        <template #icon><ReloadOutlined /></template>{{ $ui('刷新') }}
      </a-button>
    </template>
    <a-button v-if="batchId" size="small" :disabled="!!sending" @click="batchId = undefined">{{ $ui('返回批次列表') }}</a-button>
    <a-spin v-if="loading || listing" />
    <template v-else-if="batch">
      <a-typography-paragraph class="metadata">
        {{ $ui('批次 #') }}{{ batch.batchId }} · {{ batch.templateVersion }} · {{ displayTime(batch.createdAt) }} {{ $ui('（北京）') }}
      </a-typography-paragraph>
      <a-alert type="info" show-icon :message="$ui('邮件服务受理后仍可能未送达。结果未知时请人工核对，仅明确未受理的有效邀约可重试。')" />
      <InvitationItems :items="batch.items" retryable :sending="sending" @retry="retry" @bounce="retry" />
    </template>
    <template v-else-if="history">
      <a-list :data-source="history.list" :locale="{ emptyText: $ui('暂无邀约批次') }">
        <template #renderItem="{ item }: { item: InvitationBatch }">
          <a-list-item>
            <div>
              <strong>{{ $ui('批次 #') }}{{ item.batchId }}</strong> · {{ item.templateVersion }}
              <div>{{ displayTime(item.createdAt) }} {{ $ui('（北京）') }}</div>
            </div>
            <a-button type="link" @click="batchId = item.batchId">{{ $ui('查看详情') }}</a-button>
          </a-list-item>
        </template>
      </a-list>
      <a-pagination v-model:current="page" :total="history.total" hide-on-single-page :show-size-changer="false" :page-size="10" />
    </template>
    <a-result v-else status="warning" :title="$ui('无法加载邀约批次')" />
  </a-drawer>
</template>

<style scoped>
  .metadata { margin: 16px 0; }
  .ant-pagination { margin-top: 16px; }
</style>
