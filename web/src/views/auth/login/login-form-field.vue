<template>
  <div class="login-field">
    <a-form-item :name="name" no-style>
      <slot :input-attrs="inputAttrs" />
    </a-form-item>
    <div class="login-feedback">
      <div v-if="error" :id="errorId" role="alert">{{ error }}</div>
    </div>
  </div>
</template>

<script setup lang="ts">
  import { computed } from 'vue';
  import { FormItem as AFormItem } from 'ant-design-vue';

  const props = defineProps<{ name: string; error?: string }>();
  const errorId = computed(() => `login-${props.name}-error`);
  const inputAttrs = computed(() => ({
    'aria-invalid': props.error ? 'true' as const : undefined,
    'aria-describedby': props.error ? errorId.value : undefined,
  }));
</script>

<style scoped>
  .login-feedback {
    min-height: var(--login-field-gap);
    color: var(--login-error-color);
  }
</style>
