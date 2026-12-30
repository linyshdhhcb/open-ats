<script setup lang="ts">
  import { computed, ref, watch } from 'vue';
  import { offerApi } from '/@/api/offer/offer-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { termPayload } from '../offer-policy';
  import type { OfferVersion } from '/@/types/offer/offer-types';
  import ResumeMarkdown from '../../candidate/components/resume-markdown.vue';

  const props = defineProps<{ company: number; period: string; currency: string; initial?: OfferVersion }>();
  const { data, ready, refresh } = useAuthorizedQuery(() => props.company, async id => (await offerApi.catalog(id)).data);
  const initial = props.initial?.snapshot;
  const code = ref(initial?.templateCode);
  const days = ref(initial?.validDays ?? 7);
  const amounts = ref<Record<string, string>>(Object.fromEntries((initial?.items ?? []).map(i => [i.code, i.amount])));
  const templates = computed(() => data.value?.filter(c => c.kind === 'TEMPLATE') ?? []);
  const selected = computed(() => templates.value.find(c => c.code === code.value));
  const fields = computed(() => data.value?.filter(c => c.kind === 'ITEM' && c.period === props.period) ?? []);
  watch(() => [props.period, props.currency], () => { amounts.value = {}; });
  const changed = computed(() => initial && ready.value && (
    (initial.templateCode && initial.templateRevision !== selected.value?.revision) ||
    initial.items.some(i => !fields.value.some(c => c.code === i.code && c.revision === i.revision))));
  const reviewed = ref(false);
  watch([code, fields], () => { reviewed.value = false; });
  function values() {
    if (changed.value && !reviewed.value) return;
    if (!ready.value) return;
    return termPayload(fields.value, selected.value, code.value, days.value, amounts.value, props.currency, props.period);
  }
  defineExpose({ values });
</script>
<template>
  <a-button v-if="!ready" @click="refresh">{{ $ui('刷新') }}</a-button>
  <a-form-item :label="$ui('录用模板')">
    <a-select v-model:value="code" allow-clear :options="templates.map(c => ({ value: c.code, label: c.label + ' · v' + c.revision }))" />
    <ResumeMarkdown v-if="selected?.body" :text="selected.body" />
  </a-form-item>
  <a-checkbox v-if="changed" v-model:checked="reviewed">{{ $ui('配置已变化，已核对新模板和薪资项') }}</a-checkbox>
  <a-form-item :label="$ui('有效天数')" required>
    <a-input-number v-model:value="days" :min="1" :precision="0" />
  </a-form-item>
  <a-form-item v-for="field in fields" :key="field.code" :required="field.required"
    :label="field.label + ' · ' + currency + ' · ' + $ui(field.visible ? '候选人可见' : '仅内部')">
    <a-input-number v-model:value="amounts[field.code]" string-mode :precision="2" :min="0.01" :max="9999999999.99" style="width:100%" />
  </a-form-item>
</template>
