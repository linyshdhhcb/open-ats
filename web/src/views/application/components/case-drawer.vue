<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import { computed, shallowRef, watch } from 'vue';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { applicationApi } from '/@/api/application/application-api';
  import { displayTime } from '/@/utils/application-stage-utils';
  import type { CaseType, CaseStatus, CaseSide } from '/@/types/application/case-types';
  import type { BoardAccess } from '../board-policy';
  import { caseAccess, caseLabels, inScope } from '../case-policy';
  import CaseDialog from './case-dialog.vue';

  const props = defineProps<{ access: BoardAccess; caseType: CaseType }>();
  const correction = props.caseType === 'CORRECTION';
  const emit = defineEmits<{ close: []; refresh: []; denied: [] }>();
  const scope = computed(() => caseAccess(props.access, hasWebPermission));
  const side = shallowRef<CaseSide>('TARGET');
  const status = shallowRef<CaseStatus>();
  const statuses = computed(() => Object.entries(caseLabels).filter(([key]) => key !== (correction ? 'ACCEPTED' : 'CORRECTED')).map(([value, label]) => ({ value, label: ui(label) })));
  const pageNum = shallowRef(1);
  const selected = shallowRef<number>();
  watch([side, status], () => { pageNum.value = 1; }, { flush: 'sync' });
  watch([scope, side, status, pageNum], () => { selected.value = undefined; }, { flush: 'sync' });
  const filter = computed(() => scope.value ? { openingId: scope.value.openingId, side: side.value,
    caseType: props.caseType, status: status.value, pageNum: pageNum.value, pageSize: 10 } : null);
  const { data, loading, ready, refresh } = useAuthorizedQuery(() => filter.value, async key => {
    const access = scope.value;
    const page = (await applicationApi.casePage(key)).data;
    if (!access || page.list.some(row => row.caseType !== props.caseType || !inScope(access, key.side, row) || (key.status && row.status !== key.status)))
      throw Error('转荐范围已变更');
    return page;
  }, () => emit('denied'));
  const query = computed(() => scope.value && selected.value ? {
    openingId: scope.value.openingId, side: side.value, caseId: selected.value,
  } : null);
  const { data: detail, loading: pending } = useAuthorizedQuery(() => query.value, async key => {
    const access = scope.value;
    const result = (await applicationApi.caseDetail(key)).data;
    if (!access || result.caseType !== props.caseType || !inScope(access, key.side, result) || result.caseId !== key.caseId) throw Error('事项范围已变更');
    return result;
  }, () => emit('denied'));
  function reload() {
    selected.value = undefined;
    refresh();
    emit('refresh');
  }
</script>

<template>
  <a-drawer v-if="scope" open :title="correction ? $ui('本岗错投更正事项') : $ui('本岗转荐事项')" width="min(700px, 100vw)" @close="emit('close')">
    <a-space wrap>
      <a-radio-group v-model:value="side">
        <a-radio-button value="TARGET">{{ correction ? $ui('目标岗') : $ui('转入') }}</a-radio-button>
        <a-radio-button value="SOURCE">{{ correction ? $ui('来源岗') : $ui('转出') }}</a-radio-button>
      </a-radio-group>
      <a-select v-model:value="status" :aria-label="$ui('事项状态')" :options="statuses" allow-clear :placeholder="$ui('全部状态')" style="width: 130px" />
      <a-button :loading="loading" @click="reload">{{ $ui('刷新') }}</a-button>
    </a-space>
    <p>{{ $ui('职位 #') }}{{ scope.openingId }} {{ $ui('· 仅展示本岗获准查看的记录。登记和期限均为北京时间。') }}</p>
    <a-alert v-if="!loading && !ready" :message="$ui('无法加载事项记录，请刷新后核对。')" type="warning" />
    <a-alert v-if="selected && !pending && !detail" :message="$ui('无法核对事项，请刷新后重试。')" type="warning" />
    <a-table row-key="caseId" :loading="loading || pending" :data-source="data?.list || []" :pagination="false"
      :scroll="{ x: 585 }" size="small">
      <a-table-column :title="$ui('事项')" data-index="caseId" key="caseId" />
      <a-table-column :title="$ui('本岗应聘')" key="application">
        <template #default="{ record }">{{ side === 'SOURCE' ? record.sourceApplicationId : record.targetApplicationId || $ui('未关联') }}</template>
      </a-table-column>
      <a-table-column :title="$ui('状态')" key="status">
        <template #default="{ record }">{{ $ui(caseLabels[record.status as CaseStatus]) }}</template>
      </a-table-column>
      <a-table-column :title="$ui('登记 / 截止时间')" key="time">
        <template #default="{ record }">
          {{ displayTime(record.createdAt) }}
          <div v-if="record.expiresAt">{{ $ui('截至') }} {{ displayTime(record.expiresAt) }}</div>
        </template>
      </a-table-column>
      <a-table-column :title="$ui('操作')" key="actions">
        <template #default="{ record }">
          <a-button type="link" size="small" @click="selected = record.caseId">{{ $ui('查看事项') }}</a-button>
        </template>
      </a-table-column>
    </a-table>
    <a-pagination v-model:current="pageNum" hide-on-single-page :page-size="10" :total="data?.total" :show-size-changer="false" />
    <CaseDialog v-if="detail" :access="access" :side="side" :detail="detail"
      @close="selected = undefined" @denied="emit('denied')" @refresh="reload" />
  </a-drawer>
</template>

<style scoped>
  p, .ant-pagination { margin-top: 16px; }
</style>
