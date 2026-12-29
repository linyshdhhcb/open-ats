<script setup lang="ts">
  import { uploadPortalPdf } from '/@/api/application/portal-api';
  import { computed, onMounted, onUnmounted, ref } from 'vue';
  import { portalApi, type IntakeState, type Answers } from '/@/api/application/portal-api';
  import { categories, fields } from '/@/types/opening/publication-types';
  import ResumeMarkdown from '../candidate/components/resume-markdown.vue';

  const props = defineProps<{ session: string }>();
  const emit = defineEmits<{ accepted: [] }>();
  const state = ref<IntakeState>();
  const form = computed(() => state.value?.form);
  const changed = computed(() => form.value && form.value.publicationId !== state.value?.publicationId);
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
  const reminder = window.setTimeout(() => { expiring.value = true; }, 25 * 60 * 1000);
  onUnmounted(() => window.clearTimeout(reminder));
  const statuses = { ACCEPTED: '已正式受理', REVIEW: '待招聘团队核实', UNASSIGNED: '待分配负责人', DUPLICATE: '已核实为重复申请' };

  async function run(action: () => Promise<void>) {
    if (busy.value) return;
    busy.value = true;
    failure.value = message.value = '';
    try {
      await action();
    } catch (error) {
      failure.value = error instanceof Error ? error.message : '未完成，请重试';
    } finally {
      busy.value = false;
    }
  }
  async function load() {
    const result = await portalApi.intake(props.session);
    state.value = result;
    answers.value = result?.answers ?? {};
    filename.value = result?.filename || '';
    review.value = confirmed.value = intent.value = false;
    if (answers.value.assetId && !filename.value) {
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
  }
  onMounted(() => run(load));
  defineExpose({ refreshReceipt: () => {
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
    const result = await portalApi.write(props.session, submit, {
      answers: answers.value, revision: state.value.revision, publicationId: form.value.publicationId,
      confirmVersion: confirmed.value, intentConfirmed: intent.value,
    });
    state.value = result;
    if (result.status === 'ACCEPTED') emit('accepted');
    if (!submit) message.value = '草稿已保存，可凭原访问码重新核验续填。';
  }
</script>

<template>
  <fieldset :disabled="busy">
    <p v-if="state && state.status !== 'DRAFT'" role="status">
      {{ $ui(statuses[state.status]) }} {{ $ui('· 回执') }} {{ state.receipt }}{{ $ui('。保留原访问码可再次查看。') }}
    </p>
    <form v-else-if="form" @submit.prevent="review ? run(() => write(true)) : review = true">
      <h2>{{ form.title }} · {{ $ui(categories[form.category][0]) }}</h2>
      <p>{{ $ui('草稿最后编辑后保留 7 天。未提交的 PDF 保留 24 小时。核验会话有效 30 分钟，请及时保存。') }}</p>
      <p v-if="expiring" role="alert">{{ $ui('核验会话即将到期，请保存草稿后退出并重新核验。') }}</p>
      <label v-if="changed">
        {{ $ui('发布 #') }}{{ state?.publicationId }} {{ $ui('已更新至 #') }}{{ form.publicationId }}{{ $ui('，请核对下列必填项与简历要求。旧版已移除的字段不会提交。') }}
        <span v-if="removed.length">{{ $ui('已移除：') }}{{ removed.map(value => $ui(value)).join(', ') }}</span>
        <span><input v-model="confirmed" type="checkbox" required /> {{ $ui('我已确认新版要求') }}</span>
      </label>
      <template v-if="!review">
        <h3>{{ $ui('1 / 2 · 应聘资料') }}</h3>
        <label>{{ $ui('姓名') }}<input v-model.trim="answers.name" required maxlength="80" autocomplete="name" /></label>
        <label>{{ $ui('电话（选填）') }}<input v-model.trim="answers.phone" type="tel" maxlength="32" autocomplete="tel" /></label>
        <label v-for="key in form.requiredFields" :key="key">
          {{ $ui(fields[key][0]) }}{{ $ui('（必填）') }}
          <input v-if="key === 'PORTFOLIO'" v-model.trim="answers[key]" type="url" maxlength="500" required />
          <textarea v-else v-model.trim="answers[key]" rows="3" :maxlength="key === 'EDUCATION' ? 2000 : 4000" required></textarea>
        </label>
        <h3>{{ $ui('简历 ·') }} {{ form.resumeOptional ? $ui('选填') : $ui('正文和 PDF 至少一项') }}</h3>
        <label>{{ $ui('简历正文（Markdown）') }}<textarea v-model="answers.resumeText" rows="5" maxlength="10000"></textarea></label>
        <label>{{ $ui('简历原件（PDF，最多 10 MB）') }}<input type="file" accept="application/pdf" @change="upload" /></label>
        <p v-if="filename">{{ filename }} <button type="button" @click="delete answers.assetId; filename = ''">{{ $ui('移除') }}</button></p>
        <button type="button" class="secondary" @click="run(() => write(false))">{{ $ui('保存草稿') }}</button>
        <button>{{ $ui('下一步') }}</button>
      </template>
      <template v-else>
        <h3>{{ $ui('2 / 2 · 核对并提交') }}</h3>
        <p>{{ answers.name }} {{ answers.phone }}</p>
        <p v-for="key in form.requiredFields" :key="key">{{ $ui(fields[key][0]) }} · {{ answers[key] }}</p>
        <ResumeMarkdown v-if="answers.resumeText" :text="answers.resumeText" />
        <p v-if="filename">{{ filename }}</p>
        <p>{{ $ui('如已申请同一职位，请优先用原访问码查看原申请。独立再投可能需要人工核实。') }}</p>
        <p><input id="intent" v-model="intent" type="checkbox" required /><label for="intent">{{ $ui('本人确认申请此职位，同意将资料用于本次招聘') }}</label></p>
        <button class="secondary" type="button" @click="review = intent = false">{{ $ui('返回修改') }}</button>
        <button>{{ $ui('正式提交') }}</button>
      </template>
    </form>
    <p v-if="busy">{{ $ui('正在处理，请稍候…') }}</p>
    <p v-if="failure" role="alert">{{ $ui(failure) }} <button type="button" class="secondary" @click="run(load)">{{ $ui('重新载入已保存内容') }}</button></p>
    <p v-if="message" role="status">{{ $ui(message) }}</p>
  </fieldset>
</template>

<style scoped>
  fieldset { border: 0; margin: 0; padding: 0; min-width: 0; }
  form > label { display: grid; gap: 6px; margin: 14px 0; }
  input, textarea, button { min-width: 0; font: inherit; border-radius: 8px; border: 1px solid #bbc8d8; padding: 9px; }
  button { cursor: pointer; background: #154d98; color: white; border: 0; padding: 9px 18px; margin: 4px 10px 4px 0; }
  .secondary { color: #154d98; background: #edf4ff; }
  [role=alert] { color: #ac2727; }
  [role=status] { color: #126155; }
</style>
