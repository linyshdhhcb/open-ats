<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import { computed, shallowRef, watch } from 'vue';
  import { openingApi } from '/@/api/opening/opening-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { useUserStore } from '/@/store/auth/user-store';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { displayTime } from '/@/utils/application-stage-utils';
  import type { RecruitingCompany } from '/@/types/recruiting/assignment-types';
  import type { Opening } from '/@/types/opening/opening-types';
  import type { LifecycleAction, Disposition, DispositionStatus, WorkKind } from '/@/types/opening/lifecycle-types';
  import { readableGrants } from '../opening-policy';
  import { lifecycleAccess, canAct, workKinds, decisions, states } from '../lifecycle-policy';
  import LifecycleDialog from './lifecycle-dialog.vue';

  const props = defineProps<{ company: RecruitingCompany; opening: Opening; capture: () => () => boolean }>();
  const emit = defineEmits<{ refresh: []; denied: [] }>();
  const user = useUserStore();
  const access = computed(() => lifecycleAccess(props.opening,
    readableGrants(props.company, user.employeeId, props.opening), hasWebPermission));
  const open = shallowRef(false);
  const pageNum = shallowRef(1);
  const status = shallowRef<DispositionStatus>();
  const kind = shallowRef<WorkKind>();
  const period = shallowRef<number>();
  const kinds = computed(() => Object.entries(workKinds).map(([value, label]) => ({ value, label: ui(label) })));
  const selection = shallowRef<{ action: LifecycleAction; current: () => boolean; row?: Disposition }>();
  watch([period, status, kind, open], () => {
    selection.value = undefined;
    pageNum.value = 1;
  }, { flush: 'sync' });
  const key = computed(() => open.value && access.value.list && (period.value == null ||
    (Number.isSafeInteger(period.value) && period.value > 0)) ? {
    openingId: props.opening.openingId, periodId: period.value ?? undefined, objectType: kind.value,
    status: status.value, pageNum: pageNum.value, pageSize: 8,
  } : null);
  const { data, ready, loading, refresh, capture } = useAuthorizedQuery(() => key.value, async query => {
    const page = (await openingApi.dispositionPage(query)).data;
    if (page.list.some(row => (query.periodId && query.periodId !== row.periodId) ||
      (query.status && query.status !== row.status) || (query.objectType && query.objectType !== row.objectType) ||
      !Object.hasOwn(workKinds, row.objectType))) throw Error('处置清单范围已变更');
    return page;
  }, () => emit('denied'));
  function act(action: LifecycleAction, row?: Disposition) {
    if (!canAct(access.value, action, row)) return;
    const drawer = props.capture();
    const list = row && capture();
    selection.value = { action, row, current: () => drawer() && (!list || list()) };
  }
</script>

<template>
  <a-space wrap class="actions">
    <a-button v-if="access.close" @click="act('close')">{{ $ui('关岗预览') }}</a-button>
    <a-button v-if="access.reopen" @click="act('reopen')">{{ $ui('重开职位') }}</a-button>
    <a-button v-if="access.list" @click="open = true">{{ $ui('关岗处置记录') }}</a-button>
  </a-space>
  <a-drawer v-if="open && access.list" open :title="$ui('关岗处置记录')" width="min(720px, 100vw)" @close="open = false">
    <p>{{ opening.title }} {{ $ui('· 职位 #') }}{{ opening.openingId }} {{ $ui('· 当前轮次 #') }}{{ opening.periodId }}</p>
    <p>{{ $ui('默认展示全部轮次。重开后，旧事项仍须按原轮次核实。原业务未处理完毕时请先在对应模块办理。') }}</p>
    <a-space wrap>
      <a-select v-model:value="status" allow-clear :placeholder="$ui('全部状态')" :aria-label="$ui('处置状态')" style="width: 130px"
        :options="[{ label: $ui('待续办'), value: 'PENDING' }, { label: $ui('已结案'), value: 'RESOLVED' }]" />
      <a-select v-model:value="kind" allow-clear :placeholder="$ui('全部类别')" :aria-label="$ui('事项类别')" style="width: 140px" :options="kinds" />
      <a-input-number v-model:value="period" :min="1" :precision="0" :max="Number.MAX_SAFE_INTEGER"
        :aria-label="$ui('轮次编号')" :placeholder="$ui('轮次编号')" style="width: 135px" />
      <a-button :loading="loading" @click="refresh">{{ $ui('刷新') }}</a-button>
    </a-space>
    <a-alert v-if="!loading && !ready" type="warning" :message="$ui('无法核实处置清单，请刷新后重试。')" />
    <a-spin v-if="loading" />
    <a-empty v-else-if="ready && !data?.list.length" :description="$ui('当前范围内没有处置记录')" />
    <article v-for="row in data?.list" :key="row.dispositionId">
      <a-space wrap>
        <strong>{{ workKinds[row.objectType] }} #{{ row.objectId }}</strong>
        <span>{{ $ui('轮次 #') }}{{ row.periodId }} · {{ decisions[row.decision] }}</span>
        <a-tag :color="row.status === 'PENDING' ? 'processing' : 'default'">{{ row.status === 'PENDING' ? $ui('待续办') : $ui('已结案') }}</a-tag>
        <a-button v-if="canAct(access, 'resolveDisposition', row)" size="small" @click="act('resolveDisposition', row)">{{ $ui('结案') }}</a-button>
        <a-button v-if="canAct(access, 'reassignDisposition', row)" size="small" @click="act('reassignDisposition', row)">{{ $ui('改派') }}</a-button>
      </a-space>
      <div>{{ $ui('处置 #') }}{{ row.dispositionId }}
        <span v-if="row.state"> · {{ states[row.state] || row.state }}</span>
        <span v-if="row.handlerAssignmentId"> {{ $ui('· 责任分工 #') }}{{ row.handlerAssignmentId }}</span>
        <span v-if="row.caseId"> {{ $ui('· 关联事项 #') }}{{ row.caseId }}</span>
      </div>
      <div v-if="row.resolutionRef">{{ $ui('办结依据 ·') }} {{ row.resolutionRef }}</div>
      <div v-if="row.resolvedAt">{{ $ui('结案时间 ·') }} {{ displayTime(row.resolvedAt) }}{{ $ui('（北京）') }}</div>
    </article>
    <a-pagination v-model:current="pageNum" :page-size="8" hide-on-single-page :total="data?.total" :show-size-changer="false" />
  </a-drawer>
  <LifecycleDialog v-if="selection && selection.current()" :company="company" :opening="opening" :action="selection.action"
    :disposition="selection.row" :current="selection.current" @close="selection = undefined" @refresh="emit('refresh')" @denied="emit('denied')" />
</template>

<style scoped>
  .actions:not(:empty) { margin-top: 12px; }
  article { margin: 16px 0; overflow-wrap: anywhere; line-height: 1.9; }
</style>
