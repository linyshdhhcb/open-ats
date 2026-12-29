<script setup lang="ts">
  import { computed, onActivated, onDeactivated, shallowRef, watch } from 'vue';
  import { assignmentApi } from '/@/api/recruiting/assignment-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { useUserStore } from '/@/store/auth/user-store';
  import ResumeWorkspace from './components/resume-workspace.vue';

  const user = useUserStore();
  const active = shallowRef(true);
  onActivated(() => { active.value = true; });
  onDeactivated(() => { active.value = false; });
  const query = computed(() => hasWebPermission('application:query'));
  const write = computed(() => hasWebPermission('application:register'));
  const enabled = computed(() => hasWebPermission('opening:query') && (query.value || write.value));
  const { data, loading, ready, refresh } = useAuthorizedQuery(
    () => active.value && enabled.value ? user.employeeId : null,
    async () => (await assignmentApi.context()).data
  );
  const companies = computed(() => (data.value?.companies ?? []).filter(company => company.assignments.some(grant =>
    grant.companyId === company.companyId && grant.employeeId === user.employeeId && grant.status === 'ACTIVE' &&
    grant.roleCode === 'R04' && grant.actions.includes('OPENING_READ') && (
      (write.value && grant.actions.includes('APPLICATION_REGISTER')) ||
      (query.value && grant.actions.includes('APPLICATION_READ') && grant.actions.includes('RESUME_READ'))
    )
  )));
  const options = computed(() => companies.value.map(c => ({ value: c.companyId, label: c.companyName })));
  const companyId = shallowRef<number>();
  const selected = computed(() => companies.value.find(c => c.companyId === companyId.value) ?? companies.value[0]);
  watch(() => user.token, () => { companyId.value = undefined; }, { flush: 'sync' });
</script>

<template>
  <a-card v-if="active">
    <header>
      <div>
        <h2>{{ $ui('应聘简历') }}</h2>
        <span>{{ $ui('按负责职位查看简历，登记已确认投递意向的应聘。') }}</span>
      </div>
      <a-space wrap>
        <a-select v-if="selected" :aria-label="$ui('选择公司')" class="company" :options="options" :value="selected.companyId"
          @change="(id: number) => companyId = id" />
        <a-button :loading="loading" @click="refresh"><template #icon><ReloadOutlined /></template>{{ $ui('刷新') }}</a-button>
      </a-space>
    </header>
    <a-result v-if="!enabled" status="403" :title="$ui('缺少职位查看或应聘管理权限')" />
    <a-spin v-else-if="loading" />
    <a-result v-else-if="!ready" status="warning" :title="$ui('招聘范围加载失败')">
      <template #extra><a-button @click="refresh">{{ $ui('重新加载') }}</a-button></template>
    </a-result>
    <ResumeWorkspace v-else-if="selected" :key="selected.companyId" :company="selected" :query="query" :write="write" @denied="refresh" />
    <a-empty v-else :description="$ui('暂无有效的应聘分工，请联系招聘管理员')" />
  </a-card>
</template>

<style scoped lang="less">
  header { display: flex; align-items: center; justify-content: space-between; gap: 16px; flex-wrap: wrap; margin-bottom: 24px; }
  h2 { color: inherit; margin: 0 0 4px; font-size: 20px; font-weight: 600; }
  header span { opacity: .7; }
  .company { width: 210px; }
</style>
