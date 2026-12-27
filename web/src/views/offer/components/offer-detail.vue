<script setup lang="ts">
  import { watch } from 'vue';
  import { offerApi } from '/@/api/offer/offer-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { quote, type OfferAccess } from '../offer-policy';

  const props = defineProps<{ id: number; access: OfferAccess }>();
  const emit = defineEmits<{ close: []; denied: [] }>();
  const { data, ready, loading, refresh } = useAuthorizedQuery(() => props.access.read ? props.id : null,
    async id => (await offerApi.detail(id)).data);
  watch(loading, () => {
    if (!loading.value && !ready.value) emit('denied');
  });
</script>

<template>
  <a-drawer open title="录用草稿详情" width="min(520px, 100vw)" @close="emit('close')">
    <a-spin v-if="loading" />
    <template v-else-if="ready && data && data.offerId === id">
      <a-alert v-if="data.termsChanged" type="warning" show-icon message="职位条款已变化，请重新确认。下方保留拟稿时的条款。" />
      <a-descriptions bordered :column="1" size="small" :title="'录用单 #' + id">
        <a-descriptions-item label="职位">{{ data.title }} · #{{ data.openingId }}</a-descriptions-item>
        <a-descriptions-item label="部门">{{ data.departmentName }}</a-descriptions-item>
        <a-descriptions-item label="工作地">{{ data.location }}</a-descriptions-item>
        <a-descriptions-item label="应聘编号">{{ data.applicationId }}</a-descriptions-item>
        <a-descriptions-item label="名额">{{ data.seatNo }} · #{{ data.seatId }}</a-descriptions-item>
        <a-descriptions-item label="报价">{{ quote(access, data) }}</a-descriptions-item>
        <a-descriptions-item label="约定入职日">{{ data.agreedDate || '未约定' }}</a-descriptions-item>
        <a-descriptions-item label="版本">内容 v{{ data.contentVersion }} · 记录 v{{ data.version }}</a-descriptions-item>
        <a-descriptions-item label="免审预览">
          {{ data.ruleMatched ? '匹配规则' : '未匹配' }}
          <span v-if="data.ruleVersion"> · {{ data.ruleVersion }}</span>
        </a-descriptions-item>
      </a-descriptions>
      <p>此草稿尚未发放，不占用名额。</p>
    </template>
    <a-result v-else status="warning" title="暂时无法读取录用单">
      <template #extra><a-button @click="refresh">重试</a-button></template>
    </a-result>
  </a-drawer>
</template>

<style scoped lang="less">
  .ant-alert { margin-bottom: 16px; }
  p { margin: 16px 0 0; opacity: .75; }
</style>
