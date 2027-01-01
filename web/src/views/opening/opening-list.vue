<script setup lang="ts">
  import TeamHub from '/@/views/opening/components/team-hub.vue';
  import { computed, onActivated, onDeactivated, shallowRef, watch } from 'vue';
  import { useUserStore } from '/@/store/auth/user-store';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { assignmentApi } from '/@/api/recruiting/assignment-api';
  import { allowedDepartments } from './opening-policy';
  import { canManage, flowLibraryAccess } from '../recruiting/assignment-policy';
  import type { RecruitingCompany } from '/@/types/recruiting/assignment-types';
  import FlowLibrary from '../application/components/flow-library.vue';
  import OfferLibrary from '../offer/components/offer-library.vue';
  const offers = shallowRef(false);
  import JdLibrary from './components/jd-library.vue';
  import OpeningWorkspace from './components/opening-workspace.vue';

  const user = useUserStore();
  const active = shallowRef(true);
  onActivated(() => { active.value = true; });
  onDeactivated(() => { active.value = false; });

  const read = computed(() => hasWebPermission('opening:query'));
  const create = computed(() => hasWebPermission('opening:create'));
  const templates = computed(() => hasWebPermission('opening:templateQuery'));
  const flows = computed(() => hasWebPermission('application:flowRead'));
  const flowLibrary = shallowRef(false);
  function flowAccess(company: RecruitingCompany) {
    return flowLibraryAccess(company, user.employeeId, flows.value);
  }
  const library = shallowRef(false);
  function libraryAccess(company: RecruitingCompany) {
    return templates.value && canManage(company, user.employeeId) && company.configActions?.includes('TEMPLATE_QUERY');
  }
  function jobAccess(company: RecruitingCompany) {
    return (read.value && allowedDepartments(company, user.employeeId, 'OPENING_READ').length > 0) ||
      (create.value && allowedDepartments(company, user.employeeId, 'OPENING_CREATE').length > 0);
  }
  const companyId = shallowRef<number>();
  const { data, loading, ready, refresh } = useAuthorizedQuery(
    () => active.value && (read.value || create.value || templates.value || flows.value) ? user.employeeId : null,
    async () => (await assignmentApi.context()).data
  );
  const companies = computed(() => (data.value?.companies ?? []).filter(company => jobAccess(company) || libraryAccess(company) || flowAccess(company)));
  watch(data, () => { offers.value = false; library.value = false; flowLibrary.value = false; }, { flush: 'sync' });
  const choices = computed(() => companies.value.map(c => ({ value: c.companyId, label: c.companyName })));
  const selected = computed(() => companies.value.find(c => c.companyId === companyId.value) ?? companies.value[0]);
  watch(() => user.token, () => { companyId.value = undefined; }, { flush: 'sync' });
</script>

<template>
  <a-card v-if="active">
    <header class="opening-heading">
      <div>
        <h2>{{ $ui('招聘职位') }}</h2>
        <span class="hint">{{ $ui('按部门查看招聘名额、负责人和目标到岗日。') }}</span>
      </div>
      <a-space wrap>
        <TeamHub />
        <a-select v-if="selected" :aria-label="$ui('选择公司')" class="company" :options="choices" :value="selected.companyId"
          @change="(id: number) => companyId = id" />
        <a-button v-if="selected && flowAccess(selected)" @click="flowLibrary = true">{{ $ui('招聘流程') }}</a-button>
        <a-button v-if="selected && libraryAccess(selected)" @click="offers = true">{{ $ui('薪资与录用模板') }}</a-button>
        <a-button v-if="selected && libraryAccess(selected)" @click="library = true">{{ $ui('JD 模板') }}</a-button>
        <a-button :loading="loading" @click="refresh"><template #icon><ReloadOutlined /></template>{{ $ui('刷新') }}</a-button>
      </a-space>
    </header>
    <a-result v-if="!read && !create && !templates && !flows" status="403" :title="$ui('无权管理招聘职位')" />
    <a-spin v-else-if="loading" class="loading" />
    <a-result v-else-if="!ready" status="warning" :title="$ui('招聘范围加载失败')">
      <template #extra><a-button @click="refresh">{{ $ui('重新加载') }}</a-button></template>
    </a-result>
    <OpeningWorkspace v-else-if="selected && jobAccess(selected)" :key="selected.companyId" :company="selected" @denied="refresh" />
    <a-empty v-else-if="selected" :description="$ui('请使用上方已授权的配置入口')" />
    <a-empty v-else :description="$ui('没有可用的职位分工，请联系招聘管理员')" />
    <FlowLibrary v-if="flowLibrary && selected && flowAccess(selected)" :key="selected.companyId" :company="selected"
      @close="flowLibrary = false" @denied="refresh" />
    <OfferLibrary v-if="offers && selected && libraryAccess(selected)" :key="'offer-' + selected.companyId" :company="selected.companyId"
      :writable="!!selected.configActions?.includes('TEMPLATE_SAVE') && hasWebPermission('opening:templateSave')"
      @close="offers = false" @denied="refresh" />
    <JdLibrary v-if="library && selected && libraryAccess(selected)" :key="selected.companyId" :company="selected"
      :writable="!!selected.configActions?.includes('TEMPLATE_SAVE') && hasWebPermission('opening:templateSave')"
      @close="library = false" @denied="refresh" />
  </a-card>
</template>

<style scoped lang="less">
  .opening-heading { display: flex; align-items: center; justify-content: space-between; gap: 16px; flex-wrap: wrap; margin-bottom: 24px; }
  .opening-heading h2 { font-size: 20px; color: inherit; font-weight: 600; margin: 0 0 4px; }
  .company { width: 210px; }
  .hint { opacity: .7; }
  .loading { display: block; padding: 56px; }
</style>
