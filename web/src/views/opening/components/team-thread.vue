<script setup lang="ts">
  import { computed, ref, shallowRef, watch } from 'vue';
  import { useAuthorizedQuery } from '/@/composables/use-authorized-query';
  import { stageLabels } from '/@/utils/application-stage-utils';
  import { useUserStore } from '/@/store/auth/user-store';
  import { ui } from '/@/i18n/ui';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import { teamApi, type Kind, type TeamItem, type TeamJob, type Write } from '/@/api/opening/team-api';

  const props = defineProps<{ job: TeamJob; company: number }>();
  const user = useUserStore();
  const app = shallowRef(props.job.applicationId);
  const key = computed(() => ({ employee: user.employeeId, company: props.company, id: props.job.openingId, app: app.value }));
  const { data, loading, refresh } = useAuthorizedQuery(
    () => key.value,
    async q => (await teamApi.thread(q.company, q.id, q.app)).data);
  const labels = { COMMENT: '评论', FOLLOW: '关注', MEMBER: '职位成员', READER: '单条协助', TASK: '派单', DELEGATE: '临时代理' };
  const kind = ref<Kind>('COMMENT');
  const content = ref('');
  const target = ref<number>();
  const start = ref('');
  const end = ref('');
  const task = ref<number>();
  const replacing = shallowRef<TeamItem>();
  function replaceTask(item: TeamItem) {
    kind.value = 'TASK';
    reset();
    replacing.value = item;
    content.value = item.body;
  }
  const busy = ref(false);
  const retry = shallowRef<Write>();
  const roles = computed<Kind[]>(() => {
    const actions: Kind[] = ['COMMENT', 'FOLLOW'];
    if (data.value?.manage) actions.push(app.value ? 'READER' : 'MEMBER', 'TASK');
    if (mine.value.length) actions.push('DELEGATE');
    return actions;
  });
  const timed = computed(() => !['COMMENT','FOLLOW'].includes(kind.value));
  const people = computed(() => (data.value?.people ?? [])
    .filter(p => p.active || ['MEMBER','READER'].includes(kind.value))
    .map(p => ({ value: p.employee, label: p.name + ' · #' + p.employee })));
  const mine = computed(() => (data.value?.items ?? []).filter(i => i.kind === 'TASK' && !i.closed_at && i.active && i.target === user.employeeId));
  function reset() {
    replacing.value = undefined;
    target.value = task.value = undefined;
    content.value = start.value = end.value = '';
  }
  watch(kind, reset, { flush: 'sync' });
  watch(app, () => { kind.value = 'COMMENT'; reset(); });
  function mayClose(item: TeamItem) {
    if (item.closed_at || item.kind === 'COMMENT') return false;
    if (item.kind === 'TASK') return item.target === user.employeeId;
    if (item.kind === 'DELEGATE') return item.actor === user.employeeId || (item.target === user.employeeId && item.active);
    return item.actor === user.employeeId || (!!data.value?.manage && item.kind !== 'FOLLOW');
  }
  const ready = computed(() => {
    if (!data.value || busy.value) return false;
    if (timed.value && (!target.value || !end.value || Date.parse(end.value) <= Math.max(Date.now(), start.value ? Date.parse(start.value) : 0))) return false;
    if (kind.value === 'DELEGATE') return !!task.value;
    return !['COMMENT','TASK'].includes(kind.value) || !!content.value.trim();
  });
  async function send() {
    if (!ready.value && !retry.value || busy.value) return;
    busy.value = true;
    const input = retry.value ?? { openingId: props.job.openingId, applicationId: app.value,
      expectedVersion: props.job.version, kind: kind.value, replaceTask: replacing.value?.id, taskVersion: replacing.value?.version, target: target.value,
      body: kind.value === 'DELEGATE' ? String(task.value) : content.value.trim(),
      startsAt: start.value ? new Date(start.value).toISOString() : undefined,
      endsAt: end.value ? new Date(end.value).toISOString() : undefined, requestId: requestId() };
    try {
      await teamApi.write(input);
      retry.value = undefined;
      reset();
      kind.value = 'COMMENT';
      refresh();
    } catch (error) {
      if (error && typeof error === 'object' && 'data' in error) {
        retry.value = undefined;
        reset();
        refresh();
      } else retry.value = input;
    } finally { busy.value = false; }
  }
  async function close(item: TeamItem) {
    if (busy.value) return;
    busy.value = true;
    try {
      const delegated = item.kind === 'DELEGATE' && item.target === user.employeeId;
      await teamApi.close(props.job.openingId, app.value, delegated ? Number(item.body) : item.id, delegated ? item.taskVersion! : item.version);
    } finally { busy.value = false; refresh(); }
  }
</script>

