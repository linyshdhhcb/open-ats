<script setup lang="ts">
  import { computed, ref } from 'vue';
  import { useI18n } from 'vue-i18n';
  import type { Definition, Field, FormAnswers, FormValue } from '/@/types/application/form-types';
  import { answerText, currentAnswers, textFor, visibleFields } from '/@/utils/form-answer-utils';

  const props = defineProps<{ definition: Definition; modelValue: FormAnswers; readonly?: boolean; disabled?: boolean; language?: string }>();
  const emit = defineEmits<{ 'update:modelValue': [answers: FormAnswers] }>();
  const { locale } = useI18n();
  const lang = computed(() => props.language || locale.value);
  const fields = computed(() => visibleFields(props.definition, props.modelValue));
  const container = ref<HTMLElement>();
  const problem = ref('');
  const options = (field: Field) => field.options?.filter(item => !item.disabled)
    .map(item => ({ label: textFor(item.label, lang.value), value: item.key }));
  function edit(key: string, value?: FormValue | null) {
    const next = { ...props.modelValue };
    if (value == null || value === '' || Array.isArray(value) && !value.length) delete next[key];
    else next[key] = value;
    const visible = new Set(visibleFields(props.definition, next).map(field => field.key));
    for (const id of Object.keys(next)) if (!visible.has(id)) delete next[id];
    problem.value = '';
    emit('update:modelValue', next);
  }
  function validate() {
    const answers = currentAnswers(props.definition, props.modelValue);
    const missing = fields.value.find(field => field.required && !Object.hasOwn(answers, field.key));
    problem.value = missing?.key || '';
    if (missing) container.value?.querySelector<HTMLElement>('[data-field="' + CSS.escape(missing.key) + '"] input, [data-field="' +
      CSS.escape(missing.key) + '"] textarea')?.focus();
    return !missing;
  }
  defineExpose({ validate });
</script>

<template>
  <div ref="container" class="form-fields">
    <div v-for="field in fields" :key="field.key" :data-field="field.key">
      <div class="field-label">{{ textFor(field.label, lang) }} <span v-if="field.required && !readonly" class="required">*</span></div>
      <div v-if="readonly" class="answer">{{ answerText(field, modelValue[field.key], lang) ?? '—' }}</div>
      <template v-else>
        <a-input v-if="field.type === 'SHORT'" :aria-label="textFor(field.label, lang)" :disabled="disabled"
          :value="modelValue[field.key]" :maxlength="field.maxLength" @update:value="edit(field.key, $event)" />
        <a-textarea v-else-if="field.type === 'LONG'" :aria-label="textFor(field.label, lang)" :disabled="disabled"
          :value="modelValue[field.key]" :maxlength="field.maxLength" :rows="3" @update:value="edit(field.key, $event)" />
        <a-input-number v-else-if="field.type === 'NUMBER'" :aria-label="textFor(field.label, lang)" :disabled="disabled"
          :value="modelValue[field.key]" :precision="6" @update:value="edit(field.key, $event)" />
        <a-date-picker v-else-if="field.type === 'DATE'" :aria-label="textFor(field.label, lang)" :disabled="disabled"
          :value="modelValue[field.key]" value-format="YYYY-MM-DD" @update:value="edit(field.key, $event)" />
        <a-radio-group v-else-if="field.type === 'SINGLE'" :aria-label="textFor(field.label, lang)" :disabled="disabled"
          :value="modelValue[field.key]" :options="options(field)" @update:value="edit(field.key, $event)" />
        <a-checkbox-group v-else :aria-label="textFor(field.label, lang)" :disabled="disabled"
          :value="modelValue[field.key] || []" :options="options(field)" @update:value="edit(field.key, $event)" />
        <p v-if="problem === field.key" role="alert" class="required">{{ $ui('请补齐岗位必填项') }}</p>
      </template>
    </div>
  </div>
</template>

<style scoped>
  .form-fields { display: grid; gap: 16px; margin: 12px 0 18px; min-width: 0; overflow-wrap: anywhere; }
  .field-label { margin-bottom: 6px; font-weight: 500; }
  .required { color: #cd3333; }
  .answer { white-space: pre-wrap; }
</style>
