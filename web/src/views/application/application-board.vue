<script setup lang="ts">
  import TeamHub from '/@/views/opening/components/team-hub.vue';
  import { computed, onActivated, onDeactivated, shallowRef, watch } from 'vue';
  import { assignmentApi } from '/@/api/recruiting/assignment-api';
  import { openingApi } from '/@/api/opening/opening-api';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { useUserStore } from '/@/store/auth/user-store';
  import { positiveId } from '/@/utils/recruiting-id-utils';
  import { boardGrants, ownerBoard, sharedBoard } from './board-policy';
  import FormEditor from './components/form-editor.vue';
  import { canManage, flowLibraryAccess } from '../recruiting/assignment-policy';
  import FlowLibrary from './components/flow-library.vue';
  import ScreenInbox from './components/screen-inbox.vue';
  import ScreenPanel from './components/screen-panel.vue';
  import WorkTargetStatus from '/@/components/workspace/work-target-status.vue';
  import { useWorkTarget } from '/@/composables/use-work-target';
  import StageBoard from './components/stage-board.vue';

  const user = useUserStore();
  const { focus, linked, loading: locating, clear } = useWorkTarget('/application');
  const active = shallowRef(true);
  onActivated(() => { active.value = true; });
  onDeactivated(() => { active.value = false; });
  const board = computed(() => hasWebPermission('application:board'));
  const flows = computed(() => hasWebPermission('application:flowRead'));
  const forms = computed(() => hasWebPermission('application:formRead'));
  const formEditor = shallowRef(false);
  const formCompanyId = shallowRef<number>();
  const library = shallowRef(false);
  const configId = shallowRef<number>();
  const query = computed(() => hasWebPermission('application:query'));
  const withdraw = computed(() => hasWebPermission('application:withdraw'));
  const eliminate = computed(() => hasWebPermission('application:eliminate'));
  const reactivate = computed(() => hasWebPermission('application:reactivate'));
  const returnStage = computed(() => hasWebPermission('application:returnStage'));
  const advance = computed(() => hasWebPermission('application:advance'));
  const browse = computed(() => hasWebPermission('opening:query'));
  const mode = shallowRef<'owned' | 'shared'>('owned');
  const shared = computed(() => !browse.value || mode.value === 'shared');
  const companyId = shallowRef<number>();
  const selectedId = shallowRef<number>();
  const sharedId = shallowRef<number>();
  const invalid = shallowRef(false);
  const filters = shallowRef({ pageNum: 1, keyword: '' });
  const { data, loading, ready, refresh } = useAuthorizedQuery(
    () => active.value && !linked.value && (board.value || flows.value || forms.value) ? user.employeeId : null,
    async () => (await assignmentApi.context()).data
  );
  const formCompanies = computed(() => (data.value?.companies ?? []).filter(c =>
    forms.value && canManage(c, user.employeeId) && c.configActions?.includes('FORM_READ')));
  const formCompany = computed(() => formCompanies.value.find(c => c.companyId === formCompanyId.value) ?? formCompanies.value[0]);
  const formOptions = computed(() => formCompanies.value.map(c => ({ label: c.companyName, value: c.companyId })));
  const configCompanies = computed(() => (data.value?.companies ?? []).filter(c => flowLibraryAccess(c, user.employeeId, flows.value)));
  const configOptions = computed(() => configCompanies.value.map(c => ({ label: c.companyName, value: c.companyId })));
  const configCompany = computed(() => configCompanies.value.find(c => c.companyId === configId.value) ?? configCompanies.value[0]);
  watch(data, (context, _, cleanup) => {
    library.value = formEditor.value = false;
    if (!context) return;
    const deadlines = context.companies.flatMap(c => c.assignments)
      .filter(grant => grant.employeeId === user.employeeId && grant.status === 'ACTIVE' && grant.validUntil)
      .map(grant => Date.parse(grant.validUntil!)).filter(end => end > Date.now());
    if (!deadlines.length) return;
    const wait = Math.max(1, Math.min(2_147_483_647, Math.min(...deadlines) - Date.now()));
    const timer = window.setTimeout(refresh, wait);
    cleanup(() => window.clearTimeout(timer));
  }, { flush: 'sync' });
  const companies = computed(() => board.value
    ? (data.value?.companies ?? []).filter(c => boardGrants(c, user.employeeId).length) : []);
  const company = computed(() => companies.value.find(c => c.companyId === companyId.value) ?? companies.value[0]);
  const companyOptions = computed(() => companies.value.map(c => ({ label: c.companyName, value: c.companyId })));
  const key = computed(() => company.value && !shared.value ? {
    companyId: company.value.companyId, pageNum: filters.value.pageNum, pageSize: 10, keyword: filters.value.keyword || undefined,
  } : null);
  const { data: jobs, ready: loaded, loading: pending, refresh: reload } = useAuthorizedQuery(() => key.value, async body =>
    (await openingApi.queryPage(body)).data
  );
  const choices = computed(() => (jobs.value?.list ?? []).flatMap(job => {
    const access = company.value && ownerBoard(company.value, user.employeeId, job, query.value, advance.value, returnStage.value, eliminate.value, reactivate.value, withdraw.value,
      hasWebPermission('application:pause'), hasWebPermission('application:resume'));
    return access ? [{ label: job.title + ' · #' + job.openingId, value: job.openingId, access }] : [];
  }));
  const selected = computed(() => choices.value.find(c => c.value === selectedId.value) ?? choices.value[0]);
  const access = computed(() => {
    if (!shared.value) return selected.value?.access;
    if (!sharedId.value) return;
    return sharedBoard(sharedId.value, companies.value.flatMap(c => boardGrants(c, user.employeeId)), query.value);
  });
  watch([() => user.token, () => active.value], () => {
    formCompanyId.value = configId.value = companyId.value = sharedId.value = selectedId.value = undefined;
    mode.value = 'owned';
    invalid.value = false;
    filters.value = { pageNum: 1, keyword: '' };
  }, { flush: 'sync' });
  function lookup(value: string) {
    sharedId.value = positiveId(value);
    invalid.value = !sharedId.value;
  }
  function search(keyword: string) {
    selectedId.value = undefined;
    filters.value = { pageNum: 1, keyword: keyword.trim() };
  }
  function chooseCompany(id: number) {
    companyId.value = id;
    search('');
  }
