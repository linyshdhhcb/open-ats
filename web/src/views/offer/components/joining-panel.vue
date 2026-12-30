<script setup lang="ts">
  import { ref } from 'vue';
  import { offerApi } from '/@/api/offer/offer-api';
  import type { Offer } from '/@/types/offer/offer-types';
  import { hasWebPermission } from '/@/directives/permission-directive';

  const { plan, reasonText } = defineProps<{ reasonText?: string; plan: NonNullable<Offer['joining']> }>();
  const emit = defineEmits<{ reload: [] }>();
  const reason = ref('');
  const date = ref<string>();
  const busy = ref(false);
  const revision = ref(plan.materialRevision);
  async function send(operation: string) {
    if (busy.value) return;
    busy.value = true;
    try {
      const { data } = await offerApi.joining({ offerId: plan.offerId, version: plan.version, operation,
        date: operation === 'PLAN' ? date.value : undefined, reason: reason.value.trim() || operation,
        revision: operation === 'DOWNLOAD' ? revision.value : operation === 'VERIFY' ? plan.materialRevision : undefined });
      if (operation !== 'DOWNLOAD' || typeof data !== 'string') return emit('reload');
      const link = document.createElement('a');
      link.href = URL.createObjectURL(new Blob([Uint8Array.from(atob(data), x => x.charCodeAt(0))], { type: 'application/pdf' }));
      link.download = 'onboarding-' + plan.offerId + '-v' + revision.value + '.pdf';
      link.click();
      setTimeout(() => URL.revokeObjectURL(link.href), 1000);
    } finally { busy.value = false; }
  }
</script>

<template>
  <a-form layout="vertical" :disabled="busy" @submit.prevent>
    <p>{{ $ui('入职计划') }} · {{ plan.plannedDate || $ui('未约定') }} · {{ $ui(plan.planConfirmed ? '已确认' : '待确认') }}</p>
    <a-form-item :label="$ui('核实依据')"><a-input v-model:value="reason" :maxlength="200" /></a-form-item>
    <a-space v-if="!plan.plannedDate" wrap>
      <a-date-picker v-model:value="date" value-format="YYYY-MM-DD" />
      <a-button :disabled="!reason.trim() || !date" @click="send('PLAN')">{{ $ui('设置计划日') }}</a-button>
    </a-space>
    <p v-if="plan.requestedDate && reasonText" style="overflow-wrap:anywhere">{{ $ui('申请原因') }} · {{ reasonText }}</p>
    <a-space v-if="plan.requestedDate" wrap>
      {{ $ui('拟延期至') }} {{ plan.requestedDate }}
      <a-button :disabled="!reason.trim()" @click="send('APPROVE')">{{ $ui('同意延期') }}</a-button>
      <a-button :disabled="!reason.trim()" @click="send('DECLINE')">{{ $ui('拒绝延期') }}</a-button>
    </a-space>
    <p>{{ $ui('入职资料') }} · v{{ plan.materialRevision }} · {{ $ui(plan.materialVerified ? '已核验' : '待核验') }}</p>
    <a-space v-if="plan.materialRevision && hasWebPermission('application:download')" wrap>
      <a-input-number v-model:value="revision" :min="1" :max="plan.materialRevision" :precision="0" />
      <a-button @click="send('DOWNLOAD')">{{ $ui('下载 PDF 原件') }}</a-button>
      <a-button v-if="!plan.materialVerified" :disabled="!reason.trim() || revision !== plan.materialRevision" @click="send('VERIFY')">{{ $ui('核验当前资料') }}</a-button>
    </a-space>
  </a-form>
</template>
