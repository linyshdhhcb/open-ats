<script setup lang="ts">
  import { computed, nextTick, ref, shallowRef, watch } from 'vue';
  import { message } from 'ant-design-vue';
  import type { Dayjs } from 'dayjs';
  import { privacyApi, type PrivacyCommand, type PrivacyItem, type RetentionReview } from '/@/api/application/privacy-api';
  import type { RecruitingCompany } from '/@/types/recruiting/assignment-types';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { hasWebPermission } from '/@/directives/permission-directive';
  import { ui } from '/@/i18n/ui';
  import { useUserStore } from '/@/store/auth/user-store';
  import { displayTime } from '/@/utils/application-stage-utils';
  import { positiveId, requestId } from '/@/utils/recruiting-id-utils';

  const props = defineProps<{ companies: RecruitingCompany[]; initialCompany?: number; work?: string }>();
  const emit = defineEmits<{ close: []; saved: [] }>();
  const companyId = ref(props.initialCompany ?? props.companies[0]?.companyId);
  const company = computed(() => props.companies.find(item => item.companyId === companyId.value));
  const companies = computed(() => props.companies.map(c => ({ label: c.companyName, value: c.companyId })));
  const departments = computed(() => company.value?.departmentIds.map(id => ({
    value: id, label: company.value?.departmentNames?.[id] || '#' + id,
  })));
  function allowed(menu: string, action: string) {
    return hasWebPermission('privacy:' + menu) && company.value?.assignments.some(a =>
      a.actions.includes(action) && (menu !== 'policy' || a.departmentId === null));
  }

  import { contactReviewApi, type ContactCase } from '/@/api/application/privacy-api';
  const reviews = ref<ContactCase[]>([]);
  const reviewing = ref(false);
  watch(companyId, () => { reviews.value = []; });
  async function loadReviews(row?: ContactCase, approve = false) {
    const id = companyId.value;
    if (!id || reviewing.value || !allowed('review', 'PRIVACY_REVIEW')) return;
    reviewing.value = true;
    reviews.value = [];
    try {
      if (row) await contactReviewApi.decide(id, row, approve);
      const result = await contactReviewApi.queue(id);
      if (companyId.value === id) {
        reviews.value = result.data;
        if (!reviews.value.length) message.info(ui('暂无待复核改绑'));
      }
    } finally { reviewing.value = false; }
  }
  const selected = ref<number>();
  const operation = ref<PrivacyCommand>();
  const busy = ref(false);
  const { data, loading, refresh, capture } = useAuthorizedQuery(() => company.value?.companyId ?? null,
    async id => (await privacyApi.query(id)).data, () => emit('close'));
  const current = computed(() => data.value?.items.find(i => i.receipt.id === selected.value));
  const labels: Record<string, string> = {
    REGISTER: '登记隐私请求', VERIFY: '核验身份', ASSIGN: '分派隐私请求', REVIEW: '审核隐私请求',
    EXECUTE: '执行隐私请求', DOWNLOAD: '交付个人副本', POLICY: '维护留存规则', CLEAN: '逐项清理', PURPOSE_STATE: '用途状态', RESTRICTED: '已限制', AUTO_EXPIRE: '交付到期', EXPIRED: '已到期', PERMANENT: '永久清除',
    UNASSIGNED: '待分配', EXECUTING: '执行中', RECHECK: '待复核', READY: '待领取', DENIED: '已拒绝', DONE: '已办结',
    ACCESS: '查阅', COPY: '个人副本', CORRECT: '更正资料', WITHDRAW: '撤回用途', CONSENT: '记录线下授权',
    RESTRICT: '限制使用', RESTORE: '误删恢复', ERASE: '申请清除', ERASED: '已清除', FAILED: '清理失败',
    APPLICATION: '应聘', PROFILE: '档案', DRAFT: '申请草稿', TALENT: '人才储备', INTERVIEW_CONTACT: '面试联系',
    FUTURE_CONTACT: '后续职位联系', THIRD_PARTY: '第三方提供', IN_PERSON: '现场核验', POST: '邮寄', PHONE: '电话', ONLINE: '在线',
    SUPPLEMENT: '要求补证', APPROVE: '批准', REJECT: '拒绝', DEFER: '保留例外并复核',
    ACTIVE: '在办', ENDED: '已结束', ARRIVED: '已到岗', ACCEPTED: '正式受理时间', TERMINAL: '应聘结束时间',
    SUBMITTED: '提交时间', CREATED: '创建时间',
  };
  const title = (key?: string) => key ? ui(labels[key] || key) : '—';
  const options = (codes: string[]) => codes.map(value => ({ value, label: title(value) }));
  const actions = computed(() => current.value?.actions.filter(code =>
    hasWebPermission('privacy:' + (code === 'VERIFY' ? 'register' : code.toLowerCase())) ) || []);
  function empty() {
    return {
      basis: '', departmentId: undefined as number | undefined, target: 'APPLICATION', targetId: undefined as number | undefined,
      channel: 'IN_PERSON', type: 'COPY', purpose: 'APPLICATION', dueAt: undefined as Dayjs | undefined, rejected: false,
      assignmentId: undefined as number | undefined, decision: 'APPROVE', recheckAt: undefined as Dayjs | undefined,
      recipient: '', availableUntil: undefined as Dayjs | undefined, externalReceipt: '', email: '', phone: '', name: '',
      outcome: 'ENDED', anchor: 'TERMINAL', days: undefined as number | undefined,
      recoveryDays: undefined as number | undefined, enabled: false,
    };
  }
  const model = ref(empty());
  const commandId = ref(requestId());
  const targets = shallowRef<number[]>([]);
  let searchVersion = 0;
  watch(() => model.value.purpose, value => {
    if (value !== 'APPLICATION') model.value.target = 'APPLICATION';
  });
  const purposes = ['APPLICATION', 'TALENT', 'INTERVIEW_CONTACT', 'FUTURE_CONTACT', 'THIRD_PARTY'];
  const rule = computed(() => data.value?.rules.find(r => r.purpose === model.value.purpose && r.outcome === model.value.outcome));
  const terms = computed(() => ['ACCESS', 'COPY'].includes(current.value?.type || ''));
  const executing = computed(() => operation.value === 'execute');
  const destructive = computed(() => executing.value && current.value?.type === 'ERASE');
  function start(action?: PrivacyCommand) {
    model.value = empty();
    model.value.departmentId = current.value?.department;
    commandId.value = requestId();
    operation.value = action;
    targets.value = [];
    searchVersion++;
  }
  function choose(item?: PrivacyItem) {
    selected.value = item?.receipt.id;
    start();
  }
  const user = useUserStore();
  watch(() => user.token, () => choose(), { flush: 'sync' });
  watch(companyId, () => choose());
  watch(() => model.value.type, type => {
    if (['CONSENT', 'WITHDRAW'].includes(type)) model.value.purpose = 'TALENT';
    else if (!['ERASE','RESTORE','RESTRICT'].includes(type)) model.value.purpose = 'APPLICATION';
  });
  watch(data, list => {
    if (!list || !props.work) return;
    const target = list.items.find(i => 'PRIVACY-' + i.receipt.id + '-' + i.receipt.version === props.work);
    if (target) choose(target);
  }, { immediate: true });
  async function search(value = '') {
    const m = model.value;
    const revision = ++searchVersion;
    const valid = capture();
    targets.value = [];
    if (!m.departmentId || (value && !positiveId(value))) return;
    const result = await privacyApi.targets(companyId.value, m.departmentId, m.target, positiveId(value));
    if (valid() && revision === searchVersion) targets.value = result.data;
  }
  watch(() => [model.value.target, model.value.departmentId], () => {
    model.value.targetId = undefined;
    targets.value = [];
    searchVersion++;
  });
  async function requestReview(item: RetentionReview) {
    choose();
    start('register');
    model.value.type = 'ERASE';
    model.value.departmentId = item.department;
    model.value.purpose = item.purpose;
    await nextTick();
    searchVersion++;
    targets.value = [item.application];
    model.value.targetId = item.application;
  }
  function download(content: string) {
    const url = URL.createObjectURL(new Blob([content], { type: 'application/json' }));
    const link = document.createElement('a');
    link.href = url;
    link.download = 'personal-copy-' + selected.value + '.json';
    try { link.click(); } finally { window.setTimeout(() => URL.revokeObjectURL(url), 1000); }
  }

  async function submit(permanent = false) {
    const action = operation.value;
    if (busy.value || !action) return;
    const m = model.value;
    const row = current.value;
    const input: Record<string, unknown> = { companyId: companyId.value, commandId: commandId.value, basis: m.basis.trim() || undefined };
    if (action !== 'register' && action !== 'policy') {
      if (!row) return;
      Object.assign(input, { id: row.receipt.id, version: row.receipt.version });
    }
    if (action === 'register' || action === 'verify') {
      const targetKey = m.target === 'APPLICATION' ? 'applicationId' : m.target === 'DRAFT' ? 'accessId' : 'candidateId';
      input.channel = m.channel;
      if (!m.rejected) input[targetKey] = m.targetId;
      if (action === 'register') Object.assign(input, { type: m.type, departmentId: m.departmentId, purpose: m.purpose, dueAt: m.dueAt?.toISOString() });
      else input.rejected = m.rejected;
    }
    if (action === 'assign') input.assignmentId = m.assignmentId;
    if (action === 'review') {
      input.decision = m.decision;
      if (m.decision === 'DEFER') input.recheckAt = m.recheckAt?.toISOString();
      if (m.decision === 'APPROVE' && terms.value) Object.assign(input, { recipient: m.recipient, availableUntil: m.availableUntil?.toISOString() });
    }
    if (action === 'execute') {
      if (row?.type === 'CORRECT') Object.assign(input, { email: m.email.trim() || undefined, phone: m.phone.trim() || undefined, name: m.name.trim() || undefined });
      if (row?.type === 'CONSENT' || row?.type === 'WITHDRAW') Object.assign(input, { expectedEvent: row.expectedEvent,
        notice: row.purpose === 'TALENT' ? 'TALENT-1' : 'INTERVIEW-1' });
      Object.assign(input, { recheckAt: m.recheckAt?.toISOString(), permanent, externalReceipt: m.externalReceipt.trim() || undefined });
    }
    if (action === 'download') input.recipient = m.recipient;
    if (action === 'policy') Object.assign(input, { purpose: m.purpose, outcome: m.outcome, anchor: m.anchor,
      days: m.days, recoveryDays: m.recoveryDays, version: rule.value?.revision || 0, enabled: m.enabled });
    busy.value = true;
    const valid = capture();
    try {
      const result = await privacyApi.submit(action, input);
      if (!valid()) return;
      if (action === 'download' && typeof result.data === 'string') download(result.data);
      message.success(ui('办理结果已记录'));
      choose();
      emit('saved');
      await refresh();
    } catch {
      if (valid()) { choose(); await refresh(); }
    } finally { busy.value = false; }
  }
