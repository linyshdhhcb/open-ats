<script setup lang="ts">
  import type { CorrectionMetric } from '/@/types/application/case-types';
  import { correctionSummary } from '../case-policy';
  defineProps<{ rows: CorrectionMetric[]; preview?: boolean }>();
</script>

<template>
  <p v-if="rows.length">{{ correctionSummary(rows, preview) }}</p>
  <a-table :data-source="rows" :row-key="(row: CorrectionMetric) => row.openingId + '-' + row.month"
    size="small" :pagination="false" :scroll="{ x: 460 }">
    <a-table-column :title="$ui('职位编号')" data-index="openingId" key="openingId" />
    <a-table-column :title="$ui('申请归属月')" data-index="month" key="month" />
    <a-table-column :title="$ui('原数')" data-index="original" key="original" />
    <a-table-column :title="$ui('修订数')" data-index="revised" key="revised" />
    <a-table-column :title="$ui('变化')" key="delta">
      <template #default="{ record }">{{ record.delta > 0 ? '+' : '' }}{{ record.delta }}</template>
    </a-table-column>
  </a-table>
</template>
