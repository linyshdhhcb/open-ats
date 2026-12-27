<script setup lang="ts">
  import { computed, onActivated, onDeactivated, shallowRef, watch } from 'vue';
  import { useUserStore } from '/@/store/auth/user-store';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { assignmentApi } from '/@/api/recruiting/assignment-api';
  import { allowedDepartments } from './opening-policy';
  import OpeningWorkspace from './components/opening-workspace.vue';

  const user = useUserStore();
  const active = shallowRef(true);
  onActivated(() => { active.value = true; });
  onDeactivated(() => { active.value = false; });

  const read = computed(() => hasWebPermission('opening:query'));
  const create = computed(() => hasWebPermission('opening:create'));
  const companyId = shallowRef<number>();
  const { data, loading, ready, refresh } = useAuthorizedQuery(
    () => active.value && (read.value || create.value) ? user.employeeId : null,
    async () => (await assignmentApi.context()).data
  );
  const companies = computed(() => (data.value?.companies ?? []).filter(company =>
    (read.value && allowedDepartments(company, user.employeeId, 'OPENING_READ').length > 0) ||
    (create.value && allowedDepartments(company, user.employeeId, 'OPENING_CREATE').length > 0)
  ));
  const choices = computed(() => companies.value.map(c => ({ value: c.companyId, label: c.companyName })));
  const selected = computed(() => companies.value.find(c => c.companyId === companyId.value) ?? companies.value[0]);
  watch(() => user.token, () => { companyId.value = undefined; }, { flush: 'sync' });
</script>

<template>
  <a-card v-if="active">
    <header class="opening-heading">
      <div>
        <h2>招聘职位</h2>
        <span class="hint">按部门查看招聘名额、负责人和目标到岗日。</span>
      </div>
      <a-space wrap>
        <a-select v-if="selected" aria-label="选择公司" class="company" :options="choices" :value="selected.companyId"
          @change="(id: number) => companyId = id" />
        <a-button :loading="loading" @click="refresh"><template #icon><ReloadOutlined /></template>刷新</a-button>
      </a-space>
    </header>
    <a-result v-if="!read && !create" status="403" title="无权管理招聘职位" />
    <a-spin v-else-if="loading" class="loading" />
    <a-result v-else-if="!ready" status="warning" title="招聘范围加载失败">
      <template #extra><a-button @click="refresh">重新加载</a-button></template>
    </a-result>
    <OpeningWorkspace v-else-if="selected" :key="selected.companyId" :company="selected" @denied="refresh" />
    <a-empty v-else description="没有可用的职位分工，请联系招聘管理员" />
  </a-card>
</template>

<style scoped lang="less">
  .opening-heading { display: flex; align-items: center; justify-content: space-between; gap: 16px; flex-wrap: wrap; margin-bottom: 24px; }
  .opening-heading h2 { font-size: 20px; color: inherit; font-weight: 600; margin: 0 0 4px; }
  .company { width: 210px; }
  .hint { opacity: .7; }
  .loading { display: block; padding: 56px; }
</style>
