<script setup lang="ts">
  import { ui } from '/@/i18n/ui';
  import { computed, onActivated, onDeactivated, ref, shallowRef, watch } from 'vue';
  import dayjs, { type Dayjs } from 'dayjs';
  import { message } from 'ant-design-vue';
  import { reportApi as api, type Query, type Summary } from '/@/api/application/report-api';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { displayStage, displayTime, displayDuration } from '/@/utils/application-stage-utils';

  const active = ref(true);
  const company = ref<number>();
  const department = ref<number>();
  const jobs = ref<number[]>([]);
  const dates = ref<[Dayjs,Dayjs]>([dayjs().startOf('month'),dayjs()]);
  const query = shallowRef<Query>();
  const publishing = ref(false);
  const drawer = ref(false);
  const snapshot = ref<number>();
  const filters = useAuthorizedQuery(() => active.value && hasWebPermission('report:query') ? true : null,
    async () => (await api.filters()).data);
  const options = filters.data;
  const available = computed(() => options.value?.jobs.filter(j => j.company === company.value) ?? []);
  const departments = computed(() => options.value?.departments.filter(d => available.value.some(j => j.department === d.id))
    .map(d => ({ title:d.name, value:d.id })));
  const choices = computed(() => available.value.filter(j => !department.value || j.department === department.value));
  const titles = computed(() => new Map(available.value.map(j => [j.id,j.title])));
  const { data, loading, refresh, capture } = useAuthorizedQuery(() => query.value ?? null,
    async q => (await api.query(q)).data, () => filters.refresh());
  const { data: detail, loading: pending } = useAuthorizedQuery(() => drawer.value && data.value?.detail ? query.value ?? null : null,
    async q => (await api.detail(q)).data, () => filters.refresh());
  const current = computed(() => data.value?.result);
  const prior = computed(() => data.value?.history.find(h => h.id === snapshot.value)?.result);
  watch(options, o => { query.value = undefined; company.value = o?.companies[0]?.id; }, { flush:'sync' });
  watch(company, () => { department.value = undefined; });
  watch(choices, () => { jobs.value = []; });
  watch([company,department,jobs,dates], () => { query.value = undefined; }, { deep:true, flush:'sync' });
  watch(data, value => { drawer.value = false; snapshot.value = value?.history[0]?.id; }, { flush:'sync' });
  onDeactivated(() => { active.value = false; query.value = undefined; });
  onActivated(() => { active.value = true; });
  function run() {
    if (!company.value || !dates.value?.length) return;
    const openings = jobs.value.length ? [...jobs.value] : choices.value.map(j => j.id);
    if (!openings.length || openings.length > 500) return message.warning(ui('请选择 1 至 500 个职位'));
    query.value = { company:company.value, department:department.value, openings,
      start:dates.value[0].format('YYYY-MM-DD'), end:dates.value[1].format('YYYY-MM-DD') };
  }
  async function publish() {
    if (!query.value || publishing.value) return;
    const valid = capture();
    publishing.value = true;
    try {
      const result = (await api.publish(query.value)).data;
      if (valid()) {
        data.value = result;
        snapshot.value = result.history[1]?.id ?? result.history[0]?.id;
        message.success(ui('已保存新的汇总快照'));
      }
    } catch { if (valid()) await refresh(); }
    finally { publishing.value = false; }
  }
  const indicators: [Exclude<keyof Summary,'stages'|'workload'>,string][] = [
    ['people','候选人数'],['applications','有效应聘'],['interviews','进入面试'],['interviewRate','面试转化率 (%)'],
    ['accepted','同批已接受'],['averageAcceptDays','应聘至接受均值（天）'],['fills','期间填补次数'],
    ['arrivals','期间实际到岗'],['referred','内推归属'],['disputed','内推争议'],['referralAccepted','内推接受'],['referralArrived','内推到岗'],
  ];
  function number(value?: number) { return value == null ? ui('无数据') : Number(value.toFixed(2)); }
  function delta(a?: number,b?: number) { return a == null || b == null ? '—' : (a>b ? '+' : '') + number(a-b); }
  const stage = (key:string) => displayStage({ stage:key, flowVersion:1 });
</script>

