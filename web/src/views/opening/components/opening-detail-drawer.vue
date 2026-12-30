<script setup lang="ts">
  import { uiDateTime } from '/@/i18n/ui';
  import { computed, shallowRef } from 'vue';
  import { displayTime } from '/@/utils/application-stage-utils';
  import PublicationPanel from './publication-panel.vue';
  import OpeningLifecycle from './opening-lifecycle.vue';
  import OpeningCapacity from './opening-capacity.vue';
  import FlowBinding from './flow-binding.vue';
  import FlowMigration from './flow-migration.vue';
  import { flowWarning } from '/@/views/application/flow-policy';
  import JdDialog from './jd-dialog.vue';
  import JdContent from './jd-content.vue';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { useUserStore } from '/@/store/auth/user-store';
  import { openingApi } from '/@/api/opening/opening-api';
  import type { RecruitingCompany } from '/@/types/recruiting/assignment-types';
  import { canBindFlow, canRevise, intakeLabels, withinReadScope } from '../opening-policy';

  const eventLabels: Record<string, string> = {
    CLOSE: '关岗', REOPEN: '重开职位', RESOLVE_DISPOSITION: '处置结案', REASSIGN_DISPOSITION: '处置改派',
    FREEZE_SEAT: '冻结席位', UNFREEZE_SEAT: '解冻席位', ACK_FULL_NOTICE: '暂不关岗',
    BIND_FLOW: '切换流程', REVISE_JD: '修订职位说明', CREATE: '新建职位', REASSIGN: '改派', SET_CONFIDENTIALITY: '调整保密', STOP_INTAKE: '停止收件', RESUME_INTAKE: '恢复收件',
  };
  const statusLabels: Record<string, string> = { ...intakeLabels, CONFIDENTIAL: '保密', NORMAL: '普通', PUBLIC: '普通' };
  const props = defineProps<{ openingId: number; company: RecruitingCompany }>();
  const emit = defineEmits<{ close: []; denied: []; revised: [] }>();
  const user = useUserStore();
  const { data, loading, refresh, capture } = useAuthorizedQuery(
    () => hasWebPermission('opening:query') ? props.openingId : null,
    async id => {
      const opening = (await openingApi.detail(id)).data;
      if (opening.openingId !== id || !withinReadScope(props.company, user.employeeId, opening)) {
        throw new Error('职位范围已变更，请刷新');
      }
      if (opening.jdHistory?.some(row => row.openingId !== id)) throw new Error('职位说明范围已变化');
      return opening;
    },
    () => emit('denied')
  );
  const binding = shallowRef<() => boolean>();
  const bindable = computed(() => !!data.value && hasWebPermission('opening:bindFlow') &&
    hasWebPermission('application:flowRead') && hasWebPermission('opening:changePreview') &&
    canBindFlow(props.company, user.employeeId, data.value));
  function bindingCurrent() {
    return bindable.value && !!binding.value?.();
  }
  const editing = shallowRef<() => boolean>();
  const comparing = shallowRef<number>();
  const current = computed(() => data.value?.jdHistory?.find(row => row.revisionNo === data.value?.jdRevisionNo));
  const older = computed(() => data.value?.jdHistory?.find(row => row.revisionNo === comparing.value));
  const history = computed(() => data.value?.jdHistory?.filter(row => row.revisionNo !== data.value?.jdRevisionNo)
    .map(row => ({ value: row.revisionNo, label: 'v' + row.revisionNo + ' · ' + uiDateTime(row.effectiveAt) })));
  const writable = computed(() => !!data.value && hasWebPermission('opening:reviseJD') && canRevise(props.company, user.employeeId, data.value));
  function authorized() {
    return writable.value && !!editing.value?.();
  }
  function saved() {
    binding.value = undefined;
    editing.value = undefined;
    comparing.value = undefined;
    emit('revised');
    refresh();
  }
</script>

