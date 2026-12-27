<script setup lang="ts">
  import StaffPicker from '/@/views/recruiting/components/staff-picker.vue';
  import { computed, reactive, shallowRef, watch } from 'vue';
  import { applicationApi } from '/@/api/application/application-api';
  import { interviewApi } from '/@/api/interview/interview-api';
  import { openingApi } from '/@/api/opening/opening-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { positiveId, requestId } from '/@/utils/recruiting-id-utils';
  import type { InterviewAccess } from '../interview-policy';
  import { scheduleBody } from '../schedule-policy';
  import { useInterviewSubmit, type SubmitEvents } from '../use-interview-submit';

  const props = defineProps<{ companyId: number; access: InterviewAccess }>();
  const emit = defineEmits<SubmitEvents>();
  const jobPage = shallowRef(1);
  const cardPage = shallowRef(1);
  const jobId = shallowRef<number>();
  const applicationId = shallowRef<number>();
  const interviewer = shallowRef('');
  const draft = reactive({ startLocal: '', endLocal: '', zoneId: 'Asia/Shanghai', startOffset: '', endOffset: '', location: '' });
  const { data: jobs, loading: jobLoading, ready: jobReady, refresh: reloadJobs } = useAuthorizedQuery(
    () => jobPage.value, async pageNum =>
      (await openingApi.queryPage({ companyId: props.companyId, pageNum, pageSize: 10 })).data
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
    async body => (await applicationApi.queryPage({ ...body, stage: 'INTERVIEW' })).data
  );
  const eligible = computed(() => (cards.value?.list ?? []).filter(row => row.openingId === job.value?.value && row.stage === 'INTERVIEW'));
  const candidates = computed(() => eligible.value.map(row => ({
    label: row.name + ' · 应聘 #' + row.applicationId, value: row.applicationId,
  })));
  const selected = computed(() => eligible.value.find(row => row.applicationId === applicationId.value) ?? eligible.value[0]);
  const { locked, sending, retry, problem, save } = useInterviewSubmit(() => {
    if (!job.value || !selected.value) return '请选择面试阶段的应聘';
    const employeeId = positiveId(interviewer.value);
    if (!employeeId) return '请填写已获准的面试官';
    const body = scheduleBody(draft, selected.value, job.value.value, employeeId, requestId());
    return typeof body === 'string' ? body : () => interviewApi.schedule(body);
  }, () => props.access.schedule, emit);
</script>

<template>
  <a-modal open title="安排线下面试" :width="660" :mask-closable="false" :closable="!sending" :keyboard="!sending"
    :confirm-loading="sending" :cancel-button-props="{ disabled: sending }" :ok-text="retry ? '按原请求重试' : '确认安排'"
    @cancel="emit('close')" @ok="save">
    <p>每条应聘仅可安排一次。填写面试地点的当地时间，例如 2026-03-20 09:30:00。</p>
    <a-form layout="vertical" :disabled="locked" autocomplete="off" @submit.prevent>
      <div class="pair">
        <a-form-item label="负责职位" required>
          <a-select :loading="jobLoading" :options="options" :value="job?.value" placeholder="本页暂无可排期职位"
            aria-label="负责职位" @change="(id: number) => jobId = id" />
          <a-button v-if="!jobLoading && !jobReady" type="link" @click="reloadJobs">重新加载职位</a-button>
          <a-pagination v-model:current="jobPage" simple hide-on-single-page :disabled="locked" :total="jobs?.total" :page-size="10" />
        </a-form-item>
        <a-form-item label="面试阶段应聘" required>
          <a-select :loading="cardLoading" :options="candidates" :value="selected?.applicationId" placeholder="本页暂无面试阶段应聘"
            aria-label="面试阶段应聘" @change="(id: number) => applicationId = id" />
          <a-button v-if="job && !cardLoading && !cardReady" type="link" @click="reloadCards">重新加载应聘</a-button>
          <a-pagination v-model:current="cardPage" simple hide-on-single-page :disabled="locked" :total="cards?.total" :page-size="10" />
        </a-form-item>
        <a-form-item label="面试官" required>
          <StaffPicker v-model:value="interviewer" purpose="schedule" :company-id="companyId" :department-id="job?.departmentId" />
        </a-form-item>
        <a-form-item label="面试地点" required>
          <a-input v-model:value="draft.location" placeholder="面试地点" :maxlength="120" />
        </a-form-item>
        <a-form-item label="开始时间" required>
          <a-input v-model:value="draft.startLocal" placeholder="开始时间" :maxlength="19" />
        </a-form-item>
        <a-form-item label="结束时间" required>
          <a-input v-model:value="draft.endLocal" placeholder="结束时间" :maxlength="19" />
        </a-form-item>
      </div>
      <a-form-item label="当地时区（IANA）" required>
        <a-input v-model:value="draft.zoneId" placeholder="例如 Asia/Shanghai" />
      </a-form-item>
      <p>夏令时结束时，同一时间可能出现两次。遇到这种情况，请填写对应的 UTC 偏移。</p>
      <div class="pair">
        <a-form-item label="开始偏移"><a-input v-model:value="draft.startOffset" placeholder="例如 -04:00" :maxlength="6" /></a-form-item>
        <a-form-item label="结束偏移"><a-input v-model:value="draft.endOffset" placeholder="例如 -05:00" :maxlength="6" /></a-form-item>
      </div>
    </a-form>
    <a-alert v-if="problem" type="warning" show-icon :message="problem" />
  </a-modal>
</template>

<style scoped lang="less">
  .pair { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0 16px; }
  :deep(.ant-form-item) { margin-bottom: 14px; }
  @media (max-width: 580px) { .pair { grid-template-columns: minmax(0, 1fr); } }
</style>
