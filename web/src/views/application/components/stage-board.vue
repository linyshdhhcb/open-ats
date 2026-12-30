<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import { computed, shallowRef, watch } from 'vue';
  import { applicationApi } from '/@/api/application/application-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { receiptText } from '/@/utils/application-stage-utils';
  import type { ApplicationReceipt, BoardCard, StageAction } from '/@/types/application/application-types';
  import ResumeDetail from '../../candidate/components/resume-detail.vue';
  import { canAdvance, actionKey, validFlows, type BoardAccess } from '../board-policy';
  import { caseAccess } from '../case-policy';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import type { CaseType } from '/@/types/application/case-types';
  import CaseDialog from './case-dialog.vue';
  import CaseDrawer from './case-drawer.vue';
  import StageColumn from './stage-column.vue';
  import StageActionDialog from './stage-action-dialog.vue';
  import AdvanceDialog from './advance-dialog.vue';

  import type { WorkItem } from '/@/types/workspace/workspace-types';

  const props = defineProps<{ access: BoardAccess; focus?: WorkItem }>();
  const emit = defineEmits<{ denied: [] }>();
  const { data, ready, loading, refresh } = useAuthorizedQuery(() => props.access.openingId, async openingId => {
    const flows = (await applicationApi.boardFlows({ openingId })).data;
    if (!validFlows(flows)) throw new Error('流程定义不可用');
    return flows;
  });
  const version = shallowRef(props.focus?.flowVersion);
  const flow = computed(() => data.value?.find(item => item.flowVersion === version.value) ?? (props.focus ? undefined : data.value?.[0]));
  const versions = computed(() => data.value?.map(item => ({
    label: (item.name === '默认招聘流程' ? ui('默认招聘流程') : item.name) + ' · v' + item.flowVersion, value: item.flowVersion,
  })));
  const pauseFilter = shallowRef('all');
  const selected = shallowRef<string>();
  const nodes = computed(() => [...(flow.value?.nodes ?? [])].sort((a, b) => a.order - b.order));
  const options = computed(() => nodes.value.map(node => ({ label: ui(node.label) + ' · ' + node.key, value: node.key })));
  const page = shallowRef(1);
  const visible = computed(() => selected.value ? nodes.value.filter(node => node.key === selected.value) :
    nodes.value.slice((page.value - 1) * 4, page.value * 4));
  const generation = shallowRef(0);
  const detail = shallowRef<number>();
  const target = shallowRef<BoardCard>();
  const cases = computed(() => caseAccess(props.access, hasWebPermission));
  const transfer = shallowRef<{ row: BoardCard; kind: CaseType }>();
  const inbox = shallowRef<CaseType>();
  const pending = shallowRef<{ row: BoardCard; action: StageAction }>();
  const receipt = shallowRef<ApplicationReceipt>();
  const conflict = shallowRef(false);
  watch(flow, () => { selected.value = props.focus?.stage; page.value = 1; }, { flush: 'sync' });
  watch([() => props.access, flow, selected, page, pauseFilter], () => {
    transfer.value = undefined;
    inbox.value = undefined;
    detail.value = undefined;
    target.value = pending.value = undefined;
    receipt.value = undefined;
    conflict.value = false;
  }, { flush: 'sync' });

  function reload(result?: ApplicationReceipt) {
    target.value = pending.value = undefined;
    generation.value++;
    if (result && result.flowVersion === flow.value?.flowVersion) {
      pauseFilter.value = 'all';
      const index = nodes.value.findIndex(node => node.key === result.stage);
      if (index >= 0) {
        if (selected.value) selected.value = result.stage;
        else page.value = Math.floor(index / 4) + 1;
      }
      receipt.value = { ...result, stageLabel: nodes.value[index]?.label };
      conflict.value = false;
    } else {
      receipt.value = undefined;
      conflict.value = true;
    }
  }
  function denied() {
    detail.value = target.value = pending.value = undefined;
    emit('denied');
  }
