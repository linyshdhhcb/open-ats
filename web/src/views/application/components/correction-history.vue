<script setup lang="ts">
  import { computed, shallowRef, watch } from 'vue';
  import { applicationApi } from '/@/api/application/application-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { localTime } from '../case-policy';
  import CorrectionMetrics from './correction-metrics.vue';

  const props = defineProps<{ openingId: number; caseId: number }>();
  const emit = defineEmits<{ denied: [] }>();
  const asOf = shallowRef('');
  const instant = computed(() => asOf.value ? localTime(asOf.value) : undefined);
  const applied = shallowRef<string>();
  const key = computed(() => applied.value === undefined ? null : {
    openingId: props.openingId, caseId: props.caseId, ...(applied.value && { asOf: applied.value }),
  });
  const { data, loading, ready, refresh } = useAuthorizedQuery(() => key.value,
    async query => (await applicationApi.correctionMetrics(query)).data, () => emit('denied'));
  watch(asOf, () => { applied.value = undefined; }, { flush: 'sync' });
  function search() {
    if (asOf.value && (!instant.value || Date.parse(instant.value) > Date.now())) return;
    const query = instant.value || '';
    if (applied.value === query) refresh();
    else applied.value = query;
  }
</script>

<template>
  <a-form-item :label="$ui('按登记时点回查统计（北京）')" html-for="metric-as-of" :extra="$ui('不选时间时显示当前修订结果。')">
    <a-space wrap>
      <a-date-picker id="metric-as-of" v-model:value="asOf" show-time value-format="YYYY-MM-DD HH:mm:ss" />
      <a-button :loading="loading" @click="search">{{ $ui('查看统计差异') }}</a-button>
    </a-space>
    <p v-if="asOf && (!instant || Date.parse(instant) > Date.now())" role="alert">{{ $ui('请选择不晚于当前时间的登记时点。') }}</p>
  </a-form-item>
  <CorrectionMetrics v-if="ready && data" :rows="data" />
  <a-alert v-else-if="key && !loading" type="warning" :message="$ui('当前无法核实统计，请重新核对权限和登记时点。')" />
</template>