<template>
  <a-card :title="$ui('招聘统计')">
    <template #extra><a-button @click="filters.refresh">{{ $ui('刷新权限') }}</a-button></template>
    <a-spin v-if="filters.loading.value" />
    <a-empty v-else-if="!options?.jobs.length" :description="$ui('暂无获授权的职位')" />
    <template v-else>
      <a-space wrap>
        <a-select v-model:value="company" :aria-label="$ui('公司')" style="width:160px" :options="options.companies.map(c=>({value:c.id,label:c.name}))" />
        <a-tree-select v-model:value="department" :placeholder="$ui('全部部门')" allow-clear style="width:160px" :tree-data="departments" />
        <a-select v-model:value="jobs" mode="multiple" allow-clear :max-tag-count="1" option-filter-prop="label"
          style="width:240px" :placeholder="$ui('全部可见职位')" :options="choices.map(j=>({value:j.id,label:j.title+' #'+j.id}))" />
        <a-range-picker v-model:value="dates" :allow-clear="false" />
        <a-button type="primary" :loading="loading" @click="run">{{ $ui('查询统计') }}</a-button>
      </a-space>
      <p>{{ $ui('按北京时间自然日统计。同批应聘按更正后的申请日期筛选，阶段进展截至查询时，停留仅累计所选期间。') }}</p>
      <template v-if="data && current">
        <a-space wrap>
          <span>{{ $ui('口径 v') }}{{ data.rule }} {{ $ui('· 截至') }} {{ displayTime(data.cutoff) }}</span>
          <a-select v-if="data.history.length" v-model:value="snapshot" style="width:270px" :placeholder="$ui('选择对照快照')"
            :options="data.history.map(h=>({value:h.id,label:'#'+h.id+' · v'+h.rule+' · '+displayTime(h.cutoff)}))" />
          <a-button v-if="hasWebPermission('report:publish')" :loading="publishing" @click="publish">{{ $ui('保存快照') }}</a-button>
          <a-button v-if="data.detail" @click="drawer = true">{{ $ui('查看明细') }}</a-button>
        </a-space>
        <div class="scroll">
          <table>
            <thead><tr><th>{{ $ui('指标') }}</th><th>{{ $ui('当前') }}</th><th>{{ $ui('历史快照') }}</th><th>{{ $ui('差额') }}</th></tr></thead>
            <tbody><tr v-for="[key,label] in indicators" :key="key"><td>{{ $ui(label) }}</td><td>{{ number(current[key]) }}</td>
              <td>{{ prior ? number(prior[key]) : '—' }}</td><td>{{ delta(current[key],prior?.[key]) }}</td></tr></tbody>
          </table>
          <h3>{{ $ui('阶段漏斗与停留') }}</h3>
          <table>
            <thead><tr><th>{{ $ui('阶段') }}</th><th>{{ $ui('进入应聘数') }}</th><th>{{ $ui('访问次数') }}</th><th>{{ $ui('自然时长') }}</th><th>{{ $ui('扣暂停后') }}</th><th>{{ $ui('未结束') }}</th></tr></thead>
            <tbody><tr v-for="s in current.stages" :key="s.metric"><td>{{ $ui(stage(s.metric)) }}</td><td>{{ s.applications }}</td>
              <td>{{ s.visits }}</td><td>{{ displayDuration(s.seconds, $ui) }}</td><td>{{ displayDuration(s.net, $ui) }}</td><td>{{ s.ongoing }}</td></tr></tbody>
          </table>
          <h3>{{ $ui('职位与经办人') }}</h3>
          <p>{{ $ui('期间办理按实际经办人统计受理、阶段操作、发放、代录答复和到岗核实。当前在办按现负责人统计。') }}</p>
          <table>
            <thead><tr><th>{{ $ui('职位') }}</th><th>{{ $ui('经办人') }}</th><th>{{ $ui('期间办理') }}</th><th>{{ $ui('当前在办') }}</th></tr></thead>
            <tbody><tr v-for="w in current.workload" :key="w.opening+'-'+w.employee"><td>{{ titles.get(w.opening) }} #{{ w.opening }}</td>
              <td>{{ w.name || $ui('未知') }}</td><td>{{ w.handled }}</td><td>{{ w.pending }}</td></tr></tbody>
          </table>
        </div>
      </template>
    </template>
    <a-drawer :open="drawer" :title="$ui('统计明细')" width="min(760px,100vw)" @close="drawer=false">
      <a-spin v-if="pending" />
      <template v-if="detail">
        <h3>{{ $ui('同批有效应聘') }}</h3>
        <a-list :data-source="detail.lines" :pagination="{pageSize:8}">
          <template #renderItem="{item}"><a-list-item>
            <div>{{ $ui('应聘 #') }}{{ item.id }} · {{ titles.get(item.opening) }} · {{ item.applied }} · {{ $ui(stage(item.stage)) }}
              <div>{{ $ui('原始来源') }} {{ item.source || $ui('未知') }} · {{ item.referral === 'REFERRED' ? $ui('归属内推') : item.referral === 'DISPUTED' ? $ui('归属争议') : $ui('无内推归属') }}</div>
              <div>{{ $ui('应聘周期') }} {{ item.days == null ? $ui('未结束或日期不足') : item.days+$ui(' 天') }} · {{ item.accepted || item.terminal }}</div>
              <div v-for="(v,i) in item.visits" :key="i">{{ $ui(stage(v.metric)) }} {{ $ui('· 自然') }} {{ displayDuration(v.seconds, $ui) }} {{ $ui('· 有效') }} {{ displayDuration(v.net, $ui) }} {{ v.ongoing ? $ui('（未结束）') : '' }}</div>
            </div>
          </a-list-item></template>
        </a-list>
        <h3>{{ $ui('期间接受或到岗的席位记录') }}</h3>
        <a-list :data-source="detail.fills" :pagination="{pageSize:8}">
          <template #renderItem="{item}"><a-list-item>
            <div>{{ $ui('席位 #') }}{{ item.seat }} {{ $ui('· 应聘 #') }}{{ item.application }} · {{ titles.get(item.opening) }}
              <div>{{ item.opened }} {{ $ui('开放 →') }} {{ item.accepted }} {{ $ui('接受 ·') }} {{ item.days == null ? $ui('日期不足') : item.days+$ui(' 天') }}</div>
              <div v-if="item.arrived">{{ item.arrived }} {{ $ui('到岗 ·') }} {{ displayTime(item.verified) }} {{ $ui('核实') }}</div>
              <div v-if="item.released">{{ displayTime(item.released) }} {{ $ui('已释放') }}</div>
            </div>
          </a-list-item></template>
        </a-list>
      </template>
    </a-drawer>
  </a-card>
</template>

<style scoped>
.scroll { overflow-x:auto; }
table { width:100%; border-collapse:collapse; margin:16px 0; white-space:nowrap; font-variant-numeric:tabular-nums; }
th,td { padding:9px 14px; text-align:right; border-bottom:1px solid #8883; }
th { background:#8881; }
th:first-child,td:first-child { text-align:left; }
h3 { margin-top:24px; color:inherit; }
p { margin:14px 0; opacity:.75; }
</style>
