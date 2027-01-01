<script setup lang="ts">
  import { ui, uiDateTime } from '/@/i18n/ui';
  import { useI18n } from 'vue-i18n';
  import { ref, nextTick, onMounted, onScopeDispose } from 'vue';
  import { readPortalPdf, uploadPortalPdf, portalApi, type PortalProfile } from '/@/api/application/portal-api';

  import { displaySlotTime } from '../interview/schedule-policy';
  import ResumeMarkdown from '../candidate/components/resume-markdown.vue';
  import { formatSalary } from '../offer/offer-policy';
  import PortalIntake from './portal-intake.vue';
  import PortalConsent from './components/portal-consent.vue';
  import { consentState, type ConsentPurpose } from '/@/utils/portal-consent-utils';
  const intake = ref<InstanceType<typeof PortalIntake>>();
  const publication = Number(new URLSearchParams(location.search).get('draft'));
  const reference = ref('');
  const newReference = ref('');
  const ticket = ref('');
  const recoveryProof = ref('');
  async function recover(sendOnly: boolean) {
    const code = await portalApi.recover(ticket.value, sendOnly ? undefined : recoveryProof.value);
    recoveryProof.value = '';
    if (code) {
      clearPrivateState();
      newReference.value = code;
      notice.value = '邮箱已更换，原访问码已失效。请单独保存新访问码。';
    } else notice.value = '请在十分钟内输入新邮箱收到的核验码。';
  }
  const proof = ref(new URLSearchParams(location.hash.slice(1)).get('proof') || '');
  if (location.hash) history.replaceState(null, '', location.pathname + location.search);
  const email = ref('');
  const replacement = ref('');
  const oldProof = ref('');
  const newProof = ref('');
  const profile = ref<PortalProfile>();
  const { locale } = useI18n();
  const viewerZone = Intl.DateTimeFormat().resolvedOptions().timeZone;
  const props = defineProps<{ access?: string; manualReview?: boolean }>();
  const emit = defineEmits(['close']);
  const session = ref(props.access || '');
  onMounted(() => { if (session.value) void run(refresh); });
  const busy = ref(false);
  const notice = ref('');
  const failure = ref('');
  const entryHeading = ref<HTMLElement>();
  const feedback = ref<HTMLElement>();
  const outcome = ref<HTMLElement>();
  const changing = ref(false);

  const supplementText = ref('');
  const supplementAsset = ref<string>();
  const supplementFile = ref('');
  let supplementKey = crypto.randomUUID();
  function renewSupplementKey() { supplementKey = crypto.randomUUID(); }
  async function attach(event: Event) {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (!file) return;
    await run(async () => {
      supplementAsset.value = (await uploadPortalPdf(session.value, file)).assetId;
      supplementFile.value = file.name;
      supplementKey = crypto.randomUUID();
    });
  }
  async function supplement() {
    await portalApi.supplement(session.value, { requestId: supplementKey, resumeText: supplementText.value, assetId: supplementAsset.value });
    resetSupplement();
    await refresh();
    notice.value = '本次应聘已保存新材料版本';
  }
  function resetSupplement() {
    supplementText.value = supplementFile.value = '';
    supplementAsset.value = undefined;
    supplementKey = crypto.randomUUID();
  }
  async function respond(decision: 'ACCEPT' | 'REJECT') {
    const offer = profile.value?.offer;
    const prompt = decision === 'ACCEPT' ? '确认接受此录用？提交后如需变更，请联系招聘负责人。' : '确认拒绝此录用？提交后如需变更，请联系招聘负责人。';
    if (!offer || !Number.isSafeInteger(offer.issueSeq) || offer.issueSeq < 1 || !window.confirm(offer.title + '\n' + ui(prompt))) return;
    profile.value = await portalApi.respond(session.value, offer, decision);
    notice.value = decision === 'ACCEPT' ? '已接受录用，待到岗' : '已拒绝录用';
  }
  const delayedDate = ref('');
  const explanation = ref('');
  async function join(operation: string, file?: File) {
    const plan = profile.value?.joining;
    if (!plan || (operation === 'UPLOAD' && !file)) return;
    if (operation === 'ABANDON' && !window.confirm(ui('确认放弃入职？'))) return;
    const token = session.value;
    const updated = await portalApi.joining(token, { offerId: plan.offerId, version: plan.version, operation,
      date: operation === 'DELAY' ? delayedDate.value : undefined,
      reason: explanation.value.trim() || operation, pdf: file ? await readPortalPdf(file) : undefined });
    if (token === session.value) {
      profile.value = updated;
      delayedDate.value = explanation.value = '';
      notice.value = '已提交';
    }
  }
  function uploadJoining(event: Event) {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (file) run(() => join('UPLOAD', file));
  }
  async function withdraw() {
    if (!profile.value?.activeVersion || !window.confirm(ui('确认撤回本次应聘？普通阶段撤回后无法恢复，录用阶段将由招聘团队核实。'))) return;
    profile.value = await portalApi.withdraw(session.value, profile.value.activeVersion);
  }
  const choice = ref<number>();
  async function cancelBooking(id: number, version: number) {
    if (!window.confirm(ui('只取消本场面试，应聘继续有效。确认取消？'))) return;
    profile.value = await portalApi.cancelBooking(session.value, id, version);
    choice.value = undefined;
    notice.value = '已取消本场面试，应聘继续有效。';
  }
  async function book() {
    if (!choice.value || !profile.value) return;
    const slots = profile.value.options;
    const chosen = slots.find(item => item.optionId === choice.value);
    if (!chosen) return;
    const previous = slots.find(item => item.roundNo === chosen.roundNo && item.selected)?.optionId;
    profile.value = await portalApi.book(session.value, choice.value, previous, chosen.arrangementVersion);
    choice.value = undefined;
    notice.value = '面试预约已更新';
  }
  function clear() {
    choice.value = undefined;
    resetSupplement();
    profile.value = undefined;
    session.value = '';
    replacement.value = oldProof.value = newProof.value = proof.value = '';
    changing.value = false;
  }
  function clearPrivateState() {
    clear();
    ticket.value = recoveryProof.value = newReference.value = reference.value = email.value = '';
  }
  window.addEventListener('pagehide', clearPrivateState);
  onScopeDispose(() => {
    window.removeEventListener('pagehide', clearPrivateState);
    clearPrivateState();
  });

  async function run(action: () => Promise<void>) {
    if (busy.value) return;
    busy.value = true;
    failure.value = notice.value = '';
    try {
      await action();
    } catch (error) {
      failure.value = error instanceof Error ? error.message : '操作失败，请重试';
    } finally {
      busy.value = false;
      await nextTick();
      if (failure.value) feedback.value?.focus();
      else if (notice.value && profile.value) outcome.value?.focus();
      else if (action === verify && profile.value) entryHeading.value?.focus();
    }
  }
  async function draft() {
    reference.value = await portalApi.draft(publication, email.value);
    email.value = '';
    notice.value = '请先保存访问码。此码只对应当前草稿，核验邮箱后可查看。';
  }
  async function review() {
    await portalApi.review(reference.value);
    notice.value = '如访问码对应正式应聘，招聘负责人将看到核实请求。请联系负责人完成身份确认。';
  }
  async function send() {
    await portalApi.request(reference.value);
    proof.value = '';
    notice.value = '核验码已发至登记邮箱，10 分钟内有效。请使用最新一封邮件。';
  }
  async function verify() {
    session.value = await portalApi.verify(reference.value, proof.value);
    proof.value = '';
    await refresh();
  }
  async function refresh() {
    try {
      profile.value = await portalApi.profile(session.value);
      await intake.value?.refreshReceipt();
    } catch (error) {
      clear();
      throw error;
    }
  }
  async function consent(purpose: ConsentPurpose) {
    if (!profile.value) return;
    profile.value = await portalApi.consent(session.value, profile.value, purpose);
    const granted = consentState(profile.value, purpose)?.granted;
    notice.value = purpose === 'INTERVIEW_CONTACT'
      ? granted ? '已同意接收面试预约邮件' : '已撤销面试邮件授权'
      : granted ? '已同意人才储备联系' : '已撤销人才储备联系授权';
  }
  async function change() {
    await portalApi.change(session.value, replacement.value);
    oldProof.value = newProof.value = '';
    changing.value = true;
    notice.value = '核验码已分别发送至原邮箱和新邮箱，10 分钟内有效。';
  }
  async function confirm() {
    const next = await portalApi.confirm(session.value, oldProof.value, newProof.value);
    clearPrivateState();
    newReference.value = next;
    notice.value = '邮箱已更换，原访问码已失效。请单独保存新访问码。';
  }
  async function logout() {
    await portalApi.logout(session.value);
    clear();
    reference.value = '';
    notice.value = '已退出';
    emit('close');
  }
