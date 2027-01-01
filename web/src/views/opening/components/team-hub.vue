<script setup lang="ts">
  import { computed, ref, shallowRef, watch } from 'vue';
  import { stageLabels } from '/@/utils/application-stage-utils';
  import { useUserStore } from '/@/store/auth/user-store';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { assignmentApi } from '/@/api/recruiting/assignment-api';
  import { teamApi, type Outcome, type TeamJob, type Transfer } from '/@/api/opening/team-api';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import StaffPicker from '/@/views/recruiting/components/staff-picker.vue';
  import TeamThread from './team-thread.vue';

  const user = useUserStore();
  const open = ref(false);
  const company = ref<number>();
  const selected = shallowRef<TeamJob>();
  const owners = ref<Record<number, string>>({});
  const reason = ref('');
  const onlyVacant = ref(false);
  const frozen = shallowRef<Transfer>();
  const outcomes = shallowRef<Outcome[]>([]);
  const pending = ref(false);
  const uncertain = ref(false);
  const { data: companies, loading: locating, refresh: locate } = useAuthorizedQuery(
    () => open.value ? user.employeeId : null, async () => (await assignmentApi.context()).data.companies);
  const id = computed(() => companies.value?.find(c => c.companyId === company.value)?.companyId ?? companies.value?.[0]?.companyId ?? null);
  const { data, loading, refresh } = useAuthorizedQuery(() => id.value, async key => (await teamApi.overview(key)).data);
  const jobs = computed(() => data.value?.jobs.filter(job => !onlyVacant.value || job.needsOwner) ?? []);
  const targets = computed(() => jobs.value.filter(job => job.canTransfer && owners.value[job.openingId]));
  function clearBatch() {
    owners.value = {};
    outcomes.value = [];
    frozen.value = undefined;
    uncertain.value = false;
    reason.value = '';
  }
  watch(companies, (rows, _, cleanup) => {
    const limits = rows?.flatMap(row => row.assignments).map(row => Date.parse(row.validUntil ?? '')).filter(t => t > Date.now());
    if (!limits?.length) return;
    const timer = setTimeout(() => { selected.value = undefined; locate(); }, Math.min(2147483647, Math.min(...limits) - Date.now()));
    cleanup(() => clearTimeout(timer));
  });
  watch([id, () => user.token], () => {
    selected.value = undefined;
    onlyVacant.value = false;
    clearBatch();
  }, { flush: 'sync' });

  async function transfer(preview: boolean) {
    if (pending.value || !id.value) return;
    const batch = preview ? { batchId: requestId(), items: targets.value.map(job => ({
      openingId: job.openingId, previousAssignmentId: job.assignment!, expectedVersion: job.version,
      ownerEmployeeId: Number(owners.value[job.openingId]), reason: reason.value.trim(), requestId: requestId(),
    })) } : frozen.value;
    if (!batch?.items.length || batch.items.length > 50) return;
    const current = id.value;
    const token = user.token;
    pending.value = true;
    try {
      const response = await teamApi.handoff(batch, preview);
      if (id.value !== current || token !== user.token) return;
      outcomes.value = response.data;
      uncertain.value = false;
      if (preview) {
        const allowed = response.data.filter(r => r.allowed).map(r => r.openingId);
        frozen.value = { ...batch, items: batch.items.filter(i => allowed.includes(i.openingId)) };
      } else {
        const unconfirmed = response.data.filter(r => r.state === 'UNKNOWN');
        uncertain.value = !!unconfirmed.length;
        if (!uncertain.value) {
          frozen.value = undefined;
          owners.value = {};
          refresh();
        }
      }
    } catch {
      if (id.value === current && token === user.token) uncertain.value = !preview;
    } finally { pending.value = false; }
  }