</script>

<template>
  <a-spin v-if="loading" />
  <a-result v-else-if="!ready" status="warning" :title="$ui('无法加载流程，请核对职位编号和分工权限')">
    <template #extra><a-button @click="refresh">{{ $ui('重试') }}</a-button></template>
  </a-result>
  <a-empty v-else-if="!flow" :description="$ui('没有可查看的流程')" />
  <template v-else>
    <div v-if="!focus" class="ats-list-toolbar">
      <a-select :value="flow.flowVersion" @change="(id: number) => version = id" :options="versions"
        class="selection" :aria-label="$ui('切换流程版本')" />
      <a-select v-model:value="selected" :options="options" show-search option-filter-prop="label" allow-clear
        :placeholder="$ui('全部阶段')" :aria-label="$ui('筛选阶段')" class="selection" />
      <a-select v-model:value="pauseFilter" :aria-label="$ui('筛选暂停状态')" class="selection"
        :options="[{ value: 'all', label: $ui('全部状态') }, { value: 'yes', label: $ui('暂停中') }, { value: 'no', label: $ui('未暂停') }]" />
      <template v-if="cases">
        <a-button @click="inbox = 'TRANSFER'">{{ $ui('转荐事项') }}</a-button>
        <a-button @click="inbox = 'CORRECTION'">{{ $ui('更正事项') }}</a-button>
      </template>
      <a-pagination v-if="!selected" v-model:current="page" hide-on-single-page size="small" :page-size="4"
        :total="nodes.length" :show-size-changer="false" :show-total="(n: number) => $t('list.stages', { count: n })" />
    </div>
    <a-alert v-if="conflict" type="warning" show-icon closable class="feedback" @close="conflict = false"
      :message="$ui('已重新加载看板，请核对最新阶段和办理结果。')" />
    <a-alert v-if="receipt" type="success" closable class="feedback" @close="receipt = undefined"
      :message="receiptText(receipt, false, $ui)" />
    <div :key="flow.flowVersion + '-' + generation" class="columns" :class="{ single: !!selected }">
      <StageColumn v-for="node in visible" :key="node.key + ':' + pauseFilter" :node="node" :application-id="focus?.applicationId"
        :paused="pauseFilter === 'all' ? undefined : pauseFilter === 'yes'" :flow-version="flow.flowVersion" :access="access"
        @transfer="(row, kind) => transfer = { row, kind }" @detail="id => detail = id" @advance="row => target = row" @act="(row, action) => pending = { row, action }" @denied="denied" />
    </div>
    <CaseDrawer v-if="inbox && cases" :access="access" :key="inbox" :case-type="inbox" @close="inbox = undefined" @refresh="generation++" @denied="denied" />
    <CaseDialog v-if="transfer && cases?.create" :access="access" :card="transfer.row" :case-type="transfer.kind" side="SOURCE"
      @close="transfer = undefined" @refresh="transfer = undefined; generation++" @denied="denied" />
    <ResumeDetail v-if="detail && access.detail" :application-id="detail" :opening-id="access.openingId"
      :contact="access.contact" @close="detail = undefined" @denied="denied" />
    <StageActionDialog v-if="pending && actionKey(access, pending.row, pending.action)" :key="pending.action"
      :row="pending.row" :action="pending.action" :access="access"
      @close="pending = undefined" @denied="denied" @saved="reload" @conflict="reload()" />
    <AdvanceDialog v-if="target && canAdvance(access, target)" :row="target" :access="access"
      @close="target = undefined" @denied="denied" @saved="reload" @conflict="reload()" />
  </template>
</template>

<style scoped lang="less">
  .feedback { margin-bottom: 16px; }
  .selection { width: min(265px, 100%); }
  .columns { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 20px; }
  .columns.single { grid-template-columns: minmax(0, 620px); }
  @media (max-width: 1480px) { .columns { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
  @media (max-width: 920px) { .columns { grid-template-columns: minmax(0, 1fr); } }
</style>
