<script setup lang="ts">
  import FormFields from '/@/components/application/form-fields.vue';
  import { useI18n } from 'vue-i18n';
  import { ui } from '/@/i18n/ui';
  import { computed, shallowRef, watch } from 'vue';
  import { message } from 'ant-design-vue';
  import { interviewApi } from '/@/api/interview/interview-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { displayTime } from '/@/utils/application-stage-utils';
  import type { Interview, InterviewReceipt } from '/@/types/interview/interview-types';
  import { canAttend, canCorrect, canEvaluate, reviewer, reviewStatusLabel, type InterviewAccess } from '../interview-policy';
  import { displaySlotTime } from '../schedule-policy';
  import ScheduleDialog from './schedule-dialog.vue';
  import ArrangementDialog from './arrangement-dialog.vue';
  import ReviewSummaryModal from './review-summary-modal.vue';
  import ResultDialog from './result-dialog.vue';
  import InvitationPreview from './invitation-preview.vue';
  import InvitationHistory from './invitation-history.vue';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { changeMeetings, eligibleMeeting } from '../invitation-policy';

  const { locale } = useI18n();
  const props = defineProps<{ companyId: number; access: InterviewAccess; read: boolean; schedule: boolean; result: boolean; interviewId?: number }>();
  const emit = defineEmits<{ denied: [] }>();
  const page = shallowRef(1);
  const range = shallowRef<[string, string]>();
  const scheduleOpen = shallowRef(false);
  const arrangement = shallowRef<Interview>();
  const summaryId = shallowRef<number>();
  const target = shallowRef<Interview>();
  const key = computed(() => {
    if (!props.read) return null;
    const dates = range.value;
    const window = dates?.length === 2 ? {
      from: new Date(dates[0] + 'T00:00:00+08:00').toISOString(),
      to: new Date(Date.parse(dates[1] + 'T00:00:00+08:00') + 86400000).toISOString(),
    } : {};
    return { companyId: props.companyId, interviewId: props.interviewId, pageNum: page.value, pageSize: 10, ...window };
  });
  const { data, loading, ready, refresh } = useAuthorizedQuery(() => key.value, async body =>
    (await interviewApi.queryPage(body)).data
  );
  const invite = computed(() => !props.interviewId && props.read && props.access.schedule &&
    hasWebPermission('interview:schedule') && hasWebPermission('interview:invite'));
  const selected = shallowRef<number[]>([]);
  const preview = shallowRef(false);
  const history = shallowRef<{ batchId?: number }>();
  const eligible = computed(() => (data.value?.list ?? []).filter(eligibleMeeting));
  const checked = computed(() => eligible.value.filter(row => selected.value.includes(row.interviewId)));
  function select(rows: Interview[], enabled: boolean) {
    if (!invite.value || !ready.value) return;
    const next = changeMeetings(selected.value, rows, enabled);
    if (next) selected.value = next;
    else message.warning(ui('每批最多选择 100 场面试'));
  }
  function resetInvitation() {
    selected.value = [];
    preview.value = false;
    history.value = undefined;
  }
  function invitationDenied() {
    resetInvitation();
    emit('denied');
  }
  watch([invite, range], resetInvitation, { flush: 'sync' });
  const summaryRow = computed(() => ready.value && props.read
    ? data.value?.list.find(row => row.interviewId === summaryId.value && row.canReadSummary) : undefined);
  watch(key, () => { summaryId.value = undefined; }, { flush: 'sync' });
  const labels = { CANCELLED: '已取消', INVITED: '待候选人选时', PENDING: '待登记', PRESENT: '已出席', ABSENT: '缺席' };
  const status = (row: Interview) => labels[row.attendance];
  watch([key, () => props.result], () => { target.value = undefined; }, { flush: 'sync' });

  function close() {
    target.value = undefined;
    scheduleOpen.value = false;
  }
  function saved(receipt: InterviewReceipt) {
    message.success(ui('面试 #') + receipt.interviewId + ' · ' + ui(' 已保存').trim());
    close();
    refresh();
  }
  function conflict() {
    message.warning(ui('操作未完成，正在刷新日程。请核对当前阶段访问和面试状态。'));
    close();
    refresh();
  }
</script>

