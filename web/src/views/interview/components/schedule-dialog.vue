<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import { vFocusError } from '/@/directives/focus-error-directive';
  import StaffPicker from '/@/views/recruiting/components/staff-picker.vue';
  import { computed, reactive, shallowRef, watch } from 'vue';
  import { displayStage } from '/@/utils/application-stage-utils';
  import { applicationApi } from '/@/api/application/application-api';
  import { interviewApi } from '/@/api/interview/interview-api';
  import { openingApi } from '/@/api/opening/opening-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { positiveId, requestId } from '/@/utils/recruiting-id-utils';
  import type { InterviewAccess } from '../interview-policy';
  import { scheduleBody } from '../schedule-policy';
  import { useInterviewSubmit, type SubmitEvents } from '../use-interview-submit';

  import type { WorkItem } from '/@/types/workspace/workspace-types';

  const props = defineProps<{ companyId: number; access: InterviewAccess; focus?: WorkItem }>();
  const emit = defineEmits<SubmitEvents>();
  const jobPage = shallowRef(1);
  const cardPage = shallowRef(1);
  const jobId = shallowRef<number>();
  const applicationId = shallowRef<number>();
  const alternatives = shallowRef('');
  const roundNo = shallowRef(props.focus?.roundNo ?? 1);
  const additional = shallowRef<string[]>([]);
  const observers = shallowRef<string[]>([]);
  const interviewer = shallowRef('');
  const peerSharing = shallowRef(false);
  const draft = reactive({ startLocal: '', endLocal: '', zoneId: 'Asia/Shanghai', startOffset: '', endOffset: '', location: '' });
  const { data: jobs, loading: jobLoading, ready: jobReady, refresh: reloadJobs } = useAuthorizedQuery(
    () => jobPage.value, async pageNum => {
      if (props.focus) {
        const job = props.focus.openingId && (await openingApi.detail(props.focus.openingId)).data;
        return { list: job && job.openingId === props.focus.openingId ? [job] : [], total: job ? 1 : 0 };
      }
      return (await openingApi.queryPage({ companyId: props.companyId, pageNum, pageSize: 10 })).data;
    }
  );
  const options = computed(() => (jobs.value?.list ?? []).filter(props.access.owns).map(row => ({
    label: row.title + ' · #' + row.openingId, value: row.openingId, departmentId: row.departmentId,
  })));
  const job = computed(() => options.value.find(o => o.value === jobId.value) ?? options.value[0]);
  watch(job, () => {
    cardPage.value = 1;
    applicationId.value = undefined;
  }, { flush: 'sync' });
  const key = computed(() => job.value ? { openingId: job.value.value, pageNum: cardPage.value, pageSize: 10 } : null);
  const { data: cards, loading: cardLoading, ready: cardReady, refresh: reloadCards } = useAuthorizedQuery(() => key.value,
    async body => (await applicationApi.queryPage({ ...body, capability: 'SCHEDULE', applicationId: props.focus?.applicationId })).data
  );
  const eligible = computed(() => (cards.value?.list ?? [])
    .filter(row => !row.closedPeriod && !row.paused && row.openingId === job.value?.value && row.flowVersion > 0 && row.visitId && row.visitId > 0)
    .filter(row => !props.focus || (row.applicationId === props.focus.applicationId && row.visitId === props.focus.visitId))
    .map(row => ({ ...row, eligibleFor: 'SCHEDULE' as const })));
  const candidates = computed(() => eligible.value.map(row => ({
    label: row.name + ui(' · 应聘 #') + row.applicationId + ' · v' + row.flowVersion + ' · ' + ui(displayStage(row)), value: row.applicationId,
  })));
  const selected = computed(() => eligible.value.find(row => row.applicationId === applicationId.value) ?? eligible.value[0]);
  const { locked, sending, retry, problem, save } = useInterviewSubmit(() => {
    if (!job.value || !selected.value) return '请选择可约面的应聘';
    if (!Number.isSafeInteger(roundNo.value) || roundNo.value < 1) return '请刷新并选择下一轮次';
    const employeeId = positiveId(interviewer.value);
    if (!employeeId) return '请填写已获准的面试官';
    const body = scheduleBody(draft, selected.value, job.value.value, employeeId, requestId());
    if (typeof body === 'string') return body;
    const slots = alternatives.value.split(/\r?\n/).map(value => value.trim()).filter(Boolean);
    const people = [interviewer.value, ...additional.value, ...observers.value];
    if (new Set(people).size !== people.length) return '参与人重复';
    const request = { ...body, peerSharing: peerSharing.value, roundNo: roundNo.value, additionalScorers: additional.value.map(Number),
      observers: observers.value.map(Number), alternatives: slots };
    return () => interviewApi.schedule(request);
  }, () => props.access.schedule, emit);
</script>

