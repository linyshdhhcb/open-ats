<script setup lang="ts">
  import { nextTick, onBeforeUnmount, onMounted, ref, shallowRef } from 'vue';
  import { post, type GuestAccess } from '/@/api/application/portal-api';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import PortalIntake from './portal-intake.vue';

  const props = defineProps<{ publication?: number; title?: string; loading: boolean; unavailable: boolean }>();
  const emit = defineEmits<{ leave: [] }>();
  const active = shallowRef<GuestAccess>();
  const intake = ref<InstanceType<typeof PortalIntake>>();
  const email = ref('');
  const credential = ref('');
  const busy = ref(false);
  const error = ref('');
  const heading = ref<HTMLElement>();
  const stored = ref(false);
  const editing = ref(false);
  const discard = ref(false);
  const copied = ref(false);
  let disposed = false;
  let pending: { email: string; requestId: string; credential: string } | undefined;
  const focus = () => nextTick(() => heading.value?.focus());
  onMounted(focus);
  onBeforeUnmount(() => {
    disposed = true;
    if (active.value) void post('guest/exit', {}, active.value.session).catch(() => {});
    pending = undefined;
    credential.value = '';
    active.value = undefined;
  });

  async function open() {
    if (busy.value || active.value) return;
    busy.value = true;
    error.value = '';
    try {
      const creating = !!props.publication;
      if (creating && (!pending || pending.email !== email.value)) {
        const raw = requestId();
        const uuid = [raw.slice(0,8), raw.slice(8,12), raw.slice(12,16), raw.slice(16,20), raw.slice(20)].join('-');
        pending = { email: email.value, requestId: uuid, credential: requestId() + requestId() };
      }
      const data = creating
        ? await post<GuestAccess>('guest/start', { ...pending, publicationId: props.publication })
        : await post<GuestAccess>('guest/resume', { credential: credential.value.trim() });
      if (disposed) {
        void post('guest/exit', {}, data.session).catch(() => {});
        return;
      }
      active.value = data;
      credential.value = creating ? pending!.credential : '';
      pending = undefined;
      editing.value = !creating;
      focus();
    } catch (e) {
      error.value = e instanceof Error ? e.message : '操作未完成，请重试';
    } finally { busy.value = false; }
  }
  function begin() {
    if (!stored.value) return;
    editing.value = true;
    credential.value = '';
    focus();
  }
  async function copy() {
    try { await navigator.clipboard.writeText(credential.value); copied.value = true; }
    catch { error.value = '请手动复制续填码'; }
  }
  defineExpose({
    canLeave: () => !active.value || (!busy.value && !intake.value?.pending &&
      (!intake.value?.dirty || window.confirm(intake.value.exitPrompt))),
  });

  async function leave(abandon = false) {
    if (busy.value || !active.value) return;
    if (!abandon && intake.value?.dirty && !window.confirm(intake.value.exitPrompt)) return;
    busy.value = true;
    try {
      await post(abandon ? 'guest/discard' : 'guest/exit', {}, active.value.session);
      active.value = undefined;
      emit('leave');
    } catch (e) {
      if (!abandon) { active.value = undefined; emit('leave'); }
      else error.value = e instanceof Error ? e.message : '操作未完成，请重试';
    } finally { busy.value = false; }
  }
</script>

<template>
  <main class="guest">
    <h1 tabindex="-1" ref="heading">{{ $ui(publication ? '免注册申请' : '续填与回执') }}</h1>
    <p v-if="loading && !active" role="status">{{ $ui('加载中…') }}</p>
    <p v-else-if="unavailable && !active" role="alert">{{ $ui('职位已下架或暂未开放') }}</p>
    <form v-else-if="!active" @submit.prevent="open">
      <template v-if="publication">
        <h2>{{ title }}</h2>
        <p>{{ $ui('邮箱只用于本次招聘联系。免注册申请不会创建账号或自动发送邮件。') }}</p>
        <label>{{ $ui('联系邮箱') }}<input v-model.trim="email" type="email" maxlength="120" autocomplete="email" required /></label>
      </template>
      <template v-else>
        <p>{{ $ui('只可恢复一份草稿或查看该次回执。续填码遗失时无法仅凭邮箱找回。') }}</p>
        <label>{{ $ui('续填码') }}<input v-model.trim="credential" type="password" autocomplete="off"
          required pattern="[0-9a-f]{64}" maxlength="64" :title="$ui('请输入完整的 64 位续填码')" /></label>
      </template>
      <button :disabled="busy">{{ $ui(publication ? '开始填写' : '核验续填码') }}</button>
    </form>
    <template v-else-if="!editing">
      <h2>{{ $ui('请单独保存续填码') }}</h2>
      <p>{{ $ui('持码人可读取本次申请资料。请妥善保管，勿转发或分享。') }}</p>
      <label>{{ $ui('续填码') }}<textarea readonly rows="3" :value="credential" @focus="($event.target as HTMLTextAreaElement).select()" /></label>
      <button type="button" class="secondary" @click="copy">{{ $ui('复制续填码') }}</button>
      <span role="status" v-if="copied">{{ $ui('已复制') }}</span>
      <label><input type="checkbox" v-model="stored" /> {{ $ui('我已保存续填码') }}</label>
      <button :disabled="!stored" @click="begin">{{ $ui('继续填写') }}</button>
    </template>
    <PortalIntake v-else ref="intake" :key="active.session" :session="active.session" :guest="active" />
    <p v-if="error" role="alert">{{ $ui(error) }}</p>
    <footer v-if="active" class="controls">
      <button class="secondary" :disabled="busy || intake?.pending" @click="leave()">{{ $ui('退出本次申请') }}</button>
      <button v-if="!editing || intake?.editable" class="secondary" :disabled="busy || intake?.pending"
        @click="discard = !discard">{{ $ui(discard ? '取消' : '放弃草稿') }}</button>
      <template v-if="discard && (!editing || intake?.editable)">
        <p role="alert">{{ $ui('放弃后无法再用此码恢复草稿。') }}</p>
        <button :disabled="busy || intake?.pending" @click="leave(true)">{{ $ui('确认放弃') }}</button>
      </template>
    </footer>
    <button v-else class="secondary" @click="emit('leave')">{{ $ui('返回职位列表') }}</button>
  </main>
</template>

<style scoped>
  .guest { width: min(100%, 720px); margin: 30px auto; background: white; padding: var(--panel-padding); border-radius: 18px; }
  h1 { font-size: clamp(22px, 4vw, 30px); margin: 0 0 16px; }
  label { display: block; margin-block: 16px; }
  input:not([type=checkbox]), textarea { display: block; margin-top: 6px; border: 1px solid #8898ae; width: 100%; padding: 10px; border-radius: 8px; font: inherit; }
  textarea { font-family: monospace; overflow-wrap: anywhere; }
  button { padding: 10px 18px; border: none; background: #154d98; color: white; border-radius: 8px; margin: 4px 10px 4px 0; }
  button:disabled { opacity: .55; cursor: default; }
  .controls { background: white; color: inherit; padding: 16px 0 0; margin-top: 20px; border-top: 1px solid #e1e6ee; }
  .secondary { background: #edf4ff; color: #154d98; }
  [role=alert] { color: #ac2727; }
</style>
