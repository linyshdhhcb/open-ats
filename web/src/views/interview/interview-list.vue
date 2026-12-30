<script setup lang="ts">
  import { computed, onActivated, onDeactivated, shallowRef, watch } from 'vue';
  import { assignmentApi } from '/@/api/recruiting/assignment-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { useUserStore } from '/@/store/auth/user-store';
  import { interviewAccess } from './interview-policy';
  import InterviewAgenda from './components/interview-agenda.vue';
  import ScheduleDialog from './components/schedule-dialog.vue';
  import WorkTargetStatus from '/@/components/workspace/work-target-status.vue';
  import { useWorkTarget } from '/@/composables/use-work-target';

  const user = useUserStore();
  const { linked, focus, loading: locating, clear, refresh: locate } = useWorkTarget('/interview');
  const active = shallowRef(true);
  onActivated(() => { active.value = true; });
  onDeactivated(() => { active.value = false; });
  const read = computed(() => hasWebPermission('interview:query'));
  const schedule = computed(() => hasWebPermission('interview:schedule') &&
    hasWebPermission('opening:query') && hasWebPermission('application:board'));
  const result = computed(() => hasWebPermission('interview:result'));
  const companyId = shallowRef<number>();
  const { data, loading, ready, refresh } = useAuthorizedQuery(
    () => active.value && (read.value || schedule.value) ? user.employeeId : null,
    async () => (await assignmentApi.context()).data
  );
  const companies = computed(() => (data.value?.companies ?? []).map(company => ({
    value: company.companyId, label: company.companyName, access: interviewAccess(company, user.employeeId),
  })).filter(item => item.access.schedule || (item.access.review && read.value)));
  const selected = computed(() => linked.value
    ? companies.value.find(c => c.value === focus.value?.companyId)
    : companies.value.find(c => c.value === companyId.value) ?? companies.value[0]);
  const available = computed(() => !!selected.value && !!focus.value &&
    (focus.value.interviewId ? read.value : schedule.value && selected.value.access.schedule && !!focus.value.applicationId));
  watch(() => user.token, () => { companyId.value = undefined; }, { flush: 'sync' });
</script>

<template>
  <a-card v-if="active">
    <header>
      <div>
        <h2>{{ $ui('线下面试') }}</h2>
        <span>{{ $ui('日程按开始时间排序，计划时间以面试地点所在时区为准。') }}</span>
      </div>
      <a-space v-if="!linked" wrap>
        <a-select v-if="selected" class="company" :aria-label="$ui('选择公司')" :options="companies" :value="selected.value"
          @change="(id: number) => companyId = id" />
        <a-button :loading="loading" @click="refresh"><template #icon><ReloadOutlined /></template>{{ $ui('刷新') }}</a-button>
      </a-space>
    </header>
    <template v-if="linked">
      <WorkTargetStatus :loading="locating || loading" :available="available" @clear="clear" />
      <template v-if="available && focus && selected">
        <InterviewAgenda v-if="focus.interviewId" :key="focus.itemKey" :company-id="focus.companyId"
          :access="selected.access" :read="read" :schedule="schedule && selected.access.schedule" :result="result"
          :interview-id="focus.interviewId" @denied="locate" />
        <ScheduleDialog v-else :key="focus.itemKey" :company-id="focus.companyId" :access="selected.access" :focus="focus"
          @close="clear" @saved="clear" @conflict="locate" @denied="locate" />
      </template>
    </template>
    <a-result v-else-if="!read && !schedule" status="403" :title="$ui('无权管理线下面试')" />
    <a-spin v-else-if="loading" />
    <a-result v-else-if="!ready" status="warning" :title="$ui('面试分工加载失败')">
      <template #extra><a-button @click="refresh">{{ $ui('重新加载') }}</a-button></template>
    </a-result>
    <InterviewAgenda v-else-if="selected" :key="selected.value" :company-id="selected.value" :access="selected.access"
      :read="read" :schedule="schedule && selected.access.schedule" :result="result" @denied="refresh" />
    <a-empty v-else :description="$ui('暂无有效的排期或面试官分工')" />
  </a-card>
</template>

<style scoped lang="less">
  header { display: flex; flex-wrap: wrap; gap: 12px; align-items: center; justify-content: space-between; margin-bottom: 20px; }
  h2 { margin: 0 0 4px; font-size: 20px; color: inherit; font-weight: 600; }
  header span { opacity: .7; }
  .company { width: 210px; }
</style>
