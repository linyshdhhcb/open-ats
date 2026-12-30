<script setup lang="ts">
  const amount = defineModel<string>('amount');
  const currency = defineModel<string>('currency', { required: true });
  const period = defineModel<'MONTH' | 'YEAR'>('period', { required: true });
</script>
<template>
      <div class="terms">
        <a-form-item :label="$ui('报价金额')" required>
          <a-input-number v-model:value="amount" string-mode :precision="2" :min="0.01" :max="9999999999.99" style="width:100%" />
        </a-form-item>
        <a-form-item :label="$ui('币种')" required>
          <a-auto-complete v-model:value="currency" :aria-label="$ui('币种')" :placeholder="$ui('例如 CNY')"
            :options="['CNY','USD','EUR','HKD','JPY','GBP','SGD'].map(value => ({ value }))" />
        </a-form-item>
        <a-form-item :label="$ui('计薪周期')" required>
          <a-select v-model:value="period" :aria-label="$ui('计薪周期')"
            :options="[{ value: 'MONTH', label: $ui('月薪') }, { value: 'YEAR', label: $ui('年薪') }]" />
        </a-form-item>
      </div>
</template>
<style scoped>
.terms { display:grid; grid-template-columns:minmax(0,2fr) minmax(0,1fr) minmax(0,1fr); gap:0 12px }
@media (max-width:580px) { .terms { grid-template-columns: minmax(0,1fr) } }
</style>
