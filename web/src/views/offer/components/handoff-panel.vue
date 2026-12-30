<script setup lang="ts">
  import { ref } from 'vue';
  import { Upload, message } from 'ant-design-vue';
  import { ui } from '/@/i18n/ui';
  import { offerApi } from '/@/api/offer/offer-api';
  import type { Offer } from '/@/types/offer/offer-types';

  const { row, company } = defineProps<{ row: Offer; company: number }>();
  const emit = defineEmits<{ reload: [] }>();
  const reason = ref('');
  const busy = ref(false);
  const preview = ref<{ token: string; accepted: number[]; rejected: number[]; csv: string }>();
  const done = ref<number[]>([]);
  function body(operation: string) {
    return { companyId: company, offerId: row.offerId, version: row.version, evidence: reason.value.trim(), operation };
  }
  async function read(file: File) {
    if (busy.value) return false;
    busy.value = true;
    preview.value = undefined;
    done.value = [];
    try {
      if (file.size > 20000) { message.error(ui('文件超过限制')); return false; }
      const csv = await file.text();
      const { data } = await offerApi.previewHandoff({ ...body('PREVIEW'), csv });
      preview.value = { ...data, csv };
    } finally { busy.value = false; }
    return false;
  }
  async function submit(operation: string, line?: number) {
    if (busy.value || !reason.value.trim()) return;
    busy.value = true;
    try {
      const result = await offerApi.handoff({ ...body(operation), ...(line ? {
        line, token: preview.value?.token, csv: preview.value?.csv } : {}) });
      if (operation === 'EXPORT') {
        const link = document.createElement('a');
        link.href = URL.createObjectURL(new Blob([result.data], { type: 'text/csv;charset=utf-8' }));
        link.download = 'onboarding-' + row.offerId + '.csv';
        link.click();
        setTimeout(() => URL.revokeObjectURL(link.href), 1000);
      }
      if (line) done.value.push(line);
      else emit('reload');
    } finally { busy.value = false; }
  }
</script>

<template>
  <a-divider>{{ $ui('入职交接') }}</a-divider>
  <p>{{ $ui(row.handoff === 'RECEIVED' ? '已收件' : row.handoff ? '交接待核实' : '尚未交接') }}</p>
  <a-form layout="vertical" :disabled="busy" @submit.prevent>
    <a-form-item :label="$ui('交接凭据或核实依据')" required><a-input v-model:value="reason" :maxlength="200" /></a-form-item>
    <a-space wrap>
      <a-button :disabled="!reason.trim()" @click="submit('MANUAL')">{{ $ui('登记人工交接') }}</a-button>
      <a-button v-if="row.canExport" :disabled="!reason.trim()" @click="submit('EXPORT')">{{ $ui('导出入职交接') }} CSV</a-button>
      <a-button v-if="row.handoff && row.handoff !== 'RECEIVED'" :disabled="!reason.trim()" @click="submit('RECEIVED')">{{ $ui('核实收件') }}</a-button>
      <Upload accept=".csv" :before-upload="read" :show-upload-list="false"><a-button>{{ $ui('预览到岗回填') }} CSV</a-button></Upload>
    </a-space>
    <p>{{ $ui('按导出列顺序填写实际到岗日，每次最多 100 行。') }}</p>
    <template v-if="preview">
      <p>{{ $ui('不可办理的行号') }} {{ preview.rejected.join(', ') || '—' }}</p>
      <p v-for="line in preview.accepted" :key="line">
        #{{ line }} · {{ preview.csv.split(/\r?\n/)[line - 1] }}
        <a-button :disabled="!reason.trim() || done.includes(line)" @click="submit('IMPORT', line)">
          {{ $ui(done.includes(line) ? '已确认' : '核实本行到岗') }}
        </a-button>
      </p>
      <a-button @click="emit('reload')">{{ $ui('刷新') }}</a-button>
    </template>
  </a-form>
</template>
