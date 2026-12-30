<script setup lang="ts">
  import { computed, shallowRef } from 'vue';
  import { applicationApi } from '/@/api/application/application-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import type { CaseType } from '/@/types/application/case-types';
  import type { BoardNode, BoardCard, StageAction } from '/@/types/application/application-types';
  import { displayTime } from '/@/utils/application-stage-utils';
  import { caseSource, caseAccess } from '../case-policy';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { reviewToday, canAdvance, actionKey, actionLabels, type BoardAccess } from '../board-policy';

  import ScreenPanel from './screen-panel.vue';
  const props = defineProps<{ node: BoardNode; paused: boolean | undefined; flowVersion: number; access: BoardAccess; applicationId?: number }>();
  const emit = defineEmits<{ detail: [id: number]; advance: [row: BoardCard]; transfer: [row: BoardCard, kind: CaseType]; act: [row: BoardCard, action: StageAction]; denied: [] }>();
  const actions = Object.keys(actionLabels) as StageAction[];
  const pageNum = shallowRef(1);
  const key = computed(() => ({
    ...(props.paused !== undefined && { paused: props.paused }),
    ...(props.applicationId && { applicationId: props.applicationId }),
    openingId: props.access.openingId, stage: props.node.key, flowVersion: props.flowVersion, pageNum: pageNum.value, pageSize: 8,
  }));
  const { data, ready, loading, refresh } = useAuthorizedQuery(() => key.value, async body => {
    const page = (await applicationApi.queryPage(body)).data;
    if (page.list.some(row => row.openingId !== body.openingId || row.flowVersion !== body.flowVersion || row.stage !== body.stage ||
      (body.applicationId && row.applicationId !== body.applicationId) ||
      (body.paused !== undefined && row.paused !== body.paused))) throw new Error('应聘范围已变更');
    return page;
  }, () => emit('denied'));
</script>

<template>
  <section :aria-label="$ui(node.label)">
    <header>
      <h3>{{ $ui(node.label) }}</h3>
      <a-tag v-if="ready" :color="!node.terminal ? 'processing' : 'cyan'">{{ data?.total }} {{ $ui('份') }}</a-tag>
      <small>{{ node.key }}{{ node.terminal ? $ui(' · 已结束') : '' }}</small>
    </header>
    <a-spin v-if="loading" class="spin" />
    <a-result v-else-if="!ready" status="warning" :title="$ui('无法加载应聘')" :sub-title="$ui('请核对职位编号和分工权限')">
      <template #extra><a-button @click="refresh">{{ $ui('重试') }}</a-button></template>
    </a-result>
    <template v-else>
      <a-empty v-if="!data?.list.length" :description="$t('stage.empty', { stage: $ui(node.label) })" />
      <a-card v-for="row in data?.list" :key="row.applicationId" size="small">
        <div class="identity">
          <strong>{{ row.name }}</strong>
          <small>{{ $ui('应聘 #') }}{{ row.applicationId }}</small>
        </div>
        <a-tag v-if="row.closedPeriod" color="warning">{{ $ui('已关岗轮次 · 仅限获派续办') }}</a-tag>
        <a-tag v-if="row.paused" color="warning">{{ $ui('暂停中') }}</a-tag>
        <a-tag v-if="row.needsReassignment" color="error">{{ $ui('跟进人待改派') }}</a-tag>
        <div v-if="row.paused && row.reviewDate" class="time">
          {{ $ui('复核日期') }} {{ row.reviewDate }}{{ $ui('（北京）') }}
          <a-tag v-if="row.reviewDate <= reviewToday()" color="warning">{{ $ui('已到复核日') }}</a-tag>
        </div>
        <a-tag v-if="row.withdrawalPending" color="warning">{{ $ui('撤回待核实 · 名额仍占用') }}</a-tag>
        <div class="time">{{ node.terminal ? $ui('结束于') : $ui('进入') }}{{ $ui(node.label) }}<span v-if="row.enteredAt">　{{ displayTime(row.enteredAt) }}{{ $ui('（北京）') }}</span></div>
        <footer>
          <small>{{ $ui('投递于') }} {{ row.appliedDate }}</small>
          <a-space wrap>
            <ScreenPanel v-if="access.advance && access.contact && node.screening && !row.paused && !row.closedPeriod"
              :application-id="row.applicationId" :name="row.name" />
            <a-button v-if="access.detail" type="link" size="small" @click="emit('detail', row.applicationId)">{{ $ui('详情') }}</a-button>
            <a-button v-if="canAdvance(access, row)" type="primary" size="small" @click="emit('advance', row)">{{ !row.canAdvance ? $ui('缺评豁免并推进') : row.targets?.length === 1 && row.targets[0].targetStage === 'INTERVIEW' && row.flowVersion === 1 ? $ui('推进到面试') : $ui('推进') }}</a-button>
            <template v-if="caseSource(caseAccess(access, hasWebPermission), row)">
              <a-button v-if="row.visitId" size="small" @click="emit('transfer', row, 'TRANSFER')">{{ $ui('转荐') }}</a-button>
              <a-button size="small" @click="emit('transfer', row, 'CORRECTION')">{{ $ui('错投更正') }}</a-button>
            </template>
            <template v-for="action in actions" :key="action">
              <a-button v-if="actionKey(access, row, action)" size="small" :danger="action === 'ELIMINATE'"
                @click="emit('act', row, action)">{{ $ui(actionLabels[action]) }}</a-button>
            </template>
          </a-space>
        </footer>
      </a-card>
      <a-pagination v-model:current="pageNum" size="small" hide-on-single-page :page-size="8" :show-size-changer="false" :total="data?.total" />
    </template>
  </section>
</template>

<style scoped lang="less">
  section { display: grid; align-content: start; gap: 12px; grid-template-columns: minmax(0, 1fr); }
  header, .identity, footer { display: flex; gap: 10px; align-items: center; flex-wrap: wrap; }
  header small, footer :deep(.ant-space) { margin-left: auto; }
  h3, .time, small { overflow-wrap: anywhere; }
  h3 { font-size: 17px; font-weight: 600; color: inherit; margin: 0; }
  strong { overflow-wrap: anywhere; font-size: 16px; }
  small { opacity: .7; font-size: 12px; }
  .time { margin: 8px 0; font-size: 13px; }
  .spin { padding: 48px; }
</style>