</script>

<template>
  <a-drawer open :title="$ui('隐私请求')" width="min(900px, 100vw)" :mask-closable="!busy" @close="emit('close')">
    <div class="toolbar">
      <a-select v-model:value="companyId" :options="companies" :disabled="busy" :aria-label="$ui('公司')" />
      <a-button v-if="allowed('register', 'PRIVACY_REGISTER')" type="primary" :disabled="busy" @click="choose(); start('register')">
        {{ title('REGISTER') }}
      </a-button>
      <a-button v-if="allowed('policy', 'PRIVACY_POLICY')" :disabled="busy" @click="choose(); start('policy')">{{ title('POLICY') }}</a-button>
      <a-button :loading="loading" :disabled="busy" @click="choose(); refresh()">{{ $ui('刷新') }}</a-button>
    </div>
    <section v-if="allowed('review', 'PRIVACY_REVIEW')">
      <a-button :loading="reviewing" @click="loadReviews()">{{ $ui('人工改绑复核') }}</a-button>
      <p v-for="row in reviews" :key="row.applicationId">
        {{ $ui('应聘编号') }} #{{ row.applicationId }} · {{ $ui(row.basis === 'IN_PERSON' ? '当面核实' : '原有可信渠道') }}
        <a-popconfirm :title="$ui('已独立核实本人身份和申请编号？')" @confirm="loadReviews(row, true)">
          <a-button>{{ $ui('同意改绑') }}</a-button>
        </a-popconfirm>
        <a-button @click="loadReviews(row, false)">{{ $ui('驳回') }}</a-button>
      </p>
    </section>
    <a-list v-if="data?.due?.length" :header="$ui('到期复核')" size="small" :data-source="data.due"
      :pagination="{ pageSize: 5 }">
      <template #renderItem="{ item }: { item: RetentionReview }">
        <a-list-item>
          <a-space wrap>
            <span>{{ title('APPLICATION') }} #{{ item.application }} · {{ title(item.purpose) }} · {{ displayTime(item.expires) }}</span>
            <a-button v-if="allowed('register','PRIVACY_REGISTER')" size="small" :disabled="busy"
              @click="requestReview(item)">{{ title('REGISTER') }}</a-button>
          </a-space>
        </a-list-item>
      </template>
    </a-list>
    <a-table :loading="loading" :data-source="data?.items ?? []" :row-key="(r: PrivacyItem) => r.receipt.id" size="small"
      :pagination="{ pageSize: 6 }" :scroll="{ x: 570 }">
      <a-table-column :title="$ui('请求编号')"><template #default="{ record: r }"><a-button type="link" :disabled="busy" @click="choose(r)">#{{ r.receipt.id }}</a-button></template></a-table-column>
      <a-table-column :title="$ui('请求类型')"><template #default="{ record: r }">{{ title(r.type) }}</template></a-table-column>
      <a-table-column :title="$ui('办理状态')"><template #default="{ record: r }"><a-tag>{{ title(r.receipt.status) }}</a-tag></template></a-table-column>
      <a-table-column :title="$ui('截止时间')"><template #default="{ record: r }">{{ displayTime(r.receipt.dueAt) }}</template></a-table-column>
      <a-table-column :title="$ui('复核时间')"><template #default="{ record: r }">{{ r.recheckAt ? displayTime(r.recheckAt) : '—' }}</template></a-table-column>
    </a-table>
    <section v-if="current">
      <h3>#{{ current.receipt.id }} · {{ title(current.type) }} · {{ title(current.purpose) }}</h3>
      <p v-if="current.applicationId || current.accessId || current.candidateId">
        {{ title(current.applicationId ? 'APPLICATION' : current.accessId ? 'DRAFT' : 'PROFILE') }}
        #{{ current.applicationId || current.accessId || current.candidateId }}
      </p>
      <p v-if="current.retainUntil">{{ $ui('留存至') }} {{ displayTime(current.retainUntil) }}</p>
      <p v-if="current.restoreUntil">{{ $ui('可恢复至') }} {{ displayTime(current.restoreUntil) }}</p>
      <p v-if="current.availableUntil">{{ $ui('领取截止时间') }} {{ displayTime(current.availableUntil) }}</p>
      <a-space wrap>
        <a-button v-for="a in actions" :key="a" :disabled="busy" @click="start(a.toLowerCase() as PrivacyCommand)">{{ title(a) }}</a-button>
      </a-space>
    </section>
    <a-form v-if="operation" :model="model" layout="vertical" :disabled="busy" @finish="submit()">
      <h3>{{ title(operation.toUpperCase()) }}</h3>
      <template v-if="operation === 'register' || operation === 'verify'">
        <a-alert type="info" :message="$ui('未核验时仅登记请求，请留空目标和凭据。每单只处理一个核实对象。')" />
        <a-form-item :label="$ui('部门')" required><a-select v-model:value="model.departmentId" :disabled="operation === 'verify'" :options="departments" /></a-form-item>
        <template v-if="operation === 'register'">
          <a-form-item :label="$ui('请求类型')" required><a-select v-model:value="model.type" :options="options(['ACCESS','COPY','CORRECT','CONSENT','WITHDRAW','RESTRICT','RESTORE','ERASE'])" /></a-form-item>
          <a-form-item :label="$ui('用途')" required><a-select v-model:value="model.purpose" :options="options(['CONSENT','WITHDRAW'].includes(model.type) ? ['TALENT','INTERVIEW_CONTACT'] : ['ERASE','RESTORE','RESTRICT'].includes(model.type) ? ['APPLICATION','TALENT','INTERVIEW_CONTACT'] : ['APPLICATION'])" /></a-form-item>
          <a-form-item :label="$ui('截止时间')" required><a-date-picker v-model:value="model.dueAt" show-time /></a-form-item>
        </template>
        <a-checkbox v-else v-model:checked="model.rejected">{{ $ui('核验不通过') }}</a-checkbox>
        <a-form-item :label="$ui('核验渠道')" required><a-select v-model:value="model.channel" :options="options(['IN_PERSON','POST','PHONE','ONLINE'])" /></a-form-item>
        <template v-if="!model.rejected">
          <a-form-item :label="$ui('办理范围')"><a-select v-model:value="model.target" :options="options(model.purpose === 'APPLICATION' && model.type !== 'CORRECT' ? ['APPLICATION','DRAFT','PROFILE'] : ['APPLICATION'])" /></a-form-item>
          <a-form-item :label="$ui('核实对象编号')"><a-select v-model:value="model.targetId" :filter-option="false" show-search allow-clear
            :options="targets.map(value => ({value,label:'#' + value}))" @focus="search()" @search="search" /></a-form-item>
        </template>
      </template>
      <a-form-item v-if="operation === 'assign'" :label="$ui('经办分工')" required>
        <a-select v-model:value="model.assignmentId" :options="current?.handlers.map(h => ({value:h.assignment,label:'#'+h.assignment+' · '+$ui('员工')+' #'+h.employee}))" />
      </a-form-item>
      <a-form-item v-if="operation === 'review'" :label="$ui('审核决定')" required>
        <a-select v-model:value="model.decision" :options="options(['APPROVE','SUPPLEMENT','DEFER','REJECT'])" />
      </a-form-item>
      <template v-if="(operation === 'review' && terms && model.decision === 'APPROVE') || operation === 'download'">
        <a-form-item :label="$ui('接收人核验编号')" required><a-input v-model:value="model.recipient" :maxlength="64" /></a-form-item>
        <a-form-item v-if="operation === 'review'" :label="$ui('领取截止时间')" required><a-date-picker v-model:value="model.availableUntil" show-time /></a-form-item>
      </template>
      <template v-if="executing && current?.type === 'CORRECT'">
        <a-form-item :label="$ui('更正姓名')"><a-input v-model:value="model.name" :maxlength="80" /></a-form-item>
        <a-form-item :label="$ui('更正电话')"><a-input v-model:value="model.phone" :maxlength="32" /></a-form-item>
        <a-form-item :label="$ui('更正邮箱')"><a-input v-model:value="model.email" :maxlength="120" /></a-form-item>
      </template>
      <a-form-item v-if="(executing && ['ERASE','RESTRICT','WITHDRAW'].includes(current?.type || '')) || (operation === 'review' && model.decision === 'DEFER')"
        :label="$ui('下次复核时间')" required><a-date-picker v-model:value="model.recheckAt" show-time /></a-form-item>
      <template v-if="destructive">
        <a-alert type="warning" :message="$ui('先限制使用并复核保留期限。永久清除不可撤销，缺少依据时继续待复核。')" />
        <a-form-item :label="$ui('外部清理回执编号')"><a-input v-model:value="model.externalReceipt" :maxlength="64" /></a-form-item>
      </template>
      <template v-if="operation === 'policy'">
        <a-form-item :label="$ui('用途')"><a-select v-model:value="model.purpose" :options="options(purposes)" /></a-form-item>
        <a-form-item :label="$ui('招聘结果')"><a-select v-model:value="model.outcome" :options="options(['ACTIVE','ENDED','ARRIVED','DRAFT'])" /></a-form-item>
        <p v-if="rule">{{ $ui('当前版本') }} #{{ rule.revision }} · {{ title(rule.anchor) }} · {{ rule.days }} / {{ rule.recoveryDays }} {{ $ui('天') }} · {{ rule.enabled ? $ui('启用') : $ui('停用') }}</p>
        <a-form-item :label="$ui('起算事实')"><a-select v-model:value="model.anchor" :options="options(['ACCEPTED','TERMINAL','SUBMITTED','CREATED'])" /></a-form-item>
        <a-form-item :label="$ui('留存天数')" required><a-input-number v-model:value="model.days" :min="0" :max="36500" :precision="0" /></a-form-item>
        <a-form-item :label="$ui('误删可恢复天数')" required><a-input-number v-model:value="model.recoveryDays" :min="0" :max="36500" :precision="0" /></a-form-item>
        <a-checkbox v-model:checked="model.enabled">{{ $ui('启用新规则') }}</a-checkbox>
      </template>
      <a-form-item name="basis" :label="$ui('依据编号')" :required="operation !== 'register' || !!model.targetId">
        <a-input v-model:value="model.basis" :maxlength="64" :placeholder="$ui('仅填写受控编号，不填个人资料')" />
      </a-form-item>
      <a-space wrap>
        <a-button type="primary" :loading="busy" html-type="submit">{{ destructive ? title('RESTRICT') : executing && current?.type === 'RESTORE' ? title('RESTORE') : $ui('确认') }}</a-button>
        <a-popconfirm v-if="destructive && current?.restoreUntil" :title="$ui('确认永久清除本单范围内的材料？')" @confirm="submit(true)">
          <a-button danger>{{ title('PERMANENT') }}</a-button>
        </a-popconfirm>
        <a-button @click="start()">{{ $ui('取消') }}</a-button>
      </a-space>
    </a-form>
    <a-timeline v-if="current?.history.length">
      <a-timeline-item v-for="(e, i) in current.history" :key="i">
        {{ displayTime(e.time) }} · #{{ e.actor }} · {{ title(e.operation) }} · {{ title(e.result) }}
      </a-timeline-item>
    </a-timeline>
  </a-drawer>
</template>

<style scoped lang="less">
  .toolbar { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; }
  .toolbar, section { margin-bottom: 18px; }
  .toolbar :deep(.ant-select) { min-width: 180px; }
  .ant-form { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(240px, 100%), 1fr)); gap: 0 16px; }
  h3, .ant-form > .ant-space, .ant-form > .ant-alert, .ant-form > p { grid-column: 1 / -1; }
  .ant-alert { margin-block-end: 14px; }
  .ant-timeline { margin-block-start: 28px; }
  .ant-picker, .ant-input-number { width: 100%; }
</style>