<template>
  <div v-if="!interviewId" class="ats-list-toolbar">
    <template v-if="read">
      <span>{{ $ui('开始日期（北京）') }}</span>
      <a-range-picker v-model:value="range" value-format="YYYY-MM-DD" @change="page = 1" />
    </template>
    <a-button v-if="schedule" type="primary" @click="scheduleOpen = true">
      <template #icon><PlusOutlined /></template>{{ $ui('安排面试') }}
    </a-button>
    <template v-if="invite">
      <a-button :disabled="!selected.length || !ready" @click="preview = true">{{ $ui('批量邀约') }} · {{ selected.length }}</a-button>
      <a-button v-if="selected.length" type="link" @click="selected = []">{{ $ui('清空选择') }}</a-button>
      <a-button @click="history = {}">{{ $ui('我的邀约批次') }}</a-button>
    </template>
  </div>
  <a-alert v-if="!read" show-icon :message="$ui('查看面试日程需要单独授权。')" />
  <a-result v-else-if="!ready && !loading" status="warning" :title="$ui('日程加载失败')">
    <template #extra><a-button @click="refresh">{{ $ui('重试') }}</a-button></template>
  </a-result>
  <template v-else>
    <a-table class="agenda" row-key="participationId" :pagination="false" :loading="loading" :data-source="data?.list ?? []"
      :scroll="{ x: invite ? 1050 : 990 }" :locale="{ emptyText: $ui('当前范围内暂无面试日程') }">
      <a-table-column v-if="invite" key="invitation" :width="56">
        <template #title>
          <a-checkbox :aria-label="$ui('选择本页可邀约场次')" :checked="!!eligible.length && checked.length === eligible.length"
            :disabled="!eligible.length" :indeterminate="!!checked.length && checked.length < eligible.length"
            @change="select(eligible, $event.target.checked)" />
        </template>
        <template #default="{ record }">
          <a-checkbox :aria-label="$ui('面试 #') + record.interviewId" :disabled="!eligibleMeeting(record)"
            :checked="selected.includes(record.interviewId)" @change="select([record], $event.target.checked)" />
        </template>
      </a-table-column>
      <a-table-column :title="$ui('计划时间（当地）')" key="time" :width="225">
        <template #default="{ record }">
          <strong>{{ displaySlotTime(record.startsAt, record.zoneId, locale) }}</strong>
          <div>{{ $ui('至') }} {{ displaySlotTime(record.endsAt, record.zoneId, locale) }}</div>
          <small>{{ record.zoneId }}</small>
        </template>
      </a-table-column>
      <a-table-column :title="$ui('面试安排')" key="location" :width="200">
        <template #default="{ record }">
          <strong>{{ record.candidateName || $ui('候选人') }} · {{ record.openingTitle || $ui('职位') }}</strong>
          <div>{{ $ui('面试轮次') }} {{ record.roundNo }} · {{ record.location }}</div>
          <div>{{ $ui('面试 #') }}{{ record.interviewId }} {{ $ui('· 职位 #') }}{{ record.openingId }}</div>
          <small>{{ $ui('应聘 #') }}{{ record.applicationId }} {{ $ui('· 流程 v') }}{{ record.flowVersion }}</small>
          <div>{{ $ui('访问 #') }}{{ record.visitId }}</div>
          <a-tag v-if="record.issuedVisit">{{ $ui('发放前场次') }}</a-tag>
          <a-tag v-else-if="!record.currentVisit && !record.issuedVisit">{{ $ui('历史场次 · 只读') }}</a-tag>
        </template>
      </a-table-column>
      <a-table-column :title="$ui('面试官')" key="interviewerEmployeeId" :width="120">
        <template #default="{ record }"><a-tag v-if="record.participantRole === 'OBSERVER'">{{ $ui('旁听者') }}</a-tag>{{ record.interviewerName || $ui('员工') }}{{ reviewer(access, record) ? $ui('（本人）') : '' }} #{{ record.interviewerEmployeeId }}</template>
      </a-table-column>
      <a-table-column :title="$ui('出席情况')" key="attendance" :width="180">
        <template #default="{ record }">
          <a-tag :color="record.attendance === 'PRESENT' ? 'success' : record.attendance === 'ABSENT' ? 'warning' : 'default'">{{ $ui(status(record)) }}</a-tag>
          <div v-if="record.actualAt"><small>{{ displayTime(record.actualAt) }}{{ $ui('（北京）') }}</small></div>
        </template>
      </a-table-column>
      <a-table-column :title="$ui('评价')" key="evaluation">
        <template #default="{ record }">
          <span>{{ $ui(reviewStatusLabel(access.employeeId, record)) }}</span>
          <details v-if="record.interviewerEmployeeId === access.employeeId && record.questionnaire && record.formAnswers">
            <summary>{{ $ui('私密面评') }} · v{{ record.questionnaire.revision }}</summary>
            <FormFields readonly :definition="record.questionnaire.definition" :model-value="record.formAnswers" />
          </details>
          <a-button v-if="record.canReadSummary" type="link" size="small" @click="summaryId = record.interviewId">{{ $ui('面评汇总') }}</a-button>
        </template>
      </a-table-column>
      <a-table-column v-if="schedule || result" :title="$ui('操作')" key="action" :width="115">
        <template #default="{ record }">
          <a-button v-if="schedule && record.canManage" type="link" @click="arrangement = record">{{ $ui('调整面试') }}</a-button>
          <a-button v-if="result && canAttend(access, record)" type="link" size="small" @click="target = record">{{ record.issuedVisit ? $ui('补录出席') : $ui('登记出席') }}</a-button>
          <a-button v-else-if="result && canCorrect(access, record)" type="link" size="small" @click="target = record">{{ $ui('更正评价') }}</a-button>
          <a-button v-else-if="result && canEvaluate(access, record)" type="link" size="small" @click="target = record">{{ record.draft ? $ui('继续草稿') : record.issuedVisit ? $ui('补录评价') : $ui('填写评价') }}</a-button>
          <span v-else-if="!record.currentVisit && !record.issuedVisit">{{ $ui('原访问已结束') }}</span>
          <span v-else>—</span>
        </template>
      </a-table-column>
    </a-table>
    <a-pagination v-if="ready" v-model:current="page" :total="data?.total" :page-size="10" :show-size-changer="false"
      :show-total="(n: number) => $t('list.total', { count: n })" class="pager" />
  </template>
  <InvitationPreview v-if="invite && preview" :company-id="companyId" :interview-ids="selected"
    @close="preview = false" @denied="invitationDenied" @conflict="resetInvitation(); conflict()"
    @saved="batch => { resetInvitation(); history = { batchId: batch.batchId }; }" />
  <InvitationHistory v-if="invite && history" :company-id="companyId" :initial-batch-id="history.batchId"
    @close="history = undefined" @denied="invitationDenied" />
  <ReviewSummaryModal v-if="summaryRow" :key="summaryRow.interviewId" :row="summaryRow" :employee-id="access.employeeId"
    @close="summaryId = undefined" @denied="summaryId = undefined; refresh()" />
  <ArrangementDialog v-if="schedule && arrangement" :row="arrangement"
    @close="arrangement = undefined" @refresh="refresh" />
  <ScheduleDialog v-if="scheduleOpen && schedule" :company-id="companyId" :access="access"
    @close="close" @saved="saved" @conflict="conflict" @denied="emit('denied')" />
  <ResultDialog v-if="target && ready && result" :row="target" :access="access"
    @close="close" @saved="saved" @conflict="conflict" @denied="emit('denied')" />
</template>

<style scoped lang="less">
  @media (max-width: 640px) {
    .agenda :deep(.ant-table-content table) { width: 100% !important; min-width: 0 !important; table-layout: fixed; }
    .agenda :deep(colgroup) { display: none; }
    .agenda :deep(thead) { position: absolute; clip-path: inset(50%); width: 1px; height: 1px; overflow: hidden; }
    .agenda :deep(tr.ant-table-row) { display: grid; grid-template-columns: minmax(0, 1fr); padding-block: 12px; border-bottom: 1px solid #8884; }
    .agenda :deep(tr.ant-table-row > td) { display: block; padding: 4px 0; border: 0; overflow-wrap: anywhere; }
    .agenda :deep(.ant-btn) { min-height: 40px; padding-inline: 0; }
    .ats-list-toolbar :deep(.ant-picker) { min-width: 0; max-width: 100%; }
  }
  .pager { margin-top: 16px; text-align: right; }
  small { opacity: .75; font-size: 12px; }
  strong { overflow-wrap: anywhere; }
</style>