<template>
  <a-modal open :title="$ui('安排线下面试')" :width="660" :mask-closable="false" :closable="!sending" :keyboard="!sending"
    :confirm-loading="sending" :cancel-button-props="{ disabled: sending }" :ok-text="retry ? '按原请求重试' : '确认安排'"
    @cancel="emit('close')" @ok="save">
    <p>{{ $ui('同一阶段的面试从第一轮开始依次安排。请填写面试地点的当地时间。') }}</p>
    <a-form layout="vertical" :disabled="locked" autocomplete="off" @submit.prevent>
      <div class="pair">
        <a-form-item :label="$ui('负责职位')" required>
          <a-select :loading="jobLoading" :options="options" :value="job?.value" :placeholder="$ui('本页暂无可排期职位')"
            :aria-label="$ui('负责职位')" @change="(id: number) => jobId = id" />
          <a-button v-if="!jobLoading && !jobReady" type="link" @click="reloadJobs">{{ $ui('重新加载职位') }}</a-button>
          <a-pagination v-model:current="jobPage" simple hide-on-single-page :disabled="locked" :total="jobs?.total" :page-size="10" />
        </a-form-item>
        <a-form-item :label="$ui('可约面应聘')" required :extra="selected ? $ui('流程 v') + selected.flowVersion + $ui(' · 访问 #') + selected.visitId : undefined">
          <a-select :loading="cardLoading" :options="candidates" :value="selected?.applicationId" :placeholder="$ui('本页暂无可约面应聘')"
            :aria-label="$ui('可约面应聘')" @change="(id: number) => applicationId = id" />
          <a-button v-if="job && !cardLoading && !cardReady" type="link" @click="reloadCards">{{ $ui('重新加载应聘') }}</a-button>
          <a-pagination v-model:current="cardPage" simple hide-on-single-page :disabled="locked" :total="cards?.total" :page-size="10" />
        </a-form-item>
        <a-form-item :label="$ui('面试官')" required>
          <StaffPicker v-model:value="interviewer" purpose="schedule" :company-id="companyId" :department-id="job?.departmentId" />
        </a-form-item>
        <a-form-item :label="$ui('面试轮次')" required>
          <a-input-number v-model:value="roundNo" :min="1" :precision="0" />
        </a-form-item>
        <a-checkbox v-model:checked="peerSharing">{{ $ui('必评齐备后允许同场评分人互看共享评语') }}</a-checkbox>
        <a-form-item :label="$ui('其他评分人')">
          <StaffPicker v-model:members="additional" purpose="schedule" :company-id="companyId" :department-id="job?.departmentId" />
        </a-form-item>
        <a-form-item :label="$ui('旁听者')">
          <StaffPicker v-model:members="observers" purpose="schedule" :company-id="companyId" :department-id="job?.departmentId" />
        </a-form-item>
        <a-form-item :label="$ui('面试地点')" required>
          <a-input v-model:value="draft.location" :placeholder="$ui('面试地点')" :maxlength="120" />
        </a-form-item>
        <a-form-item :label="$ui('开始时间')" required>
          <a-input v-model:value="draft.startLocal" :placeholder="$ui('开始时间')" :maxlength="19" />
        </a-form-item>
        <a-form-item :label="$ui('备选开始时间')" :extra="$ui('每行一个，如 2030-09-01T14:00:00。沿用面试时区和时长，留空则固定排期。')">
          <a-textarea v-model:value="alternatives" :rows="3" />
        </a-form-item>
        <a-form-item :label="$ui('结束时间')" required>
          <a-input v-model:value="draft.endLocal" :placeholder="$ui('结束时间')" :maxlength="19" />
        </a-form-item>
      </div>
      <a-form-item :label="$ui('当地时区（IANA）')" required>
        <a-input v-model:value="draft.zoneId" :placeholder="$ui('例如 Asia/Shanghai')" />
      </a-form-item>
      <p>{{ $ui('夏令时结束时，同一时间可能出现两次。遇到这种情况，请填写对应的 UTC 偏移。') }}</p>
      <div class="pair">
        <a-form-item :label="$ui('开始偏移')"><a-input v-model:value="draft.startOffset" :placeholder="$ui('例如 -04:00')" :maxlength="6" /></a-form-item>
        <a-form-item :label="$ui('结束偏移')"><a-input v-model:value="draft.endOffset" :placeholder="$ui('例如 -05:00')" :maxlength="6" /></a-form-item>
      </div>
    </a-form>
    <a-alert v-if="problem" v-focus-error="problem" type="warning" show-icon :message="$ui(problem)" />
  </a-modal>
</template>

<style scoped lang="less">
  .pair { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0 16px; }
  :deep(.ant-form-item) { margin-bottom: 14px; }
  @media (max-width: 580px) { .pair { grid-template-columns: minmax(0, 1fr); } }
</style>
