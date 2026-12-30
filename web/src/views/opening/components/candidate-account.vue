<script setup lang="ts">
  import { onMounted, onUnmounted, ref } from 'vue';
  import { post, portalApi } from '/@/api/application/portal-api';
  import CareerAction from '/@/components/opening/career-action.vue';
  import CandidatePortal from '../../application/candidate-portal.vue';

  const props = defineProps<{ publication?: number; token: string; title?: string; testEmail?: string }>();
  const emit = defineEmits<{ login: [string]; logout: []; jobs: [] }>();
  interface Item {
    accessId: number;
    title: string;
    stage: string;
    applicationId?: number;
  }
  const email = ref('');
  const testing = ref(false);
  const password = ref('');
  function toggleTestLogin() {
    testing.value = !testing.value;
    email.value = testing.value ? props.testEmail || '' : '';
    password.value = proof.value = error.value = info.value = '';
  }
  const proof = ref('');
  const reference = ref('');
  const confirmation = ref('');
  const child = ref('');
  const entries = ref<Item[]>([]);
  const busy = ref(false);
  const error = ref('');
  const info = ref('');
  const account = (path: string, body = {}) => post<string>('account/' + path, body, props.token);

  async function run(action: () => Promise<void>) {
    if (busy.value) return;
    busy.value = true;
    error.value = info.value = '';
    try {
      await action();
    } catch (e) {
      error.value = e instanceof Error ? e.message : '请重试';
    } finally {
      busy.value = false;
    }
  }
  async function refresh(token = props.token) {
    entries.value = await post<Item[]>('account/mine', {}, token);
  }
  async function send() {
    await account('send', { email: email.value });
    proof.value = '';
    info.value = '请查收登录核验码，10 分钟内有效。';
  }
  async function login() {
    const key = testing.value && props.testEmail
      ? await account('test-login', { email: email.value, password: password.value })
      : await account('login', { email: email.value, proof: proof.value });
    password.value = '';
    proof.value = email.value = '';
    emit('login', key);
    await refresh(key);
  }
  async function bind() {
    await account('bind', { reference: reference.value, proof: confirmation.value });
    reference.value = confirmation.value = '';
    info.value = '已关联这份申请';
    await refresh();
  }
  async function requestBinding() {
    await portalApi.request(reference.value);
    confirmation.value = '';
    info.value = '核验码已发往原申请登记邮箱。';
  }
  async function open(id?: number) {
    child.value = await account(id ? 'open' : 'draft', { id: id || props.publication });
  }
  async function close() {
    child.value = '';
    await refresh();
  }
  async function logout() {
    try {
      await account('logout');
    } finally {
      emit('logout');
    }
  }
  function clear() {
    child.value = proof.value = confirmation.value = reference.value = email.value = '';
  }
  onMounted(() => {
    if (props.token) void run(() => refresh());
  });
  onUnmounted(clear);
</script>

