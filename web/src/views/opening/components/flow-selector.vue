<script setup lang="ts">
  import { computed, shallowRef } from 'vue';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { flowApi } from '/@/api/application/flow-api';
  import { selectable } from '/@/views/application/flow-policy';
  import type { Flow, FlowQuery } from '/@/types/application/flow-types';

  const props = defineProps<{ companyId: number; openingId?: number; departmentId?: number; exclude?: number; disabled?: boolean }>();
  const emit = defineEmits<{ denied: [] }>();
  const selection = defineModel<Flow>();
  const filters = shallowRef({ keyword: '', pageNum: 1 });
  const query = computed<FlowQuery>(() => ({
    companyId: props.companyId, openingId: props.openingId, departmentId: props.departmentId,
    status: 'PUBLISHED', keyword: filters.value.keyword || undefined, pageNum: filters.value.pageNum, pageSize: 10,
  }));
  const { data, ready, loading, refresh } = useAuthorizedQuery(() => query.value, async key => {
    const page = (await flowApi.queryPage(key)).data;
    if (!page.list.every(row => selectable(row, key.companyId))) throw new Error('流程范围已变化');
    return page;
  }, () => emit('denied'));
  const options = computed(() => data.value?.list.map(row => ({
    value: row.flowRevisionId, label: row.name + ' · v' + row.flowVersion, disabled: props.exclude === row.flowRevisionId,
  })));
  function choose(id?: number) {
    selection.value = data.value?.list.find(row => row.flowRevisionId === id && id !== props.exclude);
  }
</script>

<template>
  <a-select :value="selection?.flowRevisionId" :disabled="disabled" :options="options" allow-clear :loading="loading"
    :aria-label="$ui('选择招聘流程')" :placeholder="$ui('选择已发布流程')" show-search :filter-option="false"
    @search="(keyword: string) => filters = { keyword: keyword.trim(), pageNum: 1 }" @change="choose" />
  <a-pagination simple hide-on-single-page :disabled="disabled" :current="filters.pageNum" :page-size="10" :total="data?.total"
    @change="(pageNum: number) => filters = { ...filters, pageNum }" />
  <a-button v-if="!ready && !loading" type="link" :disabled="disabled" @click="refresh">{{ $ui('重新加载流程') }}</a-button>
</template>