<template>
  <h3>{{ job.title }}</h3>
  <a-select v-if="!job.applicationId" v-model:value="app" :aria-label="$ui('应聘范围')" allow-clear
    :disabled="busy || !!retry" :placeholder="$ui('整个职位')" style="width:100%"
    :options="data?.applications.map(value => ({ value, label: ui('应聘 #') + value }))" />
  <p v-else>{{ $ui('应聘 #') }}{{ app }}</p>
  <a-spin v-if="loading" />
  <a-result v-else-if="!data" status="warning" :title="$ui('事项已更新或已无权查看')" />
  <template v-else>
    <p v-if="data.stage">{{ $ui('应聘阶段') }} · {{ $ui(stageLabels[data.stage as keyof typeof stageLabels] || data.stage) }}</p>
    <p v-if="replacing">{{ $ui('改派') }} #{{ replacing.id }}
      <a-button :disabled="busy || !!retry" @click="reset">{{ $ui('取消') }}</a-button>
    </p>
    <a-form layout="vertical" :disabled="busy || !!retry" @submit.prevent>
      <a-form-item :label="$ui('协作方式')">
        <a-radio-group v-model:value="kind" :options="roles.map(value => ({ value, label: ui(labels[value]) }))" />
      </a-form-item>
      <a-form-item v-if="kind === 'DELEGATE'" :label="$ui('指定任务')">
        <a-select v-model:value="task" :options="mine.map(i => ({ value: i.id, label: '#' + i.id + ' ' + i.body }))" />
      </a-form-item>
      <a-form-item v-if="kind !== 'FOLLOW'" :label="kind === 'COMMENT' ? $ui('@成员（可选）') : $ui('接收人')" :required="timed">
        <a-select v-model:value="target" :aria-label="$ui('接收人')" :options="people" allow-clear show-search option-filter-prop="label" />
      </a-form-item>
      <a-form-item v-if="['COMMENT','TASK'].includes(kind)" :label="$ui('内容')" required>
        <a-textarea v-model:value="content" :aria-label="$ui('内容')" :rows="3" :maxlength="500" />
      </a-form-item>
      <a-space v-if="timed" wrap>
        <a-form-item :label="$ui('开始时间')"><a-input v-model:value="start" type="datetime-local" :aria-label="$ui('开始时间')" /></a-form-item>
        <a-form-item :label="$ui('截止时间')" required><a-input v-model:value="end" type="datetime-local" :aria-label="$ui('截止时间')" /></a-form-item>
      </a-space>
    </a-form>
    <a-space wrap>
      <a-button type="primary" :loading="busy" :disabled="!ready && !retry" @click="send">{{ retry ? $ui('按原请求重试') : $ui('确认提交') }}</a-button>
      <a-button :disabled="busy" @click="retry = undefined; refresh()">{{ $ui('刷新核对') }}</a-button>
    </a-space>
    <article v-for="item in data.items" :key="item.id">
      <strong>{{ $ui(labels[item.kind]) }} #{{ item.id }}</strong> · #{{ item.actor }} <span v-if="item.target !== item.actor">→ #{{ item.target }}</span>
      <a-tag v-if="item.closed_at">{{ $ui('已结束') }}</a-tag>
      <a-tag v-else-if="item.overdue" color="red">{{ $ui('已逾期') }}</a-tag>
      <a-tag v-else-if="!item.active">{{ $ui('不在有效期') }}</a-tag>
      <a-tag v-if="item.unassigned" color="orange">{{ $ui('待分配') }}</a-tag>
      <a-button v-if="data.manage && item.kind === 'TASK' && !item.closed_at" :disabled="busy || !!retry" @click="replaceTask(item)">{{ $ui('改派') }}</a-button>
      <p v-if="item.body">{{ item.body }} {{ item.taskBody }}</p>
      <small v-if="item.ends_at">{{ new Date(item.starts_at).toLocaleString() }} – {{ new Date(item.ends_at).toLocaleString() }}</small>
      <a-button v-if="mayClose(item)" type="link" :disabled="busy" @click="close(item)">
        {{ item.kind === 'TASK' || item.kind === 'DELEGATE' && item.target === user.employeeId ? $ui('完成任务') : $ui('撤销') }}
      </a-button>
    </article>
  </template>
</template>
<style scoped>
  h3 { margin: 0 0 12px; font-size: 18px; line-height: 1.5; overflow-wrap: anywhere; }
  form { margin-top: 16px; }
  article { margin-top: 20px; border-top: 1px solid var(--ant-color-border, #8884); padding-top: 14px; overflow-wrap: anywhere; }
  article small { display: block; margin-top: 6px; line-height: 1.6; }
  article p { margin: 8px 0; white-space: pre-wrap; }
</style>
