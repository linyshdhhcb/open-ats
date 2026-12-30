<script setup lang="ts">
  import { computed, ref, watch } from 'vue';
  import { transferApi, type Transfer } from '/@/api/recruiting/transfer-api';
  import { requestId as nextRequestId } from '/@/utils/recruiting-id-utils';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import type { Assignment } from '/@/types/recruiting/assignment-types';
  import { effectiveStatus } from '../assignment-policy';
  import { ui, uiDateTime } from '/@/i18n/ui';

  import { useUserStore } from '/@/store/auth/user-store';

  const user = useUserStore();
  const props = defineProps<{ grant: Assignment }>();
  const open = ref(false);
  const recipient = ref('');
  const receipts = ref<Record<string, string>>({});
  const busy = ref(false);
  const labels: Record<string, string> = { REQUESTED: '待离线生成', READY: '可领取', CLAIMED: '待核对签收', DELIVERED: '已交付', REVOKED: '已失效' };
  const key = computed(() => open.value && hasWebPermission('recruiting:transfer') && effectiveStatus(props.grant) === 'ACTIVE'
    ? { companyId: props.grant.companyId, assignmentId: props.grant.assignmentId } : null);
  const batches = useAuthorizedQuery(() => key.value, async scope => (await transferApi.list(scope)).data);
  let requestId = '';
  let target = '';
  watch(() => user.token, () => {
    open.value = busy.value = false;
    recipient.value = target = requestId = '';
    receipts.value = {};
  }, { flush: 'sync' });
  async function act(row?: Transfer) {
    if (!key.value || !batches.ready.value || busy.value) return;
    const current = batches.capture();
    busy.value = true;
    try {
      if (row?.status === 'CLAIMED') {
        await transferApi.acknowledge(key.value, row, receipts.value[row.packageId].trim().toLowerCase());
        delete receipts.value[row.packageId];
      } else if (row) {
        await transferApi.receive(key.value, row);
      } else {
        if (target !== recipient.value || !requestId) requestId = nextRequestId();
        target = recipient.value;
        await transferApi.create(key.value, target, requestId);
        requestId = '';
      }
    } catch {
      // The shared client reports failures. Keep the request ID for a safe retry.
    } finally {
      busy.value = false;
      if (current()) batches.refresh();
    }
  }
</script>

<template>
  <a-button @click="open = true">{{ $ui('企业迁出') }}</a-button>
  <a-drawer :open="open" width="min(580px, 100vw)" :title="$ui('企业迁出')" @close="open = false; recipient = ''">
    <a-alert type="warning" show-icon :message="$ui('迁出全公司招聘数据、简历原件及入职材料。密钥单独交接。')" />
    <a-form layout="vertical" style="margin-top: 20px">
      <a-form-item :label="$ui('核准的接收人编号')">
        <a-input v-model:value="recipient" :maxlength="64" :disabled="busy" />
      </a-form-item>
      <a-space wrap>
        <a-popconfirm :title="$ui('确认申请全量迁出？')" @confirm="act()">
          <a-button type="primary" :disabled="!recipient || !batches.ready.value || busy">{{ $ui('申请迁出') }}</a-button>
        </a-popconfirm>
        <a-button :loading="batches.loading.value" @click="batches.refresh">{{ $ui('刷新') }}</a-button>
      </a-space>
    </a-form>
    <a-list :data-source="batches.data.value ?? []" :loading="batches.loading.value">
      <template #renderItem="{ item }">
        <a-list-item style="flex-wrap:wrap;gap:8px">
          <a-list-item-meta style="min-width:0;overflow-wrap:anywhere" :title="item.packageId">
            <template #description>
              {{ item.recipient }} · {{ $ui('有效期至') }} {{ uiDateTime(item.validUntil) }}
              <div>{{ ui(labels[item.status]) }} {{ item.deliveredAt ? uiDateTime(item.deliveredAt) : '' }}</div>
            </template>
          </a-list-item-meta>
          <a-button v-if="item.status === 'READY'" :disabled="busy" @click="act(item)">{{ $ui('领取加密包') }}</a-button>
          <div v-if="item.status === 'CLAIMED'" style="width:100%">
            <label>{{ $ui('接收方回执中的密文 SHA-256') }}
              <a-input v-model:value="receipts[item.packageId]" :maxlength="64" />
            </label>
            <a-button :disabled="busy || !/^[0-9a-f]{64}$/i.test(receipts[item.packageId] || '')" @click="act(item)">
              {{ $ui('确认签收') }}
            </a-button>
          </div>
        </a-list-item>
      </template>
    </a-list>
  </a-drawer>
</template>
