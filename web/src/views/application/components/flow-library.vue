<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import { computed } from 'vue';
  import { shallowRef, watch } from 'vue';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { flowApi } from '/@/api/application/flow-api';
  import type { Flow, FlowQuery } from '/@/types/application/flow-types';
  import type { RecruitingCompany } from '/@/types/recruiting/assignment-types';
  import { flowStatuses, operationLabels, permittedFlow, flowWarning, type FlowOperation } from '../flow-policy';
  import FlowDialog from './flow-dialog.vue';

  const props = defineProps<{ company: RecruitingCompany }>();
  const emit = defineEmits<{ denied: []; close: [] }>();
  const filters = shallowRef<FlowQuery>({ companyId: props.company.companyId, pageNum: 1, pageSize: 10 });
  const statuses = computed(() => Object.entries(flowStatuses).map(([value, label]) => ({ value, label: ui(label) })));
  const operations = Object.keys(operationLabels) as FlowOperation[];
  const dialog = shallowRef<{ row: Flow; operation: FlowOperation; valid: () => boolean }>();
  const { data, ready, loading, refresh, capture } = useAuthorizedQuery(() => filters.value, async key => {
    const page = (await flowApi.queryPage(key)).data;
    if (!page.list.every(row => row.companyId === key.companyId)) throw new Error('流程范围已变化');
    return page;
  }, () => emit('denied'));
  watch(filters, () => { dialog.value = undefined; }, { flush: 'sync' });
  function allowed(row: Flow, operation: FlowOperation) {
    return permittedFlow(row, props.company.companyId, operation, props.company.configActions ?? [], hasWebPermission);
  }
  function current() {
    return !!dialog.value?.valid() && allowed(dialog.value.row, dialog.value.operation);
  }
  function saved() {
    dialog.value = undefined;
    refresh();
  }
</script>

<template>
  <a-drawer :open="true" :title="company.companyName + $ui(' · 招聘流程')" width="min(930px, 100vw)" :mask-closable="false" @close="emit('close')">
    <a-alert type="info" :message="$ui('可从默认流程 v1 新建流程，或复制任一版本进行修订。')" :description="flowWarning" />
    <div class="ats-list-toolbar">
      <a-input-search :placeholder="$ui('搜索流程名称')" style="width: 225px" :maxlength="100" allow-clear
        @search="(keyword: string) => filters = { ...filters, keyword: keyword.trim() || undefined, pageNum: 1 }" />
      <a-select :placeholder="$ui('全部状态')" style="width: 140px" :options="statuses" allow-clear
        @change="(status?: Flow['status']) => filters = { ...filters, status, pageNum: 1 }" />
      <a-button :loading="loading" @click="refresh">{{ $ui('刷新') }}</a-button>
    </div>
    <a-result v-if="!ready && !loading" status="warning" :title="$ui('流程列表加载失败，请刷新')" />
    <a-table v-else :data-source="data?.list ?? []" :loading="loading" row-key="flowRevisionId"
      :pagination="false" :scroll="{ x: 680 }" size="small">
      <a-table-column :title="$ui('招聘流程')" key="name" data-index="name" :ellipsis="true" />
      <a-table-column :title="$ui('版本')" key="flowVersion" :width="82">
        <template #default="{ record }">v{{ record.flowVersion }}</template>
      </a-table-column>
      <a-table-column :title="$ui('状态')" key="status" :width="100">
        <template #default="{ record }">{{ flowStatuses[record.status as Flow['status']] }}</template>
      </a-table-column>
      <a-table-column :title="$ui('操作')" key="actions" :width="305">
        <template #default="{ record }">
          <template v-for="operation in operations" :key="operation">
            <a-button v-if="allowed(record, operation)" type="link" size="small" :danger="operation === 'retire'"
              @click="dialog = { row: record, operation, valid: capture() }">{{ $ui(operationLabels[operation]) }}</a-button>
          </template>
        </template>
      </a-table-column>
    </a-table>
    <a-pagination :current="filters.pageNum" :page-size="10" :total="data?.total" hide-on-single-page :show-size-changer="false"
      @change="(pageNum: number) => filters = { ...filters, pageNum }" />
    <FlowDialog v-if="dialog && current()" :row="dialog.row" :operation="dialog.operation" :current="current"
      @close="dialog = undefined" @denied="emit('denied')" @saved="saved" />
  </a-drawer>
</template>

<style scoped>
  .ant-alert { margin-bottom: 16px; }
  .ant-pagination { margin-top: 16px; }
</style>