</script>
<template>
  <a-button @click="open = true">{{ $ui('招聘协作') }}</a-button>
  <a-drawer v-model:open="open" :title="$ui('招聘协作')" width="min(720px, 100vw)" :closable="!pending" :keyboard="!pending" :mask-closable="!pending">
    <a-spin v-if="locating" />
    <a-button v-else-if="!companies" @click="locate">{{ $ui('重试') }}</a-button>
    <template v-else-if="id">
      <div class="team-toolbar">
        <a-select v-if="companies.length > 1" @change="(value: number) => company = value" :disabled="pending || !!frozen" :aria-label="$ui('选择公司')"
          :options="companies.map(c => ({value:c.companyId,label:c.companyName}))" :value="id" />
        <a-button v-if="selected" @click="selected = undefined; refresh()">{{ $ui('返回列表') }}</a-button>
        <a-button v-else :disabled="pending || !!frozen" @click="clearBatch(); refresh()">{{ $ui('刷新') }}</a-button>
      </div>
      <a-spin v-if="loading" />
      <TeamThread v-else-if="selected" :job="selected" :company="id" />
      <section v-else-if="data">
        <details v-if="data.receipts?.length">
          <summary>{{ $ui('我的交接记录') }}</summary>
          <p v-for="receipt in data.receipts" :key="receipt.request_id">
            {{ $ui('职位') }} #{{ receipt.opening_id }} · #{{ receipt.previous_employee_id }} → #{{ receipt.new_employee_id }}
            <br /><small>{{ receipt.request_id }}</small>
          </p>
        </details>
        <h3 v-if="data.totals.length">{{ $ui('部门汇总') }}</h3>
        <article v-for="total in data.totals" :key="total.department + total.stage">
          <strong>{{ $ui('部门') }} #{{ total.department }} · {{ total.stage === '-' ? '—' : $ui(stageLabels[total.stage as keyof typeof stageLabels] || total.stage) }}</strong>
          <dl class="totals">
            <div><dt>{{ $ui('在招职位') }}</dt><dd>{{ total.openings }}</dd></div>
            <div><dt>{{ $ui('在途人数') }}</dt><dd>{{ total.applications }}</dd></div>
            <div><dt>{{ $ui('已逾期') }}</dt><dd>{{ total.overdue }}</dd></div>
          </dl>
        </article>
        <a-checkbox v-if="data.jobs.some(job => job.canTransfer)" v-model:checked="onlyVacant" :disabled="!!frozen || pending">{{ $ui('仅看待分配职位') }}</a-checkbox>
        <a-empty v-if="!jobs.length && !data.totals.length" />
        <article v-for="job in jobs" :key="job.openingId + '/' + job.applicationId">
          <strong>{{ job.title }} #{{ job.openingId }}</strong>
          <span v-if="job.applicationId">{{ $ui('应聘 #') }}{{ job.applicationId }}</span>
          <a-tag v-if="job.needsOwner" color="orange">{{ $ui('待分配') }}</a-tag>
          <a-tag v-if="job.pending" color="blue">{{ $ui('协作提醒') }} {{ job.pending }}</a-tag>
          <a-button v-if="hasWebPermission('application:board')" size="small" type="link" :disabled="!!frozen || pending" @click="selected = job">{{ $ui('查看协作') }}</a-button>
          <div v-if="job.canTransfer && !frozen && !pending" class="receiver">
            <span>{{ $ui('原负责人') }} #{{ job.owner }}</span>
            <StaffPicker v-model:value="owners[job.openingId]" purpose="transfer" :company-id="id" :department-id="job.departmentId" :exclude="job.owner" />
          </div>
        </article>
        <div v-if="targets.length && !frozen">
          <a-input v-model:value="reason" :disabled="pending" :maxlength="200" :placeholder="$ui('交接原因')" :aria-label="$ui('交接原因')" />
          <a-button :disabled="!reason.trim() || targets.length > 50" :loading="pending" @click="transfer(true)">
            {{ $ui('预览交接') }} ({{ targets.length }}/50)
          </a-button>
        </div>
        <article v-for="item in outcomes" :key="item.openingId">
          #{{ item.openingId }} · {{ $ui(item.state === 'DONE' ? '已交接' : item.allowed ? '可交接' : '需复核') }}
          <span v-for="issue in item.reasons" :key="issue">{{ $ui(issue) }}</span>
          <span v-if="frozen"> → #{{ owners[item.openingId] }}</span>
        </article>
        <a-alert v-if="uncertain" type="warning" :message="$ui('结果待核实，请按原请求重试')" />
        <a-space v-if="frozen" wrap>
          <a-button type="primary" :loading="pending" :disabled="!frozen.items.length" @click="transfer(false)">
            {{ $ui(uncertain ? '按原请求重试' : '确认交接') }} ({{ frozen.items.length }})
          </a-button>
          <a-button :disabled="pending" @click="clearBatch(); refresh()">{{ $ui('返回列表') }}</a-button>
        </a-space>
      </section>
      <a-alert v-else :message="$ui('事项已更新或已无权查看')" />
    </template>
    <a-empty v-else />
  </a-drawer>
</template>
<style scoped>
  .team-toolbar { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 20px; }
  .totals { display: grid; gap: 10px; grid-template-columns: repeat(3, minmax(0,1fr)); margin: 14px 0 0; }
  .totals dt { opacity: .72; font-size: 13px; }
  .totals dd { margin: 4px 0; font-size: 21px; font-weight: 600; font-variant-numeric: tabular-nums; }
  article { margin: 12px 0; padding: 12px 0; border-bottom: 1px solid #8884; overflow-wrap: anywhere; }
  .receiver { margin-top: 8px; display:flex; gap:8px; flex-wrap:wrap; align-items:center; }
  .receiver :deep(.ant-select) { flex:1 1 210px; min-width:0; }
</style>
