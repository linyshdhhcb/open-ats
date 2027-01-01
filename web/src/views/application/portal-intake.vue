<script setup lang="ts">
  import { uploadPortalPdf } from '/@/api/application/portal-api';
  import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue';
  import { portalApi, type GuestAccess, type IntakeState, type Answers } from '/@/api/application/portal-api';
  import { categories, fields } from '/@/types/opening/publication-types';
  import { useI18n } from 'vue-i18n';
  import { requestId } from '/@/utils/recruiting-id-utils';
  import { currentAnswers, formChanges, textFor } from '/@/utils/form-answer-utils';
  import type { FormAnswers } from '/@/types/application/form-types';
  import FormFields from '/@/components/application/form-fields.vue';
  import ResumeMarkdown from '../candidate/components/resume-markdown.vue';

  import { ui } from '/@/i18n/ui';
  const props = defineProps<{ session: string; guest?: GuestAccess }>();
  const emit = defineEmits<{ accepted: [] }>();
  const state = ref<IntakeState>();
  const form = computed(() => state.value?.form);
  const { locale } = useI18n();
  const questionnaire = computed(() => state.value?.questionnaire);
  const changed = computed(() => !!state.value?.formChanged);
  const changes = computed(() => questionnaire.value ? formChanges(questionnaire.value.definition, state.value?.previousForm?.definition) : []);
  const extra = ref<FormAnswers>({});
  const extraFields = ref<InstanceType<typeof FormFields>>();
  let attempt = { fingerprint: '', id: '' };
  const answers = ref<Answers>({});
  const confirmed = ref(false);
  const intent = ref(false);
  const filename = ref('');
  const busy = ref(false);
  const message = ref('');
  const failure = ref('');
  const review = ref(false);
  const removed = ref<string[]>([]);
  const expiring = ref(false);
  const reminder = window.setTimeout(() => { expiring.value = true; }, Math.max(0, (props.guest?.sessionMinutes ?? 30) - 5) * 60000);
  const saved = ref('');
  const initialized = ref(false);
  const saving = ref(false);
  const blocked = ref(false);
  const receipt = ref<HTMLElement>();
  const errorBlock = ref<HTMLElement>();
  const stepHeading = ref<HTMLElement>();
  let disposed = false;
  let debounce = 0;
  let flight: Promise<void> | undefined;
  const snapshot = computed(() => JSON.stringify([answers.value, extra.value]));
  const editable = computed(() => state.value?.status === 'DRAFT' || state.value?.status === 'CLOSED');
  const dirty = computed(() => initialized.value && !!form.value && saved.value !== snapshot.value);
  const pending = computed(() => busy.value || saving.value);
  const exitPrompt = computed(() => ui('尚有未保存的修改，确认退出吗？'));

  function schedule() {
    window.clearTimeout(debounce);
    if (failure.value || !props.guest || !dirty.value || pending.value || review.value || changed.value || blocked.value) return;
    debounce = window.setTimeout(() => {
      saving.value = true;
      failure.value = message.value = '';
      flight = write(false).catch(error => {
        blocked.value = true;
        failure.value = error instanceof Error ? error.message : '未完成，请重试';
      }).finally(() => {
        flight = undefined;
        saving.value = false;
        if (!disposed) schedule();
      });
    }, 1500);
  }
  watch([snapshot, busy, review], schedule);
  function warn(event: BeforeUnloadEvent) {
    if (dirty.value || pending.value) { event.preventDefault(); event.returnValue = ''; }
  }
  onMounted(() => window.addEventListener('beforeunload', warn));
  onUnmounted(() => {
    disposed = true;
    window.clearTimeout(debounce);
    window.clearTimeout(reminder);
    window.removeEventListener('beforeunload', warn);
  });
  watch(review, () => nextTick(() => stepHeading.value?.focus()));
  function check() {
    if (review.value) return run(() => write(true));
    if (blocked.value) { errorBlock.value?.focus(); return; }
    review.value = extraFields.value?.validate() ?? true;
  }
  const statuses = { ACCEPTED: '已正式受理', REVIEW: '待招聘团队核实', UNASSIGNED: '待分配负责人', DUPLICATE: '已核实为重复申请' };

  async function run(action: () => Promise<void>) {
    if (busy.value) return;
    window.clearTimeout(debounce);
    busy.value = true;
    try {
      if (flight) await flight;
      if (disposed || (blocked.value && action !== load && review.value)) return;
      failure.value = message.value = '';
      await action();
    } catch (error) {
      failure.value = error instanceof Error ? error.message : '未完成，请重试';
    } finally {
      busy.value = false;
      await nextTick();
      if (failure.value) errorBlock.value?.focus();
      else if (state.value?.receipt) receipt.value?.focus();
    }
  }
  async function load() {
    const result = await portalApi.intake(props.session);
    if (disposed) return;
    initialized.value = false;
    blocked.value = false;
    state.value = result;
    answers.value = { ...result?.answers };
    extra.value = result?.formAnswers ?? {};
    filename.value = result?.filename || '';
    review.value = confirmed.value = intent.value = false;
    const expired = !!answers.value.assetId && !filename.value;
    if (expired) {
      delete answers.value.assetId;
      failure.value = 'PDF 已过期，请重新上传。';
    }
    removed.value = [];
    for (const key of Object.keys(fields) as (keyof typeof fields)[]) {
      if (!result?.form?.requiredFields.includes(key)) {
        if (answers.value[key]) removed.value.push(fields[key][0]);
        delete answers.value[key];
      }
    }
    saved.value = expired ? '' : snapshot.value;
    initialized.value = true;

  }
  onMounted(() => run(load));
  defineExpose({ pending, editable, dirty, exitPrompt, refreshReceipt: () => {
    if (state.value?.status !== 'DRAFT') return run(load);
  } });

  function upload(event: Event) {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file) return;
    run(async () => {
      const asset = await uploadPortalPdf(props.session, file);
      answers.value.assetId = asset.assetId;
      filename.value = file.name;
      message.value = '上传成功，请保存草稿或提交。';
    });
  }

  async function write(submit: boolean) {
    if (!form.value || !state.value) return;
    if (submit && !form.value.resumeOptional && !answers.value.assetId && !answers.value.resumeText?.trim())
      throw new Error('请填写简历正文或上传 PDF');
    if (changed.value && !confirmed.value) throw new Error('请先核对并确认表单变化');
    if (props.guest && !submit && !changed.value && !dirty.value) {
      message.value = '草稿已保存';
      return;
    }
    const captured = snapshot.value;
    const current = questionnaire.value;
    const payload = {
      answers: answers.value, revision: state.value.revision, publicationId: form.value.publicationId,
      confirmVersion: confirmed.value, intentConfirmed: intent.value,
      ...(current && { formRevisionId: current.formRevisionId, noticeVersion: current.revision,
        formAnswers: currentAnswers(current.definition, extra.value) }),
    };
    const fingerprint = JSON.stringify([submit, payload]);
    if (attempt.fingerprint !== fingerprint) attempt = { fingerprint, id: requestId() };
    const result = await portalApi.write(props.session, submit, { ...payload, requestId: attempt.id });
    if (disposed) return;
    attempt = { fingerprint: '', id: '' };
    confirmed.value = false;
    blocked.value = false;
    const unchanged = captured === snapshot.value;
    if (unchanged) extra.value = result.formAnswers ?? {};
    state.value = result;
    saved.value = unchanged ? snapshot.value : captured;
    if (result.status === 'ACCEPTED' && !props.guest) emit('accepted');
    if (!submit && unchanged) message.value = props.guest ? '草稿已保存' : '草稿已保存，可凭原访问码重新核验续填。';
  }
