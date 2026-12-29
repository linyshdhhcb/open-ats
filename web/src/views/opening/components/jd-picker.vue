<script setup lang="ts">
  import { computed, shallowRef } from 'vue';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { openingApi } from '/@/api/opening/opening-api';
  import type { JdBody, JdTemplate } from '/@/types/opening/jd-types';
  import type { Opening } from '/@/types/opening/opening-types';
  import { applicable } from '../jd-policy';
  import JdContent from './jd-content.vue';

  const props = defineProps<{ opening: Opening; draft: JdBody }>();
  const emit = defineEmits<{ apply: [selected: JdTemplate]; denied: []; close: [] }>();
  const filters = shallowRef({ keyword: '', pageNum: 1 });
  const query = computed(() => ({
    companyId: props.opening.companyId, openingId: props.opening.openingId,
    pageSize: 10, pageNum: filters.value.pageNum, keyword: filters.value.keyword || undefined,
  }));
  const { data, loading, ready, refresh } = useAuthorizedQuery(() => query.value, async key => {
    const result = (await openingApi.templatePage(key)).data;
    if (!result.list.every(row => applicable(props.opening, row))) throw new Error('模板范围已变化');
    return result;
  }, () => emit('denied'));
  const options = computed(() => data.value?.list.map(row => ({
    value: row.templateId, label: row.name + ' · ' + (row.departmentId ? '本部门' : '全公司') + ' · v' + row.revisionNo,
  })));
  const id = shallowRef<number>();
  const selected = computed(() => data.value?.list.find(row => row.templateId === id.value));
</script>

<template>
  <a-modal :open="true" :title="$ui('选用当前可用模板')" :width="850" :ok-text="$ui('确认替换正文')" :mask-closable="false"
    :ok-button-props="{ disabled: !selected }" @cancel="emit('close')" @ok="selected && emit('apply', selected)">
    <a-space wrap>
      <a-input-search :placeholder="$ui('按模板名称搜索')" allow-clear :maxlength="100"
        @search="(keyword: string) => { id = undefined; filters = { keyword: keyword.trim(), pageNum: 1 } }" />
      <a-select v-model:value="id" :placeholder="$ui('选择模板')" :aria-label="$ui('选择模板')" :options="options"
        :loading="loading" style="width: 260px" />
      <a-pagination simple hide-on-single-page :current="filters.pageNum" :total="data?.total" :page-size="10"
        @change="(pageNum: number) => { id = undefined; filters = { ...filters, pageNum } }" />
      <a-button v-if="!ready && !loading" @click="refresh">{{ $ui('重试') }}</a-button>
    </a-space>
    <a-row v-if="selected" :gutter="16">
      <a-col :xs="24" :sm="12"><h3>{{ $ui('当前草稿') }}</h3><JdContent :body="draft" /></a-col>
      <a-col :xs="24" :sm="12"><h3>{{ $ui('模板预览') }}</h3><JdContent :body="selected" /></a-col>
    </a-row>
  </a-modal>
</template>

<style scoped>
  h3 { margin-top: 20px; }
</style>
