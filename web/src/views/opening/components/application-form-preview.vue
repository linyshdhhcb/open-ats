<script setup lang="ts">
  import { computed, ref, watch } from 'vue';
  import { useI18n } from 'vue-i18n';
  import FormFields from '/@/components/application/form-fields.vue';
  import type { Definition, FormAnswers } from '/@/types/application/form-types';
  import { textFor } from '/@/utils/form-answer-utils';
  import { fields, type PublicationContent } from '/@/types/opening/publication-types';

  const props = defineProps<{ job: PublicationContent; lang: number; published?: { revision: number; definition: string } }>();
  const { locale } = useI18n();
  const language = computed(() => props.lang ? 'en_US' : locale.value === 'zh_TW' ? 'zh_TW' : 'zh_CN');
  const definition = computed<Definition | undefined>(() => props.published && JSON.parse(props.published.definition));
  const questions = ref<InstanceType<typeof FormFields>>();
  const responses = ref<FormAnswers>({});
  const resume = ref('');
  const form = ref<HTMLFormElement>();
  const checked = ref(false);
  watch(responses, () => { checked.value = false; });
  function validate() {
    checked.value = !!form.value?.reportValidity() && (questions.value?.validate() ?? true);
  }
</script>

<template>
  <details>
    <summary>{{ lang ? 'Try the application form' : $ui('试填申请表') }}</summary>
    <p v-if="published">{{ lang ? 'Form version' : $ui('申请表版本') }} {{ published.revision }}</p>
    <form ref="form" autocomplete="off" @input="checked = false" @submit.prevent="validate">
      <label>{{ lang ? 'Name' : $ui('姓名') }}<input required maxlength="80" pattern=".*\S.*" /></label>
      <label>{{ lang ? 'Contact email' : $ui('联系邮箱') }}<input type="email" required maxlength="120" /></label>
      <label v-for="key in job.requiredFields" :key="key">
        {{ $ui(fields[key][lang]) }}
        <input v-if="key === 'PORTFOLIO'" type="url" required />
        <textarea v-else required rows="2"></textarea>
      </label>
      <template v-if="definition">
        <FormFields ref="questions" v-model="responses" :definition="definition" :language="language" />
        <p v-if="definition.notice">{{ textFor(definition.notice, language) }}</p>
      </template>
      <p v-if="!job.resumeOptional">{{ lang ? 'Enter resume text or choose a PDF' : $ui('正文和 PDF 至少一项') }}</p>
      <label>{{ lang ? 'Resume text (Markdown)' : $ui('简历正文（Markdown）') }}
        <textarea v-model.trim="resume" maxlength="10000" rows="3"></textarea>
      </label>
      <label>{{ lang ? 'Resume (PDF)' : $ui('简历（PDF）') }}
        <input type="file" accept="application/pdf" :required="!job.resumeOptional && !resume" @change="checked = false" />
      </label>
      <button type="button" @click="validate">{{ lang ? 'Check required fields' : $ui('检查必填项') }}</button>
      <span v-if="checked" role="status">{{ lang ? 'Valid preview. Nothing submitted.' : $ui('试填通过，内容仅供预览。') }}</span>
    </form>
  </details>
</template>

<style scoped>
  summary { cursor: pointer; color: #155dcc; margin: 16px 0; }
  label { display: grid; gap: 4px; margin-bottom: 12px; }
  input, textarea, button { padding: 6px 10px; border: 1px solid #bbc8d8; border-radius: 6px; max-width: 100%; }
  button { cursor: pointer; margin-right: 12px; }
</style>