</script>

<template>
  <main>
    <a v-if="!access" href="/careers.html">{{ $ui('← 招聘职位') }}</a>
    <h1>{{ $ui('候选人自助') }}</h1>
    <fieldset :disabled="busy">
      <section v-if="newReference">
        <label>{{ $ui('新访问码') }}<textarea readonly autocomplete="off" :value="newReference" /></label>
        <button type="button" @click="newReference = ''; emit('close')">{{ $ui('已保存并退出') }}</button>
      </section>
      <template v-else-if="!profile && !access">
        <form v-if="publication && !reference" @submit.prevent="run(draft)">
          <label>{{ $ui('草稿联系邮箱') }}<input v-model.trim="email" required type="email" maxlength="120" /></label>
          <p>{{ $ui('已有同一职位的申请？请先使用原访问码核验，继续办理原申请。') }}</p>
          <button>{{ $ui('创建草稿访问码') }}</button>
        </form>
        <p>{{ $ui('每个访问码仅对应一份草稿或应聘。请单独保管，避免与核验邮件一起转发。') }}</p>
        <details v-if="!publication && manualReview">
          <summary>{{ $ui('已取得人工复核码') }}</summary>
          <form autocomplete="off" @submit.prevent="run(() => recover(false))">
            <label>{{ $ui('复核码') }}<input v-model.trim="ticket" type="password" required maxlength="64" /></label>
            <button type="button" class="secondary" :disabled="!ticket" @click="run(() => recover(true))">{{ $ui('验证新邮箱') }}</button>
            <label>{{ $ui('新邮箱核验码') }}<input v-model.trim="recoveryProof" required maxlength="64" /></label>
            <button>{{ $ui('确认改绑') }}</button>
          </form>
        </details>
        <form autocomplete="off" @submit.prevent="run(verify)">
          <p v-if="proof">{{ $ui('已填写核验码，请输入独立访问码。重新发送会使当前核验码失效。') }}</p>
          <label>{{ $ui('访问码') }}<input v-model.trim="reference" required maxlength="64" /></label>
          <button type="button" class="secondary" :disabled="!reference" @click="run(send)">{{ $ui('发送核验邮件') }}</button>
          <button v-if="!publication" type="button" class="secondary" :disabled="!reference" @click="run(review)">{{ $ui('申请人工核实') }}</button>
          <label>{{ $ui('邮件核验码') }}<input v-model.trim="proof" required maxlength="64" /></label>
          <button>{{ $ui('核验并进入') }}</button>
        </form>
      </template>
      <template v-else-if="profile">
        <h2 ref="entryHeading" tabindex="-1">{{ profile.applicationId ? $ui('应聘 #') + profile.applicationId : $ui('申请 · 发布 #') + profile.publicationId }}</h2>
        <p>{{ $ui('已核验邮箱 ·') }} {{ profile.email }}</p>
        <button class="secondary" @click="run(refresh)">{{ $ui('刷新') }}</button>
        <button class="secondary" @click="run(logout)">{{ access ? $ui('返回我的申请') : $ui('退出') }}</button>
        <PortalIntake ref="intake" :key="session" :session="session" @accepted="run(refresh)" />
        <section v-if="profile.applicationId">
          <h2>{{ $ui('应聘进度') }}</h2>
          <ol><li v-for="(step, index) in profile.progress" :key="index">{{ $ui(step.label) }} · {{ new Date(step.enteredAt).toLocaleString(locale.replace('_', '-')) }}</li></ol>
          <p v-for="round in profile.cancelledRounds" :key="'cancelled-' + round">{{ $ui('面试轮次') }} {{ round }} · {{ $ui('已取消') }}</p>
          <PortalConsent :profile="profile" purpose="INTERVIEW_CONTACT" :revoke-only="!!profile.withdrawal"
            @change="purpose => run(() => consent(purpose))" />
          <form v-if="profile.options.length" @submit.prevent="run(book)">
            <h2>{{ $ui('预约面试或改期') }}</h2>
            <p v-for="slot in profile.options" :key="slot.optionId">
              <input :id="'slot-' + slot.optionId" v-model="choice" type="radio" name="slot" :value="slot.optionId" />
              <label :for="'slot-' + slot.optionId">{{ $ui('面试轮次') }} {{ slot.roundNo }} · {{ slot.selected ? $ui('已约 · ') : '' }}
                {{ displaySlotTime(slot.startsAt, slot.zoneId, locale) }} –
                {{ displaySlotTime(slot.endsAt, slot.zoneId, locale) }} · {{ slot.zoneId }} · {{ slot.location }}
                <small v-if="viewerZone && viewerZone !== slot.zoneId">({{ viewerZone }} · {{ displaySlotTime(slot.startsAt, viewerZone, locale) }} – {{ displaySlotTime(slot.endsAt, viewerZone, locale) }})</small></label>
              <button v-if="slot.selected" type="button" class="secondary"
                @click="run(() => cancelBooking(slot.optionId, slot.arrangementVersion))">{{ $ui('取消本场面试') }}</button>
            </p>
            <button :disabled="!choice">{{ $ui('确认预约') }}</button>
          </form>
          <p v-if="profile.withdrawal">{{ profile.withdrawal === 'PENDING' ? $ui('已登记撤回意向，等待招聘团队核实') : $ui('已撤回应聘') }}</p>
          <template v-else-if="profile.activeVersion">
          <section v-if="profile.joining">
            <h2>{{ $ui('入职计划') }}</h2>
            <p>{{ profile.joining.plannedDate || $ui('未约定') }} · {{ $ui(profile.joining.planConfirmed ? '已确认' : '待确认') }}</p>
            <p v-if="profile.joining.requestedDate">{{ $ui('延期审核中') }} · {{ profile.joining.requestedDate }}</p>
            <button v-else-if="profile.joining.plannedDate && !profile.joining.planConfirmed" @click="run(() => join('CONFIRM'))">{{ $ui('确认计划日') }}</button>
            <label>{{ $ui('入职资料') }} PDF · 10 MB · v{{ profile.joining.materialRevision }}
              {{ $ui(profile.joining.materialVerified ? '已核验' : '待核验') }}
              <input type="file" accept="application/pdf" @change="uploadJoining" />
            </label>
            <label>{{ $ui('申请原因') }}<input v-model="explanation" maxlength="200" /></label>
            <template v-if="profile.joining.plannedDate && !profile.joining.requestedDate">
              <label>{{ $ui('拟延期至') }}<input v-model="delayedDate" type="date" /></label>
              <button :disabled="!explanation.trim() || !delayedDate" @click="run(() => join('DELAY'))">{{ $ui('申请延期') }}</button>
            </template>
            <button class="secondary" :disabled="!explanation.trim()" @click="run(() => join('ABANDON'))">{{ $ui('放弃入职') }}</button>
          </section>
          <p v-if="profile.offerNotice">{{ $ui(profile.offerNotice === 'CORRECTING' ? '录用条款更正中，旧版已失效，请等待重新发放。'
            : profile.offerNotice === 'WITHDRAWN' ? '录用已撤回' : '录用已过期') }}</p>
          <section v-if="profile.offer">
            <h2>{{ $ui('录用通知 ·') }} {{ profile.offer.title }}</h2>
            <p>{{ $ui('录用版本') }} {{ profile.offer.contentVersion }} · {{ $ui('发放轮次') }} {{ profile.offer.issueSeq || '—' }}</p>
            <p v-if="profile.offer.deadline">{{ $ui('答复截止时间') }} {{ uiDateTime(profile.offer.deadline) }}</p>
            <p>{{ profile.offer.location }} {{ $ui('· 约定到岗日') }} {{ profile.offer.agreedDate || $ui('未约定') }}</p>
            <ResumeMarkdown v-if="profile.offer.body" :text="profile.offer.body" />
            <p v-for="(item, index) in profile.offer.items" :key="index">{{ item.label }} · {{ formatSalary(item.amount, profile.offer.currency, profile.offer.period, $ui) }}</p>
            <p>{{ $ui('薪资') }} {{ formatSalary(profile.offer.amount, profile.offer.currency, profile.offer.period, $ui) }}</p>
            <template v-if="Number.isSafeInteger(profile.offer.issueSeq) && profile.offer.issueSeq > 0">
              <button @click="run(() => respond('ACCEPT'))">{{ $ui('接受录用') }}</button>
              <button class="secondary" @click="run(() => respond('REJECT'))">{{ $ui('拒绝录用') }}</button>
            </template>
            <p v-else role="alert">{{ $ui('发放轮次缺失，请刷新后核实录用通知') }}</p>
          </section>
          <button v-if="!profile.joining" class="secondary" @click="run(withdraw)">{{ $ui('撤回本次应聘') }}</button>
          <h2>{{ $ui('补充本次应聘材料') }}</h2>
          <p v-if="profile.supplementRequest" role="status">{{ $ui('招聘团队补件要求 ·') }} {{ profile.supplementRequest }}</p>
          <form @submit.prevent="run(supplement)">
            <label>{{ $ui('新版简历正文（Markdown）') }}<textarea v-model="supplementText" rows="4" maxlength="10000" @input="renewSupplementKey"></textarea></label>
            <label>{{ $ui('新版 PDF（最多 10 MB）') }}<input type="file" accept="application/pdf" @change="attach" /></label>
            <p v-if="supplementFile">{{ supplementFile }}</p>
            <button :disabled="!supplementText.trim() && !supplementAsset">{{ $ui('提交补件') }}</button>
          </form>
          </template>
          <PortalConsent :profile="profile" purpose="TALENT" @change="purpose => run(() => consent(purpose))" />
        </section>
        <section>
          <h2>{{ $ui('更换联系邮箱') }}</h2>
          <form @submit.prevent="run(change)">
            <label>{{ $ui('新邮箱') }}<input v-model.trim="replacement" type="email" maxlength="120" required @input="changing = false" /></label>
            <button>{{ $ui('核验两个邮箱') }}</button>
          </form>
          <form v-if="changing" autocomplete="off" @submit.prevent="run(confirm)">
            <label>{{ $ui('原邮箱核验码') }}<input v-model.trim="oldProof" required /></label>
            <label>{{ $ui('新邮箱核验码') }}<input v-model.trim="newProof" required /></label>
            <button>{{ $ui('确认更换并退出') }}</button>
          </form>
        </section>
      </template>
    </fieldset>
    <p v-if="failure" role="alert" ref="feedback" tabindex="-1">{{ $ui(failure) }}</p>
    <h2 v-if="notice && profile" ref="outcome" tabindex="-1" class="outcome">{{ $ui(notice) }}</h2>
    <p v-else-if="notice" role="status">{{ $ui(notice) }}</p>
    <p>{{ $ui('原邮箱无法使用或访问码遗失时，请联系本次招聘负责人进行人工身份核对。') }}</p>
  </main>
</template>

<style scoped>
  main { max-width: 580px; margin: 40px auto; padding: 0 5vw; color: #182944; font: 16px/1.6 system-ui, sans-serif; overflow-wrap: anywhere; }
  fieldset { padding: 0; margin: 0; border: none; min-width: 0; }
  section { margin-top: 24px; border-top: 1px solid #dae2ed; }
  label { display: grid; gap: 5px; margin: 14px 0; }
  .outcome { font-size: 1rem; scroll-margin: 1rem; }
  textarea { width: 100%; box-sizing: border-box; }
  input, button { border: 1px solid #bbc8d8; border-radius: 8px; padding: 10px; font: inherit; min-width: 0; }
  button { background: #154d98; color: white; border: 0; padding: 9px 18px; margin-right: 10px; cursor: pointer; }
  a, .secondary { color: #154d98; }
  .secondary { background: #edf4ff; }
  button:disabled { opacity: .55; }
  [role="alert"] { color: #ac2727; }
  [role="status"] { color: #126155; }
</style>