<template>
  <a-drawer :title="$ui('职位详情')" :open="true" width="min(680px, 100vw)" @close="emit('close')">
    <a-spin v-if="loading" />
    <a-result v-else-if="!data" status="warning" :title="$ui('无法加载职位')">
      <template #extra><a-button @click="refresh">{{ $ui('重新加载') }}</a-button></template>
    </a-result>
    <template v-else>
      <a-descriptions :title="data.title" :column="2" size="small">
        <a-descriptions-item :label="$ui('公司')">{{ company.companyName }}</a-descriptions-item>
        <a-descriptions-item :label="$ui('职位编号')">{{ data.openingId }}</a-descriptions-item>
        <a-descriptions-item :label="$ui('所属部门')">{{ company.departmentNames?.[data.departmentId] || $ui('部门 ') + data.departmentId }}</a-descriptions-item>
        <a-descriptions-item :label="$ui('工作地')">{{ data.location }}</a-descriptions-item>
        <a-descriptions-item :label="$ui('负责人员工编号')">{{ data.ownerEmployeeId }}
          <a-tag v-if="data.needsReassignment" color="error">{{ $ui('存在暂停应聘，请先改派给有权跟进的负责人') }}</a-tag>
        </a-descriptions-item>
        <a-descriptions-item :label="$ui('目标到岗日')">{{ data.targetDate || $ui('未指定') }}</a-descriptions-item>
        <a-descriptions-item :label="$ui('首次开放（北京）')">{{ displayTime(data.openedAt) }}</a-descriptions-item>
        <a-descriptions-item :label="$ui('开放轮次')">
          <span v-if="data.periodNo">{{ $ui('第') }} {{ data.periodNo }} {{ $ui('轮 ·') }} </span>#{{ data.periodId }}
        </a-descriptions-item>
        <a-descriptions-item :label="$ui('收件状态')">{{ $ui(intakeLabels[data.intakeStatus]) || $ui('待核实') }}</a-descriptions-item>
        <a-descriptions-item :label="$ui('可见范围')">{{ data.confidential ? $ui('保密职位') : $ui('普通职位') }}</a-descriptions-item>
        <a-descriptions-item :label="$ui('已到岗')">{{ data.arrivedCount }} {{ $ui('人') }}</a-descriptions-item>
      </a-descriptions>
      <OpeningCapacity :company="company" :opening="data" :capture="capture" @refresh="saved" @denied="emit('denied')">
        <OpeningLifecycle :company="company" :opening="data" :capture="capture" @refresh="saved" @denied="emit('denied')" />
      </OpeningCapacity>
      <PublicationPanel v-if="writable && hasWebPermission('opening:stopIntake') && data.allowedActions.includes('OPENING_STOP_INTAKE')"
        :key="data.openingId + ':' + data.version" :opening="data" @saved="saved" />
      <h3>{{ $ui('招聘流程') }}</h3>
      <div class="detail-actions">
        <span>{{ data.flowName === '默认招聘流程' ? $ui('默认招聘流程') : data.flowName }} · v{{ data.flowVersion }}</span>
        <a-button v-if="bindable" @click="binding = capture()">{{ $ui('切换流程') }}</a-button>
        <FlowMigration :opening="data" :capture="capture" @saved="saved" @denied="emit('denied')" />
      </div>
      <a-alert v-if="data.flowVersion !== 1" type="warning" :message="flowWarning" />
      <FlowBinding v-if="bindingCurrent()" :opening="data" :current="bindingCurrent" @close="binding = undefined"
        @saved="saved" @denied="emit('denied')" />
      <h3>{{ $ui('职位说明 ·') }} {{ current ? 'v' + current.revisionNo : $ui('未维护') }}</h3>
      <div class="detail-actions">
        <a-button v-if="writable" @click="editing = capture()">{{ current ? $ui('修订 JD') : $ui('填写 JD') }}</a-button>
        <a-select v-if="history?.length" v-model:value="comparing" :options="history" :aria-label="$ui('历史版本')"
          allow-clear :placeholder="$ui('选择历史版本对比')" style="width: 225px" />
      </div>
      <a-row v-if="current" :gutter="16">
        <a-col :xs="24" :sm="older ? 12 : 24">
          <h4>{{ $ui('当前 v') }}{{ current.revisionNo }} · {{ uiDateTime(current.effectiveAt) }}</h4>
          <span v-if="current.templateId">{{ $ui('来源模板 #') }}{{ current.templateId }} · v{{ current.templateRevisionNo }}</span>
          <JdContent :body="current" />
        </a-col>
        <a-col v-if="older" :xs="24" :sm="12"><h4>{{ $ui('历史 v') }}{{ older.revisionNo }}</h4><JdContent :body="older" /></a-col>
      </a-row>
      <JdDialog v-if="authorized()" :company="company" :target="{ opening: data }" :current="authorized"
        @saved="saved" @denied="emit('denied')" @close="editing = undefined" />
      <template v-if="data.periods?.length">
        <h3>{{ $ui('开放轮次记录（北京时间）') }}</h3>
        <p v-for="period in data.periods" :key="period.periodId">
          {{ $ui('第') }} {{ period.periodNo }} {{ $ui('轮 · #') }}{{ period.periodId }} · {{ displayTime(period.openedAt) }} {{ $ui('至') }}
          {{ period.closedAt ? displayTime(period.closedAt) : $ui('现在') }}
          <span v-if="period.closedAt && period.closedBy && hasWebPermission('opening:close') && data.allowedActions?.includes('OPENING_CLOSE')"> {{ $ui('· 关岗人 #') }}{{ period.closedBy }}</span>
        </p>
      </template>
      <h3>{{ $ui('开放时间线（北京时间）') }}</h3>
      <a-timeline>
        <a-timeline-item v-for="(event, index) in [...(data.timeline || [])].reverse()" :key="index">
          {{ displayTime(event.completedAt) }} · {{ $ui(eventLabels[event.command]) || $ui('职位变更') }}
          <span v-if="event.afterStatus && statusLabels[event.afterStatus]">
            {{ event.beforeStatus && $ui(statusLabels[event.beforeStatus]) ? $ui(statusLabels[event.beforeStatus]) + ' → ' : '' }}{{ $ui(statusLabels[event.afterStatus]) }}
          </span>
        </a-timeline-item>
        <a-timeline-item v-if="!data.timeline?.some(item => item.command === 'CREATE')">{{ $ui('首次开放 ·') }} {{ displayTime(data.openedAt) }}</a-timeline-item>
      </a-timeline>
    </template>
  </a-drawer>
</template>

<style scoped lang="less">
  .detail-actions {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
    margin-bottom: 12px;
  }
  h3 { margin: 24px 0 12px; color: inherit; font-weight: 600; }
  :deep(.ant-descriptions-item-content), :deep(.ant-descriptions-title) { overflow-wrap: anywhere; }
</style>