<template>
  <div class="identity">
    <div class="account-actions">
      <button @click="emit('jobs')">{{ $ui('← 浏览职位') }}</button>
      <button v-if="token" :disabled="busy" @click="run(logout)">{{ $ui('退出登录') }}</button>
    </div>
    <CandidatePortal v-if="child" :access="child" @close="run(close)" />
    <form v-else-if="!token" @submit.prevent="run(login)">
      <h1>{{ $ui('候选人登录') }}</h1>
      <p>{{ title ? $ui('登录后申请 · ') + title : $ui('查看申请进度、预约面试和答复录用通知') }}</p>
      <label>{{ $ui('电子邮箱') }}<input v-model.trim="email" type="email" :placeholder="$ui('请输入邮箱地址')" autocomplete="email" maxlength="120" required /></label>
      <label v-if="testing">{{ $ui('测试账号密码') }}<input v-model="password" type="password" autocomplete="current-password" required /></label>
      <label v-else>{{ $ui('邮件核验码') }}</label>
      <div v-if="!testing" class="proof">
        <input v-model.trim="proof" :aria-label="$ui('邮件核验码')" :placeholder="$ui('粘贴邮件中的核验码')" maxlength="64" autocomplete="one-time-code" required />
        <button type="button" :disabled="busy || !email" @click="run(send)">{{ $ui('发送核验码') }}</button>
      </div>
      <CareerAction class="primary" type="submit" :disabled="busy">{{ $ui('登录') }}</CareerAction>
      <button v-if="testEmail" type="button" :disabled="busy" @click="toggleTestLogin">{{ testing ? $ui('使用邮箱验证码') : $ui('使用测试账号密码') }}</button>
      <p v-if="!testing">{{ $ui('首次验证邮箱后自动创建账号。历史申请需逐份核验关联。') }}</p>
      <a href="?portal">{{ $ui('使用原访问码办理单份申请') }}</a>
    </form>
    <section v-else>
      <h1>{{ $ui('我的申请') }}</h1>
      <CareerAction v-if="publication" class="primary" :disabled="busy" @click="run(() => open())">{{ $ui('新建申请 ·') }} {{ title }}</CareerAction>
      <p v-if="!entries.length && !busy">{{ $ui('暂无已关联的草稿或应聘。') }}</p>
      <button v-for="row in entries" :key="row.accessId" class="entry" :disabled="busy" @click="run(() => open(row.accessId))">
        <strong>{{ row.title }} · #{{ row.applicationId || row.accessId }}</strong
        ><span>{{ $ui(row.stage) }} →</span>
      </button>
      <details>
        <summary>{{ $ui('关联历史申请') }}</summary>
        <p>{{ $ui('仅可关联与登录邮箱一致的单份申请。请填写原访问码并再次核验。') }}</p>
        <form @submit.prevent="run(bind)">
          <label>{{ $ui('原访问码') }}<input v-model.trim="reference" maxlength="64" autocomplete="off" required /></label>
          <div class="proof">
            <input v-model.trim="confirmation" :aria-label="$ui('历史申请核验码')" :placeholder="$ui('历史申请核验码')" required maxlength="64" />
            <button type="button" :disabled="!reference || busy" @click="run(requestBinding)">{{ $ui('发送核验邮件') }}</button>
          </div>
          <CareerAction class="primary" type="submit" :disabled="busy">{{ $ui('确认关联') }}</CareerAction>
        </form>
      </details>
    </section>
    <p v-if="error" role="alert">{{ $ui(error) }}</p>
    <p v-if="info" role="status">{{ $ui(info) }}</p>
  </div>
</template>

<style scoped>
  .identity {
    max-width: 620px;
    margin: clamp(18px, 3vw, 34px) auto;
    background: white;
    padding: var(--panel-padding);
    border-radius: 18px;
    box-shadow: 0 12px 52px #0e285111;
  }
  .account-actions,
  .entry,
  .proof {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--control-gap);
  }
  label {
    display: grid;
    gap: var(--icon-gap);
    margin: var(--group-gap) 0 var(--icon-gap);
  }
  input {
    padding: 10px 14px;
    border: 1px solid #cbd4e1;
    border-radius: 24px;
    min-width: 0;
    flex: 1;
    font: inherit;
  }
  button,
  a,
  summary {
    color: var(--brand);
    cursor: pointer;
    border: 0;
    background: none;
    font: inherit;
  }
  p {
    color: #586477;
    line-height: 1.7;
    font-size: 14px;
  }
  .primary {
    width: 100%;
    margin: var(--group-gap) 0 0;
  }
  button:disabled {
    opacity: 0.55;
    cursor: default;
  }
  .entry {
    width: 100%;
    padding: 20px 0;
    border-bottom: 1px solid #e4eaf1;
    text-align: left;
  }
  details {
    margin-top: var(--group-gap);
  }
  [role='alert'] {
    color: #a62531;
  }
</style>