</script>

<template>
  <fieldset :disabled="busy">
    <section v-if="state?.status === 'CLOSED'">
      <h2>{{ $ui('职位已停止收件，草稿只读') }}</h2>
      <p>{{ state.answers?.name }} {{ state.answers?.phone }}</p>
      <p v-for="key in Object.keys(fields) as (keyof typeof fields)[]" :key="key">
        <span v-if="state.answers?.[key]">{{ $ui(fields[key][0]) }} · {{ state.answers[key] }}</span>
      </p>
      <FormFields v-if="questionnaire" readonly :definition="questionnaire.definition" :model-value="extra" />
      <ResumeMarkdown v-if="state.answers?.resumeText" :text="state.answers.resumeText" />
    </section>
    <section v-else-if="state && state.status !== 'DRAFT'">
      <h2 ref="receipt" tabindex="-1" aria-describedby="receipt-help">
      {{ $ui(state.status === 'RECEIVED' ? '已收到，等待核实' : statuses[state.status]) }}
      {{ $ui('· 回执') }} {{ state.receipt }}
      </h2>
      <p id="receipt-help">{{ $ui(guest ? '请保留续填码，回执编号不能用于登录。' : '。保留原访问码可再次查看。') }}</p>
      <p v-if="guest">{{ $ui('如需办理后续事项，请联系招聘人员核实身份，单独领取本人访问码。') }}
        <a href="/careers.html?portal">{{ $ui('使用原访问码办理单份申请') }}</a>
      </p>
    </section>
    <form v-else-if="form" @submit.prevent="check">
      <h2>{{ form.title }} · {{ $ui(categories[form.category][0]) }}</h2>
      <template v-if="guest">
        <p>{{ $ui('草稿保存期限（天）') }} {{ guest.draftDays }} · {{ $ui('临时 PDF（小时）') }} {{ guest.assetHours }} · {{ $ui('编辑会话（分钟）') }} {{ guest.sessionMinutes }}</p>
        <p role="status" aria-live="polite">{{ $ui(saving ? '正在保存草稿' : blocked ? '保存失败，请核对后重试' : dirty ? '未保存' : '尚未正式提交') }}</p>
      </template>
      <p v-else>{{ $ui('草稿最后编辑后保留 7 天。未提交的 PDF 保留 24 小时。核验会话有效 30 分钟，请及时保存。') }}</p>
      <p v-if="expiring" role="alert">{{ $ui('核验会话即将到期，请保存草稿后退出并重新核验。') }}</p>
      <p v-if="questionnaire">{{ $ui('申请表版本') }} {{ questionnaire.revision }}</p>
      <section v-if="changed" aria-live="polite" class="changes">
        <h3>{{ $ui('请先核对并确认表单变化') }}</h3>
        <ul><li v-for="item in changes" :key="item.current?.key || item.previous?.key">
          {{ item.previous ? textFor(item.previous.label, locale) : $ui('新增') }} →
          {{ item.current ? textFor(item.current.label, locale) : $ui('已移除') }}
          {{ item.current?.required ? $ui('（必填）') : '' }}
          <span v-for="option in item.current?.options" :key="option.key">
            · {{ textFor(option.label, locale) }} {{ option.disabled ? $ui('已停用') : '' }}
          </span>
        </li></ul>
        <span v-if="removed.length">{{ $ui('已移除：') }}{{ removed.map(value => $ui(value)).join(', ') }}</span>
        <details v-if="state?.previousForm && state.previousAnswers">
          <summary>{{ $ui('查看原稿') }} · v{{ state.previousForm.revision }}</summary>
          <FormFields readonly :definition="state.previousForm.definition" :model-value="state.previousAnswers" />
          <p>{{ state.previousForm.definition.notice && textFor(state.previousForm.definition.notice, locale) }}</p>
        </details>
        <p>{{ $ui('已隐藏或停用的答案不会提交。') }}</p>
        <p v-if="questionnaire?.definition.notice">{{ textFor(questionnaire.definition.notice, locale) }}</p>
        <label><input v-model="confirmed" type="checkbox" required /> {{ $ui('我已确认新版要求') }}</label>
      </section>
      <template v-if="!review">
        <h3 ref="stepHeading" tabindex="-1">{{ $ui('1 / 2 · 应聘资料') }}</h3>
        <label>{{ $ui('姓名') }}<input v-model.trim="answers.name" required maxlength="80" autocomplete="name" /></label>
        <label>{{ $ui('电话（选填）') }}<input v-model.trim="answers.phone" type="tel" maxlength="32" autocomplete="tel" /></label>
        <label v-for="key in form.requiredFields" :key="key">
          {{ $ui(fields[key][0]) }}{{ $ui('（必填）') }}
          <input v-if="key === 'PORTFOLIO'" v-model.trim="answers[key]" type="url" maxlength="500" required />
          <textarea v-else v-model.trim="answers[key]" rows="3" :maxlength="key === 'EDUCATION' ? 2000 : 4000" required></textarea>
        </label>
        <FormFields v-if="questionnaire" ref="extraFields" v-model="extra" :definition="questionnaire.definition" :disabled="busy" />
        <h3>{{ $ui('简历 ·') }} {{ form.resumeOptional ? $ui('选填') : $ui('正文和 PDF 至少一项') }}</h3>
        <label>{{ $ui('简历正文（Markdown）') }}<textarea v-model="answers.resumeText" rows="5" maxlength="10000"></textarea></label>
        <label>{{ $ui('简历原件（PDF，最多 10 MB）') }}<input type="file" accept="application/pdf" @change="upload" /></label>
        <p v-if="filename">{{ filename }} <button type="button" @click="delete answers.assetId; filename = ''">{{ $ui('移除') }}</button></p>
        <button type="button" class="secondary" @click="run(() => write(false))">{{ $ui('保存草稿') }}</button>
        <button>{{ $ui('下一步') }}</button>
      </template>
      <template v-else>
        <h3 ref="stepHeading" tabindex="-1">{{ $ui('2 / 2 · 核对并提交') }}</h3>
        <p>{{ answers.name }} {{ answers.phone }}</p>
        <p v-for="key in form.requiredFields" :key="key">{{ $ui(fields[key][0]) }} · {{ answers[key] }}</p>
        <FormFields v-if="questionnaire" readonly :definition="questionnaire.definition" :model-value="extra" />
        <p v-if="questionnaire?.definition.notice">{{ $ui('告知版本') }} {{ questionnaire.revision }} · {{ textFor(questionnaire.definition.notice, locale) }}</p>
        <ResumeMarkdown v-if="answers.resumeText" :text="answers.resumeText" />
        <p v-if="filename">{{ filename }}</p>
        <p v-if="!guest">{{ $ui('如已申请同一职位，请优先用原访问码查看原申请。独立再投可能需要人工核实。') }}</p>
        <p><input id="intent" v-model="intent" type="checkbox" required /><label for="intent">{{ $ui('本人确认申请此职位，同意将资料用于本次招聘') }}</label></p>
        <button class="secondary" type="button" @click="review = intent = false">{{ $ui('返回修改') }}</button>
        <button>{{ $ui('正式提交') }}</button>
      </template>
    </form>
    <p v-if="busy">{{ $ui('正在处理，请稍候…') }}</p>
    <p v-if="failure" ref="errorBlock" tabindex="-1" role="alert">{{ $ui(failure) }} <button type="button" class="secondary" @click="run(load)">{{ $ui('重新载入已保存内容') }}</button></p>
    <p v-if="message" role="status">{{ $ui(message) }}</p>
  </fieldset>
</template>

<style scoped>
  .changes { border-inline-start: 3px solid #3679c6; padding-inline: 16px; margin: 20px 0; overflow-wrap: anywhere; }
  fieldset { border: 0; margin: 0; padding: 0; min-width: 0; }
  form > label { display: grid; gap: 6px; margin: 14px 0; }
  input, textarea, button { min-width: 0; font: inherit; border-radius: 8px; border: 1px solid #bbc8d8; padding: 9px; }
  button { cursor: pointer; background: #154d98; color: white; border: 0; padding: 9px 18px; margin: 4px 10px 4px 0; }
  .secondary { color: #154d98; background: #edf4ff; }
  [role=alert] { color: #ac2727; }
  [role=status] { color: #126155; }
</style>