</script>

<template>
  <a-card v-if="active && linked">
    <WorkTargetStatus :loading="locating" :available="!!focus && board" @clear="clear" />
    <template v-if="board && focus">
      <ScreenInbox v-if="focus.taskId" :key="focus.itemKey" :initial-task-id="focus.taskId" @finish="clear" />
      <ScreenPanel v-else-if="focus.canScreen && focus.applicationId && advance && query" :key="focus.itemKey"
        :application-id="focus.applicationId" :name="focus.candidateName || focus.openingTitle || ''" initial-open @finish="clear" />
      <StageBoard v-else-if="focus.applicationId && focus.openingId && focus.flowVersion && focus.stage && advance"
        :key="focus.itemKey" :focus="focus" :access="{ openingId: focus.openingId, advance: focus.canAct, detail: false, contact: false }"
        @denied="clear" />
    </template>
  </a-card>
  <a-card v-else-if="active">
    <header>
      <h2>{{ $ui('招聘看板') }}</h2>
      <a-space wrap>
        <TeamHub />
        <ScreenInbox v-if="board" />
        <a-radio-group v-if="browse && companies.length" v-model:value="mode" button-style="solid">
          <a-radio-button value="owned">{{ $ui('我负责的职位') }}</a-radio-button>
          <a-radio-button value="shared">{{ $ui('只读协助') }}</a-radio-button>
        </a-radio-group>
        <template v-if="configCompany">
          <span>{{ $ui('流程配置公司') }}</span>
          <a-select class="company" :options="configOptions" :value="configCompany.companyId" :aria-label="$ui('流程配置公司')"
            @change="(id: number) => configId = id" />
          <a-button @click="library = true">{{ $ui('招聘流程') }}</a-button>
        </template>
        <template v-if="formCompany">
          <a-select v-if="formCompanies.length > 1" class="company" :options="formOptions" :value="formCompany.companyId"
            :aria-label="$ui('表单配置公司')" @change="(id: number) => formCompanyId = id" />
          <a-button @click="formEditor = true">{{ $ui('招聘表单') }}</a-button>
        </template>
        <a-button v-if="board || flows || forms" :loading="loading" @click="refresh"><template #icon><ReloadOutlined /></template>{{ $ui('刷新') }}</a-button>
      </a-space>
    </header>
    <a-result v-if="!board && !flows && !forms" status="403" :title="$ui('无权查看招聘看板')" />
    <a-spin v-else-if="loading" />
    <a-result v-else-if="!ready" status="warning" :title="$ui('招聘范围加载失败')">
      <template #extra><a-button @click="refresh">{{ $ui('重新加载') }}</a-button></template>
    </a-result>
    <a-empty v-else-if="!company && formCompany" :description="$ui('可在招聘表单中维护申请表与面评表')" />
    <a-empty v-else-if="!company && configCompany" :description="$ui('可在招聘流程中维护当前公司的流程版本')" />
    <a-empty v-else-if="!company" :description="$ui('暂无可查看的职位。已派给你的任务可在「我的简历评估」中办理。')" />
    <template v-else>
      <div v-if="shared" class="toolbar">
        <a-input-search class="lookup" :placeholder="$ui('输入协助职位编号')" :aria-label="$ui('协助职位编号')" :enter-button="$ui('查看')" :maxlength="16"
          :default-value="sharedId?.toString()" @search="lookup" />
        <span v-if="invalid" role="alert">{{ $ui('请输入有效的正整数编号') }}</span>
        <span v-else>{{ $ui('只读协助仅展示授权的应聘，不能推进阶段。') }}</span>
      </div>
      <div v-else class="toolbar">
        <a-select class="company" :options="companyOptions" :value="company.companyId" :aria-label="$ui('选择公司')" @change="chooseCompany" />
        <a-input-search :key="company.companyId" :default-value="filters.keyword" class="search" :placeholder="$ui('搜索职位名称')"
          :aria-label="$ui('搜索职位名称')" allow-clear :maxlength="100" @search="search" />
        <a-select v-if="choices.length" class="lookup" :aria-label="$ui('选择职位')" :value="selected?.value"
          :options="choices" @change="(id: number) => selectedId = id" />
        <a-spin v-if="pending" />
        <a-button v-else-if="!loaded" @click="reload">{{ $ui('重新加载职位') }}</a-button>
        <span v-else-if="!choices.length">{{ $ui('本页没有可查看的负责职位') }}</span>
        <a-pagination simple hide-on-single-page :current="filters.pageNum" :total="jobs?.total" :page-size="10"
          @change="(pageNum: number) => filters = { ...filters, pageNum }" />
      </div>
      <StageBoard v-if="access" :key="(shared ? 'shared-' : 'owner-') + access.openingId" :access="access" @denied="refresh" />
    </template>
    <FormEditor v-if="formEditor && formCompany" :key="formCompany.companyId" :company="formCompany"
      @close="formEditor = false" @denied="refresh" />
    <FlowLibrary v-if="library && configCompany" :key="configCompany.companyId" :company="configCompany"
      @close="library = false" @denied="refresh" />
  </a-card>
</template>

<style scoped lang="less">
  header, .toolbar { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; margin-bottom: 20px; }
  header { justify-content: space-between; }
  h2 { color: inherit; font-size: 20px; margin: 0; font-weight: 600; }
  .company, .search { width: 195px; }
  .lookup { width: 265px; }
  .toolbar span { opacity: .75; }
</style>
