<script setup lang="ts">
  import { ref } from 'vue';
  import { offerApi } from '/@/api/offer/offer-api';
  import type { OfferConfig } from '/@/types/offer/offer-types';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import ResumeMarkdown from '../../candidate/components/resume-markdown.vue';

  const props = defineProps<{ company: number; writable: boolean }>();
  const emit = defineEmits<{ close: []; denied: [] }>();
  const { data, loading, refresh, capture } = useAuthorizedQuery(() => props.company,
    async company => (await offerApi.config(company)).data, () => emit('denied'));
  const form = ref<OfferConfig>();
  const busy = ref(false);
  const error = ref(false);
  function add(kind: OfferConfig['kind']) {
    error.value = false;
    form.value = { companyId: props.company, kind, code: '', label: '', revision: 0, enabled: true,
      period: kind === 'ITEM' ? 'MONTH' : undefined, visible: false, required: false };
  }
  async function publish() {
    if (!props.writable || !form.value || busy.value) return;
    const current = capture();
    busy.value = true;
    try {
      await offerApi.publish({ ...form.value });
      if (current()) { form.value = undefined; refresh(); }
    } catch {
      if (current()) error.value = true;
    } finally { busy.value = false; }
  }
</script>
<template>
  <a-drawer open :title="$ui('薪资与录用模板')" width="min(600px,100vw)" @close="emit('close')">
    <a-space wrap>
      <a-button v-if="writable" type="primary" @click="add('ITEM')">{{ $ui('新增薪资项') }}</a-button>
      <a-button v-if="writable" @click="add('TEMPLATE')">{{ $ui('新增录用模板') }}</a-button>
      <a-button :loading="loading" @click="refresh">{{ $ui('刷新') }}</a-button>
    </a-space>
    <a-list :data-source="data" :loading="loading">
      <template #renderItem="{ item }">
        <a-list-item>
          <a-button type="link" @click="form = { ...item }; error = false">{{ item.label }} · v{{ item.revision }}</a-button>
          {{ item.code }} · {{ $ui(item.kind === 'ITEM' ? '薪资项' : '录用模板') }} · {{ $ui(item.enabled ? '启用' : '停用') }}
        </a-list-item>
      </template>
    </a-list>
    <a-modal v-if="form" open :mask-closable="false" :closable="!busy" :keyboard="!busy" :cancel-button-props="{ disabled: busy }" :title="$ui('薪资与录用模板')" :confirm-loading="busy" :ok-text="$ui('发布版本')"
      :ok-button-props="{ disabled: !writable }" @ok="publish" @cancel="form = undefined">
      <a-form layout="vertical" :disabled="busy || !writable">
        <a-form-item :label="$ui('编码')" required><a-input v-model:value="form.code" :disabled="!!form.revision || !writable" :maxlength="40" placeholder="EXAMPLE_01" /></a-form-item>
        <a-form-item :label="$ui('名称')" required><a-input v-model:value="form.label" :maxlength="100" /></a-form-item>
        <template v-if="form.kind === 'ITEM'">
          <a-form-item :label="$ui('计薪周期')">
            <a-select v-model:value="form.period" :options="[{ value: 'MONTH', label: $ui('月薪') }, { value: 'YEAR', label: $ui('年薪') }]" />
          </a-form-item>
          <a-checkbox v-model:checked="form.required">{{ $ui('必填') }}</a-checkbox>
          <a-checkbox v-model:checked="form.visible">{{ $ui('候选人可见') }}</a-checkbox>
        </template>
        <a-form-item v-else label="Markdown" extra="{title} · {department} · {location}" required>
          <a-textarea v-model:value="form.body" :rows="6" :maxlength="10000" />
          <ResumeMarkdown v-if="form.body" :text="form.body" />
        </a-form-item>
        <a-form-item :label="$ui('启用')"><a-switch v-model:checked="form.enabled" /></a-form-item>
      </a-form>
      <a-alert v-if="error" type="error" :message="$ui('请核对配置版本及模板变量')" />
    </a-modal>
  </a-drawer>
</template>
